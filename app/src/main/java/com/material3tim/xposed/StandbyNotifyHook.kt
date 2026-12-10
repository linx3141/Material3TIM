package com.material3tim.xposed

import android.app.Notification
import android.util.Log

/**
 * 待机离线消息（TIM 主进程未运行）通知接管。
 *
 * 这种消息由 `com.tencent.tim:MSF` 进程里的
 * `com.tencent.mobileqq.msf.core.push.e` 自己构建通知（id 478，channel
 * `CHANNEL_ID_SHOW_BADGE`），完全不经过主进程，所以主进程的 [TimBridge]
 * 内核监听和模块通知都不会触发。
 *
 * 这里只在该 MSF 进程里记录 `PbPushOffMsg` 的会话/发送者信息，等
 * [android.app.NotificationManager.notify] 真正发布时，由 [NativeNotifyHook]
 * 用模块样式替换原生通知。通知仍然沿用原生的 tag/id/channel，避免重复提示。
 */
internal object StandbyNotifyHook {

    private const val TAG = "Material3Tim"
    private const val PUSH_MANAGER_CLASS = "com.tencent.mobileqq.msf.core.push.e"
    private const val NATIVE_CHANNEL = "CHANNEL_ID_SHOW_BADGE"
    private const val NATIVE_NOTIFY_ID = 478
    private const val NATIVE_TAG = "MSF.C.PushManager"

    /** 一条待机离线消息里通知需要的字段。 */
    internal data class PushInfo(
        val chatType: Int,
        val peerUin: Long,
        val chatId: String?,
        val title: String,
        val sender: String,
        val isGroup: Boolean,
        val message: String,
        val notifyId: Int,
        val tag: String,
        val at: Long,
    )

    private val pending = ThreadLocal<PushInfo?>()

    @Volatile
    private var installed = false

    fun install(module: MainModule, classLoader: ClassLoader) {
        if (!isMsfProcess()) return
        val clazz = runCatching {
            Class.forName(PUSH_MANAGER_CLASS, false, classLoader)
        }.getOrNull()
        if (clazz == null) {
            Log.w(TAG, "standby: push manager class not found")
            return
        }
        val method = clazz.declaredMethods.firstOrNull {
            it.name == "a" &&
                it.parameterCount == 1 &&
                it.parameterTypes[0] == Boolean::class.javaPrimitiveType
        }
        if (method == null) {
            Log.w(TAG, "standby: PushManager.a(boolean) not found")
            return
        }
        runCatching {
            module.hook(method).intercept { chain ->
                val info = runCatching { readPushInfo(chain.thisObject) }.getOrNull()
                if (info != null) pending.set(info)
                try {
                    chain.proceed()
                } finally {
                    pending.remove()
                }
            }
            installed = true
            Log.i(
                TAG,
                "standby: hook ${clazz.name}#${method.name} " +
                    "process=${currentProcessName()}",
            )
        }.onFailure {
            Log.w(TAG, "standby: hook push manager failed: ${it.message}")
        }
    }

    /**
     * 原生通知发布前调用：返回本次通知对应的离线消息信息，不是待机通知返回 null。
     * 必须同时校验 id/tag/channel，防止 AV 通知或别的 channel 误用上一条 pending。
     */
    fun match(notification: Notification, args: List<Any?>): PushInfo? {
        if (notification.channelId != NATIVE_CHANNEL) return null
        val id = args.filterIsInstance<Int>().lastOrNull()
        val info = pending.get()
        val matched = info != null &&
            id == info.notifyId &&
            args.filterIsInstance<String>().let { strings ->
                strings.isEmpty() || strings.any { it == info.tag }
            }
        if (installed) {
            Log.i(
                TAG,
                "standby: msf notify id=$id tag=${args.filterIsInstance<String>()} " +
                    "matched=$matched chat=${info?.chatId ?: "-"}",
            )
        }
        return if (matched) info else null
    }

    fun isInstalled(): Boolean = installed

    private fun isMsfProcess(): Boolean = currentProcessName()?.endsWith(":MSF") == true

    private fun currentProcessName(): String? =
        runCatching {
            Class.forName("android.app.ActivityThread")
                .getMethod("currentProcessName")
                .invoke(null) as? String
        }.getOrNull()
            ?: runCatching { android.app.Application.getProcessName() }.getOrNull()
            ?: runCatching {
                java.io.File("/proc/self/cmdline").readText().trim('\u0000')
            }.getOrNull()

    private fun readPushInfo(manager: Any?): PushInfo? {
        manager ?: return null
        val list = runCatching {
            declaredField(manager, "C") as? List<*>
        }.getOrNull()
        if (list.isNullOrEmpty()) return null
        // 原生通知取队列里的最新一条拼接标题/正文，这里保持同一选择。
        val item = list.lastOrNull() ?: return null
        val msg = runCatching { declaredField(item, "a") }.getOrNull() ?: return null

        val groupInfo = runCatching { instanceField(msg, "group_info") }.getOrNull()
        val isGroup = groupInfo != null && runCatching {
            groupInfo.javaClass.getMethod("has").invoke(groupInfo) as? Boolean == true
        }.getOrDefault(false)
        val isTemp = runCatching {
            val tmp = instanceField(msg, "c2c_tmp_msg_head")
            tmp != null && tmp.javaClass.getMethod("has").invoke(tmp) as? Boolean == true
        }.getOrDefault(false)
        val isDiscuss = runCatching {
            val discuss = instanceField(msg, "discuss_info")
            discuss != null && discuss.javaClass.getMethod("has").invoke(discuss) as? Boolean == true
        }.getOrDefault(false)
        // 临时会话/讨论组暂不接管：原生点击路由和 chatId 规则不一样，避免打开错会话。
        if (isTemp || isDiscuss) return null

        val fromUin = longField(msg, "from_uin")
        val groupCode = if (isGroup) {
            longField(groupInfo, "group_code").takeIf { it > 0L }
                ?: longField(groupInfo, "group_uin")
        } else {
            0L
        }
        val peerUin = if (isGroup) groupCode else fromUin
        if (peerUin <= 0L) return null

        val fromNick = stringField(msg, "from_nick")
        val groupCard = if (isGroup) stringField(groupInfo, "group_card") else ""
        val groupName = if (isGroup) stringField(groupInfo, "group_name") else ""
        val sender = when {
            groupCard.isNotBlank() -> groupCard
            fromNick.isNotBlank() -> fromNick
            else -> peerUin.toString()
        }
        val title = if (isGroup) {
            groupName.ifBlank { sender }
        } else {
            sender
        }
        val chatType = if (isGroup) 2 else 1
        // 群聊 chatId 可直接由群号得到；单聊需要 uin→uid，MSF 进程里通常拿不到，
        // 点击时由 TimUiHook 带 chatType/uin 在 UI 启动后解析。
        val chatId = if (isGroup) {
            "tim_2_$groupCode"
        } else {
            runCatching {
                TimBridge.chatIdForPushPeer(1, fromUin, allowLoad = false)
            }.getOrNull()
        }
        return PushInfo(
            chatType = chatType,
            peerUin = peerUin,
            chatId = chatId,
            title = title.take(40),
            sender = sender.take(40),
            isGroup = isGroup,
            message = stringField(msg, "msg_str"),
            notifyId = NATIVE_NOTIFY_ID,
            tag = NATIVE_TAG,
            at = System.currentTimeMillis(),
        )
    }

    private fun declaredField(target: Any, name: String): Any? = runCatching {
        val field = target.javaClass.getDeclaredField(name)
        field.isAccessible = true
        field.get(target)
    }.getOrNull()

    private fun instanceField(target: Any?, name: String): Any? {
        target ?: return null
        return runCatching { target.javaClass.getField(name).get(target) }.getOrNull()
            ?: declaredField(target, name)
    }

    private fun longField(target: Any?, name: String): Long = runCatching {
        val field = instanceField(target, name) ?: return 0L
        (field.javaClass.getMethod("get").invoke(field) as? Number)?.toLong() ?: 0L
    }.getOrDefault(0L)

    private fun stringField(target: Any?, name: String): String = runCatching {
        val field = instanceField(target, name) ?: return ""
        val value = field.javaClass.getMethod("get").invoke(field) ?: return ""
        value.javaClass.getMethod("toStringUtf8").invoke(value) as? String ?: ""
    }.getOrDefault("")
}
