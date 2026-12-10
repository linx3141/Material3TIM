package com.material3tim.xposed

import android.app.Application
import android.app.NotificationManager
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log

/**
 * MessagingStyle 通知的快捷回复。
 *
 * 通知里的 RemoteInput 通过 PendingIntent 发一条包内广播（sender 是 TIM UID），
 * 这里在 TIM 主进程动态注册 receiver 接收，然后走 [TimBridge.sendTextMessage] 发送。
 * 注册放在 `Application.onCreate` 之后，保证进程被通知点击/回复拉起时也能收到广播。
 */
internal object ReplyReceiver {

    internal const val ACTION_REPLY = "com.material3tim.action.REPLY"
    internal const val INPUT_KEY = "m3tim_reply_input"
    internal const val EXTRA_CHAT_ID = "m3tim_reply_chat_id"

    private const val TAG = "Material3Tim"

    @Volatile
    private var registered = false

    fun install(module: MainModule, classLoader: ClassLoader) {
        val method = runCatching {
            Class.forName("android.app.Application", false, classLoader)
                .getDeclaredMethod("onCreate")
        }.getOrNull() ?: return
        runCatching {
            module.hook(method).intercept { chain ->
                val result = chain.proceed()
                val app = chain.thisObject as? Application
                if (app != null) register(app)
                result
            }
        }.onFailure { Log.w(TAG, "reply: hook Application.onCreate failed: ${it.message}") }
    }

    private fun register(app: Application) {
        if (registered) return
        if (processName(app) != MainModule.TARGET_PACKAGE) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                handle(context, intent)
            }
        }
        val filter = IntentFilter(ACTION_REPLY)
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                app.registerReceiver(receiver, filter)
            }
            registered = true
            Log.i(TAG, "reply: receiver registered")
        }.onFailure { Log.w(TAG, "reply: register failed: ${it.message}") }
    }

    private fun processName(app: Application): String? = runCatching {
        // Application.getProcessName() 的 Kotlin 解析在不同 SDK 下不一致，统一走反射。
        Class.forName("android.app.ActivityThread")
            .getMethod("currentProcessName")
            .invoke(null) as? String
    }.getOrNull()

    private fun handle(context: Context, intent: Intent) {
        val results = RemoteInput.getResultsFromIntent(intent) ?: return
        val text = results.getCharSequence(INPUT_KEY)?.toString()?.trim().orEmpty()
        val chatId = intent.getStringExtra(EXTRA_CHAT_ID).orEmpty()
        if (text.isBlank() || chatId.isBlank()) {
            Log.w(TAG, "reply: empty text/chatId")
            return
        }
        Log.i(TAG, "reply: received chat=$chatId len=${text.length}")
        Thread({
            // 后台进程可能没有 UI 初始化过，先补 install + 会话 Contact。
            TimBridge.install()
            val ready = TimBridge.prepareReplyChat(chatId)
            val trimmed = text.trim()
            val decoded = TimBridge.decodeQuickChoice(trimmed)
            val clean = decoded?.first
                ?: com.material3tim.data.model.QqFaceEmoji.stripChoiceMarks(trimmed)
            // 只有「编码标记残留但解不开」时才按 Unicode 反查表情；
            // 用户自己写的纯 emoji 快捷回复必须原样发文本，不能被猜成 QQ 表情。
            val brokenMark = decoded == null && clean != trimmed
            Log.i(
                TAG,
                "reply: choice id=${decoded?.second ?: 0} brokenMark=$brokenMark " +
                    "clean=${clean.take(20)}",
            )
            // 单个 [表情] 选择项：直接发 FaceElement，不要当普通文本发出去。
            val singleFace = clean.length > 2 &&
                clean.startsWith("[") &&
                clean.endsWith("]") &&
                !clean.substring(1, clean.length - 1).contains('[')
            val uniqueFace = if (brokenMark) {
                TimBridge.uniqueFaceNameForUnicode(clean)
            } else {
                null
            }
            val ok = ready && when {
                decoded != null -> TimBridge.sendQuickFaceByServerId(chatId, decoded.second)
                uniqueFace != null -> TimBridge.sendQuickFace(chatId, uniqueFace)
                singleFace -> TimBridge.sendQuickFace(chatId, clean) ||
                    TimBridge.sendTextMessage(
                        chatId,
                        TimBridge.quickFaceFallbackText(clean),
                    )
                else -> TimBridge.sendTextMessage(chatId, clean)
            }
            Log.i(TAG, "reply: send chat=$chatId ok=$ok")
            if (ok) {
                runCatching { TimBridge.onQuickReplySent(chatId, text) }
            }
        }, "m3tim-reply").apply { isDaemon = true }.start()
    }
}
