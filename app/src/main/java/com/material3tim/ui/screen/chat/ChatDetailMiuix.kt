package com.material3tim.ui.screen.chat

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import com.material3tim.ui.component.rememberCachedLocalImage
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.State
import android.util.Log
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.shadow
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
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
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
import androidx.compose.foundation.content.ReceiveContentListener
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.runtime.Composable
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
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
import com.material3tim.ui.theme.LocalShowTopAppBar
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.ui.navigation3.LocalNavigator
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
import com.material3tim.ui.component.MiuixProgressBar
import com.material3tim.ui.component.DraggableMiuixProgressBar
import com.material3tim.ui.component.VoicePlaybackController
import com.material3tim.ui.theme.LocalEnableBlur
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import com.material3tim.ui.component.miuix.glass.GlassMenuHost
import com.material3tim.ui.component.miuix.glass.GlassMenuState
import com.material3tim.ui.component.miuix.glass.LocalGlassMenu
import com.material3tim.ui.component.miuix.glass.rememberPageBackdrop
import com.material3tim.ui.component.miuix.hyper.HyperTopAppBar
import com.material3tim.ui.component.miuix.glass.GlassMenuEntry
import com.material3tim.ui.component.miuix.hyper.HyperTopBarIconButton
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Mic
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Phone
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Promotions
import top.yukonga.miuix.kmp.icon.symbol.Send
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 聊天详情页（Miuix 风格）。
 *
 * 与 Material 版本结构一致：Miuix Scaffold + HyperTopAppBar（玻璃顶栏，标题 + 副标题），
 * 底部锚定的反向消息列表（时间分隔 / 系统消息 / 六种气泡，分组圆角与 Material 版一致），
 * 输入栏 + 上方表情面板 / 下方附件面板（加号面板不加额外背景容器）；输入法弹出时整体上移。
 */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun ChatDetailMiuix(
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
    val enableBlur = LocalEnableBlur.current
    // Phase 2b：页面级 Glass 采样 backdrop（关闭模糊/无 runtime shader 时为 null → 纯色回退）。
    val backdrop = rememberPageBackdrop(enableBlur)
    // 输入区叠层的独立采样源（只记录消息列表），见 ChatComposerPanel。
    val composerBackdrop = rememberPageBackdrop(enableBlur)
    // 页面内容层长按菜单宿主状态：host 在 NavDisplay 子树内，返回手势优先关菜单。
    val glassMenu = remember { GlassMenuState() }
    // 聊天页顶栏始终是钉住的小标题（不展开大标题），scrollBehavior 只用于玻璃栏的滚动态样式。
    val scrollBehavior = MiuixScrollBehavior()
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
    val backToBottomSpring = top.yukonga.miuix.kmp.anim.folmeSpring<Float>(damping = 1f, response = 0.35f)
    val autoFollow = rememberChatAutoFollow(
        chatId = chat.id,
        listState = listState,
        messages = messages,
        isChatPageTop = isChatPageTop,
        followSpec = top.yukonga.miuix.kmp.anim.folmeSpring<Float>(damping = 1f, response = 0.35f),
    )
    // 群聊里自己消息上方也要显示昵称：优先群成员列表里的「我」的群名片。
    val selfGroupName = remember(atMembers) {
        atMembers.firstOrNull { it.isMe }?.name?.takeIf { it.isNotBlank() }
    }
    val hasEmojiSource = remember { AppDataSources.emojiSource != null }
    // 右下角浮动按钮（@我 / 回到最底部）：输入栏 + 面板整体高度（用于让按钮贴输入栏上方）。
    var composerBarHeightPx by remember { mutableIntStateOf(0) }
    // 拖放悬停：拖影进入页面时输入框高亮（「可放到这」状态）。
    var mediaDragHover by remember { mutableStateOf(false) }
    // 实测玻璃顶栏高度：PullToRefresh 的 header 必须画在顶栏下方，否则会被顶栏/内容背景覆盖。
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    // 引用条高度：显示时浮动按钮整体上移，避免挡住引用内容。
    var replyBarHeightPx by remember { mutableIntStateOf(0) }
    // 表情/附件面板高度：面板像键盘一样把整块内容向上顶，而不是压缩列表高度。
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
    // 首次进入滚到底部的标记按 chatId 持久化；LazyListState 由 ChatScrollStateStore 复用，
    // 页面返回时位置天然保持，无需 index/offset 恢复。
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
            // 面板切换期间不学习：键盘收起动画的下落帧会被误记成稳态。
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
    // 预见性返回进行中：面板槽高已随手势收缩，占位只认它（同 M3E：冻结快照
    // 是给面板↔键盘互换用的，手势是把面板送走）。
    // 面板预见性返回进度（0=就位，1=完全拖出）：手势逐帧 snap（跟手）；
    // ChatComposerPanel 用它驱动面板槽高（复用键盘位机制），occupant/麦克风同步跟随。
    val panelBackProgress = remember { Animatable(0f) }
    val occupantPx: () -> Int = {
        val ime = if (panelBackProgress.value > 0f) 0 else imeInsetPx()
        maxOf(ime, panelHeightPx, navBottomPx)
    }
    // 打开面板前记录键盘是否展开：关闭面板时若之前是展开状态则恢复键盘，否则保持收起不动 IME。
    var imeWasVisibleBeforePanel by remember { mutableStateOf(false) }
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
    // 面板预见性返回进度（0=就位，1=完全拖出）：面板内容下移+淡出；输入栏一起下移
    //（Miuix 按钮无 morph 结构，不接图标形变）。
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
    // @ 成员 Sheet：普通 BackHandler。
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
    // @ 成员选择底部 Sheet：自带 overlay，不占聊天页布局。
    LaunchedEffect(atSheetVisible) {
        // 面板打开且成员为空：按需强制加载群成员（带 loading 态，避免空列表）。
        if (atSheetVisible && atMembers.isEmpty() && !atMembersLoading) {
            onAtMembersRequested()
        }
    }
    ChatAtSheetMiuix(
        visible = atSheetVisible,
        members = atMembers,
        onDismiss = onAtDismiss,
        onConfirm = onAtConfirm,
        loading = atMembersLoading,
        failed = atMembersFailed,
        onRetry = onAtMembersRequested,
    )

    // 气泡/表情/附件长按菜单：LocalGlassMenu 下发给页面内触发方；host 放在页面 Box 末尾，
    // 位于 NavDisplay 内容层（返回处理器注册在页面处理器之后 → 返回先关菜单再退出页面）。
    CompositionLocalProvider(LocalGlassMenu provides glassMenu) {
    Box(modifier = Modifier
        .fillMaxSize()
        // 拖放目标挂页面根：厂商框架要求拖入区有接收者才放行跨应用拖拽。
        .then(chatMediaDropModifier(onExternalContent) { mediaDragHover = it })) {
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
            handleMessageMenuAction(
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
    CompositionLocalProvider(
        LocalPageBackdrop provides backdrop,
        LocalChatComposerBackdrop provides composerBackdrop,
    ) {
    Scaffold(
        topBar = {
            // 聊天页与 M3E 对齐：顶栏始终是钉住的小标题（expandable = false），
            // 不存在「大标题展开到下方」的形态，也不随消息列表滚动展开/收起。
            if (selectionMode) {
                // 多选态：标题「已选 N 条」+ 退出多选 + 转发（交互/计数/全选语义保持不变）。
                HyperTopAppBar(
                    title = "已选 ${selectedMessageIds.size} 条",
                    scrollBehavior = scrollBehavior,
                    backdrop = backdrop,
                    expandable = false,
                    modifier = Modifier.onSizeChanged { topBarHeightPx = it.height },
                    isContentScrolled = listState.canScrollBackward,
                    navigationIcon = {
                        HyperTopBarIconButton(
                            onClick = onExitSelection,
                            contentDescription = "退出多选",
                            icon = MiuixIcons.Symbol.Close1.toImageVector(),
                        )
                    },
                    actions = {
                        var forwardMenuVisible by remember { mutableStateOf(false) }
                        val forwardAnchor = rememberGlassPopupAnchor()
                        Box {
                            // 中心点 1dp 锚点：菜单从「转发」按钮中心展开/收缩。
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(1.dp)
                                    .glassPopupAnchor(
                                        anchor = forwardAnchor,
                                        cornerRadius = 24.dp,
                                        floating = true,
                                    ),
                            )
                            TextButton(
                                text = "转发",
                                onClick = {
                                    if (selectedMessageIds.isNotEmpty()) {
                                        forwardMenuVisible = true
                                    }
                                },
                                enabled = selectedMessageIds.isNotEmpty(),
                            )
                            if (forwardMenuVisible) {
                                ForwardMenuMiuix(
                                    anchor = forwardAnchor,
                                    onDismiss = { forwardMenuVisible = false },
                                    onSelect = { merged ->
                                        forwardMenuVisible = false
                                        onForwardSelected(merged)
                                    },
                                )
                            }
                        }
                    },
                )
            } else {
                // 顶栏头像 overlay 需要对返回按钮做真实几何测量，才能保证头像/标题
                // 与返回按钮在同一垂直中心（不同 ROM/Glass 模式下顶栏高度并不等于 64dp）。
                var topBarTopRoot by remember { mutableFloatStateOf(0f) }
                var topBarLeftRoot by remember { mutableFloatStateOf(0f) }
                var backButtonLeftRoot by remember { mutableFloatStateOf(0f) }
                var backButtonRightRoot by remember { mutableFloatStateOf(0f) }
                var backButtonTopRoot by remember { mutableFloatStateOf(0f) }
                var backButtonHeightPx by remember { mutableFloatStateOf(0f) }
                var actionsLeftRoot by remember { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        topBarTopRoot = coords.positionInRoot().y
                        topBarLeftRoot = coords.positionInRoot().x
                    },
                ) {
                    HyperTopAppBar(
                        // 头像开启时标题由下方 overlay 绘制（标题仍居中、头像贴在标题左侧）；
                        // 关闭时保持 Miuix 原生标题渲染。
                        title = if (showTopBarAvatar) "" else chat.name,
                        subtitle = if (showTopBarAvatar) "" else chatSubtitle(chat).orEmpty(),
                        scrollBehavior = scrollBehavior,
                        backdrop = backdrop,
                        expandable = false,
                    modifier = Modifier.onSizeChanged { topBarHeightPx = it.height },
                        isContentScrolled = listState.canScrollBackward,
                        navigationIcon = {
                            Box(
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    backButtonTopRoot = coords.positionInRoot().y
                                    backButtonLeftRoot = coords.positionInRoot().x
                                    backButtonRightRoot = coords.positionInRoot().x + coords.size.width
                                    backButtonHeightPx = coords.size.height.toFloat()
                                },
                            ) {
                                HyperTopBarIconButton(
                                    onClick = onBack,
                                    contentDescription = stringResource(R.string.chat_detail_back),
                                    icon = MiuixIcons.Symbol.Back.toImageVector(),
                                )
                            }
                        },
                        actions = {
                            Box(
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    actionsLeftRoot = coords.positionInRoot().x
                                },
                            ) {
                                if (!chat.isGroup) {
                                    HyperTopBarIconButton(
                                        onClick = comingSoon,
                                        contentDescription = stringResource(R.string.contact_audio_call),
                                        icon = MiuixIcons.Symbol.Phone.toImageVector(),
                                    )
                                }
                                HyperTopBarIconButton(
                                    onClick = onOpenInfo,
                                    contentDescription = stringResource(R.string.chat_more_actions),
                                    icon = MiuixIcons.Symbol.More.toImageVector(),
                                )
                            }
                        },
                    )
                    if (showTopBarAvatar && LocalShowTopAppBar.current) {
                        ChatTopBarTitleWithAvatarMiuix(
                            chat = chat,
                            subtitle = chatSubtitle(chat).orEmpty(),
                            topBarTopRoot = topBarTopRoot,
                            topBarLeftRoot = topBarLeftRoot,
                            backButtonLeftRoot = backButtonLeftRoot,
                            backButtonRightRoot = backButtonRightRoot,
                            backButtonTopRoot = backButtonTopRoot,
                            backButtonHeightPx = backButtonHeightPx,
                            actionsLeftRoot = actionsLeftRoot,
                        )
                    }
                }
            }
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        // 内容容器只保留 start/end/bottom inset：top 交给消息列表 contentPadding，
        // 让列表视口延伸到 Glass 顶栏下方——否则内容永远被压在栏下，玻璃只能采到 surface 色。
        val contentStartPadding = innerPadding.calculateStartPadding(layoutDirection)
        val contentEndPadding = innerPadding.calculateEndPadding(layoutDirection)
        val contentBottomPadding = innerPadding.calculateBottomPadding()
        val contentTopPadding = innerPadding.calculateTopPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                // 采样层要早于 inset/padding：记录不透明底 + 页面内容（不含玻璃顶栏自身；
                // 输入栏/面板是普通不透明内容，保留在采样层里，玻璃菜单叠加时几何位置才正确）。
                .then(
                    if (backdrop != null) {
                        Modifier
                            .layerBackdrop(backdrop)
                            .background(colorScheme.surface)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // 只吃 start/end/bottom inset；top 由消息列表 contentPadding 承担（内容可滚到顶栏下方）。
                    .padding(
                        start = contentStartPadding,
                        end = contentEndPadding,
                        bottom = contentBottomPadding,
                    )
                    // 键盘/面板的「键盘位」位移全部由列表自己的 offset（= occupantPx）承担，
                    // Column 不再有 ime offset——输入区也不再被动接收 window inset 的 ime。
                ) {
                // 下拉加载更早消息：Miuix 的 PullToRefresh（与消息列表页/KSU 超级用户列表一致的样式）。
                val pullToRefreshState = rememberPullToRefreshState()
                val loadOlderTexts = listOf(
                    stringResource(R.string.chat_load_older_pulling),
                    stringResource(R.string.chat_load_older_release),
                    stringResource(R.string.chat_load_older_loading),
                    stringResource(R.string.chat_load_older_complete),
                )
                // 列表区域：只记录消息列表（surface 底 + 内容）到独立的 composerBackdrop，
                // 供输入区模糊带采样。不能复用页面 backdrop——页面采样层在 Scaffold 内容树里，
                // 会连带记录输入区自身，模糊带就变成「模糊自己」等于没有效果。
                // 叠层式的输入区必须浮在列表之上而不是与列表并列占位：
                // 所以列表和输入区放在同一个 Box 里，列表 fillMaxSize 铺满，输入区叠在底部。
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // 列表视口底 = 占位 - nav：冷态视口铺满到屏幕底（消息从手势条
                        // 区域滚过、被压暗带罩出渐变）；键盘态 = 老公式 kbd-nav；面板态 = slot-nav。
                        .offset { IntOffset(0, -(occupantPx() - navBottomPx)) }
                        .then(
                            if (composerBackdrop != null) {
                                Modifier
                                    .layerBackdrop(composerBackdrop)
                                    .background(colorScheme.surface)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    PullToRefresh(
                        isRefreshing = isLoadingOlder,
                        pullToRefreshState = pullToRefreshState,
                        onRefresh = {
                            if (!latestLoadingForRefresh.value) {
                                pendingOlderAnchorId =
                                    listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String
                                pendingOlderOffset = listState.firstVisibleItemScrollOffset
                                pendingOlderCount = latestMessagesForRefresh.value.size
                                onLoadOlder()
                            }
                        },
                        refreshTexts = loadOlderTexts,
                        // 下拉指示器放到顶栏下方（内容可穿过顶栏滚动）。
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = (
                                if (topBarHeightPx > 0) {
                                    with(androidx.compose.ui.platform.LocalDensity.current) {
                                        topBarHeightPx.toDp()
                                    }
                                } else {
                                    contentTopPadding
                                }
                                ) + 22.dp,
                            bottom = 10.dp,
                        ),
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                // 键盘联动（必须在 overScrollVertical 之外：pre 消费由
                                // 最外层祖先先执行，放里面一帧都拿不到）：
                                // 到底继续下拉 → 跟手拉起键盘；键盘在场向上滚 → 顺势收起。
                                // 面板占位时禁用（面板与键盘互斥，手势不得抢位）。
                                .imeOverscrollPull(
                                    imeDragController,
                                    imeVisible = { imeController.isImeVisibleNow() },
                                    canScrollForward = { canScrollForward },
                                    enabled = { composer.panel == ChatPanel.None },
                                )
                                        .scrollEndHaptic()
                                .overScrollVertical(),
                            // 首帧消息不被顶栏遮住；滚动时消息从顶栏下方穿过（玻璃顶栏可采样到内容）。
                            // 顶栏是覆盖式 HyperTopAppBar，必须用实测高度而不是 Scaffold innerPadding：
                            // Miuix 的 innerPadding.top 在覆盖式顶栏下不可靠（会偏小，首条消息钻到顶栏下）。
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = (
                                    if (topBarHeightPx > 0) {
                                        with(androidx.compose.ui.platform.LocalDensity.current) {
                                            topBarHeightPx.toDp()
                                        }
                                    } else {
                                        contentTopPadding
                                    }
                                    ) + 10.dp,
                                // 底部留白 = 输入栏 + 导航栏 + 间距（恒定值）：视口底在屏幕底
                                //（冷态）/占位-导航栏（键盘/面板），三态下最后一条消息
                                // 与输入栏顶恒距 10dp。
                                bottom = 10.dp + navigationBarBottom + with(LocalDensity.current) { composerBarHeightPx.toDp() },
                            ),
                            overscrollEffect = null,
                        ) {
                            if (groupedMessages.isEmpty() && !initialMessagesLoaded) {
                                items(count = 3, key = { "chat_preview_skeleton_$it" }) { index ->
                                    ChatPreviewSkeletonMiuix(isMe = index % 2 == 1)
                                }
                            }
                            items(groupedMessages, key = { it.message.id }, contentType = { it.message.type }) { item ->
                                SwipeToReplyRow(
                                    messageId = item.message.id,
                                    onReply = { onReplyRequest(item.message) },
                                    enabled = !selectionMode,
                                ) {
                                    ChatMessageItemMiuix(
                                        item = item,
                                        onReplyQuoteClick = { source ->
                                            replyJumpReturnMessageId = source.id
                                            onReplyQuoteClick(source)
                                        },
                                        plusOneMessageIds = plusOneMessageIds,
                                        failedMessageIds = failedMessageIds,
                                onRetryFailedMessage = onRetryFailedMessage,
                                senderRole = item.message.groupRoleOf(memberRoles),
                                    showPlusOne = showPlusOne,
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
            }
        }
        // 输入区叠层（页面级）：压暗带 + 回复条 + 输入栏 + 面板。
        // 底部占位层贴屏幕底（面板完全不接收 ime insets）；输入区底部 = max(ime, 面板高, 安全区)。
        ChatComposerPanel(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = contentStartPadding, end = contentEndPadding),
            replyTarget = replyTarget,
            onContentHeightChanged = { composerBarHeightPx = it },
            onPanelHeightChanged = { panelHeightPx = it },
        // 预见性返回：面板内容下移+淡出；输入栏随面板一起下移。
        panelBackProgress = { panelBackProgress.value },
            imeInsetPx = imeInsetPx,
                        bandColor = MiuixTheme.colorScheme.surface,
                        reply = { target ->
                            AnimatedReplyBar(target = target) { t ->
                                ReplyComposerBarMiuix(target = t, onClear = onClearReply)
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
                            ChatInputBarMiuix(
                                imeDrag = imeDragController,
                                composer = composer,
                                onSend = onSend,
                                onEmojiClick = { onTogglePanel(ChatPanel.Emoji) },
                                onAttachClick = { onTogglePanel(ChatPanel.Attach) },
                                onInputFocused = onInputFocused,
                                isGroup = chat.isGroup,
                                imeController = imeController,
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
                            // 表情/附件面板：输入栏下方的“键盘位”面板。
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AnimatedVisibility(
                                    visible = composer.panel == ChatPanel.Emoji,
                                    // 面板层不接收 ime insets（新架构），动画不会与键盘跳变打架。
                                    enter = expandVertically(
                                        animationSpec = folmeSpring<IntSize>(damping = 1f, response = 0.35f),
                                        expandFrom = Alignment.Bottom,
                                    ) + fadeIn(animationSpec = tween(200)),
                                    exit = shrinkVertically(
                                        animationSpec = folmeSpring<IntSize>(damping = 1f, response = 0.35f),
                                        shrinkTowards = Alignment.Bottom,
                                    ) + fadeOut(animationSpec = tween(200)),
                                ) {
                                    ChatEmojiPanelMiuix(
                                        composer = composer,
                                        onSendCustomEmoji = onSendCustomEmoji,
                                        onSendStickerPackEmoji = onSendStickerPackEmoji,
                                        // 与点击 Unicode emoji 一致：表情文字插入输入框，发送时按普通文本发出。
                                        onSendSuperEmoji = { item -> composer.appendEmoji("[超级:${item.desc}]") },
                                        onSendSystemFace = { item -> composer.appendEmoji("[${item.desc}]") },
                                        // 面板高度 = 打开瞬间的快照（= 输入框所在键盘顶，面板顶与输入框严丝合缝）；
            // 快照 0（冷开）回退 280dp 下限。
            imeHeight = with(composerDensity) { panelImeSnapshotPx.toDp() },
                                    )
                                }
                                // 附件面板：输入栏下方就地展开（不加额外背景容器，直接铺在页面背景上）。
                                AnimatedVisibility(
                                    visible = composer.panel == ChatPanel.Attach,
                                    // 开合同表情面板（folmeSpring，与回复条同款弹簧）。
                                    enter = expandVertically(
                                        animationSpec = folmeSpring<IntSize>(damping = 1f, response = 0.35f),
                                        expandFrom = Alignment.Bottom,
                                    ) + fadeIn(animationSpec = tween(200)),
                                    exit = shrinkVertically(
                                        animationSpec = folmeSpring<IntSize>(damping = 1f, response = 0.35f),
                                        shrinkTowards = Alignment.Bottom,
                                    ) + fadeOut(animationSpec = tween(200)),
                                ) {
                                    ChatAttachPanelMiuix(
                                        onAction = { action ->
                                            composer.closePanels()
                                            onAttachAction(action)
                                        },
                                        onCameraAction = { isVideo ->
                                            composer.closePanels()
                                            onCameraAction(isVideo)
                                        },
                                        // 与表情面板同一快照：面板高度 = 打开瞬间键盘位。
                                        imeHeight = with(composerDensity) { panelImeSnapshotPx.toDp() },
                                    )
                                }
                            }
                        },
        )
        ChatFloatingActionsMiuix(
            // 只按状态抑制：不要用 System.currentTimeMillis() 在组合里做判断，
            // 否则“最近自己消息”窗口过去后没有状态变化触发重组，按钮会一直不出现。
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
                        // 从引用跳转过来的 B：按钮先回到跳转起点 A（即发消息的引用上下文）。
                        listState.animateScrollToItem(returnIndex)
                    } else {
                        // 统一走聊天页自己的到底动画：避免 animateScrollToItem 的预定位导致闪一下。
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
    // 长按菜单宿主：页面内容层最后渲染（不被顶栏/输入栏裁剪，返回优先级在页面处理器之后）。
    GlassMenuHost(glassMenu)
    }
    }
}

@Composable
internal fun ChatMessageItemMiuix(
    item: GroupedChatMessage,
    onReplyQuoteClick: (ChatMessage) -> Unit = {},
    plusOneMessageIds: Set<Long> = emptySet(),
    failedMessageIds: Set<String> = emptySet(),
    onRetryFailedMessage: (ChatMessage) -> Unit = {},
    showPlusOne: Boolean = false,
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
            TimeSeparatorMiuix(separator)
        }
        if (message.type == ChatMessageType.SYSTEM) {
            SystemMessageMiuix(message.content)
        } else {
            MessageRowMiuix(
                message = message,
                group = item.group,
                onReplyQuoteClick = onReplyQuoteClick,
                plusOne = message.chatRecordMsgId in plusOneMessageIds,
                failed = message.id in failedMessageIds ||
                    message.sendState == com.material3tim.data.model.ChatSendState.FAILED,
                onRetryFailed = if (message.id in failedMessageIds ||
                    message.sendState == com.material3tim.data.model.ChatSendState.FAILED
                ) {
                    { onRetryFailedMessage(message) }
                } else {
                    null
                },
                showPlusOne = showPlusOne,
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
private fun MessageRowMiuix(
    message: ChatMessage,
    group: ChatBubbleGroup,
    onReplyQuoteClick: (ChatMessage) -> Unit = {},
    plusOne: Boolean = false,
    failed: Boolean = false,
    onRetryFailed: (() -> Unit)? = null,
    showPlusOne: Boolean = false,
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
            ChatAvatarSlotMiuix(
                message = message,
                group = group,
                trailing = false,
                canMention = isGroupChat && canGroupAtSender && !message.isMe,
                onAvatarClick = onAvatarClick,
            )
        }
        // 多选：自己的消息 checkbox 放整行最左侧，气泡仍贴右（用 weight 占位推开）。
        if (isMe && selection?.active == true) {
            MiuixSelectionCheckbox(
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
                        SenderRoleBadgeMiuix(senderRole)
                    }
                    Text(
                        text = senderText,
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    // 机器人：昵称后机器头像标（与 M3E 同款位置；Miuix 用 compose Image + vector painter）
                    if (message.isRobot) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.graphics.vector.rememberVectorPainter(
                                androidx.compose.material.icons.Icons.Rounded.SmartToy,
                            ),
                            contentDescription = stringResource(R.string.robot_badge),
                            modifier = Modifier.size(14.dp),
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(colorScheme.primary),
                        )
                    }
                }
            }
            if (message.hasReply || message.replyToContent.isNotBlank() || message.replyToName.isNotBlank()) {
                ReplyQuoteMiuix(message, onClick = { onReplyQuoteClick(message) })
            }
            val bubbleContentMiuix: @Composable () -> Unit = {
                if (selectionActive) {
                    ChatBubbleMiuix(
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
                        ChatBubbleMiuix(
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
                        SendFailedBadgeMiuix(onClick = onRetryFailed)
                    } else {
                        PlusOneCircleMiuix(plusOne = plusOne, onClick = { onPlusOne(message) })
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.widthIn(max = bubbleMaxWidth)) { bubbleContentMiuix() }
                }
            } else if (!isMe && showPlusOne && !selectionActive) {
                // 对方气泡 +1 在右。
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.widthIn(max = bubbleMaxWidth)) { bubbleContentMiuix() }
                    Spacer(Modifier.width(8.dp))
                    PlusOneCircleMiuix(plusOne = plusOne, onClick = { onPlusOne(message) })
                }
            } else {
                Box(modifier = Modifier.widthIn(max = bubbleMaxWidth)) { bubbleContentMiuix() }
            }
            if (group.isGroupEnd) {
                // 不再显示 +1 成功后的「+1」badge（按需求移除）。
                MessageMetaMiuix(message = message)
            }
        }
        }
        // 多选：对方的消息 checkbox 放整行最右侧，头像+气泡仍贴左。
        if (!isMe && selection?.active == true) {
            Spacer(Modifier.weight(1f))
            MiuixSelectionCheckbox(
                checked = message.chatRecordMsgId in selection.selectedIds,
                onToggle = { selection.onToggle(message) },
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
        if (isMe) {
            ChatAvatarSlotMiuix(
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
private fun SendFailedBadgeMiuix(onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(colorScheme.errorContainer)
            .clickable(enabled = onClick != null) { onClick?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        MiuixText(
            text = "!",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onErrorContainer,
        )
    }
}

/** 气泡右侧的「+1」圆钮（双击加一开关开启时显示，Miuix 官方 Surface 样式）。 */
@Composable
private fun PlusOneCircleMiuix(plusOne: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(colorScheme.primaryContainer)
            // 双击 +1 圆钮才复读（单击不触发）。
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onClick() })
            },
        contentAlignment = Alignment.Center,
    ) {
        MiuixText(
            text = "+1",
            fontSize = 11.sp,
            color = colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun MiuixSelectionCheckbox(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    top.yukonga.miuix.kmp.basic.Checkbox(
        state = if (checked) {
            androidx.compose.ui.state.ToggleableState.On
        } else {
            androidx.compose.ui.state.ToggleableState.Off
        },
        onClick = onToggle,
        modifier = modifier,
    )
}

/** 头像只出现在分组最后一条；其余消息保留同宽占位，保证同组气泡左/右对齐。 */
@Composable
private fun ChatAvatarSlotMiuix(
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
private fun MessageMetaMiuix(message: ChatMessage, plusOne: Boolean = false) {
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
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
            )
        }
        if (plusOne) {
            PlusOneTagMiuix()
        }
    }
}

/**
 * 「+1」本地反馈标记：只表示本次会话里自己成功 +1 过该消息（不落库），
 * 样式小巧，贴在时间/已读旁边，不影响气泡分组布局。
 */
@Composable
private fun PlusOneTagMiuix(modifier: Modifier = Modifier) {
    Text(
        text = "+1",
        fontSize = 11.sp,
        color = colorScheme.onPrimaryContainer,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(colorScheme.primaryContainer)
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

@Composable
private fun ChatBubbleMiuix(
    message: ChatMessage,
    position: ChatBubblePosition,
    onFileClick: (ChatMessage) -> Unit = {},
    downloadingFileMsgId: Long = 0L,
    fileDownloadProgress: Int = -1,
    onArkGroupNoticeClick: (ChatMessage) -> Unit = {},
) {
    val isMe = message.isMe
    val container = if (isMe) colorScheme.primary else colorScheme.surfaceContainerHigh
    val content = if (isMe) colorScheme.onPrimary else colorScheme.onSurface
    if (message.parts.isNotEmpty()) {
        // 多元素消息（文本+表情+图片混排）：按 parts 顺序渲染，避免只显示第一个元素丢图。
        MultiPartBubbleMiuix(message, container, content, position)
    } else when (message.type) {
        ChatMessageType.TEXT -> TextBubbleMiuix(message, container, content, position)
        ChatMessageType.IMAGE -> ImageBubbleMiuix(message, position)
        ChatMessageType.FILE -> FileBubbleMiuix(
            message = message,
            container = container,
            content = content,
            position = position,
            onClick = { onFileClick(message) },
            downloading = message.chatRecordMsgId != 0L &&
                message.chatRecordMsgId == downloadingFileMsgId,
            downloadProgress = fileDownloadProgress,
        )
        ChatMessageType.VOICE -> VoiceBubbleMiuix(message, container, content, position)
        ChatMessageType.CALL -> CallBubbleMiuix(message, container, content, position)
        ChatMessageType.SUPER_EMOJI -> SuperEmojiBubbleMiuix(message, container, content, position)
        ChatMessageType.SYS_FACE -> SystemFaceBubbleMiuix(message, container, content, position)
        ChatMessageType.RED_PACKET -> RedPacketBubbleMiuix(message, position)
        ChatMessageType.LINK -> LinkBubbleMiuix(message, container, content, position)
        ChatMessageType.CHAT_RECORD -> ChatRecordBubbleMiuix(message, container, content, position)
        ChatMessageType.VIDEO -> VideoBubbleMiuix(message, position)
        ChatMessageType.ARK -> ArkCardBubbleMiuix(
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
private fun RobotInlineKeyboardMiuix(
    rows: List<List<com.material3tim.data.model.RobotButtonItem>>,
    busy: Boolean,
    onClick: (com.material3tim.data.model.RobotButtonItem) -> Unit,
) {
    Column(
        modifier = Modifier.padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        rows.forEach { row ->
            if (row.size == 1 || row.any { it.anchor != 0 }) {
                row.forEach { button ->
                    RobotButtonMiuix(
                        button = button,
                        enabled = !busy,
                        onClick = { onClick(button) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { button ->
                        RobotButtonMiuix(
                            button = button,
                            enabled = !busy,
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
private fun RobotButtonMiuix(
    button: com.material3tim.data.model.RobotButtonItem,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colorScheme.primary.copy(alpha = 0.10f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 7.dp),
    ) {
        Text(
            text = button.label,
            fontSize = 13.sp,
            color = colorScheme.primary,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TextBubbleMiuix(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    Box(
        modifier = Modifier
            .clip(ChatMiuixBubbleShape)
            .background(container)
            .padding(horizontal = 14.dp, vertical = 9.dp),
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
                // 机器人 Markdown：块级排版 + 内联命令按钮 + type 17 按钮排（Column 垂直排，
                // Box 语义会让 MarkdownText 与按钮排重叠且不占布局高度）。
                Column {
                    MarkdownText(
                        markdown = message.markdown,
                        colors = MarkdownColors(
                            // 自己气泡背景是 primary，链接再用 primary 会看不见：改用内容色。
                            link = if (message.isMe) content else colorScheme.primary,
                            codeText = content,
                            codeBackground = colorScheme.surface,
                            codeString = Color(0xFF4E9A51),
                            codeNumber = Color(0xFF0B8A8B),
                            codeComment = colorScheme.onSurfaceVariantSummary,
                            quoteBar = colorScheme.primary.copy(alpha = 0.45f),
                            divider = content.copy(alpha = 0.25f),
                            heading = content,
                        ),
                        bodyStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 15.sp,
                            color = content,
                        ),
                        onText = { text, style, modifier ->
                            Text(text = text, style = style, modifier = modifier)
                        },
                        onButton = { label, onInvoke ->
                            // bot Markdown 内联命令：只保留蓝色可点击文字，不再加浅色按钮底。
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                color = colorScheme.primary,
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
                                    // 宽度按尺寸标记、高度按图片实际比例（标记高与真实图片
                                    // 不符时定死高度会上下留白）。
                                    modifier = Modifier
                                        .width(if (widthDp > 0) widthDp.dp else 200.dp)
                                        .aspectRatio(bitmap.width.toFloat() / bitmap.height)
                                        .clip(RoundedCornerShape(8.dp))
                                        // 点击进图片预览（localPath 点击时现算）。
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
                                        .background(colorScheme.surface.copy(alpha = 0.6f)),
                                )
                            }
                        },
                    )
                    // 内联键盘（type 17）：按服务端 rows 分行、行内均分撑满（官方键盘
                    // grid 等宽；单按钮行天然独占整行），点击经内核回传执行 bot 命令。
                RobotInlineKeyboardMiuix(rows = message.robotButtons, busy = robotButtonBusy, onClick = ::runRobotButton)

                }
            } else {
                Text(
                    // 自己气泡背景是 primary，链接再用 primary 会看不见：改用内容色 + 下划线。
                    text = linkifyContent(
                        message.content,
                        if (message.isMe) content else colorScheme.primary,
                    ),
                    fontSize = 15.sp,
                    color = content,
                )
            }
        }
    }
}

/** 「文字 + QQ 小黄脸」行内气泡（Miuix）：InlineTextContent 与文字同高。 */
@Composable
private fun InlinePartsBubbleMiuix(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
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
    Row(
        modifier = Modifier
            .clip(ChatMiuixBubbleShape)
            .background(container)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        androidx.compose.material3.Text(
            text = annotated,
            inlineContent = inlineContent,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = content,
        )
    }
}

/**
 * 多元素消息气泡（Miuix）：外层沿用气泡形状/背景，内部按 [ChatMessage.parts] 顺序竖排。
 * 文本可点链接，图片宽 ≤200dp / 表情图约 110dp（无气泡底），无路径时显示占位。
 */
@Composable
private fun MultiPartBubbleMiuix(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    val navigator = LocalNavigator.current
    val imageLabel = stringResource(R.string.chat_image_message)
    // 只有「文字 + 小黄脸」时走行内渲染：表情和文字同高。
    if (message.parts.none {
            it.kind == ChatPartKind.IMAGE && !it.isSystemFace && !it.isSuperEmoji
        }
    ) {
        InlinePartsBubbleMiuix(message, container, content, position)
        return
    }
    val secondaryContainer = colorScheme.secondaryContainer
    val tertiaryContainer = colorScheme.tertiaryContainer
    val gradient = remember(secondaryContainer, tertiaryContainer) {
        Brush.linearGradient(listOf(secondaryContainer, tertiaryContainer))
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val uriHandler = remember(context) { openLinkHandler(context) }
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalUriHandler provides uriHandler,
    ) {
        Column(
            modifier = Modifier
                .clip(ChatMiuixBubbleShape)
                .background(container)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            message.parts.forEach { part ->
                when (part.kind) {
                    ChatPartKind.TEXT -> Text(
                        text = linkifyContent(
                            part.text,
                            if (message.isMe) content else colorScheme.primary,
                        ),
                        fontSize = 15.sp,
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
                                                                        )
                            } else {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Image.toImageVector(),
                                    contentDescription = imageLabel,
                                    tint = if (emojiPart) {
                                        colorScheme.onSurfaceVariantSummary
                                    } else {
                                        colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                                    },
                                    modifier = Modifier.size(if (emojiPart) 26.dp else 38.dp),
                                )
                                if (!emojiPart) {
                                    Text(
                                        text = part.text.ifBlank { imageLabel },
                                        fontSize = 12.sp,
                                        color = colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                colorScheme.surface.copy(alpha = 0.72f),
                                            )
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

@Composable
private fun ImageBubbleMiuix(message: ChatMessage, position: ChatBubblePosition) {
    // 收藏表情 / 表情包图片：不套图片气泡，按表情尺寸小图渲染（TIM 里的「表情」形态）。
    if (message.isEmojiImage) {
        EmojiImageBubbleMiuix(message)
        return
    }
    val navigator = LocalNavigator.current
    val secondaryContainer = colorScheme.secondaryContainer
    val tertiaryContainer = colorScheme.tertiaryContainer
    val gradient = remember(secondaryContainer, tertiaryContainer) {
        Brush.linearGradient(listOf(secondaryContainer, tertiaryContainer))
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
            .clip(ChatMiuixBubbleShape)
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
                imageVector = MiuixIcons.Symbol.Image.toImageVector(),
                contentDescription = stringResource(R.string.chat_image_message),
                tint = colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                modifier = Modifier.size(38.dp),
            )
            Text(
                text = message.content,
                fontSize = 12.sp,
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
private fun EmojiImageBubbleMiuix(message: ChatMessage) {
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
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun FileBubbleMiuix(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
    onClick: () -> Unit = {},
    downloading: Boolean = false,
    downloadProgress: Int = -1,
) {
    val iconBackground = if (message.isMe) {
        colorScheme.onPrimary.copy(alpha = 0.18f)
    } else {
        colorScheme.secondaryContainer
    }
    val iconTint = if (message.isMe) colorScheme.onPrimary else colorScheme.onSecondaryContainer
    // 已下载（本地文件存在）→ 打开图标；未下载/文件缺失 → 下载图标。
    val downloaded = !message.mediaPath.isNullOrBlank() && File(message.mediaPath).isFile
    Row(
        modifier = Modifier
            .clip(ChatMiuixBubbleShape)
            .clickable(onClick = onClick)
            .background(container)
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                imageVector = MiuixIcons.Symbol.File.toImageVector(),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.widthIn(max = 190.dp)) {
            Text(
                text = message.content,
                fontSize = 14.sp,
                color = content,
                maxLines = 1,
                softWrap = false,
            )
            if (message.fileSize.isNotEmpty()) {
                Text(
                    text = message.fileSize,
                    fontSize = 11.sp,
                    color = content.copy(alpha = 0.72f),
                    maxLines = 1,
                )
            }
            if (downloading) {
                Spacer(Modifier.height(6.dp))
                MiuixProgressBar(
                    progress = if (downloadProgress >= 0) {
                        downloadProgress / 100f
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = content,
                    trackColor = content.copy(alpha = 0.24f),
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
                    MiuixIcons.Symbol.Download.toImageVector()
                },
                contentDescription = null,
                tint = content.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** QQ 系统小黄脸（Miuix）：与混排一致的行内渲染。 */
@Composable
private fun SystemFaceBubbleMiuix(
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
    InlinePartsBubbleMiuix(
        message = message,
        container = container,
        content = content,
        position = position,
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

/** 超级表情（Miuix）：与混排一致的行内渲染。 */
@Composable
private fun SuperEmojiBubbleMiuix(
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
    InlinePartsBubbleMiuix(
        message = message,
        container = container,
        content = content,
        position = position,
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

/** 通话记录气泡：语音/视频通话图标 + TIM 原生文案（Miuix 版）。 */
@Composable
private fun CallBubbleMiuix(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    Row(
        modifier = Modifier
            .clip(ChatMiuixBubbleShape)
            .background(container)
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
            fontSize = 15.sp,
            color = content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VoiceBubbleMiuix(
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
    Row(
        modifier = Modifier
            .clip(ChatMiuixBubbleShape)
            .clickable {
                // 宿主播放是异步的：参数/文件问题同步返回 false；播放失败走回调 Toast。
                if (!VoicePlaybackController.toggle(message) {
                        Toast.makeText(context, playFailedText, Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Toast.makeText(context, unavailableText, Toast.LENGTH_SHORT).show()
                }
            }
            .background(container)
            .widthIn(min = 160.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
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
            imageVector = if (playing) MiuixIcons.Symbol.Pause.toImageVector() else MiuixIcons.Symbol.Play.toImageVector(),
            contentDescription = stringResource(R.string.chat_voice),
            tint = content,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(8.dp))
        // 中间常驻进度条：可拖动 seek（命中高度 24dp，Miuix 标准 4dp 直线）。
        DraggableMiuixProgressBar(
            progress = progress,
            onSeekFinished = { fraction -> VoicePlaybackController.seekTo(message, fraction) },
            modifier = Modifier
                .weight(1f)
                .height(24.dp),
            color = content,
            trackColor = content.copy(alpha = 0.24f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.chat_voice_message, message.voiceSeconds),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = content,
            maxLines = 1,
        )
    }
}

/**
 * 红包气泡（Miuix）：结构与 M3E 一致（暖色卡片 + 祝福语/副标题/领取状态），
 * 有 bridge 数据时可点击打开 TIM 原生领取；无数据保持旧样式且不可点。
 */
@Composable
private fun RedPacketBubbleMiuix(message: ChatMessage, position: ChatBubblePosition) {
    val context = LocalContext.current
    val canOpen = message.canOpenRedPacket()
    val grabbed = message.isRedPacketGrabbed()
    val subtitle = message.redPacketSubtitle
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
            .clip(ChatMiuixBubbleShape)
            .background(colorScheme.primary)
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
            imageVector = MiuixIcons.Symbol.Promotions.toImageVector(),
            contentDescription = stringResource(R.string.chat_red_packet),
            tint = colorScheme.onPrimary,
            modifier = Modifier.size(30.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = message.content.ifBlank { stringResource(R.string.chat_red_packet) },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onPrimary,
                maxLines = 1,
                softWrap = false,
            )
            if (subtitleLine.isNotEmpty()) {
                Text(
                    text = subtitleLine,
                    fontSize = 11.sp,
                    color = colorScheme.onPrimary.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = statusText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun LinkBubbleMiuix(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    Row(
        modifier = Modifier
            .clip(ChatMiuixBubbleShape)
            .background(container)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MiuixIcons.Symbol.Link.toImageVector(),
            contentDescription = stringResource(R.string.chat_link_message),
            tint = content,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.widthIn(max = 200.dp)) {
            Text(
                text = message.content,
                fontSize = 14.sp,
                color = content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.chat_link_message),
                fontSize = 11.sp,
                color = content.copy(alpha = 0.72f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TimeSeparatorMiuix(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colorScheme.surfaceContainer),
        ) {
            Text(
                text = text,
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun SystemMessageMiuix(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colorScheme.surfaceContainerHigh),
        ) {
            Text(
                text = text,
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = 2,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

/** 输入栏（与顶栏区块统一的玻璃样式）：语音 / 圆角输入框（玻璃）/ 表情 / + 或发送。 */
@Composable
private fun ChatInputBarMiuix(
    composer: ChatComposerState,
    imeDrag: ImeInsetDragController,
    allowImeDrag: Boolean = true,
    onSend: (String) -> Unit,
    onEmojiClick: () -> Unit,
    onAttachClick: () -> Unit,
    onInputFocused: () -> Unit,
    isGroup: Boolean = false,
    imeController: ChatImeController,
    inputFocusRequester: FocusRequester? = null,
    onStartVoiceRecord: () -> Unit = {},
    /** 长按「粘贴」拦截：剪贴板含图片 → 图片进待发条；false = 默认文本粘贴。 */
    onClipboardImagePaste: () -> Boolean = { false },
    /** 拖放悬停：输入胶囊高亮提示「可放到这」。 */
    mediaDragHover: Boolean = false,
    /** IME commitContent（Gboard 剪贴板图片等）：仅新版 state 文本框支持，图片转待发条。 */
    onImeImageCommit: (android.net.Uri) -> Unit = {},
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // 输入框聚焦态：down 重请求键盘的门槛（仅「已聚焦但键盘被系统收起」才请求）。
    var inputFocused by remember { mutableStateOf(false) }
    val attachOpen = composer.panel == ChatPanel.Attach
    val emojiOpen = composer.panel == ChatPanel.Emoji
    // 玻璃输入框/按钮是输入区默认形态（不随设置里的顶栏风格开关变化）：
    // 有消息列表采样源就是玻璃；关闭模糊/无 runtime shader 时组件自动回退纯色填充。
    val glassBackdrop = LocalChatComposerBackdrop.current
    val glassMode = glassBackdrop != null
    val buttonMaterial = GlassTopAppBarDefaults.buttonMaterial()
    val buttonStroke = GlassTopAppBarDefaults.buttonStroke()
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
    // + 清焦点（避免「focused 但 IME 已关」坏状态，同 Material 版本）。
    LaunchedEffect(composer, isGroup) {
        snapshotFlow { composer.textFieldState.text.toString() }.collect { newText ->
            if (composer.onUserTextObserved(newText, isGroup)) {
                keyboardController?.hide()
                focusManager.clearFocus()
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
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 左侧：语音按钮（与 QQ/TIM 一致：语音在左、加号在右），顶栏同款玻璃圆钮。
        if (glassMode) {
            GlassIconButton(
                onClick = onStartVoiceRecord,
                backdrop = glassBackdrop,
                size = 44.dp,
                inheritTopBarMaterial = false,
            ) {
                Icon(
                    imageVector = MiuixIcons.Symbol.Mic.toImageVector(),
                    contentDescription = stringResource(R.string.chat_voice),
                    tint = colorScheme.onSurface,
                )
            }
        } else {
            IconButton(onClick = onStartVoiceRecord, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = MiuixIcons.Symbol.Mic.toImageVector(),
                    contentDescription = stringResource(R.string.chat_voice),
                    tint = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(46.dp + ((lineCount.coerceIn(1, 4) - 1) * 20).dp)
                // 胶囊上垂直拖动 = 跟手拉起/收起键盘（按钮按压/文本框拖选先消费，不误触发）；
                // 面板占位时禁用（面板与键盘互斥，手势不得抢位）。
                .imeDragGestures(
                    imeDrag,
                    imeVisible = { imeController.isImeVisibleNow() },
                    enabled = { allowImeDrag && composer.panel == ChatPanel.None },
                )
                // 玻璃模式：顶栏按钮同款材质/描边的玻璃面板；否则不透明 surfaceContainerHigh。
                // 两种模式的圆角一致（22dp），切换顶栏风格时布局不跳动。
                .then(
                    if (glassMode) {
                        Modifier.glassPanel(
                            backdrop = glassBackdrop,
                            shape = GlassShape(22.dp),
                            material = buttonMaterial,
                            stroke = buttonStroke,
                            shadow = GlassShadows.Regular,
                            shading = false,
                            fallback = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(colorScheme.surfaceContainerHigh),
                        )
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(colorScheme.surfaceContainerHigh)
                    },
                )
                // 拖放悬停：主题色描边高亮「可放到这」。
                .then(
                    if (mediaDragHover) {
                        Modifier.border(2.dp, colorScheme.primary, RoundedCornerShape(22.dp))
                    } else {
                        Modifier
                    },
                )
                .padding(start = 14.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                    .padding(vertical = 10.dp)
                    // 「已聚焦但键盘被系统收起」时按下重新请求键盘。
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
                            onInputFocused()
                            imeController.onInputFocusGained()
                        } else {
                            imeController.onInputFocusLost()
                        }
                    },
                // 显式 lineHeight：保证空态占位符与有文本时的输入框高度一致。
                textStyle = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, color = colorScheme.onSurface),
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
                    if (composer.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.chat_input_hint),
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                },
            )
            IconButton(
                onClick = onEmojiClick,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEmotions,
                    contentDescription = stringResource(
                        if (emojiOpen) R.string.chat_input_close else R.string.chat_emoji,
                    ),
                    tint = if (emojiOpen) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        // 右侧操作位固定占位（空态加号菜单 / 附件面板关闭 / 有文本发送），
        // 保证输入框宽度和输入栏高度不随文本变化。玻璃模式 + / 关闭用顶栏同款玻璃圆钮。
        when {
            attachOpen -> if (glassMode) {
                GlassIconButton(
                    onClick = onAttachClick,
                    backdrop = glassBackdrop,
                    size = 44.dp,
                    inheritTopBarMaterial = false,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Close1.toImageVector(),
                        contentDescription = stringResource(R.string.chat_input_close),
                        tint = colorScheme.onSurface,
                    )
                }
            } else {
                IconButton(onClick = onAttachClick, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Close1.toImageVector(),
                        contentDescription = stringResource(R.string.chat_input_close),
                        tint = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            composer.text.isEmpty() && composer.pendingImages.isEmpty() -> if (glassMode) {
                GlassIconButton(
                    onClick = onAttachClick,
                    backdrop = glassBackdrop,
                    size = 44.dp,
                    inheritTopBarMaterial = false,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.AddCircle.toImageVector(),
                        contentDescription = stringResource(R.string.chat_more_actions),
                        tint = colorScheme.onSurface,
                    )
                }
            } else {
                IconButton(onClick = onAttachClick, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.AddCircle.toImageVector(),
                        contentDescription = stringResource(R.string.chat_more_actions),
                        tint = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            else -> Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary)
                    .clickable(onClick = submit),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MiuixIcons.Symbol.Send.toImageVector(),
                    contentDescription = stringResource(R.string.chat_send),
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
    }
}

@Composable
private fun ChatRecordBubbleMiuix(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
) {
    val navigator = LocalNavigator.current
    // 共用点击逻辑：读取当前页 parent/root、打日志并构造 Route（聊天页 parent/root=0）。
    val onRecordClick = onChatRecordBubbleClick(message) { route -> openPanePage(navigator, route) }
    val count = message.chatRecordCount.coerceAtLeast(message.chatRecordSummary.size)
    Column(
        modifier = Modifier
            .widthIn(max = 252.dp)
            .clip(ChatMiuixBubbleShape)
            .background(container)
            .clickable(onClick = onRecordClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = message.chatRecordTitle.ifBlank { stringResource(R.string.chat_record_title) },
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        message.chatRecordSummary.take(4).forEach { line ->
            Spacer(Modifier.height(2.dp))
            Text(
                text = line,
                fontSize = 12.sp,
                color = content.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = stringResource(R.string.chat_record_view, count),
            fontSize = 11.sp,
            color = content.copy(alpha = 0.6f),
            maxLines = 1,
        )
    }
}

/**
 * ARK 卡片气泡（Miuix）：结构同 M3E（预览图 + 来源/标签 + 标题 + 描述 + 页脚箭头），
 * 用 Miuix Card/MiuixText 呈现；所有 ARK 字段为空时退回普通文本气泡。
 */
@Composable
private fun ArkCardBubbleMiuix(
    message: ChatMessage,
    container: Color,
    content: Color,
    position: ChatBubblePosition,
    onArkGroupNoticeClick: (ChatMessage) -> Unit = {},
) {
    val hasCardContent = message.arkSource.isNotBlank() ||
        message.arkTitle.isNotBlank() ||
        message.arkDesc.isNotBlank() ||
        message.arkTag.isNotBlank() ||
        message.arkPrompt.isNotBlank() ||
        message.arkJumpUrl.isNotBlank() ||
        !message.arkPreviewPath.isNullOrBlank()
    if (!hasCardContent) {
        TextBubbleMiuix(message, container, content, position)
        return
    }
    val context = LocalContext.current
    val previewBitmap = rememberLocalImage(message.arkPreviewPath, maxDimension = 720)
    val jumpUrl = message.arkJumpUrl
    val clickable = message.arkGroupNotice || jumpUrl.isNotBlank()
    Card(
        modifier = Modifier.widthIn(max = 280.dp),
        onClick = {
            if (message.arkGroupNotice) {
                // 群公告 ARK 卡片：进入本群群公告页，不按外部链接打开。
                onArkGroupNoticeClick(message)
            } else if (jumpUrl.isNotBlank()) {
                com.material3tim.ui.util.ExternalLink.open(context, jumpUrl)
            }
        },
        showIndication = clickable,
        insideMargin = PaddingValues(0.dp),
        // 与普通气泡同色：自己=primary/onPrimary，别人=surfaceContainerHigh/onSurface。
        colors = CardDefaults.defaultColors(color = container, contentColor = content),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                if (message.arkSource.isNotBlank() || message.arkTag.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = message.arkSource,
                            fontSize = 12.sp,
                            color = content.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (message.arkTag.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = message.arkTag,
                                fontSize = 11.sp,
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
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (message.arkDesc.isNotBlank()) {
                    Text(
                        text = message.arkDesc,
                        fontSize = 12.sp,
                        color = content.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
                            fontSize = 11.sp,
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

@Composable
private fun VideoBubbleMiuix(message: ChatMessage, position: ChatBubblePosition) {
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
    val placeholderColor = colorScheme.surfaceContainerHighest
    val placeholderContent = colorScheme.onSurfaceVariantSummary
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
            .clip(ChatMiuixBubbleShape)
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
                    imageVector = MiuixIcons.Symbol.Play.toImageVector(),
                    contentDescription = stringResource(R.string.chat_video_title),
                    tint = if (bitmap != null) Color.White else placeholderContent,
                    modifier = Modifier.size(if (hasMetadata) 26.dp else 18.dp),
                )
            }
            if (!hasMetadata) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.chat_video_title),
                    fontSize = 12.sp,
                    color = placeholderContent,
                    maxLines = 1,
                )
            }
        }
        if (message.videoSeconds > 0) {
            Text(
                text = formatVideoDuration(message.videoSeconds),
                fontSize = 11.sp,
                color = if (bitmap != null) Color.White else placeholderContent,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
            )
        }
        if (bitmap == null && hasMetadata && message.fileSize.isNotBlank()) {
            Text(
                text = message.fileSize,
                fontSize = 11.sp,
                color = placeholderContent,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            )
        }
    }
}

/** 引用预览（放在气泡上方，点开后不再额外跳转）。 */
@Composable
private fun ReplyQuoteMiuix(message: ChatMessage, onClick: () -> Unit = {}) {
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
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = content,
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 输入栏上方的「正在回复」条。 */
@Composable
private fun ReplyComposerBarMiuix(target: ChatMessage, onClear: () -> Unit) {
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
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = target.content.ifBlank { "[消息]" },
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onClear) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

/** 长按菜单动作处理：复制/引用/删除/转发/+1 由页面实现，未识别动作保留兜底提示。 */
private fun handleMessageMenuAction(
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
private fun ChatPreviewSkeletonMiuix(isMe: Boolean) {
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
                .background(colorScheme.onSurface.copy(alpha = 0.08f)),
        )
    }
}

/** 聊天页右下角浮动按钮层：向上箭头（@我 + 事件消息，逐条向更早跳）/ 回到最底部。 */
@Composable
private fun ChatFloatingActionsMiuix(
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
    val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val jumpOffset by animateDpAsState(
        targetValue = if (bottomButtonVisible) -(fabSize + gap) else 0.dp,
        animationSpec = folmeSpring<Dp>(damping = 1f, response = 0.35f),
        label = "jumpFabOffsetMiuix",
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
                ChatFabMiuix(onClick = onBackToBottom) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.chat_back_to_bottom),
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                if (newMessageCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 8.dp, y = (-4).dp)
                            .size(18.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(colorScheme.error),
                        contentAlignment = Alignment.Center,
                    ) {
                        MiuixText(
                            text = if (newMessageCount > 99) "99+" else newMessageCount.toString(),
                            fontSize = 9.sp,
                            color = colorScheme.onError,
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
            ChatFabMiuix(onClick = onJumpEvent) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.chat_jump_to_event),
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** 聊天页浮动按钮：无阴影版本（阴影会被出现/消失动画的 layer 裁断，统一不用阴影）。 */
@Composable
private fun ChatFabMiuix(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(colorScheme.primary)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}


/**
 * Miuix 聊天页顶栏「头像 + 居中标题」overlay：
 * - 标题仍按 Miuix 顶栏样式居中绘制；
 * - 头像通过自定义 Layout 贴在标题左边缘固定 8dp 处（不依赖标题字数，也不会固定在返回键旁）。
 * 这样无论标题多长，头像始终跟随标题左侧。
 */
@Composable
private fun ChatTopBarTitleWithAvatarMiuix(
    chat: ChatItem,
    subtitle: String,
    topBarTopRoot: Float,
    topBarLeftRoot: Float,
    backButtonLeftRoot: Float,
    backButtonRightRoot: Float,
    backButtonTopRoot: Float,
    backButtonHeightPx: Float,
    actionsLeftRoot: Float,
) {
    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.toPx() }
    val avatarSizePx = with(density) { 44.dp.toPx() }
    val avatarSizeRoundPx = avatarSizePx.roundToInt()
    Layout(
        contents = listOf(
            {
                // 与返回按钮同直径（Miuix Glass 顶栏按钮 44dp）。
                if (chat.dataLineKind != 0) {
                    DataLineAvatar(kind = chat.dataLineKind, size = 44.dp)
                } else {
                    ChatAvatar(
                        name = chat.name,
                        seed = chat.avatarSeed,
                        size = 44.dp,
                        isOnline = chat.isOnline,
                        isGroup = chat.isGroup,
                        avatarPath = chat.avatarPath,
                    )
                }
            },
            {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = chat.name,
                            style = MiuixTheme.textStyles.title3,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        // 机器人会话：顶栏名称后机器头像标（与 M3E 同款位置）
                        if (chat.isRobot) {
                            Spacer(Modifier.width(5.dp))
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.graphics.vector.rememberVectorPainter(
                                    androidx.compose.material.icons.Icons.Rounded.SmartToy,
                                ),
                                contentDescription = stringResource(R.string.robot_badge),
                                modifier = Modifier.size(19.dp),
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                    MiuixTheme.colorScheme.onSurface,
                                ),
                            )
                        }
                    }
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
        ),
        modifier = Modifier.fillMaxSize(),
        measurePolicy = object : androidx.compose.ui.layout.MultiContentMeasurePolicy {
            override fun androidx.compose.ui.layout.MeasureScope.measure(
                measurables: List<List<androidx.compose.ui.layout.Measurable>>,
                constraints: Constraints,
            ): androidx.compose.ui.layout.MeasureResult {
                val avatar = measurables[0].first()
                    .measure(Constraints.fixed(avatarSizeRoundPx, avatarSizeRoundPx))
                val backGapPx = 6.dp.toPx()
                val actionGapPx = 8.dp.toPx()
                // 头像最小左边界：返回按钮右侧 6dp（绝不能压到返回按钮上）。
                val minAvatarLeft: Float = if (backButtonHeightPx > 0f) {
                    (backButtonRightRoot - topBarLeftRoot + backGapPx).coerceAtLeast(0f)
                } else {
                    avatarSizePx + gapPx
                }
                val minTitleLeft: Float = minAvatarLeft + avatarSizePx + gapPx
                // 标题右边界：actions 左侧再留 8dp（测量失败时退回顶栏右侧安全区）。
                val rightBound: Float = if (actionsLeftRoot > 0f) {
                    actionsLeftRoot - topBarLeftRoot - actionGapPx
                } else {
                    constraints.maxWidth.toFloat() - avatarSizePx - gapPx
                }
                val maxTitleWidth: Int = (rightBound - minTitleLeft)
                    .coerceAtLeast(0f)
                    .toInt()
                val title = measurables[1].first()
                    .measure(Constraints(maxWidth = maxTitleWidth))
                val heightPx = constraints.maxHeight.toFloat()
                return layout(constraints.maxWidth, heightPx.toInt()) {
                    // 以真实返回按钮的垂直中心为基准（顶栏高度随 Glass/Original 模式变化）。
                    val centerY: Float = if (backButtonHeightPx > 0f) {
                        backButtonTopRoot - topBarTopRoot + backButtonHeightPx / 2f
                    } else {
                        heightPx / 2f
                    }
                    // 标题优先居中；标题过长时夹在头像右侧，超出部分由 Text ellipsis 处理。
                    val titleW = title.width.toFloat()
                    val titleH = title.height.toFloat()
                    val naturalLeft: Float = constraints.maxWidth / 2f - titleW / 2f
                    val maxTextLeft: Float = (rightBound - titleW).coerceAtLeast(minTitleLeft)
                    val textLeft: Float = naturalLeft.coerceIn(minTitleLeft, maxTextLeft)
                    val titleY: Float = (centerY - titleH / 2f)
                        .coerceIn(0f, (heightPx - titleH).coerceAtLeast(0f))
                    val avatarY: Float = (centerY - avatarSizePx / 2f)
                        .coerceIn(0f, (heightPx - avatarSizePx).coerceAtLeast(0f))
                    val avatarLeft: Float = (textLeft - gapPx - avatarSizePx)
                        .coerceIn(
                            minAvatarLeft,
                            (constraints.maxWidth.toFloat() - avatarSizePx)
                                .coerceAtLeast(minAvatarLeft),
                        )
                    title.placeRelative(textLeft.toInt(), titleY.toInt())
                    avatar.placeRelative(avatarLeft.toInt(), avatarY.toInt())
                }
            }
        },
    )
}

/** 多选转发方式：逐条转发 / 合并转发（Miuix 使用与相机菜单相同的 GlassPopup 展开方式）。 */
private val ForwardModeOptionsMiuix: List<Pair<Int, Boolean>> = listOf(
    com.material3tim.R.string.forward_mode_one_by_one to false,
    com.material3tim.R.string.forward_mode_merged to true,
)

@Composable
private fun ForwardMenuMiuix(
    anchor: GlassPopupAnchor,
    onDismiss: () -> Unit,
    onSelect: (Boolean) -> Unit,
) {
    val glassMenu = LocalGlassMenu.current
    val pageBackdrop = LocalPageBackdrop.current
    val menuOwner = remember { Any() }
    DisposableEffect(menuOwner) {
        onDispose { glassMenu?.hideIfOwner(menuOwner) }
    }
    val entries = ForwardModeOptionsMiuix.map { (labelRes, merged) ->
        GlassMenuEntry(
            label = stringResource(labelRes),
            onClick = { onSelect(merged) },
        )
    }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        glassMenu?.show(
            owner = menuOwner,
            anchor = anchor,
            entries = entries,
            backdrop = pageBackdrop,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun SenderRoleBadgeMiuix(role: GroupMemberRole) {
    val owner = role == GroupMemberRole.OWNER
    val container = if (owner) colorScheme.primary else colorScheme.secondaryContainer
    val content = if (owner) colorScheme.onPrimary else colorScheme.onSecondaryContainer
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(container)
            .padding(horizontal = 4.dp, vertical = 1.dp),
    ) {
        Text(
            text = stringResource(if (owner) R.string.chat_role_owner else R.string.chat_role_admin),
            color = content,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            maxLines = 1,
        )
    }
}
