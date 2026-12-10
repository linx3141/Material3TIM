package com.material3tim.ui.component.ime

import android.animation.Animator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.ContextWrapper
import androidx.core.graphics.Insets
import android.util.Log
import android.view.View
import android.view.Window
import android.view.animation.DecelerateInterpolator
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

    /** 本手势是否已走过兜底（onCancelled 可能多次回调，只兜底一次）。 */
    private var fallbackFired = false

    /** 松手后的落位补间（自驱 setInsetsAndAlpha 到终点后 finish；compat 无 animate()）。 */
    private var settleAnimator: ValueAnimator? = null

    var isGestureActive = false
        get() = gestureActive
        private set

    fun attach(view: View) {
        attachedView = view
    }

    fun detach() {
        settleAnimator?.cancel()
        settleAnimator = null
        controller = null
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
        openIntent = open
        settleAnimator?.cancel()
        settleAnimator = null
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

    /** 手势结束：按当前位置落位（过半即开）；无控制权时在途兜底自己收尾。 */
    fun endGesture() {
        if (!gestureActive) return
        gestureActive = false
        val shown = if (controller != null) drivenPx * 2 >= shownMax() else openIntent
        val c = controller ?: return
        settleTo(shown)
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
                            // 手势已结束才拿到控制权：绝不悬停，按当前位置立即落位。
                            settleTo(drivenPx * 2 >= shownMax())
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
                    runCatching { if (c.isReady) c.finish(shown) }
                    controller = null
                    // 落位后的状态复位（关键）：
                    // - shown：show 阶梯看到 already-visible 会早退、不建立 InputConnection
                    //   → 必须补 showSoftInput + restartInput 服务；
                    // - hidden：inset 层已「放回」，但 IMM 状态机仍认为键盘在场
                    //   → 不复位的话下一次点击会瞬间弹出（无动画）。
                    if (shown) onSettledShown() else onTriggerHide()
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
    enabled: () -> Boolean = { true },
): Modifier = pointerInput(drag) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var sumY = 0f
        var gestureStarted = false
        val slop = viewConfiguration.touchSlop
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (!gestureStarted) {
                sumY += change.positionChange().y
                // 未过 slop 不消费：按钮点按/输入框聚焦照常工作。
                if (abs(sumY) >= slop && enabled()) {
                    gestureStarted = true
                    // 方向 = 起步滑动方向（上拉 = 拉起）。不能用 imeVisible()：文本框
                    // down 瞬间触发的 requestShow 会让 insets 在 slop 前就翻起来。
                    drag.beginGesture(open = sumY < 0)
                }
            } else {
                // 过 slop 后逐帧在 Initial 消费：子节点（拖选/按钮）看不到事件，手势被取消。
                val dy = change.positionChange().y
                change.consume()
                drag.driveDelta(-dy)
            }
        }
        if (gestureStarted) {
            drag.endGesture()
        }
    }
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
            // 全被消费卡住、键盘停在半空没人接管）。
            drag.endGesture()
            // 消费掉 fling：键盘正在落位，列表不该在同时甩进历史。
            return available
        }
    },
)
