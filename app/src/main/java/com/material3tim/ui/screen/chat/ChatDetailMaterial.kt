package com.material3tim.ui.screen.chat

import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import com.material3tim.ui.component.rememberCachedLocalImage
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.State
import android.content.Context
import android.util.Log
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.animation.scaleIn
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.foundation.layout.offset
import java.io.File

import com.material3tim.ui.component.AnimatedOrStaticImage
import com.material3tim.ui.component.markdown.LocalMarkdownInlineCmd
import com.material3tim.ui.component.markdown.MarkdownColors
import com.material3tim.ui.component.markdown.MarkdownText
import com.material3tim.ui.component.markdown.inlineCmdSender
import androidx.compose.ui.graphics.asImageBitmap
import com.material3tim.ui.component.rememberLocalImage
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.asPaddingValues
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.net.Uri
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.snapshotFlow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Badge
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.debounce
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.RoundedCornerCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.ui.navigation3.LocalNavigator
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.material3tim.ui.navigation3.Route
import com.material3tim.data.model.ChatItem
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.GroupMemberRole
import com.material3tim.data.model.groupRoleOf
import com.material3tim.data.model.ChatPart
import com.material3tim.data.repository.LiveProfile
import com.material3tim.data.source.AppDataSources
import com.material3tim.data.model.ChatMember
import com.material3tim.data.model.CustomEmoji
import com.material3tim.data.model.SuperEmojiItem
import com.material3tim.data.model.SystemFaceItem
import com.material3tim.data.source.AtTarget
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.RobotButtonItem
import com.material3tim.data.model.ChatPartKind
import com.material3tim.ui.component.ChatAvatar
import com.material3tim.ui.component.material.trackPressPosition
import com.material3tim.ui.component.material.ExpressiveToggleButton
import com.material3tim.ui.component.material.OffsetAnchoredExpressiveMenu
import com.material3tim.ui.component.material.expressiveToggleButtonColors
import com.material3tim.ui.component.SuperEmojiAnimation
import com.material3tim.ui.component.SystemFaceAnimation
import com.material3tim.ui.component.DataLineAvatar
import com.material3tim.ui.component.ime.ChatImeController
import com.material3tim.ui.component.ime.rememberKeyboardHeightDp
import com.material3tim.ui.component.ime.rememberSmoothedImeHeightPx
import com.material3tim.ui.component.ime.serverImeHeightPx
import com.material3tim.ui.component.ime.ImeInsetDragController
import com.material3tim.ui.component.ime.imeDragGestures
import com.material3tim.ui.component.ime.imeOverscrollPull
import com.material3tim.ui.component.ime.rememberImeInsetDragController
import com.material3tim.ui.component.DraggableWavyProgressBar
import com.material3tim.ui.component.VoicePlaybackController
import com.material3tim.ui.component.WavyProgressBar
import com.material3tim.ui.component.material.ExpressiveScaffold
import com.material3tim.ui.component.material.TopBarBackButton
import com.material3tim.ui.component.material.expressiveTopAppBarColors

/**
 * 聊天详情页（Material 3 Expressive 风格）。
 *
 * 结构：紧凑顶栏（返回 / 会话名 + 副标题 / 更多 + 单聊通话入口）
 * + 底部锚定的反向消息列表（时间分隔、系统消息、六种气泡，同一发送者连续消息按
 *   M3 Expressive 分段圆角成组）
 * + 输入栏（表情面板在输入栏上方、附件面板在输入栏下方，二者互斥）
 * + 输入法 / 导航栏 insets 由外层 Column 统一处理。
 */
/** 多选转发方式：逐条转发 / 合并转发。 */
private val ForwardModeOptions: List<Pair<Int, Boolean>> = listOf(
    com.material3tim.R.string.forward_mode_one_by_one to false,
    com.material3tim.R.string.forward_mode_merged to true,
)

@Composable
@OptIn(ExperimentalLayoutApi::class)
@Suppress("UNUSED_PARAMETER")
internal fun ChatDetailMaterial(
    chat: ChatItem,
    messages: List<ChatMessage>,
    showTopBarAvatar: Boolean = true,
    allowImeDrag: Boolean = true,
    composer: ChatComposerState,
    onBack: () -> Unit,
    onOpenInfo: () -> Unit,
    onSend: (String) -> Unit,
    replyTarget: ChatMessage? = null,
    onReplyRequest: (ChatMessage) -> Unit = {},
    onClearReply: () -> Unit = {},
    onDeleteMessage: (ChatMessage) -> Unit = {},
    onRecallMessage: (ChatMessage) -> Unit = {},
    onFileClick: (ChatMessage) -> Unit = {},
    downloadingFileMsgId: Long = 0L,
    fileDownloadProgress: Int = -1,
    atMembers: List<ChatMember> = emptyList(),
    atMembersLoading: Boolean = false,
    atMembersFailed: Boolean = false,
    onAtMembersRequested: () -> Unit = {},
    atSheetVisible: Boolean = false,
    onAtConfirm: (List<AtTarget>) -> Unit = {},
    onAtDismiss: () -> Unit = {},
    canRecallOthers: Boolean = false,
    onReplyQuoteClick: (ChatMessage) -> Unit = {},
    selectionMode: Boolean = false,
    selectedMessageIds: Set<Long> = emptySet(),
    onToggleSelectMessage: (ChatMessage) -> Unit = {},
    onEnterSelection: (ChatMessage) -> Unit = {},
    onExitSelection: () -> Unit = {},
    onForwardSelected: (merged: Boolean) -> Unit = {},
    onForwardMessage: (ChatMessage) -> Unit = {},
    onPlusOne: (ChatMessage) -> Unit = {},
    plusOneMessageIds: Set<Long> = emptySet(),
    /** 发送超时/失败的乐观消息 id：在气泡 +1 按钮位置显示感叹号。 */
    failedMessageIds: Set<String> = emptySet(),
    /** 点击发送失败感叹号：请求重新发送。 */
    onRetryFailedMessage: (ChatMessage) -> Unit = {},
    showPlusOne: Boolean = false,
    jumpTarget: ChatMessage? = null,
    onJumpConsumed: () -> Unit = {},
    /** 跳转旧消息后与最新一页之间存在未加载历史时，向下滚动触发补齐。 */
    newerGapActive: Boolean = false,
    newerGapBoundary: Int = -1,
    onRequestNewerMessages: () -> Unit = {},
    /** 群成员角色映射：用于发送者昵称前的群主/管理员徽标。 */
    memberRoles: Map<String, GroupMemberRole> = emptyMap(),
    onLoadOlder: () -> Unit = {},
    isLoadingOlder: Boolean = false,
    hasMoreOlder: Boolean = true,
    onAttachAction: (ChatAttachAction) -> Unit = {},
    onCameraAction: (Boolean) -> Unit = {},
    /** 页面拖放：外部应用拖入的 Uri（图片/视频/文件）或纯文本，由 ChatDetailScreen 分流。 */
    onExternalContent: (List<android.net.Uri>, String?) -> Unit = { _, _ -> },
    /** 长按粘贴拦截：剪贴板含图片时「粘贴」= 图片进待发条；返回 false 走默认文本粘贴。 */
    onClipboardImagePaste: () -> Boolean = { false },
    onSendCustomEmoji: (CustomEmoji) -> Unit = {},
    onSendStickerPackEmoji: (packId: String, eId: String) -> Unit = { _, _ -> },
    onSendSuperEmoji: (SuperEmojiItem) -> Unit = {},
    onSendSystemFace: (SystemFaceItem) -> Unit = {},
    onAvatarClick: (ChatMessage) -> Unit = {},
    onArkGroupNoticeClick: (ChatMessage) -> Unit = {},
    onAtSender: (ChatMessage) -> Unit = {},
    onAddToFavorite: (ChatMessage) -> Unit = {},
    onStartVoiceRecord: () -> Unit = {},
    onStartPrivateChat: (ChatMessage) -> Unit = {},
    initialMessagesLoaded: Boolean = true,
    imeController: ChatImeController,
    listState: LazyListState,
) {
    val context = LocalContext.current
    val groupedMessages = remember(messages) { groupChatMessages(messages) }
    // 聊天页是否处于导航栈顶层：不在顶层（聊天记录/图片/资料页）时禁止记录滚动锚点、
    // 也禁止新消息自动滚动，否则隐藏期间的位置漂移会污染返回后的恢复锚点。
    val chatNavigator = LocalNavigator.current
    val isChatPageTop by remember(chatNavigator) {
        androidx.compose.runtime.derivedStateOf {
            chatNavigator.current() is Route.ChatDetail
        }
    }
    // 新消息自动到底部：共享状态机（M3E/Miuix 共用），动画曲线由各自 UI 传入。
    val backToBottomSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val autoFollow = rememberChatAutoFollow(
        chatId = chat.id,
        listState = listState,
        messages = messages,
        isChatPageTop = isChatPageTop,
        followSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>(),
    )
    // 群聊里自己消息上方也要显示昵称：优先群成员列表里的「我」的群名片。
    val selfGroupName = remember(atMembers) {
        atMembers.firstOrNull { it.isMe }?.name?.takeIf { it.isNotBlank() }
    }
    val hasEmojiSource = remember { AppDataSources.emojiSource != null }
    // 右下角浮动按钮（@我 / 回到最底部）：输入栏 + 面板整体高度（用于让按钮贴输入栏上方）。
    // 右下角浮动按钮层：底部距离 = 输入栏高度 + margin（与右侧 margin 相同）。
    var composerBarHeightPx by remember { mutableIntStateOf(0) }
    // 拖放悬停：拖影进入页面时输入框高亮（「可放到这」状态）。
    var mediaDragHover by remember { mutableStateOf(false) }
    // 引用条高度：显示时浮动按钮整体上移，避免挡住引用内容。
    var replyBarHeightPx by remember { mutableIntStateOf(0) }
    // 表情/附件面板高度：面板像键盘一样把整块内容（聊天记录 + 输入栏）向上顶，而不是压缩列表高度。
    var panelHeightPx by remember { mutableIntStateOf(0) }
    // 通过「引用」跳转到原消息 B 后，「回到最底部」按钮先返回跳转起点 A。
    var replyJumpReturnMessageId by remember(chat.id) { mutableStateOf<String?>(null) }
    // 上报滚动状态给 ChatDetailScreen：滚动中到达的实时刷新会延后到停止后再整页替换。
    val chatScrollSignal = LocalChatListScrollState.current
    LaunchedEffect(listState, chatScrollSignal) {
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            chatScrollSignal?.isScrolling = scrolling
        }
    }
    // PR 输入区重构：列表是否还能向下滚动（回到最底部 FAB 显隐用）。
    var canScrollForward by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.canScrollForward }.collect { canScrollForward = it }
    }
    // 右上角「向上箭头」跳转：把未读 @我 消息与最近会话 msgBox 事件消息
    // （有新文件 / 有人回复我 / 群公告 / 红包等，来自 chat.previewEventSeqs）合并，
    // 按列表位置从新到旧逐条跳转；全部跳完后按钮隐藏。
    // 进入时快照未读数（进入聊天后会被内核标记已读，之后 chat.unreadCount 不可靠）。
    val unreadCountSnapshot = remember(chat.id) { chat.unreadCount }
    val unreadAtMeIndices = remember(groupedMessages, unreadCountSnapshot) {
        val unreadWindow = unreadCountSnapshot.coerceIn(0, groupedMessages.size)
        val start = (groupedMessages.size - unreadWindow).coerceAtLeast(0)
        (start until groupedMessages.size).filter { groupedMessages[it].message.atMe }
    }
    // msgBox 事件消息：按 seq 匹配已加载消息（事件 seq 可能有多条，按在列表里的位置排序）。
    val eventJumpIndices = remember(groupedMessages, chat.previewEventSeqs) {
        if (chat.previewEventSeqs.isEmpty()) {
            emptyList()
        } else {
            val seqs = chat.previewEventSeqs.toHashSet()
            groupedMessages.indices.filter { idx ->
                groupedMessages[idx].message.seq in seqs
            }
        }
    }
    val jumpTargets = remember(unreadAtMeIndices, eventJumpIndices) {
        (unreadAtMeIndices + eventJumpIndices).distinct().sortedDescending()
    }
    // jumpCursor：下一次跳转距列表末尾的偏移（0 = 最新一条）；每次跳转 +1。
    var jumpCursor by remember(chat.id) { mutableIntStateOf(0) }
    val hasJumpTargets = jumpTargets.isNotEmpty() && jumpCursor < jumpTargets.size
    // 回到最底部按钮：只要列表还能向前滚动（不在底部）就显示，回到底部自动隐藏。
    // 不再按手势方向即时收起：正常滑动/停顿/惯性回弹时按钮不会闪来闪去。
    val fabScope = rememberCoroutineScope()

    // 非 reverseLayout 列表的滚动锚定：进入时到底部、有新消息且原本在底部时跟随；
    // 加载更早消息时的视口保持由下面的 pendingOlderAnchor 逻辑处理。
    // 新消息自动跟随：用递增 trigger 而不是 boolean 作为 LaunchedEffect key。
    // 注意：不能在 effect 内部立刻把 key 写回 false，否则会取消当前协程，动画永远不执行。
    val latestMessagesForRefresh = androidx.compose.runtime.rememberUpdatedState(messages)
    val latestLoadingForRefresh = androidx.compose.runtime.rememberUpdatedState(isLoadingOlder)

    // 下拉加载更早消息前记录的视口锚点（第一条可见消息 id + offset）；加载完成后
    // 延迟按 id 找回位置，避免被 PullToRefresh 收回下拉动画时的滚动抵消。
    var pendingOlderAnchorId by remember(chat.id) { mutableStateOf<String?>(null) }
    var pendingOlderOffset by remember(chat.id) { mutableStateOf(0) }
    var pendingOlderCount by remember(chat.id) { mutableStateOf(0) }
    // 需要延迟兜底校正的目标（index + offset）
    var olderCorrectionTarget by remember(chat.id) { mutableStateOf<Pair<Int, Int>?>(null) }

    // 在组合阶段就算出恢复目标，并用 SideEffect 在「布局之前」请求滚动（requestScrollToItem），
    // 这样不会出现「先闪到列表顶部、再被拉回原位」的中间帧（Miuix 下拉刷新尤其明显）。
    val olderRestoreTarget = remember(messages, pendingOlderAnchorId) {
        val anchorId = pendingOlderAnchorId
        if (anchorId.isNullOrBlank() || messages.size <= pendingOlderCount) {
            null
        } else {
            messages.indexOfFirst { it.id == anchorId }
                .takeIf { it >= 0 }
                ?.let { it to pendingOlderOffset }
        }
    }
    LaunchedEffect(pendingOlderAnchorId) {
        if (pendingOlderAnchorId != null) {
            kotlinx.coroutines.delay(4_000)
            pendingOlderAnchorId = null
        }
    }
    // 首次拿到消息时，在「布局之前」请求滚动位置：否则 LazyColumn 会先按 index 0 渲染一帧
    // （打开聊天时先看到列表顶部），下一帧才跳过去，视觉上会闪一下。
    // requestScrollToItem 在 SideEffect（measure 之前）调用，可让第一帧就落在目标位置。
    // 首次进入滚到底部的标记按 chatId 持久化在 holder 里；返回时 LazyListState 实例复用，
    // 不再重新执行底部定位，也不需要 index/offset 恢复。
    val scrollHolder = remember(chat.id) { ChatScrollStateStore.holder(chat.id) }
    var initialScrollRequested by remember(chat.id) {
        mutableStateOf(scrollHolder.initialScrollDone)
    }
    androidx.compose.runtime.SideEffect {
        if (initialScrollRequested) return@SideEffect
        if (groupedMessages.isEmpty()) return@SideEffect
        // LazyListState 由 ChatScrollStateStore 按 chatId 复用：从聊天记录/图片等子页面
        // 返回时位置天然保持，不需要再手动恢复 index/offset。
        // 真正新进入会话时才在布局前定位到底部；最后一条可能是高于视口的聊天记录卡片，
        // 用最大 offset 让 LazyColumn 自己 clamp 到内容真正的末尾。
        if (!scrollHolder.leftToChild) {
            listState.requestScrollToItem(groupedMessages.lastIndex, Int.MAX_VALUE)
        }
        initialScrollRequested = true
        scrollHolder.initialScrollDone = true
    }

    androidx.compose.runtime.SideEffect {
        val target = olderRestoreTarget ?: return@SideEffect
        listState.requestScrollToItem(
            target.first.coerceIn(0, messages.lastIndex.coerceAtLeast(0)),
            target.second,
        )
        pendingOlderAnchorId = null
        olderCorrectionTarget = target
    }
    LaunchedEffect(olderCorrectionTarget) {
        val target = olderCorrectionTarget ?: return@LaunchedEffect
        // 下拉刷新头部收回动画可能持续 1s 以上：每 100ms 检查一次位置，
        // 一旦发生漂移就拉回目标，连续 4 次稳定后结束（最多 2.5s）。
        var stable = 0
        repeat(25) {
            kotlinx.coroutines.delay(100)
            if (messages.isEmpty()) return@repeat
            val index = target.first.coerceIn(0, messages.lastIndex)
            val matched = listState.firstVisibleItemIndex == index &&
                listState.firstVisibleItemScrollOffset == target.second
            if (matched) {
                stable += 1
                if (stable >= 4) return@LaunchedEffect
            } else {
                stable = 0
                listState.scrollToItem(index, target.second)
            }
        }
        olderCorrectionTarget = null
    }
    // 键盘高度：宿主窗口 Compose ime insets 可能为 0，由 View 层检测兜底；仅用于布局平移，不影响 IME show/hide。
    val keyboardHeightState = rememberKeyboardHeightDp()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 结构性优化：内容保持完整高度测量，键盘弹出时不再逐帧缩减测量高度，也不再逐帧 scrollBy/scrollToItem。
    // 键盘高度只在下方 Modifier.offset{}（placement 阶段）读取，整块内容（消息列表/输入栏/面板）随之上移，
    // 底部由平移跟随键盘；低端机键盘动画不再触发 LazyColumn 每帧重排。
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val comingSoon = remember(context) {
        {
            Toast.makeText(context, R.string.feature_coming_soon, Toast.LENGTH_SHORT).show()
        }
    }
    // 引用跳转：目标已在列表里时滚动过去（msgId 或 seq 任一匹配）。
    LaunchedEffect(jumpTarget, groupedMessages) {
        val target = jumpTarget ?: return@LaunchedEffect
        val index = groupedMessages.indexOfFirst { item ->
            // 引用跳转：找「引用了目标消息」的那条；聊天记录搜索跳转：直接找目标消息本身。
            item.message.id == target.id ||
                (target.seq > 0L && item.message.seq == target.seq) ||
                (target.replyToMsgId != 0L && item.message.chatRecordMsgId == target.replyToMsgId) ||
                (target.replyToSeq > 0L && item.message.seq == target.replyToSeq)
        }
        if (index >= 0) {
            listState.animateScrollToItem(index)
            onJumpConsumed()
        }
    }

    // 跳转到旧消息后，滚动到「已加载历史」末尾附近时向后补页，避免直接跳到最新几条聊天记录。
    LaunchedEffect(listState, newerGapActive, newerGapBoundary, groupedMessages.size) {
        if (!newerGapActive || newerGapBoundary <= 0) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastIndex ->
                if (lastIndex >= newerGapBoundary - 3) {
                    onRequestNewerMessages()
                }
            }
    }


    val chatInputFocusRequester = remember { FocusRequester() }
    // ime insets（px）：面板打开时**快照当下 insets** 冻结（isImeVisibleNow 可能滞后返回 false，
    // 不能依赖它判定）——面板 = 键盘位，不接收 window inset 的 ime 跳变；
    // 面板收起后恢复 raw 跟随（与真实键盘同步）。Dp.value 是 dp 数值，必须经 toPx() 转换。
    val composerDensity = LocalDensity.current
    val navBottomPx = with(composerDensity) { navigationBarBottom.toPx() }.toInt()
    // ime 占位（px）= kbd 状态值本身（旧结构输入栏底部的最终落点，不要减 nav）。
    // 绝对逐帧跟随 raw 值，不做任何平滑/滤波；raw 越过真实键盘顶的冲顶由
    // imeInsetPx 里的「服务端 frame 上界 + 稳态」静态钳制处理。
    fun currentImePx(): Int = with(composerDensity) { keyboardHeightState.value.toPx() }.toInt()
    // 键盘稳态：raw 上升后首次回落且不是收起（>100px）= 弹出动画的真实终值
    //（动画 target 是冲顶错值，实测 764→1078→985px）；raw 追上冻结快照 = 键盘就位，
    // 冻结使命完成随即清除（之后的收起完全跟随 raw，不受冻结影响）。
    var imeSettlePx by remember { mutableIntStateOf(0) }
    var panelImeSnapshotPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(keyboardHeightState) {
        var prev = 0
        snapshotFlow { keyboardHeightState.value }.collect { dp ->
            val raw = with(composerDensity) { dp.toPx() }.toInt()
            // raw【上升】追到冻结快照 = 键盘就位（面板→键盘恢复），冻结使命完成随即
            // 清除。下落/静止方向不解除：「键盘→面板」切换瞬间 raw 还停在快照高度上，
            // 无方向限定会立即解除冻结，键盘下落会让占位/麦克风抖一下。
            if (panelImeSnapshotPx in 1..raw && raw > prev) panelImeSnapshotPx = 0
            // 前后差分学稳态（服务端反射的兜底）：弹出动画越过真实终值后一次性回落
            // ~nav（实测 1078→985 = -93px ≈ nav78），回落值即真实稳态。任何稳态已知时
            // 都可更新（键盘真实高度变化时也能立刻学到新值）；纯差分判断，无弹簧无动画。
            val delta = raw - prev
            // 面板切换期间不学习：键盘收起动画的下落帧（−50~−150/帧）会被误记成
            // 稳态（实测一路污染到 388px）。
            if (composer.panel == ChatPanel.None && delta < 0 && -delta in 50..150 && raw > 300) {
                imeSettlePx = raw
            }
            prev = raw
        }
    }
    // 稳态兜底：raw 稳定 150ms 且 >100px 即键盘就位，记稳态；收起（≤100px）时
    // **保留**稳态不重置——输入法每次弹出都会重演「缩窗前大 frame」的冲顶动画，
    // 稳态跨收起持久保存，下次弹出全程被钳住（旧写法收起即重置，导致每次重开都冲顶）。
    LaunchedEffect(keyboardHeightState) {
        snapshotFlow { keyboardHeightState.value }
            .debounce(150)
            .collect { dp ->
                val raw = with(composerDensity) { dp.toPx() }.toInt()
                if (raw > 100) imeSettlePx = raw
            }
    }
    val composerView = LocalView.current
    // 手指驱动的键盘上拉/收起（输入栏拖动 + 列表到底上拉，见 ImeInsetDragController）。
    // 必须声明在 imeInsetPx 之前：拖动/落位期间平滑层要 snap 跟随（forceSnap）。
    val imeDragController = rememberImeInsetDragController(
        onPrepareShow = {
            imeController.requestFocusSilently { chatInputFocusRequester.requestFocus() }
        },
        onFallbackShow = { imeController.requestShow("drag") },
        onTriggerHide = { imeController.hideIme("drag") },
        // 拖到全开落位后：IME 视觉已在场，必须补 InputConnection 服务
        //（否则 show 阶梯 already-visible 早退 → Gboard 退化英文键盘、无光标）。
        onSettledShown = {
            chatInputFocusRequester.requestFocus()
            imeController.serveAfterInsetVisible()
        },
    )
    val imeInsetPx: () -> Int = rememberSmoothedImeHeightPx(
        rawPxProvider = {
        val raw = currentImePx()
        // 冲顶上界（静态，无动画）：服务端 frame（WM 推送那一刻就带着缩窗后的真实
        // 键盘顶，动画值要等动画结束才看到）优先；反射拿不到时用差分学到的稳态兜底。
        val serverPx = serverImeHeightPx(composerView)
        val bound = if (serverPx > 0) serverPx else imeSettlePx
        val clamped = if (bound > 0 && raw > bound) bound else raw
        // 键盘位冻结（静态，无动画）：面板从键盘切来后 raw 未追上前，输入区钉在快照
        //——insets 迟到/爬升都不会把输入区拽下去；raw 追上即自然接管。
        if (panelImeSnapshotPx > 0 && clamped < panelImeSnapshotPx) panelImeSnapshotPx else clamped
        },
        forceSnap = { imeDragController.isBusy },
    )
    // 「键盘位」占位高度——唯一的位置真源：键盘 insets（面板期间=快照）/ 面板实测高 / 安全区，取最大。
    // 列表视口底、输入区底、FAB 都只认它：三态互换天然连续，永远不会把两个占位相加。
    // 预见性返回进行中：面板槽高已随手势收缩（ChatComposerPanel 的 layout 驱动），
    // 占位只认它——冻结快照是给「面板↔键盘互换」用的，手势是把面板送走（键盘不在场）；
    // 不做这个门，列表视口会被冻结的 985px 钉死，输入栏与列表脱节。
    // 面板预见性返回进度（0=就位，1=完全拖出）：手势逐帧 snap（跟手）；
    // ChatComposerPanel 用它驱动面板槽高（复用键盘位机制），occupant/麦克风同步跟随。
    val panelBackProgress = remember { Animatable(0f) }
    val occupantPx: () -> Int = {
        val ime = if (panelBackProgress.value > 0f) 0 else imeInsetPx()
        maxOf(ime, panelHeightPx, navBottomPx)
    }
    // 麦克风收展与「键盘位」进度硬同步（IME 弹出/收起、面板展开、拖动跟手逐帧一致）：
    // IME 用稳态高度归一，面板用面板自身目标高度归一。
    val micHideFraction = {
        // 手势进行中同 occupant 门：麦克风跟着收缩中的面板进度回来。
        val ime = if (panelBackProgress.value > 0f) 0 else imeInsetPx()
        val panel = panelHeightPx
        val frac = when {
            panel >= ime && panel > 0 ->
                panel.toFloat() / maxOf(
                    panelImeSnapshotPx.toFloat(),
                    with(composerDensity) { ChatEmojiPanelHeight.toPx() },
                )
            ime > 0 -> {
                // 归一基准：已知稳态用稳态（不用 server——键盘收起中 WM 会推瞬态
                // frame，实测 1026→1126，混进分母会让分数掉到 0.9x，麦克风抖动）。
                // 稳态未知（每次进入页面的首次弹出，imeSettlePx 是 per-page 状态
                // 恒 0）时分母退化为当前值 → 分数恒 1，键盘升起第一帧麦克风瞬隐闪烁
                // ——用服务端 frame（首个状态分发就带着键盘全高）。
                val target = if (imeSettlePx > 0) {
                    maxOf(imeSettlePx, ime)
                } else {
                    maxOf(serverImeHeightPx(composerView), ime)
                }
                ime.toFloat() / target
            }
            else -> 0f
        }
        frac.coerceIn(0f, 1f)
    }
    // 打开面板前记录键盘是否展开：关闭面板时若之前是展开状态则恢复键盘，否则保持收起不动 IME。
    var imeWasVisibleBeforePanel by remember { mutableStateOf(false) }
    // 展开任一面板时收起键盘，保证面板是“键盘位”的替代品。
    val onTogglePanel: (ChatPanel) -> Unit = { target ->
        val imeWasVisible = imeController.isImeVisibleNow()
        composer.dismissAtPicker()
        composer.togglePanel(target)
        if (composer.isPanelOpen) {
            imeWasVisibleBeforePanel = imeWasVisible
            // 此刻 insets 尚未清零：快照 = 输入框当前所在的键盘顶，冻结后输入框原地不动。
            panelImeSnapshotPx = currentImePx()
            focusManager.clearFocus()
            keyboardController?.hide()
            // keyboardController.hide() 在宿主窗口里可能不生效，显式走 IMM 收起键盘。
            imeController.hideIme("panel")
        } else if (imeWasVisibleBeforePanel) {
            // 关闭面板且打开前键盘是展开的：重新聚焦输入框并弹回键盘。
            // 键盘即将回来：保留快照钉住占位，insets 回来后无缝交接。
            imeWasVisibleBeforePanel = false
            runCatching { chatInputFocusRequester.requestFocus() }
            imeController.requestShow("panel-closed")
        } else {
            // 纯关闭（无键盘恢复）：清快照，输入区随面板收起平滑落回。
            panelImeSnapshotPx = 0
        }
    }
    val onPanelAction: (ChatPanel) -> Unit = { target ->
        imeWasVisibleBeforePanel = imeController.isImeVisibleNow()
        panelImeSnapshotPx = currentImePx()
        composer.dismissAtPicker()
        composer.showPanel(target)
        focusManager.clearFocus()
        keyboardController?.hide()
        imeController.hideIme("panel")
    }
    val onInputFocused: () -> Unit = {
        imeWasVisibleBeforePanel = false
        composer.closePanels()
        composer.dismissAtPicker()
    }    // 系统返回键/返回手势：有内联面板打开时先关闭面板（不 pop 导航）；无面板时 enabled=false
    // 交给系统/导航默认返回。@ 成员 Sheet 是最上层（ModalBottomSheet/Overlay 自身也会消费返回），
    // 若事件到达页面则优先关闭它，再关表情/附件面板。
    // 面板预见性返回进度（0=就位，1=完全拖出）：手势逐帧 snap（跟手）。
    // 两条：panelBackProgress 驱动面板内容下移+淡出与 + 按钮形变回弹；
    // panelBarShift 驱动输入栏一起下移（提交关闭时先归零，运动交由面板收起动画接管）。
    LaunchedEffect(composer.isPanelOpen) {
        if (composer.isPanelOpen) panelBackProgress.snapTo(0f)
    }
    // 提交关闭后槽位归零（progress=1 时槽高恒 0）：进度一并归零。
    // 不归零的话门条件（progress > 0）残留——occupant 的 ime 分量被永久清零
    //（键盘再弹输入栏不跟随）、morph 的 (1-进度) 因子永久为 0（按钮卡在 × 不回 +）。
    LaunchedEffect(panelHeightPx, composer.isPanelOpen) {
        if (panelHeightPx == 0 && !composer.isPanelOpen && panelBackProgress.value > 0f) {
            // 等面板退出动画（300ms）收尾再归零：提交瞬间槽高已恒 0（progress=1），
            // 立即归零会让槽高按「还在退出中的内容高」瞬间回满——面板闪回展开再闪没。
            delay(350)
            if (!composer.isPanelOpen) panelBackProgress.snapTo(0f)
        }
    }
    // @ 成员 Sheet：普通 BackHandler（Sheet 自身也消费返回，事件到页面时优先关它）。
    BackHandler(enabled = atSheetVisible) {
        composer.dismissAtPicker()
    }
    // 表情/附件面板：预见性返回——on end 补完离场后提交关闭，取消回弹。
    PredictiveBackHandler(enabled = composer.isPanelOpen) { progressFlow ->
        val commit: suspend () -> Unit = {
            // on end：从松手进度补完离场（150ms），再关闭；进度停在 1——
            // 面板已随槽高滑出，关闭动画不可见，下次打开归零。
            panelBackProgress.animateTo(1f, tween(150, easing = FastOutSlowInEasing))
            panelImeSnapshotPx = 0
            composer.closePanels()
        }
        try {
            progressFlow.collect { panelBackProgress.snapTo(it.progress) }
            commit()
        } catch (e: CancellationException) {
            // 流以取消收场有两种含义：真取消（回弹）或提交释放（ROM 把提交也走取消）。
            // 按系统提交阈值同款的进度分流：过半即提交，否则回弹（200ms）。
            if (panelBackProgress.value >= 0.5f) {
                commit()
            } else {
                panelBackProgress.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
            }
        }
    }

    val selectionState = MessageSelectionState(
        active = selectionMode,
        selectedIds = selectedMessageIds,
        onToggle = onToggleSelectMessage,
    )
    // @ 成员选择底部 Sheet：标准 material3 ModalBottomSheet（Dialog 自带 scrim/inset/大屏限宽）。
    // 输入 @ 时我们已请求收起 IME；再等 IME 完全收起后才挂载 Dialog，避免 Dialog 抢焦点
    // 与 IME 收起动画叠加造成键盘/Sheet 快速闪动（Miuix 是内嵌 overlay，不存在此问题）。
    val imeVisibleNow = WindowInsets.isImeVisible
    val imeVisibleState = rememberUpdatedState(imeVisibleNow)
    var atSheetReady by remember(atSheetVisible) { mutableStateOf(!atSheetVisible) }
    LaunchedEffect(atSheetVisible) {
        if (atSheetVisible) {
            // 最多等 400ms，避免键盘异常时面板永远打不开。
            withTimeoutOrNull(400) {
                snapshotFlow { imeVisibleState.value }.first { !it }
            }
            // IME 完全收起后立即挂 Dialog；不加额外延迟，缩短“键盘消失→Sheet 弹出”的空白感。
            atSheetReady = true
        }
    }
    LaunchedEffect(atSheetVisible) {
        // 面板打开且成员为空：按需强制加载群成员（带 loading 态，避免空列表）。
        if (atSheetVisible && atMembers.isEmpty() && !atMembersLoading) {
            onAtMembersRequested()
        }
    }
    ChatAtSheetMaterial(
        visible = atSheetVisible && atSheetReady,
        members = atMembers,
        onDismiss = onAtDismiss,
        onConfirm = onAtConfirm,
        loading = atMembersLoading,
        failed = atMembersFailed,
        onRetry = onAtMembersRequested,
    )

    CompositionLocalProvider(
        LocalMessageMenuAction provides { action, menuMessage ->
            if (action == MessageMenuAction.ADD_TO_FAVORITE) {
                // 添加到表情：IO 由页面处理并 Toast 反馈。
                onAddToFavorite(menuMessage)
            } else if (action == MessageMenuAction.AT_SENDER) {
                // at对方：插入 @ 文本后聚焦输入框并弹出键盘。
                onAtSender(menuMessage)
                runCatching { chatInputFocusRequester.requestFocus() }
                imeController.requestShow("at-sender")
            } else {
            handleMessageMenuActionMaterial(
                context = context,
                action = action,
                message = menuMessage,
                onReply = onReplyRequest,
                onDelete = onDeleteMessage,
                onRecall = onRecallMessage,
                onMultiSelect = onEnterSelection,
                onForward = onForwardMessage,
                onPlusOne = onPlusOne,
            )
            }
        },
        LocalMessageSelection provides selectionState,
        LocalAvatarMenuAction provides { action, avatarMessage ->
            when (action) {
                AvatarMenuAction.SEND_MESSAGE -> onStartPrivateChat(avatarMessage)
                AvatarMenuAction.MENTION -> {
                    onAtSender(avatarMessage)
                    runCatching { chatInputFocusRequester.requestFocus() }
                    imeController.requestShow("avatar-at")
                }
                AvatarMenuAction.VIEW_PROFILE -> onAvatarClick(avatarMessage)
            }
        },
    ) {
        // 顶栏不交给 Scaffold：Scaffold 的 topBar 是叠加层，消息行（头像/名字/时间）撑高后
        // 会画到顶栏上，顶栏铺不透明色也挡不住。这里把顶栏放回 Column 顶部当实体条，
        // 列表自然从顶栏下沿开始，由顶栏高度（含状态栏 inset）让位。
        Column(modifier = Modifier.fillMaxSize()) {
            ChatTopBarMaterial(
                chat = chat,
                selectionMode = selectionMode,
                selectedCount = selectedMessageIds.size,
                showTopBarAvatar = showTopBarAvatar,
                onBack = onBack,
                onExitSelection = onExitSelection,
                onForwardSelected = onForwardSelected,
                onOpenInfo = onOpenInfo,
                comingSoon = comingSoon,
            )
            // 聊天内容区：保持与原 Scaffold 一致的 surfaceContainer 底色。
            // PR 的输入区重构曾用 surfaceDim 做「圆角浮层」制造层次，但和本项目原有聊天页底色差异过大
            // （用户反馈背景颜色变了）；这里统一回 surfaceContainer，保留结构但不改变观感。
            val sheetTopCorner = rememberChatSheetTopCorner()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds()
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(sheetTopCorner)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        // 拖放目标挂页面内容根：厂商框架要求拖入区有接收者才放行跨应用拖拽。
                        .then(chatMediaDropModifier(onExternalContent) { mediaDragHover = it }),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                    // 下拉加载更早消息：M3E 的 PullToRefreshBox（与消息列表页同一套加载动画）。
                    val pullToRefreshState = rememberPullToRefreshState()
                    PullToRefreshBox(
                        modifier = Modifier
                            .fillMaxSize()
                            // 列表视口底 = 占位 - nav：冷态视口铺满到屏幕底（消息从手势条区域
                            // 滚过、被压暗带罩出渐变）；键盘态 = 老公式 kbd-nav；面板态 = slot-nav。
                            .offset { IntOffset(0, -(occupantPx() - navBottomPx)) },
                        isRefreshing = isLoadingOlder,
                        onRefresh = {
                            if (!latestLoadingForRefresh.value) {
                                pendingOlderAnchorId =
                                    listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String
                                pendingOlderOffset = listState.firstVisibleItemScrollOffset
                                pendingOlderCount = latestMessagesForRefresh.value.size
                                onLoadOlder()
                            }
                        },
                        state = pullToRefreshState,
                        indicator = {
                            PullToRefreshDefaults.LoadingIndicator(
                                modifier = Modifier.align(Alignment.TopCenter),
                                isRefreshing = isLoadingOlder,
                                state = pullToRefreshState,
                            )
                        },
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                // 键盘联动：到底继续下拉 → 跟手拉起键盘；键盘在场向上滚 → 顺势收起。
                                // 面板占位时禁用（面板与键盘互斥，手势不得抢位）。
                                .imeOverscrollPull(
                                    imeDragController,
                                    imeVisible = { imeController.isImeVisibleNow() },
                                    canScrollForward = { canScrollForward },
                                    enabled = { allowImeDrag && composer.panel == ChatPanel.None },
                                ),
                            // 底部留白 = 输入栏 + 导航栏（ChatComposerPanel 上报的就是这个量）：
                            // 消息能滚到输入栏下沿，再往下被压暗带渐隐遮掉。
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 10.dp,
                                // 底部留白 = 输入栏 + 导航栏 + 间距（恒定值）：视口底在屏幕底（冷态）/
                                // 占位-导航栏（键盘/面板），三态下最后一条消息与输入栏顶恒距 10dp。
                                bottom = 10.dp + navigationBarBottom + with(LocalDensity.current) { composerBarHeightPx.toDp() },
                            ),
                        ) {
                            if (groupedMessages.isEmpty() && !initialMessagesLoaded) {
                                items(count = 3, key = { "chat_preview_skeleton_$it" }) { index ->
                                    ChatPreviewSkeletonMaterial(isMe = index % 2 == 1)
                                }
                            }
                            items(groupedMessages, key = { it.message.id }, contentType = { it.message.type }) { item ->
                                SwipeToReplyRow(
                                    messageId = item.message.id,
                                    onReply = { onReplyRequest(item.message) },
                                    enabled = !selectionMode,
                                ) {
                                    ChatMessageItemMaterial(
                                        item = item,
                                        onReplyQuoteClick = { source ->
                                            replyJumpReturnMessageId = source.id
                                            onReplyQuoteClick(source)
                                        },
                                        plusOneMessageIds = plusOneMessageIds,
                                        showPlusOne = showPlusOne,
                                        failedMessageIds = failedMessageIds,
                                        onRetryFailedMessage = onRetryFailedMessage,
                                        senderRole = item.message.groupRoleOf(memberRoles),
                                        onPlusOne = onPlusOne,
                                        onFileClick = onFileClick,
                                        downloadingFileMsgId = downloadingFileMsgId,
                                        fileDownloadProgress = fileDownloadProgress,
                                        canRecallOthers = canRecallOthers,
                                        canGroupAtSender = chat.isGroup,
                                        canAddToFavorite = hasEmojiSource,
                                        onAvatarClick = onAvatarClick,
                                        isGroupChat = chat.isGroup,
                                        selfGroupName = selfGroupName,
                                        onArkGroupNoticeClick = onArkGroupNoticeClick,
                                    )
                                }
                            }
                        }
                    }
                }
                    // 输入区叠层（页面级）：压暗带 + 回复条 + 输入栏 + 面板，与 Miuix 侧共用 ChatComposerPanel。
                    // 底部占位层贴屏幕底（面板完全不接收 ime insets）；输入区底部 = max(ime, 面板高, 安全区)。
                    ChatComposerPanel(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        replyTarget = replyTarget,
                        onContentHeightChanged = { composerBarHeightPx = it },
                        onPanelHeightChanged = { panelHeightPx = it },
                    // 预见性返回：面板内容下移+淡出；输入栏随面板一起下移。
                    panelBackProgress = { panelBackProgress.value },
                        imeInsetPx = imeInsetPx,
                            bandColor = MaterialTheme.colorScheme.surface,
                            reply = { target ->
                                AnimatedReplyBar(target = target) { t ->
                                    ReplyComposerBarMaterial(target = t, onClear = onClearReply)
                                }
                            },
                            pendingImages = {
                                // 待发送图片预览：放到引用条上方（无引用时也在输入栏上方）。
                                AnimatedPendingImageStrip(
                                    images = composer.pendingImages,
                                    onRemove = { composer.removePendingImage(it) },
                                )
                            },
                            inputBar = {
                                ChatInputBarMaterial(
                                    imeDrag = imeDragController,
                                    micHideFraction = micHideFraction,
                                    panelBackProgress = { panelBackProgress.value },
                                    composer = composer,
                                    onSend = onSend,
                                    onEmojiClick = { onTogglePanel(ChatPanel.Emoji) },
                                    onAttachClick = { onTogglePanel(ChatPanel.Attach) },
                                    onInputFocused = onInputFocused,
                                    isGroup = chat.isGroup,
                                    allowImeDrag = allowImeDrag,
                                    imeController = imeController,
                                    keyboardHeight = keyboardHeightState,
                                    inputFocusRequester = chatInputFocusRequester,
                                    onStartVoiceRecord = onStartVoiceRecord,
                                    onClipboardImagePaste = onClipboardImagePaste,
                                    mediaDragHover = mediaDragHover,
                                    onImeImageCommit = { uri ->
                                        onExternalContent(listOf(uri), null)
                                    },
                                )
                            },
                            panel = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                        // 表情面板：位于输入栏下方（占据键盘位），300ms 展开/收起。
                        // 面板层不接收 ime insets（新架构），动画不会与键盘跳变打架。
                        AnimatedVisibility(
                            visible = composer.panel == ChatPanel.Emoji,
                            enter = expandVertically(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Bottom,
                            ) + fadeIn(animationSpec = tween(200)),
                            exit = shrinkVertically(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Bottom,
                            ) + fadeOut(animationSpec = tween(200)),
                        ) {
                            ChatEmojiPanelMaterial(
                                composer = composer,
                                onSendCustomEmoji = onSendCustomEmoji,
                                onSendStickerPackEmoji = onSendStickerPackEmoji,
                                // 与点击 Unicode emoji 一致：把表情作为 `[描述]` 文本插入输入框，
                                // 发送时由 bridge 解析成 FaceElement（不直接发出）。
                                onSendSuperEmoji = { item -> composer.appendEmoji("[超级:${item.desc}]") },
                                onSendSystemFace = { item -> composer.appendEmoji("[${item.desc}]") },
                                // 面板高度 = max(打开瞬间键盘快照, 320dp)。
                                // PR 合并时下限一度改成 280dp，比改动前 320dp 矮，M3E 表情网格/附件行被裁掉一截；恢复 320dp。
                        imeHeight = maxOf(
                                    with(composerDensity) { panelImeSnapshotPx.toDp() },
                                    320.dp,
                                ),
                            )
                        }
                        // 附件面板：输入栏下方的就地展开面板。开合同表情面板。
                        AnimatedVisibility(
                            visible = composer.panel == ChatPanel.Attach,
                            enter = expandVertically(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Bottom,
                            ) + fadeIn(animationSpec = tween(200)),
                            exit = shrinkVertically(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Bottom,
                            ) + fadeOut(animationSpec = tween(200)),
                        ) {
                            ChatAttachPanelMaterial(
                                onAction = { action ->
                                    composer.closePanels()
                                    onAttachAction(action)
                                },
                                onCameraAction = { isVideo ->
                                    composer.closePanels()
                                    onCameraAction(isVideo)
                                },
                            )
                        }
                                }
                            },
                    )
                // 右下角浮动按钮层：底部距离 = 输入栏高度 + 占位（max(ime,面板,nav)）+ margin。
                ChatFloatingActionsMaterial(
                    // 不能用 listState.canScrollForward：离开底部一点点就会显示。
                    // 复用共享状态机：距离底部 ≤ 2 个动态气泡高度时视为在底部，不显示回底按钮。
                    bottomButtonVisible = autoFollow.bottomButtonVisible,
                    jumpVisible = hasJumpTargets,
                    newMessageCount = autoFollow.newMessagesBelowCount,
                    bottomOffsetPx = composerBarHeightPx,
                    bottomInsetPx = occupantPx,
                    onJumpEvent = {
                        // 从最新一条（@我 或 msgBox 事件）开始，逐条向更早遍历。
                        val target = jumpTargets.getOrNull(jumpTargets.lastIndex - jumpCursor)
                        if (target != null) {
                            jumpCursor += 1
                            fabScope.launch { listState.animateScrollToItem(target) }
                        }
                    },
                    onBackToBottom = {
                        fabScope.launch {
                            val returnId = replyJumpReturnMessageId
                            val returnIndex = if (returnId != null) {
                                groupedMessages.indexOfFirst { it.message.id == returnId }
                            } else {
                                -1
                            }
                            replyJumpReturnMessageId = null
                            if (returnIndex >= 0) {
                                // 从引用跳转过来的 B：按钮先回到跳转起点 A（引用上下文）。
                                listState.animateScrollToItem(returnIndex)
                            } else {
                                listState.animateToBottomWithSpring(
                                    backToBottomSpring,
                                    groupedMessages.lastIndex,
                                )
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
                    }
                }
            }
        }
    }

@Composable
private fun ChatTopBarMaterial(
    chat: ChatItem,
    selectionMode: Boolean,
    selectedCount: Int,
    showTopBarAvatar: Boolean,
    onBack: () -> Unit,
    onExitSelection: () -> Unit,
    onForwardSelected: (merged: Boolean) -> Unit,
    onOpenInfo: () -> Unit,
    comingSoon: () -> Unit,
) {
    if (selectionMode) {
        TopAppBar(
            title = { Text("已选 $selectedCount 条") },
            navigationIcon = {
                IconButton(onClick = onExitSelection) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "退出多选",
                    )
                }
            },
            actions = {
                var forwardMenuExpanded by remember { mutableStateOf(false) }
                var forwardMenuAnchor by remember {
                    mutableStateOf(androidx.compose.ui.unit.IntOffset.Zero)
                }
                Box(
                    modifier = Modifier.trackPressPosition { offset ->
                        forwardMenuAnchor = offset.round()
                    },
                ) {
                    TextButton(
                        onClick = {
                            if (selectedCount > 0) forwardMenuExpanded = true
                        },
                        enabled = selectedCount > 0,
                    ) { Text("转发") }
                    if (forwardMenuExpanded) {
                        OffsetAnchoredExpressiveMenu(
                            expanded = true,
                            onDismissRequest = { forwardMenuExpanded = false },
                            anchorOffset = forwardMenuAnchor,
                        ) {
                            ForwardModeOptions.forEach { (labelRes, merged) ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(labelRes)) },
                                    onClick = {
                                        forwardMenuExpanded = false
                                        onForwardSelected(merged)
                                    },
                                )
                            }
                        }
                    }
                }
            },
            colors = expressiveTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        )
    } else {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showTopBarAvatar) {
                        if (chat.dataLineKind != 0) {
                            DataLineAvatar(kind = chat.dataLineKind, size = 40.dp)
                        } else {
                            ChatAvatar(
                                name = chat.name,
                                seed = chat.avatarSeed,
                                size = 40.dp,
                                isOnline = chat.isOnline,
                                isGroup = chat.isGroup,
                                avatarPath = chat.avatarPath,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    ChatTopBarTitleMaterial(chat)
                }
            },
            navigationIcon = {
                TopBarBackButton(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.chat_detail_back),
                )
            },
            actions = {
                if (!chat.isGroup) {
                    IconButton(onClick = comingSoon) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = stringResource(R.string.contact_audio_call),
                        )
                    }
                }
                IconButton(onClick = onOpenInfo) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = stringResource(R.string.chat_more_actions),
                    )
                }
            },
            // 顶栏必须不透明：透明时滚动的消息会从标题/头像之间穿过去。
            colors = expressiveTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        )
    }
}

@Composable
private fun ChatTopBarTitleMaterial(chat: ChatItem) {
    val subtitle = chatSubtitle(chat)
    Column {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                text = chat.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            // 机器人会话：顶栏名称后机器头像标
            if (chat.isRobot) {
                Spacer(Modifier.width(5.dp))
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Rounded.SmartToy,
                    contentDescription = stringResource(R.string.robot_badge),
                    modifier = Modifier.size(19.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 一条消息：时间分隔 + （系统消息 | 分组气泡行）。 */
@Composable
internal fun ChatMessageItemMaterial(
    item: GroupedChatMessage,
    onReplyQuoteClick: (ChatMessage) -> Unit = {},
    plusOneMessageIds: Set<Long> = emptySet(),
    showPlusOne: Boolean = false,
    failedMessageIds: Set<String> = emptySet(),
    onRetryFailedMessage: (ChatMessage) -> Unit = {},
    onPlusOne: (ChatMessage) -> Unit = {},
    onFileClick: (ChatMessage) -> Unit = {},
    downloadingFileMsgId: Long = 0L,
    fileDownloadProgress: Int = -1,
    canRecallOthers: Boolean = false,
    canGroupAtSender: Boolean = false,
    canAddToFavorite: Boolean = false,
    onAvatarClick: (ChatMessage) -> Unit = {},
    isGroupChat: Boolean = false,
    selfGroupName: String? = null,
    onArkGroupNoticeClick: (ChatMessage) -> Unit = {},
    senderRole: GroupMemberRole? = null,
) {
    val message = item.message
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = item.group.spacingBefore),
    ) {
        message.timeSeparator?.let { separator ->
            TimeSeparatorMaterial(separator)
        }
        if (message.type == ChatMessageType.SYSTEM) {
            SystemMessageMaterial(message.content)
        } else {
            MessageRowMaterial(
                message = message,
                group = item.group,
                onReplyQuoteClick = onReplyQuoteClick,
                plusOne = message.chatRecordMsgId in plusOneMessageIds,
                showPlusOne = showPlusOne,
                failed = message.id in failedMessageIds ||
                    message.sendState == com.material3tim.data.model.ChatSendState.FAILED,
                onRetryFailed = if (message.id in failedMessageIds ||
                    message.sendState == com.material3tim.data.model.ChatSendState.FAILED
                ) {
                    { onRetryFailedMessage(message) }
                } else {
                    null
                },
                onPlusOne = onPlusOne,
                onFileClick = onFileClick,
                downloadingFileMsgId = downloadingFileMsgId,
                fileDownloadProgress = fileDownloadProgress,
                canRecallOthers = canRecallOthers,
                canGroupAtSender = canGroupAtSender,
                canAddToFavorite = canAddToFavorite,
                onAvatarClick = onAvatarClick,
                isGroupChat = isGroupChat,
                selfGroupName = selfGroupName,
                senderRole = senderRole,
                onArkGroupNoticeClick = onArkGroupNoticeClick,
            )
        }
    }
}

@Composable
private fun MessageRowMaterial(
    message: ChatMessage,
    group: ChatBubbleGroup,
    onReplyQuoteClick: (ChatMessage) -> Unit = {},
    plusOne: Boolean = false,
    showPlusOne: Boolean = false,
    failed: Boolean = false,
    onRetryFailed: (() -> Unit)? = null,
    onPlusOne: (ChatMessage) -> Unit = {},
    onFileClick: (ChatMessage) -> Unit = {},
    downloadingFileMsgId: Long = 0L,
    fileDownloadProgress: Int = -1,
    canRecallOthers: Boolean = false,
    canGroupAtSender: Boolean = false,
    canAddToFavorite: Boolean = false,
    onAvatarClick: (ChatMessage) -> Unit = {},
    isGroupChat: Boolean = false,
    selfGroupName: String? = null,
    onArkGroupNoticeClick: (ChatMessage) -> Unit = {},
    senderRole: GroupMemberRole? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isMe = message.isMe
    val selection = LocalMessageSelection.current
    val selectionActive = selection?.active == true
    // +1/失败徽标固定占 26dp + 8dp 间距：开启侧边槽位时只缩减气泡最大宽度，
    // 不再挤压头像或把 +1 圆钮压成竖条。
    val hasSideSlot = (isMe && (failed || (showPlusOne && !selectionActive))) ||
        (!isMe && showPlusOne && !selectionActive)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 多选：点击整行任意位置切换选中；同时消费抬起事件，阻止图片/视频/链接等子组件点击。
            .selectMessageRow(
                active = selectionActive,
                messageId = message.id,
                onToggle = { selection?.onToggle(message) },
            ),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isMe) {
            ChatAvatarSlotMaterial(
                message = message,
                group = group,
                trailing = false,
                canMention = isGroupChat && canGroupAtSender && !message.isMe,
                onAvatarClick = onAvatarClick,
            )
        }
        // 多选：自己的消息 checkbox 放整行最左侧，气泡仍贴右（用 weight 占位推开）。
        if (isMe && selection?.active == true) {
            MaterialSelectionCheckbox(
                checked = message.chatRecordMsgId in selection.selectedIds,
                onToggle = { selection.onToggle(message) },
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            Spacer(Modifier.weight(1f))
        }
        // 列占满头像之外的剩余宽度：+1 开启时气泡最大宽度按实际可用宽度动态缩减，
        // 不再固定 284dp 导致小屏/大字号下把 +1 或头像挤扁。
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val bubbleMaxWidth = if (hasSideSlot) {
                (maxWidth - 34.dp).coerceIn(0.dp, 284.dp)
            } else {
                284.dp
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
            ) {
            // 群聊：别人消息按 showSenderName 显示；自己消息（bridge showSenderName=false）在群聊里同样显示昵称。
            val showSenderLabel = group.isGroupStart && if (isMe) isGroupChat else message.showSenderName
            if (showSenderLabel) {
                val senderText = if (isMe) {
                    // bridge 对自己消息的 senderName 通常是「我」：优先真实群名片，其次 LiveProfile 昵称，最后「我」。
                    message.senderName
                        .takeIf { it.isNotBlank() && it != stringResource(R.string.chat_sender_me) }
                        ?: selfGroupName
                        ?: LiveProfile.peek()?.name?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.chat_sender_me)
                } else {
                    message.senderName
                }
                Row(
                    modifier = if (isMe) {
                        Modifier.padding(end = 4.dp, bottom = 2.dp)
                    } else {
                        Modifier.padding(start = 4.dp, bottom = 2.dp)
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (senderRole == GroupMemberRole.OWNER || senderRole == GroupMemberRole.ADMIN) {
                        SenderRoleBadgeMaterial(senderRole)
                    }
                    Text(
                        text = senderText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    // 机器人：昵称后机器头像标（官方同款位置）
                    if (message.isRobot) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Rounded.SmartToy,
                            contentDescription = stringResource(R.string.robot_badge),
                            modifier = Modifier.size(14.dp),
                            tint = colorScheme.primary,
                        )
                    }
                }
            }
            if (message.hasReply || message.replyToContent.isNotBlank() || message.replyToName.isNotBlank()) {
                ReplyQuoteMaterial(message, onClick = { onReplyQuoteClick(message) })
            }
            val bubbleContent: @Composable () -> Unit = {
                // 多选模式下不挂长按菜单（点击整行只用于选择），直接渲染气泡。
                if (selectionActive) {
                    ChatBubbleMaterial(
                        message = message,
                        position = group.position,
                        onFileClick = onFileClick,
                        downloadingFileMsgId = downloadingFileMsgId,
                        fileDownloadProgress = fileDownloadProgress,
                        onArkGroupNoticeClick = onArkGroupNoticeClick,
                    )
                } else {
                    BubbleActionMenuHost(
                        message = message,
                        canRecallOthers = canRecallOthers,
                        canAtSender = canGroupAtSender,
                        canAddToFavorite = canAddToFavorite,
                    ) {
                        ChatBubbleMaterial(
                            message = message,
                            position = group.position,
                            onFileClick = onFileClick,
                            downloadingFileMsgId = downloadingFileMsgId,
                            fileDownloadProgress = fileDownloadProgress,
                            onArkGroupNoticeClick = onArkGroupNoticeClick,
                        )
                    }
                }
            }
            if (isMe && (failed || (showPlusOne && !selectionActive))) {
                // 自己的气泡 +1 在左；发送失败时同位置显示红色感叹号替代 +1。
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (failed) {
                        SendFailedBadgeMaterial(onClick = onRetryFailed)
                    } else {
                        PlusOneCircleMaterial(plusOne = plusOne, onClick = { onPlusOne(message) })
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.widthIn(max = bubbleMaxWidth)) { bubbleContent() }
                }
            } else if (!isMe && showPlusOne && !selectionActive) {
                // 对方气泡 +1 在右。
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.widthIn(max = bubbleMaxWidth)) { bubbleContent() }
                    Spacer(Modifier.width(8.dp))
                    PlusOneCircleMaterial(plusOne = plusOne, onClick = { onPlusOne(message) })
                }
            } else {
                Box(modifier = Modifier.widthIn(max = bubbleMaxWidth)) { bubbleContent() }
            }
            if (group.isGroupEnd) {
                // 不再显示 +1 成功后的「+1」badge（按需求移除）。
                MessageMetaMaterial(message = message)
            }
        }
        }
        // 多选：对方的消息 checkbox 放整行最右侧，头像+气泡仍贴左。
        if (!isMe && selection?.active == true) {
            Spacer(Modifier.weight(1f))
            MaterialSelectionCheckbox(
                checked = message.chatRecordMsgId in selection.selectedIds,
                onToggle = { selection.onToggle(message) },
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
        if (isMe) {
            ChatAvatarSlotMaterial(
                message = message,
                group = group,
                trailing = true,
                canMention = isGroupChat && canGroupAtSender && !message.isMe,
                onAvatarClick = onAvatarClick,
            )
        }
    }
}

/** 发送失败徽标：位置与自己的 +1 圆钮一致（气泡左侧）。 */
@Composable
private fun SendFailedBadgeMaterial(onClick: (() -> Unit)? = null) {
    Surface(
        onClick = { onClick?.invoke() },
        modifier = Modifier.size(26.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.PriorityHigh,
                contentDescription = stringResource(R.string.chat_send_failed),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** 气泡右侧的「+1」圆钮（双击加一开关开启时显示）。 */
@Composable
private fun PlusOneCircleMaterial(plusOne: Boolean, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        // 双击 +1 圆钮才复读（单击不触发）。
        modifier = Modifier
            .size(26.dp)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onClick() })
            },
        shape = CircleShape,
        color = colorScheme.primaryContainer,
        contentColor = colorScheme.onPrimaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "+1",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun MaterialSelectionCheckbox(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Checkbox(
        checked = checked,
        onCheckedChange = { onToggle() },
        modifier = modifier,
    )
}

/** 头像只出现在分组最后一条；其余消息保留同宽占位，保证同组气泡左/右对齐。 */
@Composable
private fun ChatAvatarSlotMaterial(
    message: ChatMessage,
    group: ChatBubbleGroup,
    trailing: Boolean,
    canMention: Boolean = false,
    onAvatarClick: (ChatMessage) -> Unit = {},
) {
    val sidePadding = if (trailing) Modifier.padding(start = 8.dp) else Modifier.padding(end = 8.dp)
    if (group.isGroupEnd) {
        // 分组末尾的气泡下方还有时间 / 已读行，头像下移让底边对齐气泡底边。
        val hasMeta = message.isMe || message.timeLabel.isNotEmpty()
        // 系统消息/无发送者 uid 的消息不响应点击。
        val avatarClickable = message.type != ChatMessageType.SYSTEM && message.senderUid.isNotBlank()
        val dataLineKind = LocalChatDataLineKind.current
        val avatarModifier = sidePadding
            .padding(bottom = if (hasMeta) ChatAvatarMetaLift else 0.dp)
        val avatarClickModifier = if (avatarClickable) {
            Modifier.clickable { onAvatarClick(message) }
        } else {
            Modifier
        }
        // 头像长按：发送消息 / @ / 查看资料。
        ChatAvatarMenuHost(
            message = message,
            canMention = canMention,
            modifier = avatarModifier,
        ) {
        // 设备会话里对方（我的手机/电脑/平板）发来的消息：头像用固定设备图标，而不是首字渐变。
        if (dataLineKind != 0 && !message.isMe) {
            DataLineAvatar(
                kind = dataLineKind,
                modifier = avatarClickModifier,
                size = 36.dp,
            )
        } else {
            // 自己的消息：bridge 解析出的 senderAvatarPath 偶尔为空（发送瞬间/头像服务未就绪），
            // 用 LiveProfile 的真实头像兜底，避免闪「我」首字占位。
            val selfAvatarFallback = if (message.isMe && message.senderAvatarPath.isNullOrBlank()) {
                com.material3tim.data.repository.LiveProfile.peek()?.avatarPath
            } else {
                null
            }
            ChatAvatar(
                name = message.senderName,
                seed = message.senderSeed,
                size = 36.dp,
                avatarPath = message.senderAvatarPath ?: selfAvatarFallback,
                modifier = avatarClickModifier,
            )
        }
        }
    } else {
        Spacer(modifier = sidePadding.then(Modifier.size(36.dp)))
    }
}

/** 分组最后一条下方的时间（+1 本地反馈标记并排显示）。 */
@Composable
private fun MessageMetaMaterial(message: ChatMessage, plusOne: Boolean = false) {
    val colorScheme = MaterialTheme.colorScheme
    val timeLabel = message.timeLabel
    if (timeLabel.isEmpty() && !plusOne) return
    Row(
        modifier = Modifier.padding(
            top = 2.dp,
            end = if (message.isMe) 4.dp else 0.dp,
            start = if (message.isMe) 0.dp else 4.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (timeLabel.isNotEmpty()) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
        if (plusOne) {
            PlusOneTagMaterial()
        }
    }
}

/**
 * 「+1」本地反馈标记：只表示本次会话里自己成功 +1 过该消息（不落库），
 * 样式小巧，贴在时间/已读旁边，不影响气泡分组布局。
 */
@Composable
private fun PlusOneTagMaterial(modifier: Modifier = Modifier) {
    Text(
        text = "+1",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

@Composable
private fun ChatBubbleMaterial(
    message: ChatMessage,
    position: ChatBubblePosition,
    onFileClick: (ChatMessage) -> Unit = {},
    downloadingFileMsgId: Long = 0L,
    fileDownloadProgress: Int = -1,
    canRecallOthers: Boolean = false,
    onArkGroupNoticeClick: (ChatMessage) -> Unit = {},
) {
    val colorScheme = MaterialTheme.colorScheme
    val isMe = message.isMe
    val container = if (isMe) colorScheme.primary else colorScheme.surfaceContainerHighest
    val content = if (isMe) colorScheme.onPrimary else colorScheme.onSurface
    if (message.parts.isNotEmpty()) {
        // 多元素消息（文本+表情+图片混排）：按 parts 顺序渲染，避免只显示第一个元素丢图。
        MultiPartBubbleMaterial(message, container, content, position)
    } else when (message.type) {
        ChatMessageType.TEXT -> TextBubbleMaterial(message, container, content, position)
        ChatMessageType.IMAGE -> ImageBubbleMaterial(message, position)
        ChatMessageType.FILE -> FileBubbleMaterial(
            message = message,
            container = container,
            content = content,
            position = position,
            onClick = { onFileClick(message) },
            downloading = message.chatRecordMsgId != 0L &&
                message.chatRecordMsgId == downloadingFileMsgId,
            downloadProgress = fileDownloadProgress,
        )
        ChatMessageType.VOICE -> VoiceBubbleMaterial(message, container, content, position)
        ChatMessageType.CALL -> CallBubbleMaterial(message, container, content, position)
        ChatMessageType.SUPER_EMOJI -> SuperEmojiBubbleMaterial(message, container, content, position)
        ChatMessageType.SYS_FACE -> SystemFaceBubbleMaterial(message, container, content, position)
        ChatMessageType.RED_PACKET -> RedPacketBubbleMaterial(message, position)
        ChatMessageType.LINK -> LinkBubbleMaterial(message, container, content, position)
        ChatMessageType.CHAT_RECORD -> ChatRecordBubbleMaterial(message, container, content, position)
        ChatMessageType.VIDEO -> VideoBubbleMaterial(message, position)
        ChatMessageType.ARK -> ArkCardBubbleMaterial(
            message = message,
            container = container,
            content = content,
            position = position,
            onArkGroupNoticeClick = onArkGroupNoticeClick,
        )
        ChatMessageType.SYSTEM -> Unit
    }
}

@Composable
private fun RobotInlineKeyboardMaterial(
    rows: List<List<com.material3tim.data.model.RobotButtonItem>>,
    busy: Boolean,
    onClick: (com.material3tim.data.model.RobotButtonItem) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 14.dp).padding(bottom = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        rows.forEach { row ->
            val fullWidthRow = row.size == 1 || row.any { it.anchor != 0 }
            if (fullWidthRow) {
                row.forEach { button ->
                    RobotExpressiveButton(
                        button = button,
                        enabled = !busy,
                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                        onClick = { onClick(button) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        ButtonGroupDefaults.ConnectedSpaceBetween,
                    ),
                ) {
                    row.forEachIndexed { index, button ->
                        RobotExpressiveButton(
                            button = button,
                            enabled = !busy,
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                row.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            onClick = { onClick(button) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RobotExpressiveButton(
    button: com.material3tim.data.model.RobotButtonItem,
    enabled: Boolean,
    shapes: androidx.compose.material3.ToggleButtonShapes,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveToggleButton(
        checked = false,
        onCheckedChange = { checked -> if (checked) onClick() },
        shapes = shapes,
        modifier = modifier,
        enabled = enabled,
        colors = expressiveToggleButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Text(
            text = button.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun TextBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    Surface(
        shape = chatBubbleShape(position, message.isMe),
        color = container,
        contentColor = content,
    ) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val uriHandler = remember(context) { openLinkHandler(context) }
        val navigator = LocalNavigator.current
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        var robotButtonBusy by remember(message.id) { mutableStateOf(false) }
        fun runRobotButton(button: com.material3tim.data.model.RobotButtonItem) {
            if (robotButtonBusy) return
            robotButtonBusy = true
            scope.launch {
                val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        com.material3tim.data.source.AppDataSources.messageSource
                            ?.clickRobotButton(message.chatId, button) == true
                    }.getOrDefault(false)
                }
                robotButtonBusy = false
                if (!ok) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(com.material3tim.R.string.robot_button_failed),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalUriHandler provides uriHandler,
        ) {
            if (message.markdown.isNotBlank()) {
                // 机器人 Markdown：块级排版 + 内联命令按钮 + type 17 按钮排（显式 Column
                // 垂直排——Surface content 在部分版本是 Box 语义，直接平铺会重叠且不占高）。
                Column {
                    MarkdownText(
                        markdown = message.markdown,
                        colors = MarkdownColors(
                            link = if (message.isMe) content else MaterialTheme.colorScheme.primary,
                        codeText = content,
                        codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                        codeString = Color(0xFF4E9A51),
                        codeNumber = Color(0xFF0B8A8B),
                        codeComment = MaterialTheme.colorScheme.onSurfaceVariant,
                        quoteBar = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        divider = content.copy(alpha = 0.25f),
                        heading = content,
                    ),
                    bodyStyle = MaterialTheme.typography.bodyLarge.copy(color = content),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    onText = { text, style, modifier ->
                        Text(text = text, style = style, modifier = modifier)
                    },
                    onButton = { label, onInvoke ->
                        // bot Markdown 内联命令：只保留蓝色可点击文字，不再加浅色按钮底。
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable(onClick = onInvoke)
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                        )
                    },
                    onInlineCommand = inlineCmdSender(message),
                    onImage = { bitmap, widthDp, heightDp, _, localPathNow ->
                        if (bitmap != null) {
                            val localPath = localPathNow?.invoke()
                            androidx.compose.foundation.Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                // 宽度按尺寸标记、高度按图片实际比例自适应——尺寸标记的高
                                // 常与真实图片不符，定死高度 + Fit 会上下留大量空白。
                                modifier = Modifier
                                    .width(if (widthDp > 0) widthDp.dp else 200.dp)
                                    .aspectRatio(bitmap.width.toFloat() / bitmap.height)
                                    .clip(RoundedCornerShape(8.dp))
                                    // 点击进图片预览（localPath 点击时现算：下载完成的时机
                                    // 不定，remember(url) 会在下载前固化 null 导致点击无响应）。
                                    .clickable(enabled = localPath != null) {
                                        localPath?.let {
                                            navigator.push(
                                                Route.ChatImage(
                                                    imagePath = it,
                                                    chatId = message.chatId,
                                                    msgId = message.msgId,
                                                    elementId = 0L,
                                                ),
                                            )
                                        }
                                    },
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .width(if (widthDp > 0) widthDp.dp else 200.dp)
                                    .height(if (heightDp > 0) heightDp.dp else 120.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                    ),
                            )
                        }
                    },
                )
                // 内联键盘（type 17）：按服务端 rows 分行、行内均分撑满（官方键盘是
                // grid 等宽布局；服务端已按行分组，单按钮行天然独占整行），点击经内核
                // clickInlineKeyboardButton 执行 bot 命令。
                RobotInlineKeyboardMaterial(rows = message.robotButtons, busy = robotButtonBusy, onClick = ::runRobotButton)

                }
            } else {
                Text(
                    text = linkifyContent(
                        message.content,
                        if (message.isMe) content else MaterialTheme.colorScheme.primary,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
    }
}

/** 「文字 + QQ 小黄脸」行内气泡：表情用 InlineTextContent 与文字同样的行高显示。 */
@Composable
private fun InlinePartsBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
    uriHandler: androidx.compose.ui.platform.UriHandler,
    parts: List<ChatPart> = message.parts,
    facePlayToken: Int = 0,
) {
    val annotated = remember(parts) {
        buildAnnotatedString {
            parts.forEachIndexed { index, part ->
                when (part.kind) {
                    ChatPartKind.TEXT -> append(part.text)
                    ChatPartKind.IMAGE ->
                        if ((part.isSystemFace && part.imagePath != null) ||
                            part.isSuperEmoji
                        ) {
                            appendInlineContent(
                                id = "face_$index",
                                alternateText = part.faceDescription.ifBlank { "[表情]" },
                            )
                        } else {
                            append("[图片]")
                        }
                }
            }
        }
    }
    val inlineContent = remember(parts, facePlayToken) {
        parts.mapIndexedNotNull { index, part ->
            if (part.kind != ChatPartKind.IMAGE) return@mapIndexedNotNull null
            val content: (@Composable () -> Unit)? = when {
                part.isSystemFace && part.imagePath != null -> {
                    {
                        SystemFaceAnimation(
                            imagePath = part.imagePath,
                            serverId = part.faceServerId,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            playToken = facePlayToken,
                        )
                    }
                }
                part.isSuperEmoji -> {
                    {
                        SuperEmojiAnimation(
                            lottiePath = part.superEmojiLottiePath,
                            imagePath = part.superEmojiImagePath,
                            contentDescription = part.faceDescription,
                            fallbackText = "🙂",
                            modifier = Modifier.fillMaxSize(),
                            clickToPlay = true,
                            playToken = facePlayToken,
                        )
                    }
                }
                else -> null
            }
            if (content == null) {
                null
            } else {
                "face_$index" to InlineTextContent(
                    Placeholder(
                        width = 20.sp,
                        height = 20.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                    ),
                ) { content() }
            }
        }.toMap()
    }
    Surface(
        shape = chatBubbleShape(position, message.isMe),
        color = container,
        contentColor = content,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalUriHandler provides uriHandler,
        ) {
            Text(
                text = annotated,
                inlineContent = inlineContent,
                style = MaterialTheme.typography.bodyLarge,
                color = content,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            )
        }
    }
}

/**
 * 多元素消息气泡：外层沿用普通气泡形状/颜色，内部按 [ChatMessage.parts] 顺序竖排。
 * 文本走 linkifyContent（链接可点），图片宽 ≤200dp / 表情图约 110dp（无气泡底），无路径时显示占位。
 */
@Composable
private fun MultiPartBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    val navigator = LocalNavigator.current
    val colorScheme = MaterialTheme.colorScheme
    val imageLabel = stringResource(R.string.chat_image_message)
    val gradient = remember(colorScheme.secondaryContainer, colorScheme.tertiaryContainer) {
        Brush.linearGradient(listOf(colorScheme.secondaryContainer, colorScheme.tertiaryContainer))
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val uriHandler = remember(context) { openLinkHandler(context) }
    // 只有「文字 + 小黄脸」时走行内渲染：表情和文字同高，不单独占一行/放大。
    if (message.parts.none {
            it.kind == ChatPartKind.IMAGE && !it.isSystemFace && !it.isSuperEmoji
        }
    ) {
        InlinePartsBubbleMaterial(message, container, content, position, uriHandler)
        return
    }
    Surface(
        shape = chatBubbleShape(position, message.isMe),
        color = container,
        contentColor = content,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalUriHandler provides uriHandler,
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                message.parts.forEach { part ->
                    when (part.kind) {
                        ChatPartKind.TEXT -> Text(
                            text = linkifyContent(
                                part.text,
                                if (message.isMe) content else colorScheme.primary,
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = content,
                        )
                        ChatPartKind.IMAGE -> {
                            val emojiPart = part.emojiImage
                            val ratio = remember(
                                part.imagePath,
                                part.imageWidth,
                                part.imageHeight,
                            ) {
                                val raw = if (part.imageWidth > 0 && part.imageHeight > 0) {
                                    part.imageWidth.toFloat() / part.imageHeight
                                } else {
                                    1.4f
                                }
                                if (emojiPart) raw.coerceIn(0.5f, 2f) else raw.coerceIn(0.6f, 1.8f)
                            }
                            val imageModifier = if (emojiPart) {
                                Modifier.width(110.dp).aspectRatio(ratio)
                            } else {
                                Modifier.widthIn(max = 200.dp).aspectRatio(ratio)
                            }
                            Box(
                                modifier = imageModifier
                                    .clip(RoundedCornerShape(if (emojiPart) 6.dp else 10.dp))
                                    .then(
                                        if (emojiPart) {
                                            Modifier
                                        } else {
                                            Modifier.background(gradient)
                                        },
                                    )
                                    .clickable {
                                        part.imagePath?.let {
                                        navigator.push(
                                            Route.ChatImage(
                                                imagePath = it,
                                                chatId = message.chatId,
                                                msgId = message.msgId,
                                                elementId = part.elementId,
                                            ),
                                        )
                                    }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (part.imagePath != null) {
                                    AnimatedOrStaticImage(
                                        path = part.imagePath,
                                        contentDescription = imageLabel,
                                        contentScale = if (emojiPart) {
                                            ContentScale.Fit
                                        } else {
                                            ContentScale.Crop
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                        // 气泡内图片最大 200dp 宽：按显示尺寸解码，避免 960px 大图占用 GPU 纹理。
                                        maxDimension = if (emojiPart) 256 else 512,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Image,
                                        contentDescription = imageLabel,
                                        tint = if (emojiPart) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                                        },
                                        modifier = Modifier.size(if (emojiPart) 26.dp else 38.dp),
                                    )
                                    if (!emojiPart) {
                                        Text(
                                            text = part.text.ifBlank { imageLabel },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colorScheme.surface.copy(alpha = 0.72f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageBubbleMaterial(message: ChatMessage, position: ChatBubblePosition) {
    // 收藏表情 / 表情包图片：不套图片气泡，按表情尺寸小图渲染（TIM 里的「表情」形态）。
    if (message.isEmojiImage) {
        EmojiImageBubbleMaterial(message)
        return
    }
    val navigator = LocalNavigator.current
    val colorScheme = MaterialTheme.colorScheme
    val gradient = remember(colorScheme.secondaryContainer, colorScheme.tertiaryContainer) {
        Brush.linearGradient(listOf(colorScheme.secondaryContainer, colorScheme.tertiaryContainer))
    }
    val ratio = remember(message.imagePath, message.imageWidth, message.imageHeight) {
        when {
            message.imageWidth > 0 && message.imageHeight > 0 ->
                message.imageWidth.toFloat() / message.imageHeight
            else -> 1.4f
        }.coerceIn(0.6f, 1.8f)
    }
    Box(
        modifier = Modifier
            .width(220.dp)
            .height((220f / ratio).dp)
            .clip(chatBubbleShape(position, message.isMe))
            .background(gradient)
            .clickable {
                message.imagePath?.let {
                navigator.push(
                    Route.ChatImage(
                        imagePath = it,
                        chatId = message.chatId,
                        msgId = message.msgId,
                        elementId = message.elementId,
                    ),
                )
            }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (message.imagePath != null) {
            AnimatedOrStaticImage(
                path = message.imagePath,
                contentDescription = stringResource(R.string.chat_image_message),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                maxDimension = 512,
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = stringResource(R.string.chat_image_message),
                tint = colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                modifier = Modifier.size(38.dp),
            )
            Text(
                text = message.content,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colorScheme.surface.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

/** 表情图片：无气泡框、无背景，限制最大尺寸类似 TIM 的表情展示。 */
@Composable
private fun EmojiImageBubbleMaterial(message: ChatMessage) {
    val navigator = LocalNavigator.current
    val ratio = remember(message.imagePath, message.imageWidth, message.imageHeight) {
        when {
            message.imageWidth > 0 && message.imageHeight > 0 ->
                message.imageWidth.toFloat() / message.imageHeight
            else -> 1f
        }.coerceIn(0.5f, 2f)
    }
    val widthDp = 132f
    val heightDp = (widthDp / ratio).coerceIn(72f, 190f)
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(heightDp.dp)
            .clickable {
                message.imagePath?.let {
                navigator.push(
                    Route.ChatImage(
                        imagePath = it,
                        chatId = message.chatId,
                        msgId = message.msgId,
                        elementId = message.elementId,
                    ),
                )
            }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (message.imagePath != null) {
            AnimatedOrStaticImage(
                path = message.imagePath,
                contentDescription = stringResource(R.string.chat_image_message),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                maxDimension = 256,
            )
        } else {
            Text(
                text = message.content,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FileBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
    onClick: () -> Unit = {},
    downloading: Boolean = false,
    downloadProgress: Int = -1,
) {
    val colorScheme = MaterialTheme.colorScheme
    val iconBackground = if (message.isMe) {
        colorScheme.onPrimary.copy(alpha = 0.18f)
    } else {
        colorScheme.secondaryContainer
    }
    val iconTint = if (message.isMe) colorScheme.onPrimary else colorScheme.onSecondaryContainer
    // 已下载（本地文件存在）→ 打开图标；未下载/文件缺失 → 下载图标。
    val downloaded = !message.mediaPath.isNullOrBlank() && File(message.mediaPath).isFile
    Surface(
        onClick = onClick,
        shape = chatBubbleShape(position, message.isMe),
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBackground),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Description,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.widthIn(max = 190.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (message.fileSize.isNotEmpty()) {
                    Text(
                        text = message.fileSize,
                        style = MaterialTheme.typography.labelSmall,
                        color = content.copy(alpha = 0.72f),
                    )
                }
                if (downloading) {
                    Spacer(Modifier.height(6.dp))
                    // M3E 大波浪：文件下载进度条高度 8dp、幅度 4dp。
                    WavyProgressBar(
                        progress = if (downloadProgress >= 0) {
                            downloadProgress / 100f
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = content,
                        trackColor = content.copy(alpha = 0.24f),
                        amplitude = 4.dp,
                    )
                }
            }
            // 下载中隐藏右侧状态图标（进度条已表达状态）。
            if (!downloading) {
                Spacer(Modifier.width(10.dp))
                Icon(
                    imageVector = if (downloaded) {
                        Icons.AutoMirrored.Filled.OpenInNew
                    } else {
                        Icons.Filled.Download
                    },
                    contentDescription = null,
                    tint = content.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** QQ 系统小黄脸：与「文字+表情」混排完全一致的行内渲染（单独一个表情也同高）。 */
@Composable
private fun SystemFaceBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    var facePlayToken by remember(message.id) { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.clickable(
            indication = null,
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
        ) { facePlayToken += 1 },
    ) {
    val context = androidx.compose.ui.platform.LocalContext.current
    InlinePartsBubbleMaterial(
        message = message,
        container = container,
        content = content,
        position = position,
        uriHandler = remember(context) { openLinkHandler(context) },
        facePlayToken = facePlayToken,
        parts = listOf(
            ChatPart(
                kind = ChatPartKind.IMAGE,
                imagePath = message.imagePath,
                imageWidth = 1,
                imageHeight = 1,
                emojiImage = true,
                isSystemFace = true,
                faceServerId = message.faceServerId,
            ),
        ),
    )
    }

}

/** 超级表情：与混排完全一致的行内渲染（单独一个表情也同高）。 */
@Composable
private fun SuperEmojiBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    var facePlayToken by remember(message.id) { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.clickable(
            indication = null,
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
        ) { facePlayToken += 1 },
    ) {
    val context = androidx.compose.ui.platform.LocalContext.current
    InlinePartsBubbleMaterial(
        message = message,
        container = container,
        content = content,
        position = position,
        uriHandler = remember(context) { openLinkHandler(context) },
        facePlayToken = facePlayToken,
        parts = listOf(
            ChatPart(
                kind = ChatPartKind.IMAGE,
                imageWidth = 1,
                imageHeight = 1,
                emojiImage = true,
                isSuperEmoji = true,
                superEmojiLottiePath = message.superEmojiLottiePath,
                superEmojiImagePath = message.superEmojiImagePath,
                faceDescription = message.content,
            ),
        ),
    )
    }

}

/** 通话记录气泡：语音/视频通话图标 + TIM 原生文案（如「通话时长 01:23」「对方已取消」）。 */
@Composable
private fun CallBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    Surface(
        shape = chatBubbleShape(position, message.isMe),
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (message.callVideo) Icons.Filled.Videocam else Icons.Filled.Call,
                contentDescription = null,
                tint = content.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = message.content.ifBlank { if (message.callVideo) "视频通话" else "语音通话" },
                style = MaterialTheme.typography.bodyLarge,
                color = content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 语音条：播放圆钮 + 可拖动进度条 + 时长；点击播放/暂停（全局同一时间只播一条）。 */
@Composable
private fun VoiceBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    val context = LocalContext.current
    val playing = VoicePlaybackController.isPlaying(message.id)
    val unavailableText = stringResource(R.string.chat_voice_unavailable)
    val playFailedText = stringResource(R.string.chat_voice_play_failed)
    // 听筒/扬声器路由：状态来自宿主播放器，点击只切换路由、不触发气泡播放/暂停。
    val voiceSource = AppDataSources.voicePlaybackSource
    var speakerEnabled by remember { mutableStateOf(voiceSource?.isSpeakerEnabled() == true) }
    // 常驻进度条：未播放 0%，播放中实时进度，暂停后停在暂停位置。
    val progress = VoicePlaybackController.progressFor(message.id)
    Surface(
        onClick = {
            // 宿主播放是异步的：参数/文件问题同步返回 false；播放失败走回调 Toast。
            if (!VoicePlaybackController.toggle(message) {
                    Toast.makeText(context, playFailedText, Toast.LENGTH_SHORT).show()
                }
            ) {
                Toast.makeText(context, unavailableText, Toast.LENGTH_SHORT).show()
            }
        },
        modifier = Modifier.widthIn(min = 160.dp),
        shape = chatBubbleShape(position, message.isMe),
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (voiceSource != null) {
                Icon(
                    imageVector = if (speakerEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.Filled.Call,
                    contentDescription = stringResource(
                        if (speakerEnabled) R.string.chat_voice_speaker else R.string.chat_voice_earpiece,
                    ),
                    tint = content,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable {
                            val next = !speakerEnabled
                            val ok = runCatching { voiceSource.setSpeakerEnabled(next) }
                                .getOrDefault(false)
                            if (ok) speakerEnabled = next
                        },
                )
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(R.string.chat_voice),
                tint = content,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(8.dp))
            // 中间常驻进度条：可拖动 seek（命中高度 24dp，视觉 10dp 大波浪）。
            DraggableWavyProgressBar(
                progress = progress,
                onSeekFinished = { fraction -> VoicePlaybackController.seekTo(message, fraction) },
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp),
                color = content,
                trackColor = content.copy(alpha = 0.24f),
                amplitude = 4.dp,
                barHeight = 10.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.chat_voice_message, message.voiceSeconds),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

/**
 * 红包气泡：暖色卡片 + 真实祝福语/副标题/领取状态。
 * 有 bridge 数据（billNo + authkey）时可点击打开 TIM 原生领取；无数据保持旧样式且不可点。
 */
@Composable
private fun RedPacketBubbleMaterial(message: ChatMessage, position: ChatBubblePosition) {
    val context = LocalContext.current
    val canOpen = message.canOpenRedPacket()
    val grabbed = message.isRedPacketGrabbed()
    val subtitle = message.redPacketSubtitle
    // 旧样式（示例数据/无桥接字段）固定显示「红包」副标题，保持原视觉。
    val subtitleLine = when {
        subtitle.isNotBlank() -> subtitle
        !canOpen -> stringResource(R.string.chat_red_packet)
        else -> ""
    }
    val stateText = message.redPacketStateText
    val claimed = grabbed || stateText.contains("已")
    val statusRes = when {
        !canOpen -> R.string.chat_detail_red_packet_open
        claimed -> R.string.chat_red_packet_grabbed
        else -> R.string.chat_red_packet_open
    }
    // TIM 本地有更准确的状态文案（已领取/已领完/…）时直接显示它。
    val statusText = stateText.ifBlank { stringResource(statusRes) }
    Row(
        modifier = Modifier
            .widthIn(min = 210.dp)
            .clip(chatBubbleShape(position, message.isMe))
            .background(MaterialTheme.colorScheme.primary)
            .then(
                if (canOpen) {
                    Modifier.clickable {
                        val ok = runCatching {
                            val source = AppDataSources.messageSource
                            // 已领取/已领完：打开 TIM 红包详情页（redgiftDetail PayBridge）；
                            // 未领取：优先 TIM 自己的 GrabHbViewModel（含 hb_pre_grap 预领取），
                            // 和原生 AIO 点击路径一致；失败再退回手拼 PayBridge 参数。
                            if (claimed) {
                                source?.openRedPacket(
                                    chatId = message.chatId,
                                    billNo = message.redPacketBillNo,
                                    authkey = message.redPacketAuthkey,
                                    channel = message.redPacketChannel,
                                    senderUin = message.redPacketSenderUin,
                                    grabState = message.redPacketGrabState,
                                ) ?: false
                            } else {
                                (source?.openRedPacketMsg(message.chatId, message.chatRecordMsgId) ?: false) ||
                                    (source?.openRedPacket(
                                        chatId = message.chatId,
                                        billNo = message.redPacketBillNo,
                                        authkey = message.redPacketAuthkey,
                                        channel = message.redPacketChannel,
                                        senderUin = message.redPacketSenderUin,
                                        grabState = message.redPacketGrabState,
                                    ) ?: false)
                            }
                        }.getOrDefault(false)
                        if (!ok) {
                            Toast.makeText(
                                context,
                                R.string.feature_coming_soon,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Redeem,
            contentDescription = stringResource(R.string.chat_red_packet),
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(30.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = message.content.ifBlank { stringResource(R.string.chat_red_packet) },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitleLine.isNotEmpty()) {
                Text(
                    text = subtitleLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun LinkBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    Surface(
        shape = chatBubbleShape(position, message.isMe),
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Link,
                contentDescription = stringResource(R.string.chat_link_message),
                tint = content,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.widthIn(max = 200.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.chat_link_message),
                    style = MaterialTheme.typography.labelSmall,
                    color = content.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun TimeSeparatorMaterial(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun SystemMessageMaterial(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

/** 输入栏：+ / 关闭附件面板、圆角输入框、表情、空态麦克风 / 非空发送按钮。 */
@Suppress("DEPRECATION") // PlatformTextStyle(includeFontPadding=false)：TG 输入框同款
@Composable
private fun ChatInputBarMaterial(
    composer: ChatComposerState,
    imeDrag: ImeInsetDragController,
    allowImeDrag: Boolean = true,
    /** 麦克风隐藏进度（0=展开，1=收起）：屏幕按「键盘位」（IME/面板/拖动）逐帧
     *  计算，麦克风收展与键盘升降硬同步——不是独立定时动画。 */
    micHideFraction: () -> Float = { 0f },
    /** 面板预见性返回进度（0=就位，1=拖出）：附件面板打开时 × 按钮随手势形变回 +。 */
    panelBackProgress: () -> Float = { 0f },
    onSend: (String) -> Unit,
    onEmojiClick: () -> Unit,
    onAttachClick: () -> Unit,
    onInputFocused: () -> Unit,
    isGroup: Boolean = false,
    imeController: ChatImeController,
    keyboardHeight: State<Dp>,
    inputFocusRequester: FocusRequester? = null,
    onStartVoiceRecord: () -> Unit = {},
    /** 长按「粘贴」拦截：剪贴板含图片 → 图片进待发条；false = 默认文本粘贴。 */
    onClipboardImagePaste: () -> Boolean = { false },
    /** 拖放悬停：输入胶囊高亮提示「可放到这」。 */
    mediaDragHover: Boolean = false,
    /** IME commitContent（Gboard 剪贴板图片等）：仅新版 state 文本框支持，图片转待发条。 */
    onImeImageCommit: (Uri) -> Unit = {},
) {
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // @/面板打开时收键盘 + 清焦点（标准做法），其余 IME 逻辑交给 ChatImeController。
    val attachOpen = composer.panel == ChatPanel.Attach
    val emojiOpen = composer.panel == ChatPanel.Emoji
    // 输入框聚焦态：聚焦后语音按钮收进输入框左端（向左收起的动画）。
    var inputFocused by remember { mutableStateOf(false) }
    // 语音显隐：
    // - 面板（表情/附件）占据键盘位时一律隐藏——点开面板后键盘随即收起，没必要露出语音；
    // - 聚焦即隐藏，但「键盘已收起且文本为空」时恢复——发送后键盘被系统收起
    //   但焦点残留的坏状态，语音按钮不该一直藏着。
    // 麦克风收展与键盘位进度硬同步；聚焦且文本非空（发送后键盘被系统收起但焦点
    // 残留的坏状态）时强制保持隐藏。
    val micHide = if (inputFocused && composer.text.isNotEmpty()) 1f else micHideFraction()
    // 固定行高：按布局行数决定输入框高度（1/2/3/4 行各自固定），不随中英文字形高度变化。
    var lineCount by remember { mutableStateOf(1) }
    val submit: () -> Unit = {
        val text = composer.text.trim()
        if (text.isNotEmpty() || composer.pendingImages.isNotEmpty()) {
            onSend(text)
            composer.clearText()
            composer.closePanels()
        }
    }

    // bot 内联命令填入：聚焦并拉起 IME；已聚焦时 requestFocus 不触发 focus 事件，
    // 350ms 后键盘仍不在场则显式 requestShow 兜底。
    androidx.compose.runtime.LaunchedEffect(composer.pendingImeWake) {
        if (composer.pendingImeWake) {
            composer.consumePendingImeWake()
            inputFocusRequester?.let { req -> runCatching { req.requestFocus() } }
            kotlinx.coroutines.delay(350)
            if (!imeController.isImeVisibleNow()) {
                imeController.requestShow("inlineCmd")
            }
        }
    }

    // state 版文本框没有 onValueChange：观察文本变化做 @ 面板开合；刚唤起时收键盘
    // （避免 ModalBottomSheet Dialog 抢焦点时 IME 闪烁；只 hide 不清焦点会进入
    // 「focused 但 IME 已关」坏状态，之后点击输入框无 focus 变化就不会重新请求 IME）。
    LaunchedEffect(composer, isGroup) {
        snapshotFlow { composer.textFieldState.text.toString() }.collect { newText ->
            if (composer.onUserTextObserved(newText, isGroup)) {
                keyboardController?.hide()
                focusManager.clearFocus()
                imeController.hideIme("panel")
            }
        }
    }

    // 长按工具栏拦截：剪贴板含图片时「粘贴」= 图片进待发条（见 ImagePasteTextToolbar）。
    val platformTextToolbar = androidx.compose.ui.platform.LocalTextToolbar.current
    val imagePasteToolbar = androidx.compose.runtime.remember(platformTextToolbar, onClipboardImagePaste) {
        ImagePasteTextToolbar(platformTextToolbar, onClipboardImagePaste)
    }
    // 包裹根布局给文本框提供拦截后的工具栏（块内不重排缩进）。
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalTextToolbar provides imagePasteToolbar,
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 左右 12dp = 消息列表 contentPadding 的水平边距，和对方/自己头像到屏幕边缘的距离一致。
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            // 固定最小高度：空态占位符与有文本时输入框高度一致（多行时正常增高）。
            // 胶囊上垂直拖动 = 跟手拉起/收起键盘（按钮按压/文本框拖选先消费，不误触发）。
            modifier = Modifier
                .weight(1f)
                .imeDragGestures(
                    imeDrag,
                    imeVisible = { imeController.isImeVisibleNow() },
                    enabled = { allowImeDrag && composer.panel == ChatPanel.None },
                )
                // 多行每行增量 = 字体盒高（textStyle lineHeight=Unspecified 后 ≈18.75dp），见 textStyle 注释。
                .height(56.dp + ((lineCount.coerceIn(1, 4) - 1) * 18.75).dp),
            shape = RoundedCornerShape(28.dp),
            color = if (mediaDragHover) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
            contentColor = colorScheme.onSurface,
        ) {
            Row(
                // 圆角配合：水平内缩 (H-h)/2 = (56-46)/2 = 5dp，
                // 46dp 按钮的图标中心正好落在 28dp 圆角帽的圆心上（垂直方向由居中自动保证）。
                modifier = Modifier.padding(horizontal = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 语音按钮收进输入框左端：宽度随键盘位进度逐帧收放（键盘升到哪、
                // 麦克风收到哪；IME 弹出/收起、面板展开、拖动跟手全部同步），
                // 从右向左裁剪 = 原 shrinkTowards Start 的观感。
                Box(
                    modifier = Modifier
                        .width(46.dp * (1f - micHide))
                        .clipToBounds(),
                ) {
                    IconButton(
                        onClick = onStartVoiceRecord,
                        modifier = Modifier
                            .size(46.dp)
                            .alpha(1f - micHide),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.chat_voice),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                BasicTextField(
                    state = composer.textFieldState,
                    modifier = Modifier
                        .weight(1f)
                        // IME commitContent 通道（Gboard 剪贴板图片等）：图片转待发条并消费，
                        // 其余原样返回（commit 返回 false，行为与无接收器时一致）。
                        .contentReceiver(
                            ReceiveContentListener { content ->
                                val clipData = content.clipEntry.clipData
                                if (clipData != null &&
                                    clipData.description.hasMimeType("image/*")
                                ) {
                                    (0 until clipData.itemCount)
                                        .map { clipData.getItemAt(it).uri }
                                        .firstOrNull { it != null }
                                        ?.let(onImeImageCommit)
                                    null
                                } else {
                                    content
                                }
                            },
                        )
                        // start 9 + Row 内缩 5 = 14dp：无语音时文本距胶囊边 14dp；有语音时 5+46+9=60dp。
                        // 无语音时再 +2 → 16dp：与 M3 文本域标准内容边距一致，空态占位符不贴胶囊圆角。
                        .padding(
                            start = if (micHide < 0.5f) 9.dp else 11.dp,
                            end = 4.dp,
                            top = 10.dp,
                            bottom = 10.dp,
                        )
                        // 「已聚焦但键盘被系统收起」（系统 HIDE_*）时按下重新请求键盘。
                        // 必须挂在文本框上而不是整个胶囊：挂在胶囊上时表情按钮的按下
                        // 也会触发 requestShow，无 IME 时点表情会先闪一下键盘。
                        // 只在已聚焦时请求：未聚焦的按住（拖动/长按）不该在 down 就拉起
                        // 无聚焦键盘（IME 闪现的来源），普通 tap 走 tap→focus→show 阶梯。
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                            // 按下即【静默】聚焦：IME 服务的编辑器前提，但按住不弹键盘。
                            if (!inputFocused) {
                                imeController.requestFocusSilently {
                                    inputFocusRequester?.requestFocus()
                                }
                            }
                            // 等抬起：被拖动手势消费 = 已被接管（什么都不做）；
                            // 未消费的自然抬起 = 纯 tap → 显式拉起键盘。
                            var isTap = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) break
                                if (!change.pressed) {
                                    isTap = !change.isConsumed
                                    break
                                }
                                if (change.isConsumed) break
                            }
                            if (isTap && !imeController.isImeVisibleNow()) {
                                imeController.requestShow("tap")
                            }
                            }
                        }
                        .then(
                            if (inputFocusRequester != null) {
                                Modifier.focusRequester(inputFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                    .onFocusChanged { focusState ->
                        inputFocused = focusState.isFocused
                        if (focusState.isFocused) {
                            // 面板与键盘是同一个「键盘位」，二者互斥：点输入框 = 关面板、出键盘。
                            if (composer.isPanelOpen) composer.closePanels()
                            onInputFocused()
                            imeController.onInputFocusGained()
                        } else {
                            imeController.onInputFocusLost()
                        }
                    },
                    // Telegram 输入框同款配方（ChatActivityEnterView.java#8428-8436）：
                    // - lineHeight=Unspecified：行盒回归字体盒，光标只画行盒而非 24dp 全行高；
                    // - includeFontPadding=false：去掉 legacy win 度量（1.319em ≈ 21.1dp）垫高，
                    //   行盒收缩到 hhea 字体盒（1.172em ≈ 18.75dp @16sp）——Surface 多行
                    //   增量公式（18.75/行）与之配套。TG 另有自绘光标（固定高、行中心居中），
                    //   Compose 无公开 API，光标只能=行盒，行盒贴紧文本即为可达上限。
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = colorScheme.onSurface,
                        lineHeight = TextUnit.Unspecified,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    onTextLayout = { getResult ->
                        val layout = getResult()
                        if (layout != null) lineCount = layout.lineCount
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    onKeyboardAction = KeyboardActionHandler { submit() },
                    lineLimits = TextFieldLineLimits.MultiLine(
                        minHeightInLines = 1,
                        maxHeightInLines = 4,
                    ),
                    cursorBrush = SolidColor(colorScheme.primary),
                    decorator = TextFieldDecorator { innerTextField ->
                        // 官方 Box 模式：占位符与编辑器同锚 TopStart（CoreTextFieldRootBox
                        // 本身是 propagateMinConstraints 的 Box，裸发射两个子节点虽然今天
                        // 也重合，但依赖实现细节）。行盒样式与编辑器完全一致，占位符
                        // 逐像素落在真实文本的位置上。
                        Box(Modifier.fillMaxWidth()) {
                            if (composer.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.chat_input_hint),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        lineHeight = TextUnit.Unspecified,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                IconButton(
                    onClick = onEmojiClick,
                    modifier = Modifier.size(46.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEmotions,
                        contentDescription = stringResource(
                            if (emojiOpen) R.string.chat_input_close else R.string.chat_emoji,
                        ),
                        tint = if (emojiOpen) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        // 右侧大按钮（MD3E 形变）：圆（+）↔ 方形（附件面板展开，关闭）↔ 花瓣（有文本，发送）。
        // 形变从「上一个完整形态」出发：目标切换时 pair = (from, to)、progress 重放 0→1，
        // 双向都有连续形变（若把起点写死成 +，回到 + 时 pair 退化成恒等、会直接跳变）。
        val hasText = composer.text.isNotEmpty() || composer.pendingImages.isNotEmpty()
        // 预见性返回手势开始（progress > 0）即视为「面板关闭中」：图标目标提前切到
        // Add，手势开始时正常形变到 +；取消（progress 归 0）自动切回 Close 形变回 ×；
        // 提交关闭时目标无变化——不闪。点击行为仍按真实 attachOpen。
        val attachOpenForIcon = attachOpen && panelBackProgress() < 0.01f
        val iconTarget = when {
            attachOpenForIcon -> ComposerIconTarget.Close
            hasText -> ComposerIconTarget.Send
            else -> ComposerIconTarget.Add
        }
        var morphFrom by remember { mutableStateOf(ComposerIconTarget.Add) }
        var morphTo by remember { mutableStateOf(ComposerIconTarget.Add) }
        val morphProgress = remember { Animatable(1f) }
        val motionScheme = MaterialTheme.motionScheme
        LaunchedEffect(iconTarget) {
            if (iconTarget != morphTo) {
                morphFrom = morphTo
                morphTo = iconTarget
                morphProgress.snapTo(0f)
                morphProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = motionScheme.fastSpatialSpec(),
                )
            }
        }
        val morph = remember(morphFrom, morphTo) { Morph(morphFrom.polygon(), morphTo.polygon()) }
        val morphShape = remember(morph) { MorphShape(morph) { morphProgress.value } }
        FilledIconButton(
            onClick = when {
                attachOpen -> onAttachClick
                hasText -> submit
                else -> onAttachClick
            },
            modifier = Modifier.size(56.dp),
            shape = morphShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
            ),
        ) {
            // 三态形变图标：+ / × / 纸飞机（路径节点同构插值），与按钮形状共用同一条形变动画。
            MorphingComposerIcon(
                from = morphFrom,
                to = morphTo,
                progress = { morphProgress.value },
                contentDescription = stringResource(
                    when (iconTarget) {
                        ComposerIconTarget.Close -> R.string.chat_input_close
                        ComposerIconTarget.Send -> R.string.chat_send
                        ComposerIconTarget.Add -> R.string.chat_more_actions
                    },
                ),
                modifier = Modifier.size(28.dp),
            )
        }
    }
    }
}

/**
 * 聊天内容浮层的上圆角：设备屏幕曲率的一半（WindowInsetsCompat.getRoundedCorner），
 * 取不到屏幕圆角时回退 8dp；最低 8dp——全量曲率在这块屏上显得太夸张。
 */
@Composable
private fun rememberChatSheetTopCorner(): Shape {
    val view = LocalView.current
    val density = LocalDensity.current
    val radius = remember(view, density) {
        val px = runCatching {
            ViewCompat.getRootWindowInsets(view)
                ?.getRoundedCorner(RoundedCornerCompat.POSITION_TOP_LEFT)?.radius ?: 0
        }.getOrDefault(0)
        if (px <= 0) 8.dp else with(density) { (px / 2f).toDp() }
    }.coerceAtLeast(8.dp)
    return RoundedCornerShape(topStart = radius, topEnd = radius)
}

/** + / × / 纸飞机 的三态形变目标。 */
private enum class ComposerIconTarget { Add, Close, Send }

/** 形变目标对应的按钮形状：圆 / 四角圆角方形 / 胶囊（Pill）。 */
private fun ComposerIconTarget.polygon(): RoundedPolygon = when (this) {
    ComposerIconTarget.Add -> MaterialShapes.Circle
    ComposerIconTarget.Close -> MaterialShapes.Square
    ComposerIconTarget.Send -> MaterialShapes.Pill
}

// + 与 × 的路径节点本就同构（Google 为 AVD 形变设计：1 M + 12 L），
// 纸飞机沿轮廓补共线点对齐到相同节点数（视觉与标准 Send 图标一致），三者可按节点插值。
private val ComposerIconAddNodes = arrayOf(
    19f to 13f, 13f to 13f, 13f to 19f, 11f to 19f, 11f to 13f, 5f to 13f,
    5f to 11f, 11f to 11f, 11f to 5f, 13f to 5f, 13f to 11f, 19f to 11f,
)

private val ComposerIconCloseNodes = arrayOf(
    19f to 6.41f, 17.59f to 5f, 12f to 10.59f, 6.41f to 5f, 5f to 6.41f, 10.59f to 12f,
    5f to 17.59f, 6.41f to 19f, 12f to 13.41f, 17.59f to 19f, 19f to 17.59f, 13.41f to 12f,
)

private val ComposerIconSendNodes = arrayOf(
    2.01f to 21f, 12.505f to 16.5f, 23f to 12f, 12.505f to 7.5f, 2.01f to 3f, 2.005f to 6.5f,
    2f to 10f, 8.5f to 11f, 15f to 12f, 8.5f to 13f, 2f to 14f, 2.005f to 17.5f,
)

/**
 * 三态形变图标（+ ↔ × ↔ 纸飞机）：from → to 按节点线性插值，progress 0→1。
 * progress 在 draw 阶段读取，与按钮形状（[MorphShape]）共用同一条形变动画。
 */
@Composable
private fun MorphingComposerIcon(
    from: ComposerIconTarget,
    to: ComposerIconTarget,
    progress: () -> Float,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val color = LocalContentColor.current
    val fromNodes = when (from) {
        ComposerIconTarget.Add -> ComposerIconAddNodes
        ComposerIconTarget.Close -> ComposerIconCloseNodes
        ComposerIconTarget.Send -> ComposerIconSendNodes
    }
    val toNodes = when (to) {
        ComposerIconTarget.Add -> ComposerIconAddNodes
        ComposerIconTarget.Close -> ComposerIconCloseNodes
        ComposerIconTarget.Send -> ComposerIconSendNodes
    }
    Canvas(
        modifier = modifier.semantics { this.contentDescription = contentDescription },
    ) {
        val t = progress()
        // 图标 viewport 24×24 → 控件实际尺寸。
        val scale = size.width / 24f
        // + ↔ × 是同一字形旋转 45°：用旋转代替节点插值（预见性返回的惯例动效，
        // 跟手更自然）；其余配对（纸飞机）保持节点插值不变。
        val isRotationPair =
            ((from == ComposerIconTarget.Add || from == ComposerIconTarget.Close) &&
                (to == ComposerIconTarget.Add || to == ComposerIconTarget.Close))
        if (isRotationPair) {
            val rotation = when {
                from == ComposerIconTarget.Add && to == ComposerIconTarget.Close -> 45f * t
                from == ComposerIconTarget.Close && to == ComposerIconTarget.Add -> 45f * (1f - t)
                from == ComposerIconTarget.Close -> 45f
                else -> 0f
            }
            val addPath = Path()
            ComposerIconAddNodes.forEachIndexed { index, (x, y) ->
                if (index == 0) addPath.moveTo(x * scale, y * scale) else addPath.lineTo(x * scale, y * scale)
            }
            addPath.close()
            rotate(degrees = rotation, pivot = Offset(size.width / 2f, size.height / 2f)) {
                drawPath(addPath, color)
            }
            return@Canvas
        }
        val path = Path()
        val start = fromNodes.first()
        val end = toNodes.first()
        path.moveTo(
            (start.first + (end.first - start.first) * t) * scale,
            (start.second + (end.second - start.second) * t) * scale,
        )
        for (index in 1 until fromNodes.size) {
            val a = fromNodes[index]
            val b = toNodes[index]
            path.lineTo(
                (a.first + (b.first - a.first) * t) * scale,
                (a.second + (b.second - a.second) * t) * scale,
            )
        }
        path.close()
        drawPath(path, color)
    }
}

/**
 * Morph 渐变形状：progress 0..1 在两个 [androidx.graphics.shapes.RoundedPolygon] 间插值。
 * progress 在 outline 创建阶段读取，由动画驱动逐帧刷新。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private class MorphShape(
    private val morph: Morph,
    private val progress: () -> Float,
) : Shape {
    private val matrix = Matrix()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = morph.toPath(progress().coerceIn(0f, 1f))
        // Morph 输出为 0..1 归一化路径：缩放到控件尺寸并对齐中心（同 material3 toShape 的做法）。
        matrix.reset()
        matrix.scale(x = size.width, y = size.height)
        path.transform(matrix)
        path.translate(size.center - path.getBounds().center)
        return Outline.Generic(path)
    }
}

@Composable
private fun ChatRecordBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    val navigator = LocalNavigator.current
    // 共用点击逻辑：读取当前页 parent/root、打日志并构造 Route（聊天页 parent/root=0）。
    val onRecordClick = onChatRecordBubbleClick(message) { route -> openPanePage(navigator, route) }
    val count = message.chatRecordCount.coerceAtLeast(message.chatRecordSummary.size)
    Surface(
        shape = chatBubbleShape(position, message.isMe),
        color = container,
        contentColor = content,
        modifier = Modifier
            .widthIn(max = 252.dp)
            .clickable(onClick = onRecordClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = message.chatRecordTitle.ifBlank { stringResource(R.string.chat_record_title) },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            message.chatRecordSummary.take(4).forEach { line ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = stringResource(R.string.chat_record_view, count),
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.6f),
                maxLines = 1,
            )
        }
    }
}

/**
 * ARK 卡片气泡（小程序 / 结构化消息 / 分享卡片）：
 * 预览图 + 来源/标签行 + 标题 + 描述 + 页脚（prompt + 箭头）；点击跳转 arkJumpUrl。
 * 所有 ARK 字段都为空时退回普通文本气泡。
 */
@Composable
private fun ArkCardBubbleMaterial(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
    onArkGroupNoticeClick: (ChatMessage) -> Unit = {},
) {
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val hasCardContent = message.arkSource.isNotBlank() ||
        message.arkTitle.isNotBlank() ||
        message.arkDesc.isNotBlank() ||
        message.arkTag.isNotBlank() ||
        message.arkPrompt.isNotBlank() ||
        message.arkJumpUrl.isNotBlank() ||
        !message.arkPreviewPath.isNullOrBlank()
    if (!hasCardContent) {
        TextBubbleMaterial(message, container, content, position)
        return
    }
    val previewBitmap = rememberLocalImage(message.arkPreviewPath, maxDimension = 720)
    val jumpUrl = message.arkJumpUrl
    val clickable = message.arkGroupNotice || jumpUrl.isNotBlank()
    Surface(
        modifier = Modifier
            .widthIn(max = 280.dp)
            .then(
                if (clickable) {
                    Modifier.clickable {
                        if (message.arkGroupNotice) {
                            // 群公告 ARK 卡片：进入本群群公告页，不按外部链接打开。
                            onArkGroupNoticeClick(message)
                        } else {
                            com.material3tim.ui.util.ExternalLink.open(context, jumpUrl)
                        }
                    }
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(16.dp),
        // 与普通气泡同色：自己=primary/onPrimary，别人=surfaceContainerHighest/onSurface。
        color = container,
        contentColor = content,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 预览图（有本地缓存才显示，不占位空白）
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = message.arkTitle.ifBlank { null },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                )
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // 来源 + 右上角标签
                if (message.arkSource.isNotBlank() || message.arkTag.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = message.arkSource,
                            style = MaterialTheme.typography.labelMedium,
                            color = content.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (message.arkTag.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = message.arkTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = content.copy(alpha = 0.9f),
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(content.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (message.arkTitle.isNotBlank()) {
                    Text(
                        text = message.arkTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (message.arkDesc.isNotBlank()) {
                    Text(
                        text = message.arkDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = content.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // 页脚：prompt（与 source 重复时用 source/app 短名）+ 箭头
                val footer = when {
                    message.arkPrompt.isNotBlank() &&
                        message.arkPrompt != message.arkSource -> message.arkPrompt
                    message.arkSource.isNotBlank() -> message.arkSource
                    else -> message.arkApp
                }
                if (footer.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = footer,
                            style = MaterialTheme.typography.labelSmall,
                            color = content.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = content.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 视频气泡点击统一分支（M3E / Miuix 共用，行为与原先一致）：
 * 1) 本地 videoPath 是可读文件 → 本地播放；
 * 2) 无本地文件但 msgId/elementId 可查询内核 → 进播放页由 videoPlayUrl 拉在线 URL；
 * 3) 两者都没有 → Toast「视频暂无法播放」。
 */
internal fun openVideoMessage(
    context: Context,
    message: ChatMessage,
    thumbnailPath: String,
    onOpenPlayer: (Route.ChatVideo) -> Unit,
) {
    val localPath = message.videoPath
    val localPlayable = !localPath.isNullOrBlank() &&
        runCatching { File(localPath).isFile }.getOrDefault(false)
    // 记录页消息用 chatRecordMsgId 查内核；聊天页普通视频退回 msgId。
    val queryMsgId = message.chatRecordMsgId.takeIf { it != 0L } ?: message.msgId
    when {
        localPlayable -> onOpenPlayer(
            Route.ChatVideo(
                videoPath = localPath.orEmpty(),
                thumbnailPath = thumbnailPath,
                chatId = message.chatId,
                msgId = queryMsgId,
                elementId = message.elementId,
                videoWidth = message.imageWidth,
                videoHeight = message.imageHeight,
            ),
        )
        queryMsgId != 0L && message.elementId != 0L -> onOpenPlayer(
            Route.ChatVideo(
                videoPath = "",
                thumbnailPath = message.videoThumbPath.orEmpty(),
                chatId = message.chatId,
                msgId = queryMsgId,
                elementId = message.elementId,
                videoWidth = message.imageWidth,
                videoHeight = message.imageHeight,
            ),
        )
        else -> Toast.makeText(
            context,
            R.string.chat_video_cannot_play,
            Toast.LENGTH_SHORT,
        ).show()
    }
}

@Composable
private fun VideoBubbleMaterial(message: ChatMessage, position: ChatBubblePosition) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    // 视频宽高由 bridge 放在 imageWidth/imageHeight 上；无元数据时退回 16:9。
    val width = message.imageWidth
    val height = message.imageHeight
    val ratio = when {
        width > 0 && height > 0 -> width.toFloat() / height
        else -> 16f / 9f
    }.coerceIn(0.6f, 2.4f)
    val hasMetadata = message.videoSeconds > 0 ||
        width > 0 ||
        height > 0 ||
        message.fileSize.isNotBlank()
    // 缩略图兜底：videoThumbPath 缺失时从本地 videoPath 抽首帧（异步、缓存）。
    val thumbPath = rememberVideoThumbnailPath(message)
    val bitmap = rememberLocalImage(thumbPath, maxDimension = 512)
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val placeholderContent = MaterialTheme.colorScheme.onSurfaceVariant
    // 点击统一走共享分支（本地播放 / 在线 URL / 无法播放 Toast）。
    val onVideoClick: () -> Unit = {
        openVideoMessage(
            context = context,
            message = message,
            thumbnailPath = thumbPath.orEmpty(),
        ) { route -> openPanePage(navigator, route) }
    }
    Box(
        modifier = Modifier
            .width(if (hasMetadata) 220.dp else 120.dp)
            .height(
                if (hasMetadata) {
                    (220f / ratio).dp.coerceAtMost(300.dp)
                } else {
                    80.dp
                },
            )
            .clip(chatBubbleShape(position, message.isMe))
            .background(if (bitmap != null) Color.Black else placeholderColor)
            .clickable(onClick = onVideoClick),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.chat_video_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // 播放图标：有缩略图时叠在图上（黑底白图标），无缩略图时作为占位主体。
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(if (hasMetadata) 46.dp else 32.dp)
                    .clip(CircleShape)
                    .background(
                        if (bitmap != null) {
                            Color.Black.copy(alpha = 0.45f)
                        } else {
                            placeholderContent.copy(alpha = 0.16f)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.chat_video_title),
                    tint = if (bitmap != null) Color.White else placeholderContent,
                    modifier = Modifier.size(if (hasMetadata) 28.dp else 20.dp),
                )
            }
            if (!hasMetadata) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.chat_video_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = placeholderContent,
                )
            }
        }
        if (message.videoSeconds > 0) {
            Text(
                text = formatVideoDuration(message.videoSeconds),
                style = MaterialTheme.typography.labelSmall,
                color = if (bitmap != null) Color.White else placeholderContent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
            )
        }
        if (bitmap == null && hasMetadata && message.fileSize.isNotBlank()) {
            Text(
                text = message.fileSize,
                style = MaterialTheme.typography.labelSmall,
                color = placeholderContent,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            )
        }
    }
}

/** 引用预览（气泡上方）。 */
@Composable
private fun ReplyQuoteMaterial(message: ChatMessage, onClick: () -> Unit = {}) {
    val colorScheme = MaterialTheme.colorScheme
    val name = message.replyToName.ifBlank { "对方" }
    val content = message.replyToContent.ifBlank { "[消息]" }
    Row(
        modifier = Modifier
            .widthIn(max = 284.dp)
            .padding(bottom = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .background(colorScheme.surfaceContainerHigh)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .heightIn(min = 28.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colorScheme.primary),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = "回复 $name",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = content,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 输入栏上方的「正在回复」条。 */
@Composable
private fun ReplyComposerBarMaterial(target: ChatMessage, onClear: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colorScheme.surfaceContainerHigh)
            .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "回复 ${target.senderName}",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = target.content.ifBlank { "[消息]" },
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onClear) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 长按菜单动作处理：复制/引用/删除/转发/+1 由页面实现，未识别动作保留兜底提示。 */
private fun handleMessageMenuActionMaterial(
    context: android.content.Context,
    action: MessageMenuAction,
    message: ChatMessage,
    onReply: (ChatMessage) -> Unit,
    onDelete: (ChatMessage) -> Unit,
    onRecall: (ChatMessage) -> Unit = {},
    onMultiSelect: (ChatMessage) -> Unit = {},
    onForward: (ChatMessage) -> Unit = {},
    onPlusOne: (ChatMessage) -> Unit = {},
) {
    when (action) {
        MessageMenuAction.COPY -> {
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
            clipboard.setPrimaryClip(
                android.content.ClipData.newPlainText("Material3Tim", message.content),
            )
            android.widget.Toast.makeText(context, "已复制", android.widget.Toast.LENGTH_SHORT).show()
        }
        MessageMenuAction.REPLY -> onReply(message)
        MessageMenuAction.RECALL -> onRecall(message)
        MessageMenuAction.DELETE -> onDelete(message)
        MessageMenuAction.MULTI_SELECT -> onMultiSelect(message)
        MessageMenuAction.FORWARD -> onForward(message)
        MessageMenuAction.PLUS_ONE -> onPlusOne(message)
        // at对方在 LocalMessageMenuAction provider 中单独处理（需聚焦输入框 + 弹键盘）。
        MessageMenuAction.AT_SENDER -> Unit
        MessageMenuAction.ADD_TO_FAVORITE -> Unit
    }
}


/** 首次打开聊天且无缓存时的轻量骨架预览：转场期间避免列表空白。 */
@Composable
private fun ChatPreviewSkeletonMaterial(isMe: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
    ) {
        Box(
            modifier = Modifier
                .width(if (isMe) 200.dp else 240.dp)
                .height(if (isMe) 40.dp else 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
    }
}

/** 聊天页右下角浮动按钮层：向上箭头（@我 + 事件消息，逐条向更早跳）/ 回到最底部。 */
@Composable
private fun ChatFloatingActionsMaterial(
    bottomButtonVisible: Boolean,
    jumpVisible: Boolean,
    newMessageCount: Int,
    bottomOffsetPx: Int,
    bottomInsetPx: () -> Int,
    onJumpEvent: () -> Unit,
    onBackToBottom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 到屏幕右边缘 / 输入栏上边缘使用同一间距。
    val margin = 20.dp
    val fabSize = 40.dp
    val gap = 16.dp
    val density = LocalDensity.current
    val marginPx = with(density) { margin.roundToPx() }
    // 回到底部按钮出现时，向上箭头平滑上移一个「FAB + 间距」，而不是整列布局瞬移。
    val jumpOffset by animateDpAsState(
        targetValue = if (bottomButtonVisible) -(fabSize + gap) else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>(),
        label = "jumpFabOffset",
    )
    Box(
        modifier = modifier
            .padding(end = margin)
            .offset {
                // 底部 = 输入栏高度 + 「键盘位」占位 max(ime, 面板, nav)（三态互换连续，永不叠加）。
                IntOffset(0, -(bottomOffsetPx + bottomInsetPx() + marginPx))
            }
            .size(width = fabSize, height = fabSize * 2 + gap),
        contentAlignment = Alignment.BottomEnd,
    ) {
        AnimatedVisibility(
            visible = bottomButtonVisible,
            modifier = Modifier.align(Alignment.BottomEnd),
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
        ) {
            Box {
                ChatFabMaterial(onClick = onBackToBottom) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.chat_back_to_bottom),
                        modifier = Modifier.size(24.dp),
                    )
                }
                if (newMessageCount > 0) {
                    Badge(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 6.dp, y = (-4).dp),
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ) {
                        Text(
                            text = if (newMessageCount > 99) "99+" else newMessageCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = jumpVisible,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(y = jumpOffset),
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
        ) {
            ChatFabMaterial(onClick = onJumpEvent) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.chat_jump_to_event),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** 聊天页浮动按钮：无阴影版本（阴影会被出现/消失动画的 layer 裁断，统一不用阴影）。 */
@Composable
private fun ChatFabMaterial(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun SenderRoleBadgeMaterial(role: GroupMemberRole) {
    val owner = role == GroupMemberRole.OWNER
    val container = if (owner) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val content = if (owner) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(5.dp),
    ) {
        Text(
            text = stringResource(if (owner) R.string.chat_role_owner else R.string.chat_role_admin),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}
