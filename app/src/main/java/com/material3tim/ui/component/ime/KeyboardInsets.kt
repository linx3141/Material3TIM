package com.material3tim.ui.component.ime

import android.graphics.Rect
import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.lang.reflect.Method

/**
 * 可靠的键盘高度（dp），用于聊天页内容底部 padding。
 *
 * 背景：TIM 宿主窗口里 Compose 的 `WindowInsets.ime` 可能为 0/不更新，因此：
 * 1. 优先用 View 层 `ViewCompat.getRootWindowInsets(view).getInsets(Type.ime()).bottom`
 *    （不经过 Compose inset 消费，宿主窗口异常时也可能拿不到 → 0）；
 * 2. 兜底用 `ViewTreeObserver.OnGlobalLayoutListener` + `getWindowVisibleDisplayFrame`：
 *    `keyboard = rootView.height - visibleFrame.bottom - navigationBarBottom`；
 * 3. 两者取较大值作为最终高度。
 *
 * **抖动根因（AOSP 实锤）**：输入法窗口消化自己的 nav inset 后会缩窗（真实键盘高
 * ~985px），但弹出动画开始时 WM 状态里的 frame 还是缩窗前的（~1078px）；
 * `InsetsSourceConsumer.updateSource` 把缩窗后的新 frame 挂成 pending、**动画结束那一刻**
 * 才替换本地状态——所以 `WindowInsets.ime` 在弹出动画里是「旧 frame 的插值」，
 * 必然冲过终值再单帧回落。修法见下方 [serverImeHeightPx]（服务端 frame 上界）。
 *
 * 只做布局高度，不做 IME show/hide（那部分在 ChatImeController）。
 */
@Composable
fun rememberKeyboardHeightDp(): State<Dp> {
    val view = LocalView.current
    val density = LocalDensity.current
    // Compose insets（可能为 0/不更新，仅作候选之一）。
    val composeImePx = WindowInsets.ime.getBottom(density)
    // 导航栏高度取稳定来源（组合期一次）。
    val stableNavPx = WindowInsets.navigationBars.getBottom(density)
    var detectedPx by remember { mutableIntStateOf(0) }

    // 首次弹键盘时 serverImeHeightPx 会在布局阶段做一轮隐藏 API 反射（Class.forName +
    // getMethod），这一步如果恰好落在键盘弹出动画的第一帧，会丢帧/让输入栏跟随动画卡一下。
    // 页面刚进入时先在后台把反射链初始化掉，之后动画帧只做 invoke。
    LaunchedEffect(view) {
        withContext(Dispatchers.Default) { warmUpImeHeightReflection() }
    }

    DisposableEffect(view) {
        val root = view.rootView
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            val rect = Rect()
            runCatching { root.getWindowVisibleDisplayFrame(rect) }
            // 键盘高度 = 根视图高度 - 可见区域底部 - 导航栏高度（可见区域含状态栏，故不扣 top）。
            // 导航栏用组合期取的稳定值：listener 里逐帧读 root insets 时，
            // ime 可见期间 navigationBars 会抖动（78↔0），detected 出现 ±nav 的瞬态尖峰。
            detectedPx = (root.height - rect.bottom - stableNavPx).coerceAtLeast(0)
        }
        root.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose { root.viewTreeObserver.removeOnGlobalLayoutListener(listener) }
    }

    val effectivePx = maxOf(composeImePx, detectedPx)
    // 不做任何平滑/动画（逐帧重启动画会在收起时严重掉帧）：绝对跟随 raw 值。
    // 冲顶（弹出动画越过终值再回落）由使用方用「稳态钳制」处理（回落值 = 真实稳态）。
    val keyboardHeightDp = with(density) { effectivePx.toDp() }
    // 用 State 暴露高度：聊天页 LaunchedEffect(Unit) 里的 snapshotFlow 必须读取 State.value，
    // 直接捕获 Dp 局部变量会拿到首次组合的 0.dp（永远不变化，滚动逻辑不会执行）。
    val state = remember { mutableStateOf(keyboardHeightDp) }
    SideEffect {
        if (state.value != keyboardHeightDp) state.value = keyboardHeightDp
    }
    return state
}

// ─────────────────────────────────────────────────────────────────────────────
// 服务端 ime frame（隐藏 API 只读反射）。
//
// `InsetsController.mLastDispatchedState` 是 WM 最近一次推送的原始状态：缩窗后的
// 真实 frame 在**推送那一刻**就在里面，而 WindowInsets.ime（动画值）要等动画结束
// 才看得到。全链都是隐藏类上的 public 成员，任何一步拿不到（ROM 差异）返回 -1，
// 调用方回退「差分学到的稳态」兜底。
// ─────────────────────────────────────────────────────────────────────────────

private class ImeReflection(
    val getViewRootImpl: Method,
    val getInsetsController: Method,
    val getLastDispatchedState: Method,
    val peekSource: Method,
    val getFrame: Method,
    val imeSourceId: Int,
)

private val imeReflection: ImeReflection? by lazy {
    runCatching {
        val sourceClass = Class.forName("android.view.InsetsSource")
        ImeReflection(
            getViewRootImpl = View::class.java.getMethod("getViewRootImpl"),
            getInsetsController = Class.forName("android.view.ViewRootImpl")
                .getMethod("getInsetsController"),
            getLastDispatchedState = Class.forName("android.view.InsetsController")
                .getMethod("getLastDispatchedState"),
            peekSource = Class.forName("android.view.InsetsState")
                .getMethod("peekSource", Int::class.javaPrimitiveType),
            getFrame = sourceClass.getMethod("getFrame"),
            imeSourceId = sourceClass.getField("ID_IME").getInt(null),
        )
    }.getOrNull()
}

/** 预热隐藏 API 反射链（可在后台线程调用），避免首次弹键盘时主线程做类加载/反射。 */
fun warmUpImeHeightReflection() {
    imeReflection
}

/**
 * 服务端 ime frame 高度（px）＝ IME 窗口高（贴屏幕底时即 ime inset）。
 * 反射失败 / frame 尚未上报时返回 -1。
 */
fun serverImeHeightPx(view: View): Int {
    val r = imeReflection ?: return -1
    val height = runCatching {
        val rootImpl = r.getViewRootImpl.invoke(view) ?: return -1
        val controller = r.getInsetsController.invoke(rootImpl) ?: return -1
        val state = r.getLastDispatchedState.invoke(controller) ?: return -1
        val source = r.peekSource.invoke(state, r.imeSourceId) ?: return -1
        (r.getFrame.invoke(source) as? Rect)?.height() ?: return -1
    }.getOrDefault(-1)
    return if (height >= 100) height else -1
}
