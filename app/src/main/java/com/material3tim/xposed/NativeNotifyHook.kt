package com.material3tim.xposed

import android.app.Notification
import android.app.NotificationManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log

/**
 * 模块刚成功发出聊天通知后的 20 秒内，抑制 TIM 原生聊天 channel（避免同一条消息两条通知）。
 * 模块通知失败/未初始化时 [TimBridge.shouldSuppressNativeChatNotify] 返回 false，保留原生兜底。
 *
 * 主进程模块监听已就绪时，原生通知先压住最多 [HOLD_MS]：等模块处理结果；
 * 模块处理过这条消息（发通知/当前会话/免打扰跳过）就丢弃原生，否则再补发原生兜底。
 * 这样避免“原生先闪一下、模块随后再取消”的双通知。
 */
internal object NativeNotifyHook {

    private const val TAG = "Material3Tim"
    private const val HOLD_MS = 4_000L
    private val SUPPRESS_CHANNELS = setOf("CHANNEL_ID_SHOW_BADGE", "CHANNEL_ID_HIDE_BADGE")
    private val loggedChannels = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val holdHandler = Handler(Looper.getMainLooper())
    private val holdBypass = ThreadLocal<Boolean>()
    private val held = java.util.concurrent.ConcurrentHashMap<String, HeldNotification>()

    private class HeldNotification(
        val manager: NotificationManager,
        val tag: String?,
        val id: Int,
        val notification: Notification,
        val at: Long,
    )

    private fun hold(
        manager: NotificationManager,
        tag: String?,
        id: Int,
        notification: Notification,
    ) {
        val key = "${tag ?: ""}:$id"
        val at = SystemClock.uptimeMillis()
        held[key] = HeldNotification(manager, tag, id, notification, at)
        Log.i(TAG, "notify: hold native chat id=$id tag=$tag")
        holdHandler.postDelayed({
            val item = held.remove(key) ?: return@postDelayed
            val nativeTitle = item.notification.extras
                ?.getCharSequence(Notification.EXTRA_TITLE)
                ?.toString()
                .orEmpty()
            if (TimBridge.moduleHandledSince(item.at) ||
                TimBridge.hasActiveModuleNotification(nativeTitle)
            ) {
                Log.i(TAG, "notify: held native handled by module id=${item.id}")
                return@postDelayed
            }
            runCatching {
                holdBypass.set(true)
                if (item.tag == null) {
                    item.manager.notify(item.id, item.notification)
                } else {
                    item.manager.notify(item.tag, item.id, item.notification)
                }
                Log.i(TAG, "notify: held native fallback posted id=${item.id}")
            }.onFailure {
                Log.w(TAG, "notify: held native fallback failed: ${it.javaClass.simpleName}")
            }.also {
                holdBypass.remove()
            }
        }, HOLD_MS)
    }

    fun install(module: MainModule, classLoader: ClassLoader) {
        val clazz = runCatching {
            Class.forName("android.app.NotificationManager", false, classLoader)
        }.getOrNull() ?: return
        val methods = clazz.declaredMethods.filter { method ->
            method.name == "notify" &&
                method.parameterTypes.lastOrNull() == Notification::class.java
        }
        if (methods.isEmpty()) return
        var hooked = 0
        methods.forEach { method ->
            runCatching {
                module.hook(method).intercept { chain ->
                    if (holdBypass.get() == true) return@intercept chain.proceed()
                    val notification = chain.args.lastOrNull() as? Notification
                    val channel = notification?.channelId
                    if (notification != null && channel != null && channel in SUPPRESS_CHANNELS) {
                        // 主进程已有模块监听：原生聊天通知先不发布，等模块处理；
                        // 避免系统先显示原生、几百毫秒后模块才发第二条。
                        if (TimBridge.shouldHoldNativeChatNotify()) {
                            val manager = chain.thisObject as? NotificationManager
                            val id = chain.args.filterIsInstance<Int>().lastOrNull()
                            if (manager != null && id != null) {
                                val tag = chain.args.filterIsInstance<String>().firstOrNull()
                                runCatching { TimBridge.onNativeChatNotification(notification) }
                                hold(manager, tag, id, notification)
                                return@intercept null
                            }
                        }
                        // :MSF 待机离线通知：原生通知不经过主进程，用模块样式替换后继续走
                        // 原生 notify，保留原 channel 的声音/振动，避免重复提醒。
                        val standby = runCatching {
                            StandbyNotifyHook.match(notification, chain.args)
                        }.getOrNull()
                        if (standby != null) {
                            val context = runCatching { TimBridge.notificationContext() }.getOrNull()
                            val replacement = context?.let {
                                runCatching {
                                    TimBridge.buildStandbyNotification(it, standby, notification)
                                }.getOrNull()
                            }
                            if (replacement != null) {
                                Log.i(
                                    TAG,
                                    "standby: replace notify chat=${standby.chatId ?: "-"} " +
                                        "type=${standby.chatType} uin=${standby.peerUin} " +
                                        "title=${standby.title.take(24)} id=${standby.notifyId}",
                                )
                                val args = chain.args.toMutableList()
                                args[args.lastIndex] = replacement
                                return@intercept chain.proceed(args.toTypedArray())
                            }
                            Log.w(TAG, "standby: build replacement failed, keep native")
                        }
                        runCatching { TimBridge.onNativeChatNotification(notification) }
                    }
                    val suppress = channel != null &&
                        channel in SUPPRESS_CHANNELS &&
                        TimBridge.shouldSuppressNativeChatNotify()
                    if (suppress) {
                        if (loggedChannels.add(channel)) {
                            Log.i(TAG, "notify: suppress native chat channel=$channel")
                        }
                        null
                    } else {
                        chain.proceed()
                    }
                }
                hooked++
            }.onFailure {
                Log.w(TAG, "notify: hook native ${method.name}/${method.parameterCount} failed: ${it.message}")
            }
        }
        Log.i(TAG, "notify: native chat suppression hooked=$hooked")

        // TIM 打开聊天页会 cancelAll，把气泡通知一起清掉（BubbleData NOTIF_CANCEL）。
        // 系统真正认定为气泡的通知带 Notification.FLAG_BUBBLE，只保留这些；
        // 用户关闭气泡/系统未接纳时没有该 flag，照常全部清理。
        val cancelAll = clazz.declaredMethods.firstOrNull {
            it.name == "cancelAll" && it.parameterCount == 0
        }
        if (cancelAll != null) {
            runCatching {
                module.hook(cancelAll).intercept { chain ->
                    val manager = chain.thisObject as? NotificationManager
                    val active = manager?.activeNotifications.orEmpty()
                    val keep = active.filter {
                        (it.notification.flags and Notification.FLAG_BUBBLE) != 0
                    }
                    if (manager == null || keep.isEmpty()) {
                        chain.proceed()
                    } else {
                        active.filterNot {
                            (it.notification.flags and Notification.FLAG_BUBBLE) != 0
                        }.forEach { item ->
                            runCatching {
                                if (item.tag == null) {
                                    manager.cancel(item.id)
                                } else {
                                    manager.cancel(item.tag, item.id)
                                }
                            }
                        }
                        Log.i(
                            TAG,
                            "notify: cancelAll keep bubbles=${keep.size} " +
                                "canceled=${active.size - keep.size}",
                        )
                        null
                    }
                }
            }.onFailure {
                Log.w(TAG, "notify: hook cancelAll failed: ${it.message}")
            }
        }
    }
}
