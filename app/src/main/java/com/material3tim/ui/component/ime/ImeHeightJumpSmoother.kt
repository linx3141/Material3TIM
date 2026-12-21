package com.material3tim.ui.component.ime

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow

/**
 * 键盘占位高度的「静止突跳」平滑层。
 *
 * 背景：IME 的弹出/收起动画由系统播放（InsetsController / 壳层 DisplayImeController），
 * 应用侧没有 API 请求/查询这段动画，insets 每帧推送的已是动画插值——这部分必须逐帧
 * 绝对跟随（任何再平滑都会与真实键盘脱节，且逐帧重启动画会在收起时严重掉帧，见
 * [rememberKeyboardHeightDp] 的注释）。
 *
 * 但有些高度变化不在系统动画管辖内，WM 直接推新 frame，应用单帧硬跳：
 * 1. IME 内部布局变化：Gboard 候选条/剪贴板建议行增减、表情面板切换、横竖排切换；
 * 2. 缩窗 frame 在动画结束那一刻才替换本地状态（服务端反射拿不到、稳态未学到时的
 *    冲顶回落，实测 1078→985 单帧 -93px）；
 * 3. 键盘应用切换（高度完全不同）。
 *
 * 规则（对 raw 值的每个变化）：
 * - 收起到 0 / 从 0 起跳（弹出动画开始）：snap——交给系统动画；
 * - 连续运动中（上一变化 < [STABLE_MS]）：snap——逐帧跟随，保证与 IME 视觉同步；
 * - 静止后突跳（距上一变化 ≥ [STABLE_MS] 且 |Δ| ≥ [JUMP_MIN_PX]）：插一段自有
 *   tween 动画平滑过去——这是本层存在的意义，覆盖上面三种没有 API 可调用的突变。
 *
 * 平滑值以 [Animatable] 暴露：在 Modifier.offset{} / 占位高度等 placement 阶段读取，
 * 动画期间只做平移重摆，不触发重测量。
 */

/** 单帧突跳判定的最小幅度（px）：小于此值视为噪声直接跟随。 */
private const val JUMP_MIN_PX = 24

/** 「静止」窗口（ms）：距上一次 raw 变化超过此值才算静止后突跳。 */
private const val STABLE_MS = 150L

/** 突跳平滑动画时长（ms）：接近 IME 弹出动画的观感，不引入可感知延迟。 */
private const val SMOOTH_MS = 180

/**
 * 包装键盘占位高度的 raw 提供者，返回平滑后的高度（px）。
 *
 * [rawPxProvider] 必须只读快照状态（如 keyboardHeightState），内部用 snapshotFlow
 * 收集；raw 值本身已是静态钳制（服务端 frame 上界/稳态/面板冻结）之后的结果，
 * 本层只负责把静止突跳变成动画。
 */
@Composable
fun rememberSmoothedImeHeightPx(
    rawPxProvider: () -> Int,
    // 手势/落位期间强制 snap：上拉拖动中手指稍停（≥STABLE_MS）再动会被误判成静止突跳，
    // 插 180ms tween 与系统 inset 动画脱节，表现为"延迟感"；拖动链路必须逐帧绝对跟随。
    forceSnap: () -> Boolean = { false },
): () -> Int {
    val smoothed = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        var prevRaw = -1
        var prevChangedAt = 0L
        snapshotFlow { rawPxProvider() }.collect { raw ->
            val now = SystemClock.uptimeMillis()
            val delta = if (prevRaw > 0) raw - prevRaw else 0
            // 静止后突跳：两侧都「真实在场」（>0），距上次变化已静止，且单帧幅度超阈值。
            // 其余情况（弹出/收起动画中的连续插值帧、拖动手势帧、噪声抖动）一律 snap 绝对跟随。
            val stationaryJump = !forceSnap() && raw > 0 && prevRaw > 0 && prevChangedAt > 0 &&
                (now - prevChangedAt) >= STABLE_MS &&
                kotlin.math.abs(delta) >= JUMP_MIN_PX
            when {
                stationaryJump -> {
                    // TODO(debug-smooth): 临时埋点，定位后移除。
                    android.util.Log.d("Material3Tim", "smooth-debug: TWEEN raw=$prevRaw->$raw gap=${now - prevChangedAt}ms")
                    smoothed.animateTo(
                        raw.toFloat(),
                        tween(durationMillis = SMOOTH_MS, easing = FastOutSlowInEasing),
                    )
                }
                else -> {
                    if (prevRaw >= 0 && kotlin.math.abs(raw - prevRaw) >= 8) {
                        android.util.Log.d("Material3Tim", "smooth-debug: snap raw=$prevRaw->$raw gap=${now - prevChangedAt}ms")
                    }
                    smoothed.snapTo(raw.toFloat())
                }
            }
            prevRaw = raw
            prevChangedAt = now
        }
    }
    // forceSnap 期间（拖动/落位）绕过 Animatable 直接读 raw：snapshotFlow 收集有一帧延迟，
    // 拖动中键盘 leash 是逐帧即时驱动的，内容层也必须同帧跟随，不能隔一帧。
    return {
        if (forceSnap()) rawPxProvider() else smoothed.value.toInt()
    }
}
