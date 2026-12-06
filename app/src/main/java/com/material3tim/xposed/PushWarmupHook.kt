package com.material3tim.xposed

import android.app.Application
import android.os.SystemClock
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 主进程被推送/JobScheduler 冷启动时，尽早注册内核消息监听。
 *
 * 正常情况下 [TimBridge.install] 和内核监听都在 SplashActivity 首帧挂载 UI 时才初始化；
 * 待机离线消息只会拉起主进程和应用进程内核，不会打开 Activity，于是模块监听缺席，
 * TIM 原生 NT 通知先发出来。这里在 Application.onCreate 后异步补一次安装/监听注册，
 * 让后续内核回调走 [TimBridge] 的模块通知路径。
 */
internal object PushWarmupHook {

    private const val TAG = "Material3Tim"
    private const val WARMUP_TIMEOUT_MS = 60_000L

    private val started = AtomicBoolean(false)

    fun install(module: MainModule, classLoader: ClassLoader) {
        val method = runCatching {
            Class.forName("android.app.Application", false, classLoader)
                .getDeclaredMethod("onCreate")
        }.getOrNull() ?: return
        runCatching {
            module.hook(method).intercept { chain ->
                val result = chain.proceed()
                val app = chain.thisObject as? Application
                if (app != null && currentProcessName() == MainModule.TARGET_PACKAGE) {
                    start()
                }
                result
            }
        }.onFailure { Log.w(TAG, "push: hook Application.onCreate failed: ${it.message}") }
    }

    private fun start() {
        if (!started.compareAndSet(false, true)) return
        Thread({
            val deadline = SystemClock.uptimeMillis() + WARMUP_TIMEOUT_MS
            var lastLog = 0L
            while (SystemClock.uptimeMillis() < deadline) {
                val ready = runCatching { TimBridge.warmUpPushListener() }.getOrDefault(false)
                if (ready) {
                    Log.i(TAG, "push: background listener ready (no ui)")
                    return@Thread
                }
                val now = SystemClock.uptimeMillis()
                if (lastLog == 0L || now - lastLog >= 10_000L) {
                    lastLog = now
                    Log.i(TAG, "push: background listener warming up")
                }
                runCatching { Thread.sleep(1000L) }
            }
            Log.w(TAG, "push: background listener warmup timeout")
        }, "m3tim-push-warmup").apply { isDaemon = true }.start()
    }

    private fun currentProcessName(): String? =
        runCatching {
            Class.forName("android.app.ActivityThread")
                .getMethod("currentProcessName")
                .invoke(null) as? String
        }.getOrNull()
            ?: runCatching { Application.getProcessName() }.getOrNull()
}
