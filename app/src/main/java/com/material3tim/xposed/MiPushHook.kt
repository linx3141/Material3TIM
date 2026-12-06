package com.material3tim.xposed

import android.content.Context
import android.content.Intent
import android.util.Log
import com.material3tim.data.source.NavigationRequests
import org.json.JSONObject

/**
 * 离线推送（小米 MiPush）接入。
 *
 * TIM 被杀死时，新消息只有在 MiPush 通知点击后才会有用户可见入口：
 * `XiaomiPushProcessor$XiaomiPushMsgReceiverImpl.onNotificationMessageClicked`
 * 会把 `client_data` 全部塞进 `JumpActivity`，随后走 TIM 原生聊天页，完全绕过
 * Material3TIM。这里在 receiver 层拦截聊天类推送（jumptype 57618/57619），
 * 改为启动 `SplashActivity` 并带模块的会话跳转参数：
 * - 缓存里能直接找到会话时带 `m3tim_chat_id`；
 * - 否则带 `m3tim_push_chat_type` + `m3tim_push_uin`，等 UI 挂载后由
 *   [TimUiHook] 在后台解析成真实 chatId（C2C 需要 uin→uid）。
 *
 * 解析失败/非聊天推送一律放行 TIM 原生逻辑，避免影响空间动态、广告等其它推送。
 */
internal object MiPushHook {

    private const val TAG = "Material3Tim"
    private const val LOG_PREFIX = "mipush: "
    private const val RECEIVER_CLASS =
        "com.tencent.mobileqq.pushnotice.proxy.XiaomiPushProcessor\$XiaomiPushMsgReceiverImpl"

    /** TIM MiPush client_data 的 jumptype：单聊 / 群聊。 */
    private const val JUMP_TYPE_C2C = "57618"
    private const val JUMP_TYPE_TROOP = "57619"

    fun install(module: MainModule, classLoader: ClassLoader) {
        val clazz = runCatching { Class.forName(RECEIVER_CLASS, false, classLoader) }.getOrNull()
        if (clazz == null) {
            Log.w(TAG, LOG_PREFIX + "receiver class not found")
            return
        }
        hookInlineReceive(module, classLoader)
        val clicked = clazz.declaredMethods.firstOrNull {
            it.name == "onNotificationMessageClicked" && it.parameterCount == 2
        }
        var clickHooked = false
        if (clicked == null) {
            Log.w(TAG, LOG_PREFIX + "onNotificationMessageClicked not found")
        } else {
            runCatching {
                module.hook(clicked).intercept { chain ->
                    val context = chain.getArg(0) as? Context
                    val message = chain.getArg(1)
                    val intercepted = context != null &&
                        runCatching { handleClick(context, message) }.getOrDefault(false)
                    if (intercepted) null else chain.proceed()
                }
                clickHooked = true
            }.onFailure { Log.w(TAG, LOG_PREFIX + "hook click failed: ${it.message}") }
        }
        // 到达回调只做轻量日志：原生通知由 MiPush SDK 自己发，这里不改行为。
        val arrived = clazz.declaredMethods.firstOrNull {
            it.name == "onNotificationMessageArrived" && it.parameterCount == 2
        }
        var arrivedHooked = false
        if (arrived != null) {
            runCatching {
                module.hook(arrived).intercept { chain ->
                    val context = chain.getArg(0) as? Context
                    val message = chain.getArg(1)
                    runCatching { logMessage("arrived", message) }
                    if (context != null) {
                        runCatching { notifyFallback(context, message) }
                    }
                    chain.proceed()
                }
                arrivedHooked = true
            }.onFailure { Log.w(TAG, LOG_PREFIX + "hook arrived failed: ${it.message}") }
        }
        Log.i(TAG, LOG_PREFIX + "hooks installed click=$clickHooked arrived=$arrivedHooked")
    }

    /**
     *  MiPush SDK 的 `PushMessageReceiver.onReceive` 会把消息丢给 `MessageHandleService`，
     *  但该服务在 Android 8+ 后台启动限制下会被系统拒绝（日志：
     *  `Background start not allowed: service ... MessageHandleService`），表现为：
     *  MiPush 广播把 TIM 拉起、进程启动，但消息回调永远不执行 → 没有通知。
     *
     *  这里在广播接收线程里直接调用 SDK 自己的分发方法 `MessageHandleService.a(Context, a)`，
     *  绕过被禁止的 startService；失败则放回原生路径。
     */
    private fun hookInlineReceive(module: MainModule, classLoader: ClassLoader) {
        val baseClass = runCatching {
            Class.forName("com.xiaomi.mipush.sdk.PushMessageReceiver", false, classLoader)
        }.getOrNull()
        val method = baseClass?.declaredMethods?.firstOrNull {
            it.name == "onReceive" &&
                it.parameterCount == 2 &&
                it.parameterTypes[0] == Context::class.java
        }
        if (method == null) {
            Log.w(TAG, LOG_PREFIX + "PushMessageReceiver.onReceive not found")
            return
        }
        runCatching {
            module.hook(method).intercept { chain ->
                val context = chain.getArg(0) as? Context
                val intent = chain.getArg(1) as? Intent
                val receiver = chain.thisObject
                var handled = context != null && intent != null && receiver != null &&
                    runCatching {
                        dispatchInline(baseClass, context, intent, receiver)
                    }.getOrDefault(false)
                if (!handled && context != null && intent != null) {
                    // 分发方法签名不匹配时的兜底：自己解析 payload 并补通知。
                    handled = runCatching { notifyFromRawIntent(context, intent) }.getOrDefault(false)
                }
                if (handled) null else chain.proceed()
            }
        }.onFailure { Log.w(TAG, LOG_PREFIX + "hook onReceive failed: ${it.message}") }
    }

    /** 同步执行 MiPush 的消息分发；返回 false 表示 SDK 内部结构不匹配，交回原生逻辑。 */
    private fun dispatchInline(
        baseClass: Class<*>,
        context: Context,
        intent: Intent,
        receiver: Any,
    ): Boolean {
        val serviceClass = Class.forName(
            "com.xiaomi.mipush.sdk.MessageHandleService",
            false,
            baseClass.classLoader,
        )
        val jobClass = Class.forName(
            "com.xiaomi.mipush.sdk.MessageHandleService\$a",
            false,
            baseClass.classLoader,
        )
        val dispatch = serviceClass.declaredMethods.firstOrNull { candidate ->
            candidate.name == "a" &&
                candidate.parameterCount == 2 &&
                candidate.parameterTypes[0] == Context::class.java &&
                candidate.parameterTypes[1] == jobClass
        } ?: return false
        val constructor = jobClass.getDeclaredConstructor(Intent::class.java, baseClass)
        val job = constructor.newInstance(intent, receiver as Any)
        dispatch.isAccessible = true
        dispatch.invoke(null, context, job)
        return true
    }

    /**
     * 兜底：直接用 SDK 解析器把广播 intent 解成 MiPushMessage 并补一条通知。
     * 仅在 inline dispatch 失败时调用（正常路径由 `onNotificationMessageArrived` 负责）。
     */
    private fun notifyFromRawIntent(context: Context, intent: Intent): Boolean {
        val afClass = Class.forName(
            "com.xiaomi.mipush.sdk.af",
            false,
            context.classLoader,
        )
        val parser = afClass.getMethod("e", Context::class.java).invoke(null, context) ?: return false
        val message = afClass.getMethod("b", Intent::class.java).invoke(parser, intent) ?: return false
        if (!message.javaClass.name.endsWith("MiPushMessage")) return false
        notifyFallback(context, message)
        return true
    }

    /** MiPush 通知到达时补一条 Material3TIM 通知（SDK 已展示时由 TimBridge 去重跳过）。 */
    private fun notifyFallback(context: Context, message: Any?) {
        message ?: return
        val data = clientData(message)
        val jumpType = data?.optString("jumptype").orEmpty()
        val (chatType, peerUin) = when (jumpType) {
            JUMP_TYPE_C2C -> 1 to data?.optString("fromuin")?.toLongOrNull()
            JUMP_TYPE_TROOP -> 2 to data?.optString("groupcode")?.toLongOrNull()
            else -> 0 to null
        }
        val uin = peerUin?.takeIf { it > 0L } ?: 0L
        val chatId = if (chatType > 0 && uin > 0L) {
            runCatching {
                TimBridge.chatIdForPushPeer(chatType, uin, allowLoad = false)
            }.getOrNull()
        } else {
            null
        }
        val posted = TimBridge.postMiPushNotification(
            context = context,
            messageId = invokeString(message, "getMessageId"),
            notifyId = invokeInt(message, "getNotifyId"),
            title = invokeString(message, "getTitle"),
            content = invokeString(message, "getContent"),
            chatId = chatId,
            chatType = chatType,
            peerUin = uin,
        )
        Log.i(TAG, LOG_PREFIX + "arrived notify posted=$posted jumpType=$jumpType chatId=${chatId ?: "-"}")
    }

    private fun invokeString(target: Any, method: String): String =
        runCatching { target.javaClass.getMethod(method).invoke(target) as? String }.getOrNull().orEmpty()

    private fun invokeInt(target: Any, method: String): Int =
        runCatching { (target.javaClass.getMethod(method).invoke(target) as? Number)?.toInt() }.getOrNull() ?: 0

    /** @return true 表示已经改走模块跳转，调用方应吞掉 TIM 原生点击逻辑。 */
    private fun handleClick(context: Context, message: Any?): Boolean {
        val data = clientData(message) ?: return false
        val jumpType = data.optString("jumptype")
        val (chatType, peerUin) = when (jumpType) {
            JUMP_TYPE_C2C -> 1 to data.optString("fromuin").toLongOrNull()
            JUMP_TYPE_TROOP -> 2 to data.optString("groupcode").toLongOrNull()
            else -> return false
        }
        val uin = peerUin?.takeIf { it > 0L } ?: return false
        // 命中缓存时不阻塞通知点击线程；冷启动下 chatMeta 往往为空，交给 UI 挂载后解析。
        val chatId = runCatching {
            TimBridge.chatIdForPushPeer(chatType, uin, allowLoad = false)
        }.getOrNull()
        val intent = runCatching {
            Intent(context, Class.forName(TimUiHook.MAIN_ACTIVITY, false, context.classLoader)).apply {
                if (chatId != null) {
                    putExtra(NavigationRequests.EXTRA_CHAT_ID, chatId)
                } else {
                    putExtra(NavigationRequests.EXTRA_PUSH_CHAT_TYPE, chatType)
                    putExtra(NavigationRequests.EXTRA_PUSH_UIN, uin)
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }.getOrNull() ?: return false
        return runCatching {
            context.startActivity(intent)
            Log.i(
                TAG,
                LOG_PREFIX + "click jumpType=$jumpType type=$chatType uin=$uin " +
                    "chatId=${chatId ?: "(resolve later)"}",
            )
            true
        }.onFailure {
            Log.w(TAG, LOG_PREFIX + "start SplashActivity failed: ${it.javaClass.simpleName} ${it.message}")
        }.getOrDefault(false)
    }

    /** 解析 MiPushMessage.extra.client_data；并展开 TIM 的 action_param 二级 JSON。 */
    private fun clientData(message: Any?): JSONObject? {
        message ?: return null
        val extra = runCatching {
            message.javaClass.getMethod("getExtra").invoke(message) as? Map<*, *>
        }.getOrNull() ?: return null
        val raw = extra["client_data"] as? String ?: return null
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val merged = JSONObject()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            merged.put(key, root.optString(key))
        }
        val actionParam = root.optString("action_param")
        if (actionParam.isNotBlank()) {
            runCatching { JSONObject(actionParam) }.getOrNull()?.let { nested ->
                val nestedKeys = nested.keys()
                while (nestedKeys.hasNext()) {
                    val key = nestedKeys.next()
                    merged.put(key, nested.optString(key))
                }
            }
        }
        return merged
    }

    /** 只打印跳转所需字段，避免把完整推送体（可能含 token/上报参数）写进日志。 */
    private fun logMessage(stage: String, message: Any?) {
        message ?: return
        val data = clientData(message) ?: return
        Log.i(
            TAG,
            LOG_PREFIX + "$stage jumpType=${data.optString("jumptype")} " +
                "fromuin=${data.optString("fromuin")} groupcode=${data.optString("groupcode")}",
        )
    }
}
