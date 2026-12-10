package com.material3tim.xposed

import android.app.Service
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.util.concurrent.atomic.AtomicLong

/**
 * 划掉 TIM 后阶梯式唤醒 MSF。
 *
 * 使用 TIM 自己的 [com.tencent.mobileqq.msf.service.MSFAliveJobService] 作为执行器，
 * 但用一次性 Job 串联，绕开系统对 periodic Job 最小 15 分钟的限制：
 * - 离开 0~1h：每 5 分钟；
 * - 1~5h：每 10 分钟；
 * - 5h 后：停止本链，交给 TIM 自带的 15 分钟周期 Job。
 *
 * JobScheduler 的时间是“最早执行”，Doze/待机分组/配额下仍可能被系统延后。
 */
internal object MsfWakeHook {

    private const val TAG = "Material3Tim"
    private const val JOB_ID = 0x4D335741 // "M3WA"
    private const val PREFS = "material3tim_host"
    private const val KEY_STARTED_AT = "msf_wake_chain_started_at"
    private const val PHASE_1_MS = 60 * 60_000L
    private const val PHASE_2_MS = 5 * 60 * 60_000L
    private const val INTERVAL_1_MS = 5 * 60_000L
    private const val INTERVAL_2_MS = 10 * 60_000L
    private val lastScheduleAt = AtomicLong(0L)
    private val lastChainStartAt = AtomicLong(0L)

    fun install(module: MainModule, classLoader: ClassLoader) {
        hookTaskRemoved(module, classLoader)
        hookJobStart(module, classLoader)
    }

    private fun hookTaskRemoved(module: MainModule, classLoader: ClassLoader) {
        val method = runCatching {
            Class.forName("android.app.Service", false, classLoader)
                .getDeclaredMethod("onTaskRemoved", Intent::class.java)
        }.getOrNull() ?: return
        runCatching {
            module.hook(method).intercept { chain ->
                val service = chain.thisObject as? Service
                val result = chain.proceed()
                if (service != null && isMsfService(service)) startChain(service)
                result
            }
        }.onFailure { Log.w(TAG, "msfWake: hook onTaskRemoved failed: ${it.message}") }
    }

    /** 我们排的一次性 Job 执行完后，按离开时长继续排下一次。 */
    private fun hookJobStart(module: MainModule, classLoader: ClassLoader) {
        val clazz = runCatching {
            Class.forName(
                "com.tencent.mobileqq.msf.service.MSFAliveJobService",
                false,
                classLoader,
            )
        }.getOrNull() ?: return
        val method = runCatching {
            clazz.getDeclaredMethod("onStartJob", JobParameters::class.java)
        }.getOrNull() ?: return
        runCatching {
            module.hook(method).intercept { chain ->
                val params = chain.getArg(0) as? JobParameters
                val result = chain.proceed()
                if (params?.jobId == JOB_ID) {
                    val context = chain.thisObject as? Context
                    if (context != null) scheduleNext(context, force = true)
                }
                result
            }
        }.onFailure { Log.w(TAG, "msfWake: hook MSFAliveJobService failed: ${it.message}") }
    }

    /**
     * MsfService 常是 bind 状态（startRequested=false），划掉任务时系统不会回调
     * `Service.onTaskRemoved`。主界面真正 onDestroy（非旋转/非配置变更）时补一个触发点，
     * 保证从最近任务划掉 TIM 也能启动阶梯链。
     */
    fun onMainActivityDestroyed(activity: android.app.Activity) {
        if (activity.javaClass.name != TimUiHook.MAIN_ACTIVITY) return
        if (!activity.isFinishing || activity.isChangingConfigurations) return
        startChain(activity.applicationContext)
    }

    /** 划掉任务时 onDestroy 可能被 TIM 的 AppActivity 覆盖而不回调；onStop + isFinishing 更可靠。 */
    fun onMainActivityStopped(activity: android.app.Activity) {
        if (activity.javaClass.name != TimUiHook.MAIN_ACTIVITY) return
        if (!activity.isFinishing || activity.isChangingConfigurations) return
        startChain(activity.applicationContext)
    }

    private fun isMsfService(service: Service): Boolean {
        val name = service.javaClass.name
        return name == "com.tencent.mobileqq.msf.service.MsfService" ||
            name == "com.tencent.mobileqq.msf.service.MSFAliveJobService"
    }

    /** 划掉任务：开始新一轮链（距上次开始已超过 5h 则重新按 5min 起步）。 */
    private fun startChain(context: Context) {
        // 同一次任务移除会同时命中 Activity.onStop/AppActivity.onStop 等多个钩子。
        val monoNow = android.os.SystemClock.uptimeMillis()
        val lastStart = lastChainStartAt.get()
        if (lastStart != 0L && monoNow - lastStart < 5_000L) return
        if (!lastChainStartAt.compareAndSet(lastStart, monoNow)) return
        val prefs = prefs(context)
        val now = System.currentTimeMillis()
        val startedAt = prefs.getLong(KEY_STARTED_AT, 0L)
        if (startedAt == 0L || now - startedAt >= PHASE_2_MS) {
            if (startedAt != 0L) {
                // 上一轮链已经走完 5h，和 TIM 的 15min 周期 Job 重叠，重新开始时先清掉旧状态。
                runCatching { jobScheduler(context)?.cancel(JOB_ID) }
            }
            prefs.edit().putLong(KEY_STARTED_AT, now).apply()
            Log.i(TAG, "msfWake: chain start")
            scheduleNext(context, now)
        } else {
            // 同一轮里可能多个 Service 回调 onTaskRemoved，避免重复排 Job。
            val pending = runCatching { jobScheduler(context)?.getPendingJob(JOB_ID) }.getOrNull()
            if (pending == null) scheduleNext(context, startedAt)
        }
    }

    private fun scheduleNext(
        context: Context,
        startedAtOverride: Long = 0L,
        force: Boolean = false,
    ) {
        val now = System.currentTimeMillis()
        val startedAt = if (startedAtOverride > 0L) startedAtOverride else {
            prefs(context).getLong(KEY_STARTED_AT, 0L).takeIf { it > 0L } ?: now
        }
        val elapsed = (now - startedAt).coerceAtLeast(0L)
        val delay = when {
            elapsed < PHASE_1_MS -> INTERVAL_1_MS
            elapsed < PHASE_2_MS -> INTERVAL_2_MS
            else -> {
                // 5h 后交给 TIM 自己的 15min MSFAliveJobService，避免两条 15min 链重复唤醒。
                prefs(context).edit().remove(KEY_STARTED_AT).apply()
                runCatching { jobScheduler(context)?.cancel(JOB_ID) }
                Log.i(TAG, "msfWake: chain stop after 5h, fallback to TIM periodic")
                return
            }
        }
        if (!force) {
            val last = lastScheduleAt.get()
            if (last != 0L && now - last < 30_000L) return
            if (!lastScheduleAt.compareAndSet(last, now)) return
        } else {
            lastScheduleAt.set(now)
        }
        val component = ComponentName(
            context.packageName,
            "com.tencent.mobileqq.msf.service.MSFAliveJobService",
        )
        val builder = JobInfo.Builder(JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setMinimumLatency(delay)
        if (Build.VERSION.SDK_INT >= 26) builder.setPersisted(true)
        val job = runCatching { builder.build() }.getOrElse {
            runCatching {
                JobInfo.Builder(JOB_ID, component)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setMinimumLatency(delay)
                    .build()
            }.getOrNull()
        } ?: return
        val result = runCatching { jobScheduler(context)?.schedule(job) }.getOrNull()
        Log.i(
            TAG,
            "msfWake: schedule delayed=${delay / 60_000}min elapsed=${elapsed / 60_000}min " +
                "result=$result sdk=${Build.VERSION.SDK_INT}",
        )
    }

    /** 用户打开 TIM：停止阶梯链，回到正常前台。 */
    fun onAppForeground(context: Context) {
        runCatching { jobScheduler(context)?.cancel(JOB_ID) }
        prefs(context).edit().remove(KEY_STARTED_AT).apply()
        lastScheduleAt.set(0L)
        lastChainStartAt.set(0L)
        Log.i(TAG, "msfWake: cancel chain (app foreground)")
    }

    private fun jobScheduler(context: Context): JobScheduler? =
        context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
