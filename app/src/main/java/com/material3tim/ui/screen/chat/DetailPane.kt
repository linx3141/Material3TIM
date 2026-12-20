package com.material3tim.ui.screen.chat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.material3tim.R
import com.material3tim.data.repository.SettingsRepositoryImpl
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import androidx.compose.ui.unit.IntOffset
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.material3tim.ui.screen.contacts.ContactDetailScreen
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 宽屏双栏容器：左 = 主页面（消息/联系人/我的三个 pager 页），
 * 右 = 资料栏（聊天/用户资料/群聊信息，pane 内小返回栈），中间为可拖拽把手。
 *
 * 宽度在 layout 阶段读取状态：拖动逐帧只触发重布局，不重组左侧页面（曾导致拖动卡顿）。
 */
@Composable
fun SplitChatPaneContainer(
    left: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val settingsRepo = remember { SettingsRepositoryImpl() }
    // 恢复用户上次拖动的列表栏宽度（仅恢复一次；后续以把手拖动为准）。
    LaunchedEffect(Unit) {
        val saved = settingsRepo.splitPaneListWidthDp
        if (saved > 0f && ChatPaneState.listWidthOverride == null) {
            ChatPaneState.listWidthOverride = saved.dp
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val paneMaxWidth = maxWidth
        // 列表栏宽度：默认约 1/3（上限 480dp），拖动值优先。
        // 最小宽度 = 容器的 40%（此前固定 280dp 约合 37%~39%），上限 60% 避免详情栏被挤没。
        val minWidthDp = paneMaxWidth * 0.40f
        val defaultWidth = (paneMaxWidth * 0.34f).coerceIn(minWidthDp, maxOf(minWidthDp, 480.dp))
        val maxWidthDp = (paneMaxWidth * 0.6f).coerceAtLeast(minWidthDp)

        CompositionLocalProvider(
            // pane 内返回 = 弹出小返回栈；ChatDetail/ContactDetail/ChatInfo 据此跳过 pop 返回栈。
            LocalDetailPaneOnBack provides { ChatPaneState.back() },
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        // 宽度只在 layout 阶段读状态：拖动时不触发左侧页面重组。
                        .layout { measurable, constraints ->
                            val wDp = ChatPaneState.listWidthOverride
                                ?.coerceIn(minWidthDp, maxWidthDp)
                                ?: defaultWidth
                            // 再兜一层测量约束，避免窗口过渡帧列表栏超出容器。
                            val w = wDp.roundToPx().coerceAtMost(constraints.maxWidth)
                            val placeable = measurable.measure(
                                constraints.copy(minWidth = w, maxWidth = w),
                            )
                            layout(w, placeable.height) { placeable.place(0, 0) }
                        }
                        // 发布实测宽度：悬浮底栏据此固定在列表栏内（布局回调，不重组）。
                        .onGloballyPositioned { coordinates ->
                            ChatPaneState.updateListPaneWidth(
                                with(density) { coordinates.size.width.toDp() },
                            )
                        },
                ) {
                    left()
                }
                PaneDividerHandle(
                    // 吸附位：首（最小 40%）/ 一半 / 尾（最宽 60%）。
                    snapPoints = listOf(minWidthDp, paneMaxWidth / 2, maxWidthDp),
                    onPersist = { width -> settingsRepo.splitPaneListWidthDp = width.value },
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    DetailPaneContent()
                }
            }
        }
    }
}

/** pane 内容帧：栈顶页面 + 深度（判定进出方向）。 */
private data class PaneFrame(val entry: PaneEntry?, val depth: Int)

/**
 * pane 内容：按小返回栈顶分发（聊天/用户资料/群聊信息），空栈显示空态；
 * - 栈进出带方向性滑动+淡入（压栈自右进、弹出向右出、同级切换淡入淡出），曲线随 UI 模式；
 * - 预测性返回：手势进度驱动当前页跟手（右移+缩小+淡出）；松手完成时瞬时换栈（抑制
 *   AnimatedContent 二次动画），图层进度动画回 0 让新顶自然滑入；取消则原页滑回。
 */
@Composable
private fun DetailPaneContent() {
    // 系统/预测性返回：pane 栈深度 >1 时逐层弹出右栏（顶栏返回走 LocalDetailPaneOnBack 同一栈）。
    val paneBackState = rememberNavigationEventState(NavigationEventInfo.None)
    // 手势完成时先置抑制标志再弹栈：AnimatedContent 直接瞬时换页，由图层动画收尾。
    var suppressNextTransition by remember { mutableStateOf(false) }
    // 收尾动画独立 Job：完成/取消回调与 transitionState=Idle 双保险（快速完成时 Idle 可能错过，
    // 此前只依赖 Idle 观察导致偶尔页面停在半途不回正）。
    val settleScope = rememberCoroutineScope()
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val gestureProgress = remember { mutableFloatStateOf(0f) }
    var gestureActive by remember { mutableStateOf(false) }
    fun settleGestureLayer() {
        settleJob?.cancel()
        settleJob = settleScope.launch {
            val start = gestureProgress.floatValue
            if (start > 0f) {
                animate(initialValue = start, targetValue = 0f, animationSpec = tween(220)) { v, _ ->
                    gestureProgress.floatValue = v
                }
            }
        }
    }
    NavigationBackHandler(
        state = paneBackState,
        // 首次打开右栏页面也进返回栈：返回先逐层弹出，只剩首个页面时再返回 = 清空右栏。
        isBackEnabled = ChatPaneState.backStack.isNotEmpty(),
        onBackCancelled = {
            if (gestureActive) {
                gestureActive = false
                settleGestureLayer()
            }
        },
        onBackCompleted = {
            suppressNextTransition = true
            if (ChatPaneState.backStack.size > 1) ChatPaneState.back() else ChatPaneState.clear()
            if (gestureActive) {
                gestureActive = false
                settleGestureLayer()
            }
        },
    )

    val stack = ChatPaneState.backStack
    val frame = PaneFrame(stack.lastOrNull(), stack.size)
    val motionScheme = MaterialTheme.motionScheme
    val slideSpec: FiniteAnimationSpec<IntOffset> = when (LocalUiMode.current) {
        UiMode.Miuix -> folmeSpring(damping = 1f, response = 0.35f)
        UiMode.Material -> motionScheme.fastSpatialSpec()
    }

    // 手势进度驱动图层（graphicsLayer 内读取 → 仅图层失效，不重组）；Idle 兜底走同一收尾函数。
    LaunchedEffect(paneBackState.transitionState) {
        when (val st = paneBackState.transitionState) {
            is NavigationEventTransitionState.InProgress -> {
                settleJob?.cancel()
                gestureActive = true
                gestureProgress.floatValue = st.latestEvent.progress
            }

            else -> if (gestureActive) {
                gestureActive = false
                settleGestureLayer()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = gestureProgress.floatValue
                translationX = size.width * 0.4f * p
                scaleX = 1f - 0.06f * p
                scaleY = 1f - 0.06f * p
                alpha = 1f - 0.45f * p
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            },
    ) {
        AnimatedContent(
            targetState = frame,
            label = "pane-entry",
            transitionSpec = {
                if (suppressNextTransition) {
                    // 手势已把页面带到目标处，避免 AnimatedContent 再播一遍弹出动画。
                    suppressNextTransition = false
                    EnterTransition.None togetherWith ExitTransition.None
                } else when {
                    targetState.depth > initialState.depth ->
                        (slideInHorizontally(slideSpec) { it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(slideSpec) { -it / 3 } + fadeOut(tween(140)))

                    targetState.depth < initialState.depth ->
                        (slideInHorizontally(slideSpec) { -it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(slideSpec) { it / 3 } + fadeOut(tween(140)))

                    else -> fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                }
            },
        ) { current ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (val entry = current.entry) {
                    null -> ChatPaneEmptyState()
                    is PaneEntry.Chat -> ChatDetailScreen(
                        chatId = entry.chatId,
                        jumpToSeq = entry.jumpToSeq,
                        jumpToMsgId = entry.jumpToMsgId,
                    )
                    is PaneEntry.Contact -> ContactDetailScreen(
                        contactId = entry.contactId,
                        chatId = entry.chatId,
                        uid = entry.uid,
                        uin = entry.uin,
                    )
                    is PaneEntry.GroupInfo -> ChatInfoScreen(entry.chatId)
                    is PaneEntry.Page -> com.material3tim.ui.RouteContent(entry.route)
                }
            }
        }
    }
}

/**
 * 双栏把手：平时只显示中央小胶囊（全高分割线隐藏），按住拖动时才显示主题色高亮长线；
 * 松手时对三个吸附位（最窄 280dp / 屏宽一半 / 最宽 60%）做磁吸，并弹性动画到位。
 */
@Composable
private fun PaneDividerHandle(
    snapPoints: List<Dp>,
    onPersist: (Dp) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var dragging by remember { mutableStateOf(false) }
    val minPx = with(density) { snapPoints.first().toPx() }
    // 折叠/展开过渡帧容器可能极窄：上界不能小于下界，否则空区间崩溃。
    val maxPx = maxOf(minPx, with(density) { snapPoints.last().toPx() })
    val snapRadiusPx = with(density) { 36.dp.toPx() }

    val dragState = rememberDraggableState { delta ->
        val newPx = (with(density) { currentHandleWidth().toPx() } + delta)
            .coerceIn(minPx, maxPx)
        ChatPaneState.listWidthOverride = with(density) { newPx.toDp() }
    }

    Box(
        modifier = Modifier
            .width(16.dp)
            .fillMaxHeight()
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                startDragImmediately = false,
                onDragStarted = {
                    dragging = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onDragStopped = {
                    dragging = false
                    val width = currentHandleWidth()
                    // 磁吸：距吸附位（首/一半/尾）36dp 内自动贴靠，弹性动画。
                    val widthPx = with(density) { width.toPx() }
                    val snap = snapPoints.minByOrNull { kotlin.math.abs(it.value - width.value) }
                    val snapPx = snap?.let { with(density) { it.toPx() } } ?: 0f
                    if (snap != null && kotlin.math.abs(snapPx - widthPx) < snapRadiusPx) {
                        val animatable = Animatable(widthPx)
                        scope.launch {
                            animatable.animateTo(
                                snapPx,
                                spring(dampingRatio = Spring.DampingRatioLowBouncy, visibilityThreshold = 1f),
                            ) {
                                ChatPaneState.listWidthOverride =
                                    with(density) { animatable.value.toDp() }
                            }
                        }
                        onPersist(snap)
                    } else {
                        onPersist(width)
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // 按住/拖动时才显示的全高分割线（主题色高亮）。
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(handleHighlightColor(dragging)),
        )
        // 中央把手胶囊：唯一常驻可见元素。
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(handleIdleColor()),
        )
    }
}

/** 把手当前宽度：拖动值优先，否则取已发布的列表栏宽度。 */
private fun currentHandleWidth(): Dp =
    ChatPaneState.listWidthOverride ?: ChatPaneState.listPaneWidth ?: 340.dp

@Composable
private fun handleIdleColor() = when (LocalUiMode.current) {
    UiMode.Material -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    UiMode.Miuix -> MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.6f)
}

@Composable
private fun handleHighlightColor(dragging: Boolean) = when (LocalUiMode.current) {
    // 不拖动时完全隐藏长线（只留中央把手）；拖动中显示主题色高亮。
    UiMode.Material ->
        if (dragging) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent
    UiMode.Miuix ->
        if (dragging) MiuixTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent
}

/** 双栏未选中会话时的右侧空态。 */
@Composable
fun ChatPaneEmptyState() {
    val container = when (LocalUiMode.current) {
        UiMode.Material -> MaterialTheme.colorScheme.surfaceContainer
        UiMode.Miuix -> MiuixTheme.colorScheme.background
    }
    val contentColor = when (LocalUiMode.current) {
        UiMode.Material -> MaterialTheme.colorScheme.onSurfaceVariant
        UiMode.Miuix -> MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Chat,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.chat_pane_empty),
                color = contentColor,
            )
        }
    }
}

/** 双栏 pane 内页面的返回回调：由 [SplitChatPaneContainer] 提供，null = 整页（压栈）模式。 */
val LocalDetailPaneOnBack = androidx.compose.runtime.compositionLocalOf<(() -> Unit)?> { null }

/**
 * pane 感知返回：双栏内优先弹 pane 返回栈，窄屏/整页模式回落到调用方给的 pop。
 * 可进 pane 的页面顶栏返回统一用它，避免双栏时误弹整页导航栈。
 */
@Composable
fun rememberPaneBack(fallback: () -> Unit): () -> Unit {
    val paneOnBack = LocalDetailPaneOnBack.current
    return androidx.compose.runtime.remember(paneOnBack) { { if (paneOnBack != null) paneOnBack() else fallback() } }
}
