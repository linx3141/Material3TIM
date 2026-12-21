package com.material3tim.ui.component.ime

import android.animation.Animator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.ContextWrapper
import androidx.core.graphics.Insets
import android.util.Log
import android.view.Choreographer
import android.view.View
import android.view.Window
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Velocity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsAnimationControlListenerCompat
import androidx.core.view.WindowInsetsAnimationControllerCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 手指驱动的 IME 上拉/收起（Telegram 式「键盘跟手」）。
 *
 * 机制：`WindowInsetsControllerCompat.controlWindowInsetsAnimation(ime)` 请求接管
 * IME 动画，授予后（onReady）`setInsetsAndAlpha` 逐帧驱动 inset——键盘严格跟随
 * 手指移动；松手按当前位置落位（过半即开，200ms 补间 + finish），控制权自动收回。
 *
 * 授予失败（onCancelled）→ 单次兜底走系统 show/hide。拉起方向手势开始时同发
 * show 阶梯（leash 由 show 创建，且保证 InputConnection 服务）。
 *
 * 输入栏占位不需要接线：keyboardHeightState 本来就逐帧绝对跟随 ime inset。
 */
@Stable
class ImeInsetDragController(
    /** 拉起方向手势开始时静默聚焦（编辑器前提，不触发 focus 阶梯的 show）。 */
    private val onPrepareShow: () -> Unit,
    /** show 阶梯（requestShow）：拉起方向手势开始时同发（唯一 show 来源，创建
     *  leash），授予失败时也作为兜底。 */
    private val onFallbackShow: () -> Unit,
    /** 收起方向的兜底/复位：系统 hide。 */
    private val onTriggerHide: () -> Unit,
    /** 拖到「全开」落位后：IME 视觉已在场，show 阶梯会 already-visible 早退，
     *  必须补 InputConnection 服务（否则 Gboard 退化英文键盘、输入框无光标）。 */
    private val onSettledShown: () -> Unit = {},
) {
    private var attachedView: View? = null

    /** 系统授予的动画控制权；finish/取消后自动收回。 */
    private var controller: WindowInsetsAnimationControllerCompat? = null

    /** 我们驱动中的 ime inset（px）。 */
    private var drivenPx = 0

    /** 手意图标：true = 从收起拉起。 */
    private var openIntent = true

    private var gestureActive = false

    /**
     * 控制权未授予时的松手参数：拉起方向 leash 由 show 创建，控制权（onReady）
     * 可能晚于松手到达（快速短甩尤其如此）——记下松手速度，onReady 后按它落位，
     * 否则会按当场位置落位把刚冒头的键盘收回去（短上甩「不触发」的根因）。
     */
    private var pendingRelease: Pair<Float, Float>? = null

    /** 本手势是否已走过兜底（onCancelled 可能多次回调，只兜底一次）。 */
    private var fallbackFired = false

    /** 松手后的落位补间（自驱 setInsetsAndAlpha 到终点后 finish；compat 无 animate()）。 */
    private var settleAnimator: ValueAnimator? = null

    /** 松手后的惯性滑行（物理 fling）：逐帧衰减速度驱动 inset 直到停止/边界。 */
    private var flingFrame: Choreographer.FrameCallback? = null

    var isGestureActive = false
        get() = gestureActive
        private set

    /** 手势中或松手落位（补间/惯性滑行）中：此时 raw 的任何变化都属于拖动链路，平滑层必须 snap 跟随。 */
    val isBusy: Boolean
        get() = gestureActive || (settleAnimator?.isRunning == true) || (flingFrame != null)

    fun attach(view: View) {
        attachedView = view
    }

    fun detach() {
        settleAnimator?.cancel()
        settleAnimator = null
        cancelFling()
        controller = null
        pendingRelease = null
        attachedView = null
    }

    // ─────────────────────────── 手势入口 ───────────────────────────

    /**
     * 手势开始。方向不对称（AOSP InsetsController.controlAnimationUncheckedInner）：
     * - **拉起**：键盘收起时 IME 窗口的 leash 不存在，控制请求会因无 leash 被即刻
     *   取消——leash 由 IME 真正 show（窗口被创建）时才有，所以同发 show 阶梯；
     *   授予通常在 show 创建 leash 后到达，期间由 show 阶梯兜底视觉。
     * - **收起**：键盘在场 leash 已在，授予即时。
     */
    fun beginGesture(open: Boolean) {
        if (gestureActive) return
        gestureActive = true
        fallbackFired = false
        pendingRelease = null
        openIntent = open
        settleAnimator?.cancel()
        settleAnimator = null
        cancelFling()
        if (open) {
            // 静默聚焦（编辑器前提，不触发 focus 阶梯的 show）+ 唯一 show 来源
            // requestShow（leash 由此创建），控制权随后接管上升动画实现跟手。
            onPrepareShow()
            requestControl()
            onFallbackShow()
        } else {
            requestControl()
        }
    }

    /**
     * 逐帧驱动：[dyIme] 正值 = 键盘长高。输入条传 `-dy`（上拉长高）；
     * 列表到底上拉传 `-available.y`（上拉长高）。
     */
    fun driveDelta(dyIme: Float) {
        val c = controller ?: return
        val max = shownMax()
        drivenPx = (drivenPx + dyIme).roundToInt().coerceIn(0, max)
        runCatching {
            if (c.isReady) {
                c.setInsetsAndAlpha(Insets.of(0, 0, 0, drivenPx), 1f, drivenPx.toFloat() / max)
            }
        }
    }

    /**
     * 手势结束：优先消费手势的速度+加速度做惯性落位（fling）——可达边界时单段
     * 二次曲线从松手速度连续滑到边界（带余速落位，不爬行）；窗口内到不了（弱甩
     * 远边界）先滑行减速、停在中途再按方向接补间（回退）；速度不够则按位置过半
     * 走固定补间。控制权未授予（短上甩 onReady 晚于松手）→ 记下松手参数，
     * onReady 到手后按它落位。
     * [velocityY]/[accelY] 为松手时刻的速度/加速度（px/s、px/s²，上滑为负）。
     */
    fun endGesture(velocityY: Float = 0f, accelY: Float = 0f) {
        if (!gestureActive) return
        gestureActive = false
        val c = controller
        if (c == null) {
            // 拉起方向 leash 由 show 创建，控制权可能晚于松手到达；不记下来会被
            // onReady 按当场位置落位（键盘刚冒头 → 收回去）。
            pendingRelease = velocityY to accelY
            Log.d(TAG, "$LOG endGesture v=$velocityY pending-control")
            return
        }
        // 上滑 velocityY<0 → inset 增大方向为正速度/正「加速度」。
        if (kotlin.math.abs(velocityY) >= FLING_VELOCITY_PX_S) {
            Log.d(TAG, "$LOG endGesture v=$velocityY a=$accelY driven=$drivenPx max=${shownMax()}")
            flingSettle(-velocityY, -accelY)
        } else {
            Log.d(TAG, "$LOG endGesture slow v=$velocityY driven=$drivenPx max=${shownMax()}")
            settleTo(drivenPx * 2 >= shownMax())
        }
    }

    // ─────────────────────────── 内部机制 ───────────────────────────

    private fun requestControl() {
        val view = attachedView
        val window = if (view != null) windowOf(view) else null
        if (view == null || window == null) {
            Log.w(TAG, "$LOG request control: window not resolved")
            fallback()
            return
        }
        runCatching {
            WindowCompat.getInsetsController(window, view).controlWindowInsetsAnimation(
                WindowInsetsCompat.Type.ime(),
                -1, // duration：系统默认（我们逐帧驱动，不用插值器）
                null, // interpolator
                null, // cancellationSignal
                object : WindowInsetsAnimationControlListenerCompat {
                    override fun onReady(
                        controller: WindowInsetsAnimationControllerCompat,
                        types: Int,
                    ) {
                        this@ImeInsetDragController.controller = controller
                        drivenPx = runCatching { controller.getCurrentInsets().bottom }
                            .getOrDefault(0)
                        Log.d(TAG, "$LOG control granted, current=${drivenPx}px")
                        if (!gestureActive) {
                            // 手势已结束才拿到控制权：绝不悬停，立即落位。
                            // 短上甩（onReady 晚于松手）：按记下的松手参数落位——
                            // 拉起意图走弹簧直接弹出；收起意图按位置过半补间。
                            val pending = pendingRelease
                            pendingRelease = null
                            if (pending != null) {
                                Log.d(TAG, "$LOG control granted after release, v=${pending.first}")
                                if (openIntent) {
                                    flingLaunch(controller, -pending.first)
                                } else {
                                    settleTo(drivenPx * 2 >= shownMax())
                                }
                            } else {
                                settleTo(drivenPx * 2 >= shownMax())
                            }
                        }
                    }

                    override fun onFinished(controller: WindowInsetsAnimationControllerCompat) {
                        Log.d(TAG, "$LOG finished")
                        this@ImeInsetDragController.controller = null
                    }

                    override fun onCancelled(controller: WindowInsetsAnimationControllerCompat?) {
                        Log.d(TAG, "$LOG cancelled (host uncontrollable or revoked)")
                        this@ImeInsetDragController.controller = null
                        fallback()
                    }
                },
            )
        }.onFailure {
            Log.w(TAG, "$LOG request control failed: $it")
            fallback()
        }
    }

    /** 控制权没拿到/被收回时走系统动画兜底（每手势只一次）。 */
    private fun fallback() {
        if (!gestureActive || fallbackFired) return
        fallbackFired = true
        if (openIntent) onFallbackShow() else onTriggerHide()
    }

    private fun shownMax(): Int = controller
        ?.let { runCatching { it.getShownStateInsets().bottom }.getOrDefault(0) }
        ?: 0
        .coerceAtLeast(1)

    /**
     * 惯性落位：[v0] 松手时 inset 方向速度（px/s，>0 = 键盘长高），[a0] 松手时
     * inset 方向加速度（px/s²）。
     *
     * 主路径（单段二次曲线，无割裂）：剩余距离能在时长窗口（≤[FLING_DUR_MAX_S]）内
     * 到达边界（|v0|·窗口 ≥ dist）时，从松手速度连续滑到边界，全程速度连续、
     * 终点即边界，无中途停顿、无二次起速、结尾带余速不爬行——
     * - 尾部收力（a0<0）：到站余速 12%·v0，温和落位；
     * - 尾部发力（a0≥0）：到站余速 30%·v0，带速撞入（甩得狠撞得重）。
     *
     * 回退（弱甩 + 远边界，窗口内到不了）：参考摩擦滑行减速到停，停在中途不 finish
     * （finish(shown) 会把 inset 瞬移到开/关终态），按甩动方向接 [settleTo] 补间
     * 滑到边界。中途停顿→二次起速有速度断点，仅在主路径不可达时兜底。
     */
    private fun flingSettle(v0raw: Float, a0: Float) {
        val c = controller ?: return
        val max = shownMax()
        val pos0 = drivenPx.toFloat()
        // 速度回归在快速甩动时会虚高，封顶到物理合理的范围。
        val v0 = v0raw.coerceIn(-FLING_V_MAX, FLING_V_MAX)
        val vAbs = kotlin.math.abs(v0)
        val shown = v0 > 0f
        val boundary = if (shown) max.toFloat() else 0f
        val dist = kotlin.math.abs(boundary - pos0)
        if (dist < 1f) {
            finishAt(c, shown)
            return
        }
        val reachable = vAbs * FLING_DUR_MAX_S >= dist
        Log.d(TAG, "$LOG flingSettle v0=$v0 a0=$a0 pos0=$pos0 dist=$dist reachable=$reachable")
        if (reachable) {
            flingToBoundary(c, max, pos0, v0, a0, dist)
        } else {
            flingChainFallback(c, max, pos0, v0, a0)
        }
    }

    /**
     * 主路径：单段二次曲线从松手速度连续滑到边界，**带余速落位**——
     * 到站速度 v落 = 收力（a0<0）12%·v0 / 发力（a0≥0）30%·v0（带下限），
     * 结尾不爬行（零速到站的末段速度趋 0，观感「最后慢慢上来」）；
     * 时长 T = 2·dist/(v0+v落)，钳 [FLING_DUR_MIN_S, FLING_DUR_MAX_S]；
     * 曲线 d = 2(v0·T−dist)/T² 恰在 T 到达边界（d 可为负：近距离强甩 = 带加速撞入，
     * 非线性），速度在松手点连续（v(0)=v0），无中途停顿、无二次起速。
     */
    private fun flingToBoundary(
        c: WindowInsetsAnimationControllerCompat,
        max: Int,
        pos0: Float,
        v0: Float,
        a0: Float,
        dist: Float,
    ) {
        val vAbs = kotlin.math.abs(v0)
        val sign = kotlin.math.sign(v0)
        val vLand = if (a0 < 0f) {
            kotlin.math.max(vAbs * 0.12f, 300f)
        } else {
            kotlin.math.max(vAbs * 0.3f, 600f)
        }
        val durS = (2f * dist / (vAbs + vLand))
            .coerceIn(FLING_DUR_MIN_S, FLING_DUR_MAX_S)
        val d = 2f * (vAbs * durS - dist) / (durS * durS)
        Log.d(TAG, "$LOG flingToBoundary D=$d durS=$durS vLand=$vLand")
        val boundary = if (v0 > 0f) max.toFloat() else 0f
        settleAnimator?.cancel()
        cancelFling()
        settleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = (durS * 1000f).toLong()
            // 分数用于还原物理时间轴，必须线性（默认 AccelerateDecelerate 会扭曲 t）。
            interpolator = LinearInterpolator()
            addUpdateListener { animation ->
                val t = animation.animatedFraction * durS
                val p = (pos0 + v0 * t - 0.5f * sign * d * t * t).coerceIn(0f, max.toFloat())
                drivenPx = p.toInt()
                runCatching {
                    if (c.isReady) {
                        c.setInsetsAndAlpha(Insets.of(0, 0, 0, p.toInt()), 1f, p / max)
                    }
                }
            }
            addListener(object : Animator.AnimatorListener {
                override fun onAnimationStart(animation: Animator) {}
                override fun onAnimationCancel(animation: Animator) {}
                override fun onAnimationEnd(animation: Animator) {
                    drivenPx = boundary.toInt()
                    finishAt(c, boundary > 0f)
                }
                override fun onAnimationRepeat(animation: Animator) {}
            })
            start()
        }
    }

    /**
     * 直接弹出的落位曲线（拉起方向控制权晚于松手到达时）：欠阻尼弹簧——
     * fast-in-slow-out（短甩松手速度小，弹簧回复力主导起跳）+ 约 4% overshoot
     * （键盘略微冲过全开位置再弹回贴合），结尾速度归零、恰好停在边界，
     * finish 无跳变。误差项 e(t)=e^(−ζωt)(cos+c·sin)，u = 1−e 即归一化行程。
     */
    private fun flingLaunch(
        c: WindowInsetsAnimationControllerCompat,
        v0: Float,
    ) {
        val max = shownMax()
        val pos0 = drivenPx.toFloat()
        val boundary = max.toFloat()
        val span = boundary - pos0
        if (span < 1f) {
            finishAt(c, true)
            return
        }
        val zeta = 0.72f
        // ζω：350ms 内包络衰减到 ~0.5%（结尾离边界 ≤ 数 px，finish 跳变不可见）。
        val zw = 15f
        val wd = zw * kotlin.math.sqrt((1f - zeta * zeta).coerceAtLeast(0.04f))
        val durS = FLING_DUR_MAX_S
        // 归一化初速 = 松手速度/全程；钳制防近距离高速时多周期振荡。
        val w0 = (v0 / span).coerceIn(-20f, 20f)
        val cSin = (zw - w0) / wd
        Log.d(TAG, "$LOG flingLaunch v0=$v0 span=$span w0=$w0")
        settleAnimator?.cancel()
        cancelFling()
        settleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = (durS * 1000f).toLong()
            interpolator = LinearInterpolator()
            addUpdateListener { animation ->
                val t = animation.animatedFraction * durS
                val decay = kotlin.math.exp(-zw * t)
                val e = decay * (kotlin.math.cos(wd * t) + cSin * kotlin.math.sin(wd * t))
                // 上界不钳制：overshoot 期间 inset 超过全开位，键盘冲高再弹回。
                val p = (pos0 + span * (1f - e)).coerceAtLeast(0f)
                drivenPx = p.toInt()
                runCatching {
                    if (c.isReady) {
                        c.setInsetsAndAlpha(
                            Insets.of(0, 0, 0, p.toInt()),
                            1f,
                            (p / max).coerceIn(0f, 1f),
                        )
                    }
                }
            }
            addListener(object : Animator.AnimatorListener {
                override fun onAnimationStart(animation: Animator) {}
                override fun onAnimationCancel(animation: Animator) {}
                override fun onAnimationEnd(animation: Animator) {
                    drivenPx = boundary.toInt()
                    finishAt(c, true)
                }
                override fun onAnimationRepeat(animation: Animator) {}
            })
            start()
        }
    }

    /**
     * 回退路径（弱甩 + 远边界）：参考摩擦滑行到停；停在中途绝不能就地 finish——
     * finish(shown) 会把 inset 瞬移到开/关终态（松手后「闪到对应位置」的根因），
     * 按甩动方向接 [settleTo] 补间滑到边界。
     */
    private fun flingChainFallback(
        c: WindowInsetsAnimationControllerCompat,
        max: Int,
        pos0: Float,
        v0: Float,
        a0: Float,
    ) {
        val vAbs = kotlin.math.abs(v0)
        val sign = kotlin.math.sign(v0)
        val dRef = if (a0 < 0f) kotlin.math.max(FLING_D_REF, -a0) else FLING_D_REF
        // 钳到时长窗口反推的减速度范围，保证滑行 150~350ms（太长会被系统 revoke 控制权）。
        val decel = dRef.coerceIn(vAbs / FLING_DUR_MAX_S, vAbs / FLING_DUR_MIN_S)
        val durS = vAbs / decel
        val dist = v0 * v0 / (2f * decel)
        val target = (pos0 + sign * dist).coerceIn(0f, max.toFloat())
        Log.d(TAG, "$LOG flingChainFallback D=$decel dist=$dist target=$target durS=$durS")
        settleAnimator?.cancel()
        cancelFling()
        settleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = (durS * 1000f).toLong()
            interpolator = LinearInterpolator()
            addUpdateListener { animation ->
                val t = animation.animatedFraction * durS
                val p = (pos0 + v0 * t - 0.5f * sign * decel * t * t).coerceIn(0f, max.toFloat())
                drivenPx = p.toInt()
                runCatching {
                    if (c.isReady) {
                        c.setInsetsAndAlpha(Insets.of(0, 0, 0, p.toInt()), 1f, p / max)
                    }
                }
            }
            addListener(object : Animator.AnimatorListener {
                override fun onAnimationStart(animation: Animator) {}
                override fun onAnimationCancel(animation: Animator) {}
                override fun onAnimationEnd(animation: Animator) {
                    drivenPx = target.toInt()
                    val atBoundary = target <= 0f || target >= max.toFloat()
                    if (atBoundary) {
                        finishAt(c, target > 0f)
                    } else {
                        settleTo(v0 > 0f)
                    }
                }
                override fun onAnimationRepeat(animation: Animator) {}
            })
            start()
        }
    }

    private fun cancelFling() {
        flingFrame?.let { Choreographer.getInstance().removeFrameCallback(it) }
        flingFrame = null
    }

    /** 滑行/补间结束：交还控制权并复位状态。 */
    private fun finishAt(c: WindowInsetsAnimationControllerCompat, shown: Boolean) {
        cancelFling()
        settleAnimator?.cancel()
        settleAnimator = null
        runCatching { if (c.isReady) c.finish(shown) }
        controller = null
        // 落位后的状态复位（关键）：
        // - shown：show 阶梯看到 already-visible 会早退、不建立 InputConnection
        //   → 必须补 showSoftInput + restartInput 服务；
        // - hidden：inset 层已「放回」，但 IMM 状态机仍认为键盘在场
        //   → 不复位的话下一次点击会瞬间弹出（无动画）。
        if (shown) onSettledShown() else onTriggerHide()
    }

    /** 自驱补间到终点后 finish（compat 控制器没有 animate()）。 */
    private fun settleTo(shown: Boolean) {
        val c = controller ?: return
        val max = shownMax()
        val target = if (shown) max else 0
        settleAnimator?.cancel()
        settleAnimator = ValueAnimator.ofInt(drivenPx, target).apply {
            duration = 200
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                val px = animation.animatedValue as Int
                drivenPx = px
                runCatching {
                    if (c.isReady) {
                        c.setInsetsAndAlpha(Insets.of(0, 0, 0, px), 1f, px.toFloat() / max)
                    }
                }
            }
            addListener(object : Animator.AnimatorListener {
                override fun onAnimationStart(animation: Animator) {}
                override fun onAnimationCancel(animation: Animator) {}

                override fun onAnimationEnd(animation: Animator) {
                    finishAt(c, shown)
                }

                override fun onAnimationRepeat(animation: Animator) {}
            })
            start()
        }
    }

    /** ComposeView 的 context 是 ContextWrapper 链（ModuleContext），解到宿主 Activity 窗口。 */
    private fun windowOf(view: View): Window? {
        var context = view.context
        while (context is ContextWrapper) {
            if (context is Activity) return context.window
            context = context.baseContext
        }
        return null
    }

    private companion object {
        private const val TAG = "Material3Tim"
        private const val LOG = "ime drag:"
        /** fling 落位的速度阈值（px/s）：超过即进入惯性滑行，不再走固定时长补间。 */
        private const val FLING_VELOCITY_PX_S = 500f
        /** 回归速度封顶（px/s）：仅挡窗口回归的虚高毛刺，不削真实快甩的惯性。 */
        private const val FLING_V_MAX = 12000f
        /** 参考减速度（px/s²）：默认摩擦；尾部加速甩动（a0>0）按此滑行，滑得更远。 */
        private const val FLING_D_REF = 6000f
        private const val FLING_DUR_MIN_S = 0.15f
        private const val FLING_DUR_MAX_S = 0.35f
    }
}

/** 创建并挂到 [LocalView]（宿主窗口）上的拖动控制器。 */
@Composable
fun rememberImeInsetDragController(
    onPrepareShow: () -> Unit,
    onFallbackShow: () -> Unit,
    onTriggerHide: () -> Unit,
    onSettledShown: () -> Unit = {},
): ImeInsetDragController {
    val view = LocalView.current
    val controller = remember {
        ImeInsetDragController(onPrepareShow, onFallbackShow, onTriggerHide, onSettledShown)
    }
    DisposableEffect(view) {
        controller.attach(view)
        onDispose { controller.detach() }
    }
    return controller
}

/**
 * 输入栏上的「拖动键盘」手势：键盘收起时上拉 → 键盘跟手升起；键盘在场时下拉 → 跟手收起。
 *
 * 必须用 **Initial pass** 拦截：Compose 的 Main pass 子节点永远先于父节点拿事件，
 * detectVerticalDragGestures 会输给文本框内部拖选/按钮按压。Initial pass 父先于子：
 * 未过 touch slop 前不消费（点按正常工作），过 slop 即接管并逐帧消费，子手势被取消。
 */
fun Modifier.imeDragGestures(
    drag: ImeInsetDragController,
    imeVisible: () -> Boolean = { false },
    enabled: () -> Boolean = { true },
): Modifier = pointerInput(drag) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var sumY = 0f
        var gestureStarted = false
        val slop = viewConfiguration.touchSlop
        // 手动速度采样（最近 120ms 窗口），松手时算平均速度交给 fling 落位。
        val samples = ArrayDeque<Pair<Long, Float>>()
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val c0 = event.changes.firstOrNull()
            if (c0 != null) {
                val now = c0.uptimeMillis
                samples.addLast(now to c0.position.y)
                while (samples.size > 2 && now - samples.first().first > 120L) samples.removeFirst()
            }
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (!gestureStarted) {
                sumY += change.positionChange().y
                // 未过 slop 不消费：按钮点按/输入框聚焦照常工作。
                if (abs(sumY) >= slop && enabled()) {
                    // 拉起判定结合键盘在场状态：键盘在场时上拉让位（不消费、交给列表
                    // 滚动），只有下拉是收起手势；键盘收起时只有上拉是拉起手势，下拉不
                    // 消费（输入框内部滚动/选词等）。imeVisible 走 IME 控制器状态机，
                    // 不能用 inset：文本框 down 瞬间触发的 requestShow 会让 insets 在 slop
                    // 前就翻起来。
                    val up = sumY < 0
                    val wantGesture = if (imeVisible()) !up else up
                    if (!wantGesture) break
                    gestureStarted = true
                    drag.beginGesture(open = up)
                }
            } else {
                // 过 slop 后逐帧在 Initial 消费：子节点（拖选/按钮）看不到事件，手势被取消。
                val dy = change.positionChange().y
                change.consume()
                drag.driveDelta(-dy)
            }
        }
        if (gestureStarted) {
            // 松手时把窗口内回归出的「速度 + 加速度」交给控制器做惯性滑行预测。
            val (v, a) = estimateVelocityAndAccel(samples.toList())
            drag.endGesture(v, a)
        }
    }
}

/**
 * 由采样窗口（uptimeMillis, y）回归「末速度 + 末加速度」：
 * 整窗线性回归得速度 v（px/s）；前后半窗各自回归得 v1/v2，加速度 a = (v2−v1)/Δt（px/s²）。
 * 手势尾部还在加速时 a>0，甩动意图强——滑行预测据此放大滑行距离。
 */
private fun estimateVelocityAndAccel(samples: List<Pair<Long, Float>>): Pair<Float, Float> {
    if (samples.size < 3) return 0f to 0f
    fun slope(pts: List<Pair<Long, Float>>): Float {
        val n = pts.size
        val mt = pts.sumOf { it.first.toDouble() } / n
        val my = pts.sumOf { it.second.toDouble() } / n
        var cov = 0.0
        var varT = 0.0
        for ((t, y) in pts) {
            cov += (t - mt) * (y - my)
            varT += (t - mt) * (t - mt)
        }
        return if (varT > 0) (cov / varT).toFloat() * 1000f else 0f // px/ms → px/s
    }
    val v = slope(samples)
    val mid = samples.size / 2
    val v1 = slope(samples.subList(0, mid))
    val v2 = slope(samples.subList(mid, samples.size))
    val t1 = samples[mid / 2].first
    val t2 = samples[mid + (samples.size - mid) / 2].first
    val a = if (t2 > t1) (v2 - v1) / (t2 - t1) * 1000f else 0f
    return v to a
}

/**
 * 列表上的键盘联动：**滑到底后手指上拉 → 跟手拉起键盘**（上拉本会滚进历史，
 * 此处 pre 拦截整段消费，列表不滚、键盘逐帧长高）；惯性（fling）不触发；
 * 键盘在场时向上滚动（读历史）→ 顺势收起（系统动画）。
 * 与顶部下拉刷新（加载更早消息）不冲突：那条链消费的是顶部 overscroll。
 */
fun Modifier.imeOverscrollPull(
    drag: ImeInsetDragController,
    imeVisible: () -> Boolean,
    canScrollForward: () -> Boolean,
    enabled: () -> Boolean = { true },
): Modifier = nestedScroll(
    object : NestedScrollConnection {
        /** 触发前的上拉蓄积：拉过 24px 才起手势（起手势前的余量也消费掉，
         *  列表不滚——判定期间滚历史会和拉键盘互相打架）。 */
        var upAccum = 0f

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (!enabled()) return Offset.Zero
            // **只认 UserInput**：fling 惯性不拉键盘（快速滑到底的落底动量是 SideEffect）。
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            // 手势进行中：双向跟手驱动并消费（上拉 = 键盘长高，下滑 = 收矮），
            // 反向也要跟手——下滑若不消费会被列表/overscroll 拿走。
            if (drag.isGestureActive) {
                if (available.y != 0f) {
                    drag.driveDelta(-available.y)
                }
                return available
            }
            // **滑到底 + 键盘收起 + 手指上拉 → 跟手拉起键盘**：
            // pre 从最外层祖先先执行，整段消费（内层 overscroll 拿不到，列表不滚）。
            if (!imeVisible() && !canScrollForward() && available.y < 0) {
                upAccum += -available.y
                if (upAccum < 24f) return available
                drag.beginGesture(open = true)
                drag.driveDelta(upAccum)
                upAccum = 0f
                return available
            }
            upAccum = 0f
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (!drag.isGestureActive) return Velocity.Zero
            // 松手即落位（没有这个手势永不结束：isGestureActive 卡死 → 列表上滑
            // 全被消费卡住、键盘停在半空没人接管）；fling 速度交给控制器做惯性滑行。
            // nestedScroll 的 fling 只有速度没有加速度，加速度按 0 走。
            drag.endGesture(available.y, 0f)
            // 消费掉 fling：键盘正在落位，列表不该在同时甩进历史。
            return available
        }
    },
)
