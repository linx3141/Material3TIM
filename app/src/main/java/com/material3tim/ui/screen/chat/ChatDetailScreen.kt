package com.material3tim.ui.screen.chat

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.content.ContentValues
import android.content.Intent
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.material3tim.R
import com.material3tim.data.model.ChatInfoData
import com.material3tim.data.model.ChatItem
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.DataLine
import com.material3tim.data.model.ChatMember
import com.material3tim.data.model.GroupMemberRole
import com.material3tim.data.model.toGroupRoleMap
import com.material3tim.data.model.CustomEmoji
import com.material3tim.data.model.SuperEmojiItem
import com.material3tim.data.model.SystemFaceItem
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.ChatPartKind
import com.material3tim.data.repository.ChatRepository
import com.material3tim.data.repository.LiveChats
import com.material3tim.data.repository.SettingsRepositoryImpl
import com.material3tim.data.repository.MessageRepository
import com.material3tim.data.source.AppDataSources
import com.material3tim.data.source.AtTarget
import com.material3tim.data.source.DataUpdate
import com.material3tim.data.source.LiveEvents
import com.material3tim.ui.component.ime.ChatImeController
import com.material3tim.ui.component.VoicePlaybackController
import com.material3tim.ui.screen.chat.ChatAttachAction
import java.io.File
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.navigation3.Route
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 聊天详情页入口：先解析会话（最近会话命中 → 直接渲染；否则异步 loadChatInfoFast/loadChatInfo
 * 构造临时 ChatItem，覆盖群助手二级页里不在最近会话列表的群），再交给 [ChatDetailContent]。
 *
 * 导航约定：MainActivity 通过 `Route.ChatDetail(chatId)` 调用，签名保持不变。
 */
@Composable
fun ChatDetailScreen(
    chatId: String,
    jumpToSeq: Long = 0L,
    jumpToMsgId: Long = 0L,
) {
    val navigator = LocalNavigator.current
    var chat by remember(chatId) { mutableStateOf(ChatRepository.chatById(chatId)) }
    var loading by remember(chatId) { mutableStateOf(chat == null) }
    var failed by remember(chatId) { mutableStateOf(false) }
    var retryTick by remember(chatId) { mutableIntStateOf(0) }

    LaunchedEffect(chatId, retryTick) {
        if (chat != null) return@LaunchedEffect
        loading = true
        failed = false
        val source = AppDataSources.chatSource
        if (source == null) {
            failed = true
            loading = false
            return@LaunchedEffect
        }
        // 先快路径（毫秒级缓存），再全量兜底；群助手群可能只在这条路径可见。
        var info = withContext(Dispatchers.IO) {
            runCatching { source.loadChatInfoFast(chatId) }.getOrNull()
        }
        if (info == null) {
            info = withContext(Dispatchers.IO) {
                runCatching { source.loadChatInfo(chatId) }.getOrNull()
            }
        }
        val resolved = info?.toTemporaryChatItem(chatId)
        if (resolved != null) {
            chat = resolved
            failed = false
        } else {
            failed = true
        }
        loading = false
    }

    val resolvedChat = chat
    val paneOnBack = LocalDetailPaneOnBack.current
    if (resolvedChat == null) {
        ChatDetailPlaceholder(
            loading = loading,
            failed = failed,
            onBack = { if (paneOnBack != null) paneOnBack() else navigator.pop() },
            onRetry = { retryTick += 1 },
        )
        return
    }
    ChatDetailContent(
        chat = resolvedChat,
        chatId = chatId,
        jumpToSeq = jumpToSeq,
        jumpToMsgId = jumpToMsgId,
    )
}

/** 临时 ChatItem：chat 不在最近会话列表（如群助手页的群）时，用 loadChatInfo 结果构造。 */
private fun ChatInfoData.toTemporaryChatItem(chatId: String): ChatItem = ChatItem(
    id = chatId,
    name = chat.name,
    lastMessage = "",
    timeLabel = "",
    unreadCount = 0,
    isPinned = false,
    isMuted = chat.isMuted,
    isGroup = chat.isGroup,
    avatarSeed = chat.avatarSeed,
    memberCount = effectiveMemberCount(this),
    isOnline = chat.isOnline,
    avatarPath = chat.avatarPath,
)

/** 聊天详情页正文（会话已解析）。 */
/**
 * 乐观消息与真实消息合并（不替换 key）：
 * - 已解析出真实 msgId 的本地消息：保留本地条目，从真实列表里删掉对应真实条目；
 * - 未解析的本地消息：按「自己 + 内容相同 + 时间接近」匹配真实消息，把真实字段合进本地条目
 *   （id 仍保留 local_xxx，LazyColumn key 稳定，不会闪/跳）。
 */
/** 表情 token/描述归一化：去掉方括号、`超级:` 前缀与前导 `/`。 */
private fun normalizeFaceDesc(desc: String): String = desc
    .trim()
    .removePrefix("[")
    .removeSuffix("]")
    .trim()
    .removePrefix("超级:")
    .trim()
    .removePrefix("/")
    .trim()

/** 本地文字消息里的 `[超级:xxx]` / `[xxx]` 表情序列；没有表情 token 返回 null。 */
private fun localFaceSequence(message: ChatMessage): List<String>? {
    if (message.content.indexOf('[') < 0) return null
    val names = Regex("\\[([^\\[\\]]{1,12})\\]")
        .findAll(message.content)
        .map { normalizeFaceDesc(it.groupValues[1]) }
        .filter { it.isNotBlank() }
        .toList()
    return names.ifEmpty { null }
}

/** 真实消息里的表情序列（parts；单表情消息回退 content）。 */
private fun realFaceSequence(message: ChatMessage): List<String>? {
    if (message.parts.isNotEmpty()) {
        val names = message.parts.mapNotNull { part ->
            if (part.isSuperEmoji || part.isSystemFace) {
                normalizeFaceDesc(part.faceDescription).ifBlank { null }
            } else {
                null
            }
        }
        return names.ifEmpty { null }
    }
    if (message.type == ChatMessageType.SUPER_EMOJI ||
        message.type == ChatMessageType.SYS_FACE
    ) {
        return listOf(normalizeFaceDesc(message.content)).filter { it.isNotBlank() }
    }
    return localFaceSequence(message)
}

/** 文字表情与真实表情消息是否同一条（服务端回显的类型/内容会变，但表情顺序一致）。 */
private fun isSameFaceMessage(local: ChatMessage, real: ChatMessage): Boolean {
    if (local.isMe != real.isMe) return false
    val localFaces = localFaceSequence(local) ?: return false
    val realFaces = realFaceSequence(real) ?: return false
    return localFaces == realFaces
}

/**
 * 服务端回显的媒体消息可能暂时还没有 imagePath / videoThumbPath / videoPath（bridge 异步下载），
 * 这时不能直接用真实消息覆盖乐观消息，否则本地预览/缩略图会瞬间丢失，气泡变成灰底播放占位。
 * 用真实消息的 msgId/seq/sendState 等，但媒体字段优先真实值、缺失时回退本地值。
 */
private fun String?.existingFileOr(fallback: String?): String? =
    this?.takeIf { it.isNotBlank() && java.io.File(it).isFile } ?: fallback

private fun ChatMessage.withLocalMediaFallback(local: ChatMessage): ChatMessage {
    if (this === local) return this
    val mergedParts = when {
        parts.isEmpty() -> local.parts
        local.parts.isEmpty() -> parts
        else -> parts.mapIndexed { index, part ->
            val localPart = local.parts.getOrNull(index)
            if (part.kind == com.material3tim.data.model.ChatPartKind.IMAGE &&
                localPart?.kind == com.material3tim.data.model.ChatPartKind.IMAGE &&
                part.imagePath.isNullOrBlank() &&
                !localPart.imagePath.isNullOrBlank()
            ) {
                part.copy(imagePath = localPart.imagePath)
            } else if (
                part.kind == com.material3tim.data.model.ChatPartKind.IMAGE &&
                localPart?.kind == com.material3tim.data.model.ChatPartKind.IMAGE &&
                !part.imagePath.existingFileOr(null).let { it != null }
            ) {
                part.copy(imagePath = localPart.imagePath)
            } else {
                part
            }
        }
    }
    return copy(
        imagePath = imagePath.existingFileOr(local.imagePath),
        mediaPath = mediaPath.existingFileOr(local.mediaPath),
        videoPath = videoPath.existingFileOr(local.videoPath),
        videoThumbPath = videoThumbPath.existingFileOr(local.videoThumbPath),
        imageWidth = imageWidth.takeIf { it > 0 } ?: local.imageWidth,
        imageHeight = imageHeight.takeIf { it > 0 } ?: local.imageHeight,
        videoSeconds = videoSeconds.takeIf { it > 0 } ?: local.videoSeconds,
        fileSize = fileSize.ifBlank { local.fileSize },
        isEmojiImage = isEmojiImage || local.isEmojiImage,
        parts = mergedParts,
    )
}

/** 乐观消息与真实消息是否同一条（媒体消息允许 content 被服务端改写，按 type+时间兜底）。 */
private fun isOptimisticEcho(local: ChatMessage, real: ChatMessage, windowMs: Long): Boolean {
    if (local.isMe != real.isMe) return false
    if (local.timestampMs > 0L && real.timestampMs > 0L &&
        kotlin.math.abs(real.timestampMs - local.timestampMs) > windowMs
    ) {
        return false
    }
    if (real.type == local.type && real.content == local.content) return true
    if (isSameFaceMessage(local, real)) return true
    return real.type == local.type &&
        (local.type == ChatMessageType.IMAGE || local.type == ChatMessageType.VIDEO)
}

private fun reconcileOptimisticMessages(
    real: List<ChatMessage>,
    locals: List<ChatMessage>,
): Pair<List<ChatMessage>, List<ChatMessage>> {
    if (locals.isEmpty()) return real to locals
    val remaining = real.toMutableList()
    val updated = locals.map { local ->
        if (local.chatRecordMsgId != 0L) {
            val matched = remaining.firstOrNull { it.chatRecordMsgId == local.chatRecordMsgId }
            remaining.removeAll { it.chatRecordMsgId == local.chatRecordMsgId }
            if (matched != null) {
                // 后续刷新可能已经补到真实缩略图/图片路径：更新真实字段，同时保留本地媒体兜底。
                matched.withLocalMediaFallback(local).copy(id = local.id)
            } else {
                local
            }
        } else {
            val localHasImagePart = local.parts.any {
                it.kind == com.material3tim.data.model.ChatPartKind.IMAGE
            }
            val index = remaining.indexOfFirst { candidate ->
                candidate.isMe &&
                    kotlin.math.abs(candidate.timestampMs - local.timestampMs) < 120_000L &&
                    (
                        candidate.content == local.content ||
                            (localHasImagePart && candidate.parts.any {
                                it.kind == com.material3tim.data.model.ChatPartKind.IMAGE
                            }) ||
                            (candidate.type == local.type &&
                                (local.type == ChatMessageType.SUPER_EMOJI ||
                                    local.type == ChatMessageType.SYS_FACE ||
                                    local.type == ChatMessageType.IMAGE ||
                                    local.type == ChatMessageType.VIDEO)) ||
                            isSameFaceMessage(local, candidate)
                        )
            }
            if (index >= 0) {
                val matched = remaining.removeAt(index)
                matched.withLocalMediaFallback(local).copy(id = local.id)
            } else {
                local
            }
        }
    }
    return remaining to updated
}

@Composable
private fun ChatDetailContent(
    chat: ChatItem,
    chatId: String,
    jumpToSeq: Long,
    jumpToMsgId: Long,
) {
    val navigator = LocalNavigator.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    // 双栏模式下本页不是独立路由：返回 = 清空选中（pane 回到空态），不 pop 返回栈。
    val paneOnBack = LocalDetailPaneOnBack.current
    // IME 补丁统一收敛到 ChatImeController（行为基线 v0.5.188），页面只做 attach/clearFocus/通知。
    val imeController = remember { ChatImeController(context) }
    androidx.compose.runtime.SideEffect { imeController.attach(view) }
    fun clearInputFocus() {
        focusManager.clearFocus(force = true)
    }
    // 标题返回：清焦点 + 收起 IME 后 pop（系统返回手势由系统先收键盘，不特殊处理）。
    val onBack: () -> Unit = {
        clearInputFocus()
        imeController.hideIme(if (paneOnBack != null) "pane-back" else "title-back")
        if (paneOnBack != null) paneOnBack() else navigator.pop()
    }

    val meName = stringResource(R.string.chat_sender_me)
    val liveMessages = AppDataSources.hasLiveMessages
    val scope = rememberCoroutineScope()
    // 进入聊天页/切换会话：先清掉上一个页面或会话残留的输入焦点与输入连接，
    // 避免「A 聊天输入后退出→进 B 点输入框无法输入」。进入不自动弹键盘（show 逻辑只在点击/焦点时触发）。
    LaunchedEffect(chat.id) {
        // 进入/切换会话：清焦点 + 通知 controller 切到新会话（重置首次焦点重绑标志）；
        // 进入页面不主动 show，用户点输入框才由 controller 走 show 阶梯。
        clearInputFocus()
        imeController.noteChatChanged(chat.id)
    }
    // 横滑退出/任何 pop：本页不再是返回栈栈顶时立即收键盘（早于 dispose，覆盖横滑 dismiss 过渡动画），
    // 标题返回/系统返回同样经过此路径；再次压栈（如打开聊天信息页）时也会收起键盘，行为符合预期。
    val currentTopRoute = navigator.current()
    // 双栏模式下详情常驻 Main 页（不占返回栈），压栈页（聊天信息等）会整页盖住 Main 使 pane 销毁，
    // 因此 pane 内恒视为「栈顶」，避免组合期误触发 onRouteLeaving 收起输入法。
    val isTopChatRoute = paneOnBack != null ||
        (currentTopRoute is Route.ChatDetail && currentTopRoute.chatId == chatId)
    LaunchedEffect(isTopChatRoute) {
        if (!isTopChatRoute) {
            clearInputFocus()
            imeController.onRouteLeaving()
        }
    }
    // 页面被压入返回栈/后台（ON_PAUSE）时也清焦点收 IME，避免回到旧聊天时残留焦点/输入连接。
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, chat.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                clearInputFocus()
                imeController.hideIme("on-pause")
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // 记录当前会话（后台提醒用它判断：正在看的会话不再发通知）；离开/切会话时停止语音播放并收 IME。
    DisposableEffect(chat.id) {
        com.material3tim.data.source.AppUiState.currentChatId = chat.id
        onDispose {
            if (com.material3tim.data.source.AppUiState.currentChatId == chat.id) {
                com.material3tim.data.source.AppUiState.currentChatId = null
            }
            VoicePlaybackController.stop()
            // 兜底退出路径：页面销毁时清焦点并取消 controller 内部协程。
            clearInputFocus()
            imeController.onScreenDisposed()
        }
    }
    var baseMessages by remember(chat.id) {
        // 同步读内存预览缓存（零 IO）：导航转场第一帧就能渲染上次的消息气泡。
        mutableStateOf(
            if (liveMessages) {
                ChatMessagePreviewCache.get(chat.id)
            } else {
                MessageRepository.messagesFor(chat)
            },
        )
    }
    var localMessages by remember(chat.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    // 乐观消息发送状态：false/timeout 后在气泡旁显示感叹号（不替换回真实消息，保持 UI 稳定）。
    var failedLocalMessageIds by remember(chat.id) { mutableStateOf<Set<String>>(emptySet()) }
    /** 点击失败感叹号后待确认重发的消息。 */
    var retryMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var localSeq by remember(chat.id) { mutableIntStateOf(0) }

    // 「加载更早消息」：olderMessages 为已加载的历史（升序），与最新一页合并去重。
    var olderMessages by remember(chat.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    // 「跳转到旧消息」后，olderMessages 与最新一页之间可能存在一段未加载的中间历史：
    // 用户向下滚动到已加载区域末尾时，按 seq 向后补页，避免直接跳到最近几条。
    var hasNewerGap by remember(chat.id) { mutableStateOf(false) }
    var newerCursorSeq by remember(chat.id) { mutableStateOf(0L) }
    var loadingNewerPage by remember(chat.id) { mutableStateOf(false) }
    // 聊天消息列表滚动状态：滚动中到达的实时刷新先挂起，停止后再整页替换，
    // 避免滚动期间重建消息列表导致掉帧。
    val chatListScrollState = remember { ChatListScrollState() }
    val pendingLiveReload = remember(chat.id) { mutableStateOf(false) }
    /** 乐观消息与真实消息合并：保留 local id 作为列表 key，只合并真实 msgId/时间等字段，避免 UI 闪烁。 */
    fun applyReloadedMessages(real: List<ChatMessage>) {
        val (filtered, updatedLocals) = reconcileOptimisticMessages(real, localMessages)
        baseMessages = filtered
        if (updatedLocals != localMessages) localMessages = updatedLocals
        if (failedLocalMessageIds.isNotEmpty()) {
            failedLocalMessageIds = failedLocalMessageIds.filterNot { id ->
                updatedLocals.firstOrNull { it.id == id }
                    ?.sendState == com.material3tim.data.model.ChatSendState.SENT
            }.toSet()
        }
    }

    suspend fun loadLatestMessagesPage() {
        val latest = withContext(Dispatchers.IO) {
            AppDataSources.messageSource?.loadMessages(chat.id)
        }
        if (latest != null && latest.isNotEmpty()) {
            ChatMessagePreviewCache.save(chat.id, latest)
            if (latest != baseMessages) {
                applyReloadedMessages(latest)
            }
        }
        withContext(Dispatchers.IO) {
            AppDataSources.chatSettingSource?.setChatUnread(chat.id, false)
        }
    }
    // 「查找聊天记录」跳转要等首屏消息加载完再定位，否则会被首屏「滚到底部」覆盖。
    var initialMessagesLoaded by remember(chat.id) { mutableStateOf(false) }
    var isLoadingOlder by remember(chat.id) { mutableStateOf(false) }
    var hasMoreOlder by remember(chat.id) { mutableStateOf(true) }
    val messages = remember(baseMessages, localMessages, olderMessages) {
        mergeHistoryMessages(olderMessages, baseMessages + localMessages)
    }

    fun refreshNewerGap(older: List<ChatMessage>) {
        val oldMaxSeq = older.mapNotNull { it.seq.takeIf { seq -> seq > 0L } }.maxOrNull() ?: 0L
        val baseMinSeq = baseMessages.mapNotNull { it.seq.takeIf { seq -> seq > 0L } }.minOrNull() ?: 0L
        if (oldMaxSeq > 0L && baseMinSeq > 0L) {
            newerCursorSeq = oldMaxSeq
            hasNewerGap = oldMaxSeq < baseMinSeq
        } else {
            hasNewerGap = false
        }
    }

    suspend fun loadNewerPage() {
        if (!hasNewerGap || loadingNewerPage) return
        loadingNewerPage = true
        try {
            val page = withContext(Dispatchers.IO) {
                AppDataSources.messageSource?.loadNewerMessages(chat.id, newerCursorSeq, 60)
            }.orEmpty()
            if (page.isEmpty()) {
                hasNewerGap = false
                return
            }
            olderMessages = (olderMessages + page)
                .distinctBy { it.chatRecordMsgId }
                .sortedBy { it.timestampMs }
            val pageMaxSeq = page.mapNotNull { it.seq.takeIf { seq -> seq > 0L } }.maxOrNull() ?: 0L
            val baseMinSeq = baseMessages.mapNotNull { it.seq.takeIf { seq -> seq > 0L } }.minOrNull() ?: 0L
            newerCursorSeq = pageMaxSeq
            // 页不满 60 或已经越过最新一页起点：中间历史补齐完成。
            hasNewerGap = page.size >= 60 && pageMaxSeq > 0L && baseMinSeq > 0L && pageMaxSeq < baseMinSeq
        } finally {
            loadingNewerPage = false
        }
    }
    val onRequestNewerMessages: () -> Unit = { scope.launch { loadNewerPage() } }

    // 静默加载一页更早历史（不经过下拉刷新 UI，不产生下拉动画）。
    suspend fun loadOlderPage(quiet: Boolean): Boolean {
        if (!liveMessages || isLoadingOlder || !hasMoreOlder) return false
        isLoadingOlder = true
        val older = withContext(Dispatchers.IO) {
            AppDataSources.messageSource?.loadOlderMessages(chat.id)
        }
        val grew = older != null && older.isNotEmpty() && older.size > olderMessages.size
        when {
            older == null -> hasMoreOlder = false
            older.isEmpty() || older.size == olderMessages.size -> {
                hasMoreOlder = false
                if (!quiet && olderMessages.isNotEmpty()) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.chat_load_older_empty),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            else -> olderMessages = older
        }
        isLoadingOlder = false
        return grew
    }

    val onLoadOlder: () -> Unit = {
        if (liveMessages && !isLoadingOlder && hasMoreOlder) {
            scope.launch { loadOlderPage(quiet = false) }
        }
    }

    // 更早消息里的图片/视频缩略图是内核异步下载的：首次映射时路径为空，
    // 下载完成后需要重新 map 才能显示。这里在 olderMessages 里仍有缺失媒体时轮询刷新
    // （只重新映射已缓存 record，不会继续向上加载新分页）。
    var olderMediaReloadAttempts by remember(chat.id) { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(chat.id, olderMessages) {
        if (!liveMessages || olderMessages.isEmpty()) return@LaunchedEffect
        fun missingMedia(message: ChatMessage): Boolean =
            message.parts.any { it.kind == ChatPartKind.IMAGE && it.imagePath.isNullOrBlank() } ||
                (message.type == ChatMessageType.IMAGE && message.imagePath.isNullOrBlank()) ||
                (message.type == ChatMessageType.VIDEO && message.videoThumbPath.isNullOrBlank())
        val hasMissing = olderMessages.any(::missingMedia)
        if (!hasMissing) {
            olderMediaReloadAttempts = 0
            return@LaunchedEffect
        }
        if (olderMediaReloadAttempts >= 15) return@LaunchedEffect
        delay(1200)
        olderMediaReloadAttempts += 1
        val refreshed = withContext(Dispatchers.IO) {
            AppDataSources.messageSource?.reloadOlderMessages(chat.id)
        }
        if (refreshed != null && refreshed.isNotEmpty()) {
            // 保留 loadHistoryAround/事件跳转额外并入的 chunk，按 msgId 合并。
            val merged = (refreshed + olderMessages)
                .distinctBy { it.chatRecordMsgId }
                .sortedBy { it.timestampMs }
            if (merged != olderMessages) olderMessages = merged
        }
    }

    // 点击引用条：静默加载历史直到找到被引用消息，再让聊天页滚动定位。
    var pendingJumpMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }

    // 从「查找聊天记录」点进来：按 seq/msgId 直接取目标附近一段历史并定位。
    androidx.compose.runtime.LaunchedEffect(chat.id, jumpToSeq, jumpToMsgId, initialMessagesLoaded) {
        if ((jumpToSeq <= 0L && jumpToMsgId <= 0L) || !liveMessages) return@LaunchedEffect
        // 等首屏消息先加载完，避免跳转后被「进入聊天滚到底部」覆盖。
        if (!initialMessagesLoaded) return@LaunchedEffect
        val chunk = withContext(Dispatchers.IO) {
            if (jumpToSeq > 0L) {
                AppDataSources.messageSource?.loadHistoryAround(chat.id, jumpToSeq, 80)
            } else {
                null
            }
        }.orEmpty()
        val target = chunk.firstOrNull {
            (jumpToSeq > 0L && it.seq == jumpToSeq) ||
                (jumpToMsgId > 0L && it.chatRecordMsgId == jumpToMsgId)
        } ?: (baseMessages + olderMessages).firstOrNull {
            (jumpToSeq > 0L && it.seq == jumpToSeq) ||
                (jumpToMsgId > 0L && it.chatRecordMsgId == jumpToMsgId)
        }
        if (target != null) {
            if (chunk.isNotEmpty()) {
                olderMessages = (olderMessages + chunk)
                    .distinctBy { it.chatRecordMsgId }
                    .sortedBy { it.timestampMs }
                refreshNewerGap(olderMessages)
            }
            pendingJumpMessage = target
        } else {
            android.widget.Toast.makeText(
                context,
                "没有找到该聊天记录",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    // ---------- 多选 / 转发 ----------
    var selectionMode by remember(chat.id) { mutableStateOf(false) }
    var selectedMessageIds by remember(chat.id) { mutableStateOf<Set<Long>>(emptySet()) }
    val onToggleSelectMessage: (ChatMessage) -> Unit = { message ->
        val id = message.chatRecordMsgId
        if (id != 0L) {
            selectedMessageIds = if (id in selectedMessageIds) {
                selectedMessageIds - id
            } else {
                selectedMessageIds + id
            }
        }
    }
    val onExitSelection: () -> Unit = {
        selectionMode = false
        selectedMessageIds = emptySet()
    }
    val onEnterSelection: (ChatMessage) -> Unit = { message ->
        selectionMode = true
        val id = message.chatRecordMsgId
        if (id != 0L) selectedMessageIds = selectedMessageIds + id
    }
    // merged=true：合并转发（一张聊天记录卡片）；false：逐条转发。
    val onForwardSelected: (Boolean) -> Unit = { merged ->
        val ids = selectedMessageIds.toList()
        if (ids.isNotEmpty()) {
            onExitSelection()
            openPanePage(navigator, Route.Forward(chat.id, ids, merged = merged))
        }
    }

    // ---------- 长按菜单：单条转发 / +1 ----------
    // 单条消息转发：携带来源摘要进入转发页，顶部预览卡展示「转发 1 条消息 + 摘要首行」。
    val forwardImageLabel = stringResource(R.string.chat_image_message)
    val forwardVideoLabel = "[" + stringResource(R.string.chat_video_title) + "]"
    val forwardVoiceLabel = "[" + stringResource(R.string.chat_voice) + "]"
    val forwardFileLabel = stringResource(R.string.chat_file_message)
    val forwardRedPacketLabel = "[" + stringResource(R.string.chat_red_packet) + "]"
    val forwardLinkLabel = stringResource(R.string.chat_link_message)
    val forwardRecordLabel = "[" + stringResource(R.string.chat_record_title) + "]"
    val forwardUnsupportedLabel = stringResource(R.string.chat_forward_unsupported)
    val forwardPreviewOf: (ChatMessage) -> String = { message ->
        message.content.trim().ifEmpty {
            when (message.type) {
                ChatMessageType.IMAGE -> forwardImageLabel
                ChatMessageType.VIDEO -> forwardVideoLabel
                ChatMessageType.VOICE -> forwardVoiceLabel
                ChatMessageType.FILE -> forwardFileLabel
                ChatMessageType.RED_PACKET -> forwardRedPacketLabel
                ChatMessageType.LINK -> forwardLinkLabel
                ChatMessageType.CHAT_RECORD -> forwardRecordLabel
                else -> ""
            }
        }.take(200)
    }
    val onForwardMessage: (ChatMessage) -> Unit = { message ->
        val id = message.chatRecordMsgId
        if (id != 0L) {
            openPanePage(navigator, Route.Forward(chat.id, listOf(id), preview = forwardPreviewOf(message)))
        } else {
            android.widget.Toast.makeText(
                context,
                forwardUnsupportedLabel,
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    // +1（表情回应）本地反馈：只记录"自己在本页成功 +1 过的消息 id"，用于气泡旁的小「+1」标记；
    // 不落库，退出页面即失效；内核调用是阻塞的，统一放 IO，成功后才点亮标记，避免假反馈。
    var plusOneMessageIds by remember(chat.id) { mutableStateOf<Set<Long>>(emptySet()) }
    var plusOneInFlight by remember(chat.id) { mutableStateOf<Set<Long>>(emptySet()) }
    val plusOneDoneLabel = stringResource(R.string.chat_plus_one_done)
    val plusOneAlreadyLabel = stringResource(R.string.chat_plus_one_already)
    val plusOneUnsupportedLabel = stringResource(R.string.chat_plus_one_unsupported)
    // 「双击加一」设置：气泡右侧显示 +1 / 双击复读。设置页切换后回到聊天页（ON_RESUME）重新读取。
    var showDoubleTapPlusOne by remember {
        mutableStateOf(runCatching { SettingsRepositoryImpl().enableDoubleTapPlusOne }.getOrDefault(false))
    }
    // 顶栏名称左侧头像开关（默认开；从设置页切回时 ON_RESUME 重新读取）。
    var showChatTopBarAvatar by remember {
        mutableStateOf(runCatching { SettingsRepositoryImpl().showChatTopBarAvatar }.getOrDefault(true))
    }
    // 拖动聊天页/输入栏呼出键盘开关（默认开；从设置页切回时 ON_RESUME 重新读取）。
    var allowImeDrag by remember {
        mutableStateOf(runCatching { SettingsRepositoryImpl().enableImeDrag }.getOrDefault(true))
    }
    val plusOneSettingsLifecycle = LocalLifecycleOwner.current
    DisposableEffect(plusOneSettingsLifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                showDoubleTapPlusOne = runCatching {
                    SettingsRepositoryImpl().enableDoubleTapPlusOne
                }.getOrDefault(false)
                showChatTopBarAvatar = runCatching {
                    SettingsRepositoryImpl().showChatTopBarAvatar
                }.getOrDefault(true)
                allowImeDrag = runCatching {
                    SettingsRepositoryImpl().enableImeDrag
                }.getOrDefault(true)
            }
        }
        plusOneSettingsLifecycle.lifecycle.addObserver(observer)
        onDispose { plusOneSettingsLifecycle.lifecycle.removeObserver(observer) }
    }
    val plusOneUnavailableLabel = stringResource(R.string.chat_plus_one_unavailable)
    val plusOneFailedLabel = stringResource(R.string.chat_plus_one_failed)
    val showToast: (String) -> Unit = { text ->
        android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
    }
    val onPlusOne: (ChatMessage) -> Unit = { message ->
        val msgId = message.chatRecordMsgId
        val source = AppDataSources.messageSource
        when {
            msgId == 0L -> showToast(plusOneUnsupportedLabel)
            msgId in plusOneMessageIds -> showToast(plusOneAlreadyLabel)
            // 同一消息的请求还在飞：忽略重复点击，避免并发重复 +1。
            msgId in plusOneInFlight -> Unit
            source == null -> showToast(plusOneUnavailableLabel)
            else -> {
                plusOneInFlight = plusOneInFlight + msgId
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        runCatching { source.sendPlusOne(chat.id, msgId) }.getOrDefault(false)
                    }
                    plusOneInFlight = plusOneInFlight - msgId
                    if (ok) {
                        plusOneMessageIds = plusOneMessageIds + msgId
                        showToast(plusOneDoneLabel)
                    } else {
                        showToast(plusOneFailedLabel)
                    }
                }
            }
        }
    }
    var jumpInProgress by remember(chat.id) { mutableStateOf(false) }
    val onReplyQuoteClick: (ChatMessage) -> Unit = { source ->
        val targetId = source.replyToMsgId
        val targetSeq = source.replyToSeq
        if (targetId == 0L && targetSeq == 0L) {
            android.widget.Toast.makeText(context, "无法定位原消息", android.widget.Toast.LENGTH_SHORT).show()
        } else if (jumpInProgress) {
            // 已有跳转在进行中，忽略重复点击。
        } else {
            jumpInProgress = true
            scope.launch {
                fun List<ChatMessage>.containsTarget(): Boolean = any {
                    (targetId != 0L && it.chatRecordMsgId == targetId) ||
                        (targetSeq > 0L && it.seq == targetSeq)
                }
                // 先看已加载的
                var allOlder = olderMessages
                var found = baseMessages.containsTarget() || allOlder.containsTarget()
                if (!found && targetSeq > 0L) {
                    // 按引用里的 seq 直接取目标附近一段历史（快，不用逐页翻）。
                    val chunk = withContext(Dispatchers.IO) {
                        AppDataSources.messageSource?.loadHistoryAround(chat.id, targetSeq, 80)
                    }.orEmpty()
                    if (chunk.isNotEmpty() && chunk.containsTarget()) {
                        found = true
                        allOlder = (allOlder + chunk)
                            .distinctBy { it.chatRecordMsgId }
                            .sortedBy { it.timestampMs }
                    }
                }
                if (!found) {
                    android.widget.Toast.makeText(
                        context,
                        "正在定位原消息…",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                    // 兜底：静默逐页向上取历史（中间不更新 UI，避免列表反复跳动/下拉动画）。
                    var exhausted = false
                    var guard = 0
                    val deadline = System.currentTimeMillis() + 8000L
                    while (!found && !exhausted && guard < 200 &&
                        System.currentTimeMillis() < deadline
                    ) {
                        val next = withContext(Dispatchers.IO) {
                            AppDataSources.messageSource?.loadOlderMessages(chat.id, count = 100)
                        }
                        when {
                            next == null || next.isEmpty() || next.size == allOlder.size -> exhausted = true
                            else -> allOlder = next
                        }
                        found = allOlder.containsTarget() || baseMessages.containsTarget()
                        guard++
                    }
                    if (!found && exhausted) hasMoreOlder = false
                }
                if (found) {
                    // 只有找到目标时才更新列表并跳转，避免找不到时把列表顶上去。
                    if (allOlder.isNotEmpty()) {
                        olderMessages = allOlder
                        refreshNewerGap(allOlder)
                    }
                    pendingJumpMessage = source
                } else {
                    android.widget.Toast.makeText(
                        context,
                        "没有找到这条引用消息（可能已被删除）",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
                jumpInProgress = false
            }
        }
    }

    // 「有新文件 / 有人回复我 / 群公告」等事件消息可能不在首屏 40 条里：
    // 按最近会话给出的事件 seq 拉取附近历史，否则聊天页无法出现 ↑ 跳转按钮。
    androidx.compose.runtime.LaunchedEffect(chat.id, chat.previewEventSeqs, initialMessagesLoaded) {
        if (!liveMessages || !initialMessagesLoaded) return@LaunchedEffect
        val seqs = chat.previewEventSeqs
        if (seqs.isEmpty()) return@LaunchedEffect
        val source = AppDataSources.messageSource ?: return@LaunchedEffect
        val loadedSeqs = (baseMessages + olderMessages + localMessages)
            .asSequence().mapNotNull { it.seq.takeIf { s -> s > 0L } }.toHashSet()
        val missing = seqs.filter { it > 0L && it !in loadedSeqs }.take(3)
        if (missing.isEmpty()) return@LaunchedEffect
        val chunks = withContext(Dispatchers.IO) {
            missing.mapNotNull { seq ->
                runCatching { source.loadHistoryAround(chat.id, seq, 80) }.getOrNull()
            }
        }
        if (chunks.isNotEmpty()) {
            olderMessages = (olderMessages + chunks.flatten())
                .distinctBy { it.chatRecordMsgId }
                .sortedBy { it.timestampMs }
            refreshNewerGap(olderMessages)
        }
    }

    // 进入聊天即把该会话标记为已读（TIM 原生行为）：内核置已读，同时刷新会话列表角标。
    androidx.compose.runtime.LaunchedEffect(chat.id, liveMessages) {
        if (!liveMessages) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            AppDataSources.chatSettingSource?.setChatUnread(chat.id, false)
        }
        withContext(Dispatchers.IO) { LiveChats.refresh() }
    }

    // 宿主(TIM)里异步拉取真实消息；历史图片需要内核下载缩略图，下载后轮询刷新。
    androidx.compose.runtime.LaunchedEffect(chat.id) {
        if (!liveMessages) return@LaunchedEffect
        val loaded = ChatMessagePreviewCache.awaitOrLoad(chat.id)
        if (loaded != null) {
            // 与缓存预览内容相同则不重复替换，避免同一列表刷新造成滚动跳动。
            if (loaded != baseMessages) baseMessages = loaded
        }
        initialMessagesLoaded = true
        // 图片/头像若还在下载，后台会陆续写入本地路径：最多轮询约 14 秒。
        var attempt = 0
        while (attempt < 12) {
            val missingImages = baseMessages.any { message ->
                // 多元素消息里的图片元素也可能后回填路径（bridge 下载完成后触发刷新）。
                message.parts.any { part ->
                    part.kind == ChatPartKind.IMAGE && part.imagePath.isNullOrBlank()
                } ||
                    (message.type == ChatMessageType.IMAGE && message.imagePath.isNullOrBlank()) ||
                    (message.type == ChatMessageType.VIDEO && message.videoThumbPath.isNullOrBlank()) ||
                    (message.type == ChatMessageType.VOICE && message.mediaPath.isNullOrBlank()) ||
                    // ARK 卡片预览图由 bridge 后台下载，下载完成后 reload 刷新。
                    (
                        message.type == ChatMessageType.ARK &&
                            message.arkPreviewUrl.isNotBlank() &&
                            message.arkPreviewPath.isNullOrBlank()
                        )
            }
            val missingAvatars = baseMessages.any {
                !it.isMe && it.senderAvatarPath.isNullOrBlank()
            }
            if (!missingImages && !missingAvatars) break
            delay(1200)
            val refreshed = withContext(Dispatchers.IO) {
                AppDataSources.messageSource?.loadMessages(chat.id)
            }
            if (refreshed != null && refreshed.isNotEmpty()) {
                ChatMessagePreviewCache.save(chat.id, refreshed)
                if (refreshed != baseMessages) baseMessages = refreshed
            }
            attempt += 1
        }
    }

    // 宿主(TIM)实时推送：会话有新消息 / 更新 / 删除 / 撤回时重新拉取最新一页。
    // 内核回调由 [TimBridge] 转成 [LiveEvents.messageEvents]；chatId 为 null 表示未能解析出会话，
    // 保守起见也刷新当前页。消息列表的自动跟随由 ChatDetailMaterial/Miuix 里
    // 「消息数量增长且原本在底部时自动滚动」的逻辑处理。
    androidx.compose.runtime.LaunchedEffect(chat.id, liveMessages) {
        if (!liveMessages) return@LaunchedEffect
        LiveEvents.messageEvents
            .filter { it.chatId == null || it.chatId == chat.id }
            .conflate()
            .collect {
                // 滚动中不整页替换消息列表（会触发大量重组/掉帧）；停止滚动后补一次。
                if (chatListScrollState.isScrolling) {
                    pendingLiveReload.value = true
                    return@collect
                }
                loadLatestMessagesPage()
            }
    }
    androidx.compose.runtime.LaunchedEffect(chat.id) {
        if (!liveMessages) return@LaunchedEffect
        snapshotFlow { chatListScrollState.isScrolling }.collect { scrolling ->
            if (!scrolling && pendingLiveReload.value) {
                pendingLiveReload.value = false
                loadLatestMessagesPage()
            }
        }
    }

    // ---------- 加号菜单：照片 / 拍照 / 文件（调用系统原生选择器与相机） ----------
    var pendingCameraUri by remember(chat.id) { mutableStateOf<Uri?>(null) }
    var pendingCameraVideoUri by remember(chat.id) { mutableStateOf<Uri?>(null) }

    fun appendLocalMessage(message: ChatMessage) {
        localMessages = localMessages + message
    }

    /** 把某条乐观消息标记为发送失败（保留气泡，在 +1 位置显示感叹号）。 */
    fun markLocalSendFailed(localId: String) {
        localMessages = localMessages.map {
            if (it.id == localId) {
                it.copy(sendState = com.material3tim.data.model.ChatSendState.FAILED)
            } else {
                it
            }
        }
        failedLocalMessageIds = failedLocalMessageIds + localId
    }

    /** 统一成功收尾：合并真实消息（保留乐观消息 key）。失败状态只以 TIM 的 sendStatus 为准。 */
    fun onOptimisticSendSucceeded(@Suppress("UNUSED_PARAMETER") localId: String) {
        scope.launch {
            delay(600)
            loadLatestMessagesPage()
            withContext(Dispatchers.IO) {
                com.material3tim.data.repository.LiveChats.refresh()
            }
        }
    }

    fun sendPickedMedia(kind: String, file: File, imageWidth: Int = 0, imageHeight: Int = 0) {
        val localId = "local_media_${System.currentTimeMillis()}"
        val isImage = imageWidth > 0 || imageHeight > 0 || kind == "image"
        appendLocalMessage(
            ChatMessage(
                id = localId,
                chatId = chat.id,
                senderName = meName,
                senderSeed = ChatRepository.profile.avatarSeed,
                isMe = true,
                type = if (isImage) ChatMessageType.IMAGE else ChatMessageType.FILE,
                content = if (isImage) "[图片]" else file.name,
                timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                isRead = true,
                fileSize = if (isImage) "" else formatMediaSize(file.length()),
                imagePath = if (isImage) file.absolutePath else null,
                imageWidth = imageWidth,
                imageHeight = imageHeight,
                mediaPath = file.absolutePath,
                sendState = com.material3tim.data.model.ChatSendState.SENDING,
                timestampMs = System.currentTimeMillis(),
                senderAvatarPath = ChatRepository.profile.avatarPath,
            ),
        )
        if (!liveMessages) return
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                val source = AppDataSources.messageSource
                if (isImage) {
                    source?.sendImage(chat.id, file.absolutePath, imageWidth, imageHeight) ?: false
                } else {
                    source?.sendFile(chat.id, file.absolutePath, file.name, file.length()) ?: false
                }
            }
            if (ok) {
                onOptimisticSendSucceeded(localId)
            } else {
                markLocalSendFailed(localId)
            }
        }
    }

    // 输入文字 / 当前展开的面板 / 待发送图片在两种 UI 模式之间共享。
    val composer = rememberChatComposerState()
    /**
     * 单张图片的复制 + 解码 + 回显发送（suspend 版本，供多选顺序循环直接 await）。
     * copyUriToCache / decodeImageSize 是阻塞 IO/CPU，放 IO 线程；sendPickedMedia 内部要改 Compose 状态，
     * 留在主线程（withContext 返回后回到 Compose scope 的 Main）。
     */
    /** 相册/拍照选中的图片：复制到缓存并解码尺寸后，先放进输入框下方预览，等用户按发送。 */
    suspend fun copyAndStagePickedImage(
        uri: Uri,
        fallbackName: String = "image_${System.currentTimeMillis()}.jpg",
    ) {
        val file = withContext(Dispatchers.IO) { copyUriToCache(context, uri, fallbackName) } ?: return
        val size = withContext(Dispatchers.IO) { decodeImageSize(file) }
        composer.addPendingImages(
            listOf(
                com.material3tim.data.model.PendingImage(
                    path = file.absolutePath,
                    width = size.first,
                    height = size.second,
                ),
            ),
        )
        // 收起附件面板，让输入框下方的待发送图片预览可见。
        composer.closePanels()
    }

    /**
     * 相册里选到视频：
     * 1) 按 MIME/显示名推断扩展名复制到 cache；
     * 2) IO 用 MediaMetadataRetriever 读时长/宽高（处理旋转）并抽首帧 jpg；
     * 3) 先插入一条乐观 VIDEO 气泡（本地文件路径直接可预览/播放）；
     * 4) 后台 messageSource.sendVideo(...)，成功 delay + reload 换成服务端消息；
     * 失败 Toast 并移除乐观消息。
     * 元数据读取失败时跳过该项（Toast），仅首帧失败仍照常发送（thumbPath=null）。
     */
    suspend fun copyAndSendPickedVideo(uri: Uri, index: Int, mime: String) {
        val file = withContext(Dispatchers.IO) {
            copyPickedVideoToCache(context, uri, index, mime)
        }
        if (file == null) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.chat_attach_send_failed),
                android.widget.Toast.LENGTH_SHORT,
            ).show()
            return
        }
        val thumbFileName = "pickedVideo_${System.currentTimeMillis()}_$index.jpg"
        val probe = withContext(Dispatchers.IO) {
            probePickedVideo(context, file.absolutePath, thumbFileName)
        }
        if (probe == null) {
            // 探测完全失败也 best-effort 发送：duration/宽高给 0、thumbPath=null，由 bridge 再兜底探测。
            Log.w(
                MediaLogTag,
                "video probe returned null, send best-effort: path=${file.absolutePath} " +
                    "size=${file.length()}",
            )
        } else {
            Log.i(
                MediaLogTag,
                "video probe: path=${file.absolutePath} durMs=${probe.durationMs} " +
                    "${probe.width}x${probe.height} thumb=${probe.thumbnailPath}",
            )
        }
        val durationMs = probe?.durationMs ?: 0L
        val videoWidth = probe?.width ?: 0
        val videoHeight = probe?.height ?: 0
        val thumbPath = probe?.thumbnailPath
        val localId = "local_video_${System.currentTimeMillis()}"
        appendLocalMessage(
            ChatMessage(
                id = localId,
                chatId = chat.id,
                senderName = meName,
                senderSeed = ChatRepository.profile.avatarSeed,
                isMe = true,
                type = ChatMessageType.VIDEO,
                content = "[" + context.getString(R.string.chat_video_title) + "]",
                timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                isRead = true,
                fileSize = formatMediaSize(file.length()),
                mediaPath = file.absolutePath,
                videoPath = file.absolutePath,
                videoThumbPath = thumbPath,
                videoSeconds = (durationMs / 1000L).toInt(),
                imageWidth = videoWidth,
                imageHeight = videoHeight,
                sendState = com.material3tim.data.model.ChatSendState.SENDING,
                timestampMs = System.currentTimeMillis(),
                senderAvatarPath = ChatRepository.profile.avatarPath,
            ),
        )
        if (!liveMessages) return
        Log.i(
            MediaLogTag,
            "sendVideo request: chat=${chat.id} path=${file.absolutePath} size=${file.length()} " +
                "durMs=$durationMs ${videoWidth}x$videoHeight thumb=$thumbPath",
        )
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                AppDataSources.messageSource?.sendVideo(
                    chatId = chat.id,
                    filePath = file.absolutePath,
                    thumbPath = thumbPath,
                    durationMs = durationMs,
                    width = videoWidth,
                    height = videoHeight,
                ) ?: false
            }
            Log.i(MediaLogTag, "sendVideo result=$ok chat=${chat.id}")
            if (ok) {
                onOptimisticSendSucceeded(localId)
            } else {
                markLocalSendFailed(localId)
            }
        }
    }

    /** 单张图片入口（拍照回调等）：内部切后台复制/解码，主线程调用点无需改动。 */
    fun handlePickedImage(uri: Uri) {
        scope.launch {
            copyAndStagePickedImage(uri)
        }
    }

    fun handlePickedFile(uri: Uri) {
        val file = copyUriToCache(context, uri, "file_${System.currentTimeMillis()}") ?: return
        sendPickedMedia("file", file)
    }
    /** 点击收藏表情：先本地回显一条表情图片消息，再通过宿主内核以「表情」形态发送。 */
    fun sendCustomEmoji(emoji: CustomEmoji) {
        val path = emoji.imagePath
        if (path.isNullOrBlank() || !File(path).isFile) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.chat_attach_send_failed),
                android.widget.Toast.LENGTH_SHORT,
            ).show()
            return
        }
        val size = decodeImageSize(File(path))
        val localId = "local_emoji_${System.currentTimeMillis()}"
        appendLocalMessage(
            ChatMessage(
                id = localId,
                chatId = chat.id,
                senderName = meName,
                senderSeed = ChatRepository.profile.avatarSeed,
                isMe = true,
                type = ChatMessageType.IMAGE,
                content = "[表情]",
                timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                isRead = true,
                fileSize = "",
                imagePath = path,
                imageWidth = size.first,
                imageHeight = size.second,
                isEmojiImage = true,
                mediaPath = path,
                sendState = com.material3tim.data.model.ChatSendState.SENDING,
                timestampMs = System.currentTimeMillis(),
                senderAvatarPath = ChatRepository.profile.avatarPath,
            ),
        )
        if (!liveMessages) return
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                AppDataSources.messageSource?.sendCustomEmoji(chat.id, path) ?: false
            }
            if (ok) {
                onOptimisticSendSucceeded(localId)
            } else {
                markLocalSendFailed(localId)
            }
        }
    }

    // 「相册」用系统媒体选择器多选（最多 9 项，图片 + 视频）：
    // 图片仍走「复制到缓存 → 解码尺寸 → 后台发送」；视频先复制到缓存并**临时按文件消息发送**，
    // 等 bridge 的 sendVideo 接入后再换成真正的视频消息（后续任务）。
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_PICK_IMAGES),
    ) { uris ->
        // 多选：协程内按选择顺序逐项处理（每项 await 完再下一项，本地回显顺序=选择顺序）；
        // 复制/解码在 IO 线程，避免选多张云端图/大视频时主线程卡顿/ANR。
        scope.launch {
            uris.forEachIndexed { index, uri ->
                // MIME 优先；部分 provider 拿不到 MIME 时用显示名扩展名兜底判断视频。
                val (mime, displayName) = withContext(Dispatchers.IO) {
                    val type = runCatching { context.contentResolver.getType(uri) }
                        .getOrNull()
                        .orEmpty()
                    type to queryDisplayName(context, uri)
                }
                val isVideo = mime.lowercase().startsWith("video/") ||
                    isVideoDisplayName(displayName)
                if (isVideo) {
                    copyAndSendPickedVideo(uri, index, mime)
                } else {
                    // 文件名带 nanoTime + 索引，避免多张图同一毫秒被覆盖
                    //（fallbackName 仅在没有显示名时生效）。
                    copyAndStagePickedImage(uri, "image_${System.nanoTime()}_$index.jpg")
                }
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { handlePickedFile(it) } }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) handlePickedImage(uri)
    }

    // 录像：MediaStore 预创建输出 uri → CaptureVideo；成功走既有 copyAndSendPickedVideo 发送链路。
    val cameraVideoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CaptureVideo(),
    ) { success ->
        val uri = pendingCameraVideoUri
        pendingCameraVideoUri = null
        if (success && uri != null) {
            scope.launch { copyAndSendPickedVideo(uri, 0, "video/mp4") }
        } else if (uri != null) {
            // 取消/失败：清理 MediaStore 里预创建的条目，避免留下空文件。
            runCatching { context.contentResolver.delete(uri, null, null) }
        }
    }

    // 聊天页外部内容（拖放 / 剪贴板图片）：与相册多选共用「复制→解码→发送/待发」链路。
    val onExternalContent: (List<Uri>, String?) -> Unit = { uris, text ->
        when {
            uris.isNotEmpty() -> scope.launch {
                var stagedImages = 0
                uris.forEachIndexed { index, uri ->
                    val (mime, displayName) = withContext(Dispatchers.IO) {
                        val type = runCatching { context.contentResolver.getType(uri) }
                            .getOrNull()
                            .orEmpty()
                        type to queryDisplayName(context, uri)
                    }
                    when {
                        mime.startsWith("video/") || isVideoDisplayName(displayName) ->
                            copyAndSendPickedVideo(uri, index, mime)
                        mime.startsWith("image/") -> {
                            copyAndStagePickedImage(uri, "image_${System.nanoTime()}_$index.jpg")
                            stagedImages++
                        }
                        else -> handlePickedFile(uri)
                    }
                }
                // 接收成功提示：图片进待发条（文件/视频直接发，气泡即反馈）。
                if (stagedImages > 0) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.chat_drop_image_staged, stagedImages),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            !text.isNullOrBlank() -> {
                // 拖入纯文本：追加进输入框（跨应用拖字、浏览器选中拖入）。
                composer.onTextChange(composer.text + text)
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.chat_drop_text_filled),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    // 长按工具栏「粘贴」拦截：剪贴板含图片 → 图片进待发条；否则默认文本粘贴。
    val onClipboardImagePaste: () -> Boolean = {
        if (!clipboardHasImageDescription(context)) {
            false
        } else {
            val uri = primaryClipImageUri(context)
            if (uri != null) {
                scope.launch { copyAndStagePickedImage(uri, "image_clip_${System.nanoTime()}.jpg") }
                true
            } else {
                false
            }
        }
    }

    // 附件面板相机项：false=拍照（原流程），true=录像。
    val onCameraAction: (Boolean) -> Unit = { isVideo ->
        if (isVideo) {
            val uri = createCameraVideoUri(context)
            if (uri != null) {
                pendingCameraVideoUri = uri
                cameraVideoLauncher.launch(uri)
            } else {
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.chat_attach_send_failed),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        } else {
            val uri = createCameraImageUri(context)
            if (uri != null) {
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            } else {
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.chat_attach_send_failed),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    // 语音/视频通话：直接拉起 TIM 原版通话界面（bridge CallSource），不自写通话页/权限逻辑。
    // 独立 App（无 callSource）提示仅宿主可用；拉起失败 Toast「无法发起通话」。
    val startTimCall: (Boolean) -> Unit = { voice ->
        scope.launch {
            val source = AppDataSources.callSource
            if (source == null) {
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.chat_call_host_only),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            } else {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        if (voice) source.startVoiceCall(chat.id) else source.startVideoCall(chat.id)
                    }.getOrDefault(false)
                }
                if (!ok) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.chat_call_failed),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val onAttachAction: (ChatAttachAction) -> Unit = { action ->
        when (action) {
            ChatAttachAction.Photo -> photoPickerLauncher.launch(
                // 相册同时可选图片和视频（多选上限 MAX_PICK_IMAGES）。
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
            )

            ChatAttachAction.Camera -> {
                val uri = createCameraImageUri(context)
                if (uri != null) {
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                } else {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.chat_attach_send_failed),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }

            ChatAttachAction.Files -> filePickerLauncher.launch(arrayOf("*/*"))
            ChatAttachAction.VoiceCall -> startTimCall(true)
            ChatAttachAction.VideoCall -> startTimCall(false)
            else -> android.widget.Toast.makeText(
                context,
                context.getString(R.string.feature_coming_soon),
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    // 输入文字 / 当前展开的面板在两种 UI 模式之间共享。
    // 左滑引用：当前正在回复的消息（null 表示普通发送）
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }

    // 宽屏双栏：群信息压入右侧栏（返回回聊天）；窄屏压栈整页。
    val onOpenInfo: () -> Unit = { openPaneGroupInfo(navigator, chat.id) }
    // 群公告类型 ARK 卡片：进入当前会话的群公告页（不按外部链接打开）。
    val onArkGroupNoticeClick: (ChatMessage) -> Unit = { message ->
        openPanePage(navigator, Route.ChatNotice(message.chatId.ifBlank { chat.id }))
    }
    // 点消息头像进入统一「用户资料」页；系统消息/无发送者 uid 的消息不响应。
    // DataLine 设备会话（我的手机/电脑/平板）里消息的 senderUid 可能指向别的设备，
    // 资料页必须按「当前会话的设备类型」显示，否则会出现点我的电脑却显示我的手机。
    val onAvatarClick: (ChatMessage) -> Unit = { message ->
        if (chat.dataLineKind != 0) {
            openPaneProfile(navigator, contactId = "", chatId = chat.id, uid = DataLine.uid(chat.dataLineKind))
        } else if (message.type != ChatMessageType.SYSTEM && message.senderUid.isNotBlank()) {
            openPaneProfile(
                navigator,
                contactId = "",
                chatId = chat.id,
                uid = message.senderUid,
                uin = message.senderUin,
            )
        }
    }

    // 头像长按菜单「发送消息」：群成员 → 打开与其的私聊；私聊会话沿用当前会话。
    val onStartPrivateChat: (ChatMessage) -> Unit = { message ->
        val uid = message.senderUid
        when {
            message.isMe -> Unit
            chat.dataLineKind != 0 -> Unit
            // 宽屏双栏：pane 内点头像直接换右侧栏会话；窄屏压栈整页。
            chat.isGroup && uid.isNotBlank() -> openChatDetail(navigator, "tim_1_$uid")
            else -> openChatDetail(navigator, chat.id)
        }
    }

    // 长按菜单 - 删除消息
    val onDeleteMessage: (ChatMessage) -> Unit = { message ->
        val msgId = message.chatRecordMsgId
        if (msgId == 0L) {
            android.widget.Toast.makeText(context, "无法删除这条消息", android.widget.Toast.LENGTH_SHORT).show()
        } else {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    AppDataSources.messageSource?.deleteMessage(chat.id, msgId) ?: false
                }
                android.widget.Toast.makeText(
                    context,
                    if (ok) "已删除" else "删除失败（可能已超时或没有权限）",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
                if (ok) {
                    localMessages = localMessages.filterNot { it.chatRecordMsgId == msgId }
                    // 内核删除后只需极短补偿：200ms 后 reload（原 400ms）。
                    delay(200)
                    val reloaded = withContext(Dispatchers.IO) {
                        AppDataSources.messageSource?.loadMessages(chat.id)
                    }
                    if (reloaded != null) applyReloadedMessages(reloaded)
                }
            }
        }
    }
    // 长按菜单 - 撤回消息（菜单只在自己发送且 2 分钟内的消息上显示该项）
    val onRecallMessage: (ChatMessage) -> Unit = { message ->
        val msgId = message.chatRecordMsgId
        if (msgId == 0L) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.chat_recall_unsupported),
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        } else {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    AppDataSources.messageSource?.recallMessage(chat.id, msgId) ?: false
                }
                android.widget.Toast.makeText(
                    context,
                    context.getString(
                        if (ok) R.string.chat_recall_success else R.string.chat_recall_failed,
                    ),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
                if (ok) {
                    // 内核撤回后稍等再刷新，确保消息列表反映「已撤回」状态（500→250ms）。
                    delay(250)
                    val reloaded = withContext(Dispatchers.IO) {
                        AppDataSources.messageSource?.loadMessages(chat.id)
                    }
                    if (reloaded != null) {
                        applyReloadedMessages(reloaded)
                        localMessages = emptyList()
                    }
                    withContext(Dispatchers.IO) {
                        com.material3tim.data.repository.LiveChats.refresh()
                    }
                }
            }
        }
    }
    // 文件下载进度：同一时间只跟踪一个下载中的文件（按 msgId 匹配 FILE 气泡显示进度条）。
    var downloadingFileMsgId by remember { mutableStateOf(0L) }
    var fileDownloadProgress by remember { mutableIntStateOf(-1) }

    // 点击文件消息：已下载 → 系统打开；未下载 → 启动内核下载并轮询进度，下载完成后打开。
    val onFileClick: (ChatMessage) -> Unit = { message ->
        scope.launch {
            val path = message.mediaPath
            val downloaded = !path.isNullOrBlank() && File(path).isFile
            if (downloaded) {
                val ok = withContext(Dispatchers.IO) {
                    AppDataSources.messageSource?.openLocalFile(path) ?: false
                }
                if (!ok) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.chat_file_open_failed),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            } else {
                val msgId = message.chatRecordMsgId
                val elementId = message.elementId
                // 同一时间只允许一个文件在下载（进度条只有一份状态）；重复点击直接忽略。
                if (downloadingFileMsgId != 0L || msgId == 0L) return@launch
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.chat_file_downloading),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
                val started = withContext(Dispatchers.IO) {
                    AppDataSources.messageSource?.startFileDownload(chat.id, msgId, elementId)
                        ?: false
                }
                if (!started) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.chat_file_download_failed),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                    return@launch
                }
                downloadingFileMsgId = msgId
                // 进度未知时 bridge 返回 -1 → UI 显示不确定态进度条（不要固定 0%）。
                fileDownloadProgress = -1
                // 轮询下载进度：最多 180s，每 300ms 一次；拿到本地路径后打开。
                val deadline = System.currentTimeMillis() + 180_000L
                var opened = false
                while (System.currentTimeMillis() < deadline) {
                    delay(300)
                    val snapshot = withContext(Dispatchers.IO) {
                        val progress = AppDataSources.messageSource
                            ?.fileDownloadProgress(chat.id, msgId, elementId) ?: -1
                        val downloadedPath = AppDataSources.messageSource
                            ?.downloadedFilePath(chat.id, msgId, elementId)
                        progress to downloadedPath
                    }
                    val (progress, downloadedPath) = snapshot
                    // -1 表示进度未知 → 气泡显示不确定态进度条（null）。
                    fileDownloadProgress = progress
                    if (!downloadedPath.isNullOrBlank()) {
                        opened = withContext(Dispatchers.IO) {
                            AppDataSources.messageSource?.openLocalFile(downloadedPath) ?: false
                        }
                        break
                    }
                }
                if (!opened) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.chat_file_download_failed),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
                downloadingFileMsgId = 0L
                fileDownloadProgress = -1
                // 下载后 mediaPath/downloadProgress 可能回填，稍等刷新一次气泡状态（300→200ms）。
                delay(200)
                val reloaded = withContext(Dispatchers.IO) {
                    AppDataSources.messageSource?.loadMessages(chat.id)
                }
                if (reloaded != null) applyReloadedMessages(reloaded)
            }
        }
    }
    // 群聊 @ 成员面板数据 + 群主/管理员撤回他人消息权限（宿主里动态加载；独立 App 为空/false）。
    var atMembers by remember(chat.id) { mutableStateOf<List<ChatMember>>(emptyList()) }
    var atMembersLoading by remember(chat.id) { mutableStateOf(false) }
    var atMembersFailed by remember(chat.id) { mutableStateOf(false) }
    var canRecallOthers by remember(chat.id) { mutableStateOf(false) }
    // 群成员角色：消息发送者昵称前的「群主 / 管理员」徽标（进入群聊时加载一次，成员事件时刷新）。
    var memberRoles by remember(chat.id) {
        mutableStateOf<Map<String, GroupMemberRole>>(emptyMap())
    }
    // @ 面板按需强制拉全量成员（loadGroupMembers），避免必须先打开群成员页。
    val onRequestAtMembers: () -> Unit = {
        if (chat.isGroup && !atMembersLoading) {
            atMembersLoading = true
            atMembersFailed = false
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        AppDataSources.chatSource?.loadGroupMembers(chat.id)
                    }.getOrNull()
                }
                if (loaded != null) {
                    atMembers = loaded
                    atMembersFailed = false
                } else {
                    atMembersFailed = true
                }
                atMembersLoading = false
            }
        }
    }
    // @ 成员改为**按需加载**：进入聊天不预取（避免与首屏消息渲染抢 IO/主线程）；
    // 用户打开 @ 面板时由 onRequestAtMembers 加载全量成员并显示 loading。
    // 撤回权限查询较轻量，仍进入即查（长按菜单需要，内核缓存命中时毫秒级）。
    LaunchedEffect(chat.id) {
        if (!chat.isGroup) return@LaunchedEffect
        canRecallOthers = withContext(Dispatchers.IO) {
            AppDataSources.messageSource?.canRecallOthers(chat.id) ?: false
        }
        // canRecallOthers 已经触发过一次成员查询（并写入缓存），这里直接复用缓存取角色映射。
        memberRoles = withContext(Dispatchers.IO) {
            runCatching {
                AppDataSources.chatSource?.loadGroupMemberRoles(chat.id)
            }.getOrNull()
        }.orEmpty()
    }
    // 群成员缓存刷新（LiveEvents MEMBERS）时同步 @ 面板成员。
    LaunchedEffect(chat.id) {
        if (!chat.isGroup || !AppDataSources.hasLiveDataSource) return@LaunchedEffect
        LiveEvents.dataUpdates.collect { update ->
            if (update.chatId == chat.id && update.kind == DataUpdate.Kind.MEMBERS) {
                val refreshed = withContext(Dispatchers.IO) {
                    runCatching {
                        AppDataSources.chatSource?.loadGroupMembers(chat.id)
                    }.getOrNull()
                }
                if (!refreshed.isNullOrEmpty()) {
                    atMembers = refreshed
                    atMembersFailed = false
                    memberRoles = refreshed.toGroupRoleMap()
                }
            }
        }
    }
    // 长按「at对方」：插入 @群名片（与输入框 @ 面板同源）；按光标位置插入，不清空草稿。
    val onAtSender: (ChatMessage) -> Unit = { message ->
        val fallbackName = message.senderName.ifBlank {
            message.senderUin.ifBlank { "对方" }
        }
        val atTargetOf: (ChatMember?) -> AtTarget = { member ->
            AtTarget(
                display = "@${member?.name?.takeIf { it.isNotBlank() } ?: fallbackName}",
                uid = member?.uid?.ifBlank { member.uin } ?: message.senderUid,
            )
        }
        val matchMember: (List<ChatMember>) -> ChatMember? = { members ->
            members.firstOrNull { member ->
                (message.senderUid.isNotBlank() && member.uid == message.senderUid) ||
                    (message.senderUin.isNotBlank() && member.uin == message.senderUin)
            }
        }
        if (!chat.isGroup) {
            composer.selectAts(listOf(atTargetOf(null)))
        } else {
            val known = matchMember(atMembers)
            if (known != null) {
                composer.selectAts(listOf(atTargetOf(known)))
            } else {
                // 成员列表还没加载（@ 面板按需加载）：先补拉一次，拿到群名片再插入。
                scope.launch {
                    atMembersLoading = true
                    atMembersFailed = false
                    val loaded = withContext(Dispatchers.IO) {
                        runCatching { AppDataSources.chatSource?.loadGroupMembers(chat.id) }.getOrNull()
                    }
                    if (loaded != null) {
                        atMembers = loaded
                        atMembersFailed = false
                    } else {
                        atMembersFailed = true
                    }
                    atMembersLoading = false
                    composer.selectAts(listOf(atTargetOf(matchMember(loaded.orEmpty()))))
                }
            }
        }
    }
    // 语音：拉起系统录音机（bridge 负责录完转 silk 并发送）；简单防抖，避免重复拉起/在途提示。
    var voiceRecordRequesting by remember { mutableStateOf(false) }
    val onStartVoiceRecord: () -> Unit = {
        if (voiceRecordRequesting) {
            android.widget.Toast.makeText(
                context,
                R.string.chat_voice_record_in_progress,
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        } else {
            voiceRecordRequesting = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        AppDataSources.messageSource?.startSystemVoiceRecord(chat.id)
                    }.getOrNull() ?: false
                }
                voiceRecordRequesting = false
                val messageRes = when {
                    AppDataSources.messageSource == null -> R.string.chat_voice_record_unavailable
                    ok -> R.string.chat_voice_record_started
                    else -> R.string.chat_voice_record_unavailable
                }
                android.widget.Toast.makeText(context, messageRes, android.widget.Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }
    // 表情包详情发送：走 MarketFace 接口（bridge 失败时内部回退图片表情），Toast 反馈。
    val onSendStickerPackEmoji: (packId: String, eId: String) -> Unit = { packId, eId ->
        scope.launch {
            val source = AppDataSources.emojiSource
            val ok = if (source == null) {
                false
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        source.sendStickerPackEmoji(chat.id, packId, eId)
                    }.getOrDefault(false)
                }
            }
            android.widget.Toast.makeText(
                context,
                if (ok) R.string.emoji_sticker_sent else R.string.emoji_sticker_send_failed,
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }
    // 超级表情：先乐观气泡，发送失败/8 秒无回显时在 +1 位置显示感叹号。
    val onSendSuperEmoji: (SuperEmojiItem) -> Unit = { item ->
        val localId = "local_emoji_${System.currentTimeMillis()}"
        appendLocalMessage(
            ChatMessage(
                id = localId,
                chatId = chat.id,
                senderName = meName,
                senderSeed = ChatRepository.profile.avatarSeed,
                isMe = true,
                type = ChatMessageType.SUPER_EMOJI,
                content = item.desc,
                timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                isRead = true,
                superEmojiLottiePath = item.lottiePath,
                superEmojiImagePath = item.imagePath,
                superEmojiWidth = item.width,
                superEmojiHeight = item.height,
                sendState = com.material3tim.data.model.ChatSendState.SENDING,
                timestampMs = System.currentTimeMillis(),
                senderAvatarPath = ChatRepository.profile.avatarPath,
            ),
        )
        if (liveMessages) scope.launch {
            val source = AppDataSources.messageSource
            val ok = if (source == null) {
                false
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        source.sendSuperEmoji(
                            chat.id,
                            item.serverId,
                            item.desc,
                            item.packId,
                            item.stickerId,
                            item.stickerType,
                        )
                    }.getOrDefault(false)
                }
            }
            if (ok) onOptimisticSendSucceeded(localId) else markLocalSendFailed(localId)
        }
    }

    // 小黄脸：先乐观气泡；发送失败/8 秒无回显时在 +1 位置显示感叹号。
    val onSendSystemFace: (SystemFaceItem) -> Unit = { item ->
        val localId = "local_emoji_${System.currentTimeMillis()}"
        appendLocalMessage(
            ChatMessage(
                id = localId,
                chatId = chat.id,
                senderName = meName,
                senderSeed = ChatRepository.profile.avatarSeed,
                isMe = true,
                type = ChatMessageType.SYS_FACE,
                content = item.desc,
                timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                isRead = true,
                imagePath = item.imagePath,
                imageWidth = 1,
                imageHeight = 1,
                sendState = com.material3tim.data.model.ChatSendState.SENDING,
                timestampMs = System.currentTimeMillis(),
                senderAvatarPath = ChatRepository.profile.avatarPath,
            ),
        )
        if (liveMessages) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    AppDataSources.messageSource?.sendSystemFace(
                        chat.id,
                        item.serverId,
                        item.desc,
                    )
                }.getOrNull() ?: false
            }
            if (ok) onOptimisticSendSucceeded(localId) else markLocalSendFailed(localId)
        }
    }

    // 长按图片/表情「添加到表情」：IO 调 emojiSource，Toast 反馈。
    val onAddToFavorite: (ChatMessage) -> Unit = { message ->
        scope.launch {
            val source = AppDataSources.emojiSource
            val elementId = message.elementId.takeIf { it != 0L }
                ?: message.parts.firstOrNull {
                    it.kind == com.material3tim.data.model.ChatPartKind.IMAGE
                }?.elementId ?: 0L
            val ok = if (source == null) {
                false
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        source.addMessageToFavorites(chat.id, message.msgId, elementId)
                    }.getOrDefault(false)
                }
            }
            android.widget.Toast.makeText(
                context,
                if (ok) R.string.emoji_added_to_favorites else R.string.emoji_add_to_favorites_failed,
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }
    // 重发失败消息：优先走 TIM 内核 resendMsg（保留原元素/引用/@），拿不到真实 msgId 时退回按内容重发。
    val onRetryFailedMessage: (ChatMessage) -> Unit = { message ->
        retryMessage = null
        val localId = message.id
        failedLocalMessageIds = failedLocalMessageIds - localId
        localMessages = localMessages.map {
            if (it.id == localId) {
                it.copy(sendState = com.material3tim.data.model.ChatSendState.SENDING)
            } else {
                it
            }
        }
        scope.launch {
            val source = AppDataSources.messageSource
            val ok = withContext(Dispatchers.IO) {
                when {
                    message.chatRecordMsgId != 0L ->
                        source?.resendMessage(chat.id, message.chatRecordMsgId) == true
                    // 文字 + 图片复合消息（乐观消息只有 parts、没有单图 imagePath）：按 parts 重建。
                    message.parts.any {
                        it.kind == com.material3tim.data.model.ChatPartKind.IMAGE &&
                            !it.imagePath.isNullOrBlank()
                    } && message.imagePath == null -> {
                        val images = message.parts.mapNotNull { part ->
                            val path = part.imagePath
                            if (part.kind == com.material3tim.data.model.ChatPartKind.IMAGE &&
                                !path.isNullOrBlank()
                            ) {
                                com.material3tim.data.model.PendingImage(
                                    path = path,
                                    width = part.imageWidth,
                                    height = part.imageHeight,
                                )
                            } else {
                                null
                            }
                        }
                        val text = message.parts
                            .filter { it.kind == com.material3tim.data.model.ChatPartKind.TEXT }
                            .joinToString("") { it.text }
                        source?.sendImagesWithText(
                            chatId = chat.id,
                            text = text,
                            images = images,
                            replyToMsgId = message.replyToMsgId,
                            replySenderUid = message.replyToSenderUid,
                            replySourceText = message.replyToContent,
                        ) == true
                    }
                    message.type == ChatMessageType.IMAGE && message.isEmojiImage &&
                        !message.mediaPath.isNullOrBlank() ->
                        source?.sendCustomEmoji(chat.id, message.mediaPath) == true
                    message.type == ChatMessageType.IMAGE && !message.mediaPath.isNullOrBlank() ->
                        source?.sendImage(
                            chat.id,
                            message.mediaPath,
                            message.imageWidth,
                            message.imageHeight,
                        ) == true
                    message.type == ChatMessageType.FILE && !message.mediaPath.isNullOrBlank() -> {
                        val path = message.mediaPath
                        source?.sendFile(
                            chat.id,
                            path,
                            message.content,
                            runCatching { File(path).length() }.getOrDefault(0L),
                        ) == true
                    }
                    message.type == ChatMessageType.VIDEO && !message.videoPath.isNullOrBlank() ->
                        source?.sendVideo(
                            chatId = chat.id,
                            filePath = message.videoPath,
                            thumbPath = message.videoThumbPath,
                            durationMs = message.videoSeconds * 1000L,
                            width = message.imageWidth,
                            height = message.imageHeight,
                        ) == true
                    // 超级表情 / 小黄脸 / 语音没有可重建的发送参数：没有真实 msgId 时不能退回发文本。
                    message.type == ChatMessageType.SUPER_EMOJI ||
                        message.type == ChatMessageType.SYS_FACE ||
                        message.type == ChatMessageType.VOICE -> false
                    message.replyToMsgId != 0L ->
                        source?.sendTextWithReply(
                            chatId = chat.id,
                            text = message.content,
                            replyToMsgId = message.replyToMsgId,
                            replySenderUid = message.replyToSenderUid,
                            replySourceText = message.replyToContent,
                        ) == true
                    else -> source?.sendText(chat.id, message.content) == true
                }
            }
            if (!ok) {
                failedLocalMessageIds = failedLocalMessageIds + localId
            } else {
                delay(300)
                loadLatestMessagesPage()
            }
        }
    }
    val onSend: (String) -> Unit = send@{ raw ->
        // 图片 + 文字复合消息：待发送图片优先，输入框文字作为同一个 MsgRecord 的 TextElement。
        val pendingImages = composer.pendingImages
        if (pendingImages.isNotEmpty()) {
            val text = raw.trim()
            val target = replyTarget
            replyTarget = null
            localSeq += 1
            val localMessageId = "local_${localSeq}"
            val selfProfile = ChatRepository.profile
            val previousSelf = baseMessages.asReversed().firstOrNull {
                it.isMe && !it.senderAvatarPath.isNullOrBlank()
            }
            val selfAvatarPath = previousSelf?.senderAvatarPath
                ?: selfProfile.avatarPath
                ?: com.material3tim.data.repository.LiveProfile.peek()?.avatarPath
            val imageOnlySingle = text.isEmpty() && pendingImages.size == 1
            val parts = buildList {
                if (text.isNotEmpty()) {
                    add(com.material3tim.data.model.ChatPart(
                        kind = com.material3tim.data.model.ChatPartKind.TEXT,
                        text = text,
                    ))
                }
                pendingImages.forEach { image ->
                    add(com.material3tim.data.model.ChatPart(
                        kind = com.material3tim.data.model.ChatPartKind.IMAGE,
                        imagePath = image.path,
                        imageWidth = image.width,
                        imageHeight = image.height,
                    ))
                }
            }
            val firstImage = pendingImages.first()
            localMessages = localMessages + ChatMessage(
                id = localMessageId,
                chatId = chat.id,
                senderName = meName,
                senderSeed = previousSelf?.senderSeed ?: selfProfile.avatarSeed,
                senderAvatarPath = selfAvatarPath,
                isMe = true,
                type = ChatMessageType.IMAGE,
                content = text.ifBlank { "[图片]" },
                timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                isRead = true,
                imagePath = if (imageOnlySingle) firstImage.path else null,
                imageWidth = if (imageOnlySingle) firstImage.width else 0,
                imageHeight = if (imageOnlySingle) firstImage.height else 0,
                mediaPath = if (imageOnlySingle) firstImage.path else null,
                parts = if (imageOnlySingle) emptyList() else parts,
                sendState = com.material3tim.data.model.ChatSendState.SENDING,
                replyToName = target?.senderName.orEmpty(),
                replyToContent = target?.content.orEmpty(),
                replyToMsgId = target?.chatRecordMsgId ?: 0L,
                replyToSenderUid = target?.senderUid.orEmpty(),
                timestampMs = System.currentTimeMillis(),
            )
            composer.clearPendingImages()
            composer.clearAtTargets()
            if (liveMessages) {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        val source = AppDataSources.messageSource
                        source?.sendImagesWithText(
                            chatId = chat.id,
                            text = text,
                            images = pendingImages,
                            replyToMsgId = target?.chatRecordMsgId ?: 0L,
                            replySenderUid = target?.senderUid.orEmpty(),
                            replySourceText = (target?.content ?: "").take(200),
                        ) ?: false
                    }
                    if (!ok) {
                        failedLocalMessageIds = failedLocalMessageIds + localMessageId
                    } else {
                        delay(300)
                        loadLatestMessagesPage()
                        withContext(Dispatchers.IO) {
                            com.material3tim.data.repository.LiveChats.refresh()
                        }
                    }
                }
            }
            return@send
        }
        val text = raw.trim()
        if (text.isNotEmpty()) {
            val target = replyTarget
            // 只发仍出现在文本里的 @ 片段（用户手动删掉 @昵称 后不再发送 at 元素）。
            val atTargets = composer.atTargets.filter { text.contains(it.display) }
            // 一按下发送就收起引用条（不等网络真正发出去），UI 无延迟
            replyTarget = null
            localSeq += 1
            val localMessageId = "local_${localSeq}"
            // 乐观消息也带上自己的真实头像路径：否则会先渲染「我」首字占位，reload 后再被真实头像顶掉，
            // 发送时看起来头像闪一下/渐隐。
            // LiveProfile 的头像可能因为启动时头像服务未就绪而为空：优先从已加载消息里取自己最近的头像路径。
            val selfProfile = ChatRepository.profile
            val previousSelf = baseMessages.asReversed().firstOrNull {
                it.isMe && !it.senderAvatarPath.isNullOrBlank()
            }
            val selfAvatarPath = previousSelf?.senderAvatarPath
                ?: selfProfile.avatarPath
                ?: com.material3tim.data.repository.LiveProfile.peek()?.avatarPath
            localMessages = localMessages + ChatMessage(
                id = localMessageId,
                chatId = chat.id,
                senderName = meName,
                senderSeed = previousSelf?.senderSeed ?: selfProfile.avatarSeed,
                senderAvatarPath = selfAvatarPath,
                isMe = true,
                type = ChatMessageType.TEXT,
                content = text,
                timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                isRead = true,
                sendState = com.material3tim.data.model.ChatSendState.SENDING,
                replyToName = target?.senderName.orEmpty(),
                replyToContent = target?.content.orEmpty(),
                replyToMsgId = target?.chatRecordMsgId ?: 0L,
                replyToSenderUid = target?.senderUid.orEmpty(),
                timestampMs = System.currentTimeMillis(),
            )
            if (liveMessages) {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        val source = AppDataSources.messageSource
                        when {
                            // 带 @：一次把 at 元素 + 引用一起发出去；没有 @ 时走原逻辑。
                            atTargets.isNotEmpty() -> source?.sendTextWithAt(
                                chatId = chat.id,
                                text = text,
                                atTargets = atTargets,
                                replyToMsgId = target?.chatRecordMsgId ?: 0L,
                                replySenderUid = target?.senderUid.orEmpty(),
                                replySourceText = (target?.content ?: "").take(200),
                            ) ?: false
                            target != null && target.chatRecordMsgId != 0L -> {
                                source?.sendTextWithReply(
                                    chatId = chat.id,
                                    text = text,
                                    replyToMsgId = target.chatRecordMsgId,
                                    replySenderUid = target.senderUid,
                                    replySourceText = target.content.take(200),
                                ) ?: false
                            }
                            else -> source?.sendText(chat.id, text) ?: false
                        }
                    }
                    if (!ok) {
                        failedLocalMessageIds = failedLocalMessageIds + localMessageId
                    } else {
                        // 不再用 reload 覆盖/删除乐观消息：300ms 后拉一次并合并真实 msgId。
                        delay(300)
                        loadLatestMessagesPage()
                        withContext(Dispatchers.IO) {
                            com.material3tim.data.repository.LiveChats.refresh()
                        }
                    }
                }
            }
            // 发送已提交：清空 @ 目标，避免下一条消息重复带 at 元素。
            composer.clearAtTargets()
        }
    }

    // 失败消息重发确认：M3E 用 ExpressiveConfirmDialog，Miuix 用 GlassConfirmDialog。
    when (LocalUiMode.current) {
        UiMode.Material -> com.material3tim.ui.component.material.ExpressiveConfirmDialog(
            show = retryMessage != null,
            title = stringResource(R.string.chat_resend_title),
            message = stringResource(R.string.chat_resend_message),
            confirmText = stringResource(R.string.chat_resend_confirm),
            onConfirm = { retryMessage?.let(onRetryFailedMessage) },
            onDismissRequest = { retryMessage = null },
        )
        UiMode.Miuix -> com.material3tim.ui.component.miuix.glass.GlassConfirmDialog(
            show = retryMessage != null,
            title = stringResource(R.string.chat_resend_title),
            summary = stringResource(R.string.chat_resend_message),
            confirmText = stringResource(R.string.chat_resend_confirm),
            cancelText = stringResource(R.string.cancel),
            onConfirm = { retryMessage?.let(onRetryFailedMessage) },
            onDismissRequest = { retryMessage = null },
        )
    }

    // 切换会话时强制销毁旧页面子树、重建 Composition（remember/focus/输入状态全部重置），
    // 避免旧 BasicTextField 的焦点目标/IME 输入连接被复用；key 只包裹页面内容，不影响转场与返回栈。
    key(chat.id) {
        LaunchedEffect(Unit) {
            Log.d("Material3Tim", "ime: chat detail keyed chat=${chat.id}")
        }
        // 按 chatId 复用 LazyListState：聊天记录/图片页返回时无需手动恢复滚动位置。
        val chatScrollHolder = remember(chat.id) { ChatScrollStateStore.holder(chat.id) }
        val chatListLazyState = chatScrollHolder.listState
        // 离开聊天页时判断去向：去子页面（聊天记录/图片/资料等）返回时保留位置；
        // 直接回会话列表则下次视为重新打开，需要滚到底部。
        val navForScroll = LocalNavigator.current
        androidx.compose.runtime.DisposableEffect(chat.id) {
            onDispose {
                val top = navForScroll.current()
                // 双栏：pane 里被资料/群信息覆盖时视为「去子页面」，返回时保留滚动位置。
                val paneStillShowsChat = paneOnBack != null &&
                    ChatPaneState.backStack.any { it is PaneEntry.Chat && it.chatId == chat.id }
                val toChild = paneStillShowsChat ||
                    top is Route.ChatRecord ||
                    top is Route.ChatImage ||
                    top is Route.ChatVideo ||
                    top is Route.Forward ||
                    top is Route.ChatInfo ||
                    top is Route.ChatSearch
                chatScrollHolder.leftToChild = toChild
                if (!toChild) {
                    chatScrollHolder.initialScrollDone = false
                }
            }
        }
        // bot 内联命令：群聊自动前置 @bot（at 元素带真实 uid 才能唤醒），私聊纯命令。
        val onInlineCmd: (String, Boolean, ChatMessage) -> Unit = { command, autoSend, msg ->
            val botAt = if (chat.isGroup && msg.senderUid.isNotBlank()) {
                AtTarget(
                    display = "@" + msg.senderName.ifBlank { msg.senderUin.ifBlank { "机器人" } },
                    uid = msg.senderUid,
                )
            } else {
                null
            }
            composer.setInlineCommand(botAt, command)
            if (autoSend) {
                onSend(composer.text)
                composer.clearText()
            }
        }
        CompositionLocalProvider(
            LocalChatListScrollState provides chatListScrollState,
            LocalChatDataLineKind provides chat.dataLineKind,
            com.material3tim.ui.component.markdown.LocalMarkdownInlineCmd provides onInlineCmd,
        ) {
        when (LocalUiMode.current) {
            UiMode.Miuix -> ChatDetailMiuix(
            chat = chat,
            messages = messages,
            composer = composer,
            listState = chatListLazyState,
            onBack = onBack,
            onOpenInfo = onOpenInfo,
            onSend = onSend,
            onAvatarClick = onAvatarClick,
            onStartPrivateChat = onStartPrivateChat,
            onArkGroupNoticeClick = onArkGroupNoticeClick,
            onAtSender = onAtSender,
            onAddToFavorite = onAddToFavorite,
            onStartVoiceRecord = onStartVoiceRecord,
            onExternalContent = onExternalContent,
            onClipboardImagePaste = onClipboardImagePaste,
            initialMessagesLoaded = initialMessagesLoaded,
            replyTarget = replyTarget,
            onReplyRequest = { replyTarget = it },
            onClearReply = { replyTarget = null },
            onReplyQuoteClick = onReplyQuoteClick,
            jumpTarget = pendingJumpMessage,
            onJumpConsumed = { pendingJumpMessage = null },
            memberRoles = memberRoles,
            newerGapActive = hasNewerGap,
            newerGapBoundary = olderMessages.size,
            onRequestNewerMessages = onRequestNewerMessages,
            selectionMode = selectionMode,
            selectedMessageIds = selectedMessageIds,
            onToggleSelectMessage = onToggleSelectMessage,
            onEnterSelection = onEnterSelection,
            onExitSelection = onExitSelection,
            onForwardSelected = onForwardSelected,
            onForwardMessage = onForwardMessage,
            onPlusOne = onPlusOne,
            plusOneMessageIds = plusOneMessageIds,
            failedMessageIds = failedLocalMessageIds,
            // 点感叹号只是打开确认弹窗，真正重发在弹窗确认后执行。
            onRetryFailedMessage = { message -> retryMessage = message },
            showPlusOne = showDoubleTapPlusOne,
            showTopBarAvatar = showChatTopBarAvatar,
            allowImeDrag = allowImeDrag,
            onDeleteMessage = onDeleteMessage,
            onRecallMessage = onRecallMessage,
            onFileClick = onFileClick,
            downloadingFileMsgId = downloadingFileMsgId,
            fileDownloadProgress = fileDownloadProgress,
            atMembers = atMembers,
            atMembersLoading = atMembersLoading,
            atMembersFailed = atMembersFailed,
            onAtMembersRequested = onRequestAtMembers,
            atSheetVisible = composer.atPickerOpen,
            onAtConfirm = { targets -> composer.selectAts(targets) },
            onAtDismiss = composer::dismissAtPicker,
            canRecallOthers = canRecallOthers,
            onLoadOlder = onLoadOlder,
            isLoadingOlder = isLoadingOlder,
            hasMoreOlder = hasMoreOlder,
            onAttachAction = onAttachAction,
            onCameraAction = onCameraAction,
            onSendCustomEmoji = ::sendCustomEmoji,
            onSendStickerPackEmoji = onSendStickerPackEmoji,
            onSendSuperEmoji = onSendSuperEmoji,
            onSendSystemFace = onSendSystemFace,
            imeController = imeController,
        )

        UiMode.Material -> ChatDetailMaterial(
            chat = chat,
            messages = messages,
            composer = composer,
            listState = chatListLazyState,
            onBack = onBack,
            onOpenInfo = onOpenInfo,
            onSend = onSend,
            onAvatarClick = onAvatarClick,
            onStartPrivateChat = onStartPrivateChat,
            onArkGroupNoticeClick = onArkGroupNoticeClick,
            onAtSender = onAtSender,
            onAddToFavorite = onAddToFavorite,
            onStartVoiceRecord = onStartVoiceRecord,
            onExternalContent = onExternalContent,
            onClipboardImagePaste = onClipboardImagePaste,
            initialMessagesLoaded = initialMessagesLoaded,
            replyTarget = replyTarget,
            onReplyRequest = { replyTarget = it },
            onClearReply = { replyTarget = null },
            onReplyQuoteClick = onReplyQuoteClick,
            jumpTarget = pendingJumpMessage,
            onJumpConsumed = { pendingJumpMessage = null },
            memberRoles = memberRoles,
            newerGapActive = hasNewerGap,
            newerGapBoundary = olderMessages.size,
            onRequestNewerMessages = onRequestNewerMessages,
            selectionMode = selectionMode,
            selectedMessageIds = selectedMessageIds,
            onToggleSelectMessage = onToggleSelectMessage,
            onEnterSelection = onEnterSelection,
            onExitSelection = onExitSelection,
            onForwardSelected = onForwardSelected,
            onForwardMessage = onForwardMessage,
            onPlusOne = onPlusOne,
            plusOneMessageIds = plusOneMessageIds,
            failedMessageIds = failedLocalMessageIds,
            // 点感叹号只是打开确认弹窗，真正重发在弹窗确认后执行。
            onRetryFailedMessage = { message -> retryMessage = message },
            showPlusOne = showDoubleTapPlusOne,
            showTopBarAvatar = showChatTopBarAvatar,
            allowImeDrag = allowImeDrag,
            onDeleteMessage = onDeleteMessage,
            onRecallMessage = onRecallMessage,
            onFileClick = onFileClick,
            downloadingFileMsgId = downloadingFileMsgId,
            fileDownloadProgress = fileDownloadProgress,
            atMembers = atMembers,
            atMembersLoading = atMembersLoading,
            atMembersFailed = atMembersFailed,
            onAtMembersRequested = onRequestAtMembers,
            atSheetVisible = composer.atPickerOpen,
            onAtConfirm = { targets -> composer.selectAts(targets) },
            onAtDismiss = composer::dismissAtPicker,
            canRecallOthers = canRecallOthers,
            onLoadOlder = onLoadOlder,
            isLoadingOlder = isLoadingOlder,
            hasMoreOlder = hasMoreOlder,
            onAttachAction = onAttachAction,
            onCameraAction = onCameraAction,
            onSendCustomEmoji = ::sendCustomEmoji,
            onSendStickerPackEmoji = onSendStickerPackEmoji,
            onSendSuperEmoji = onSendSuperEmoji,
            onSendSystemFace = onSendSystemFace,
            imeController = imeController,
        )
        }
        }
    }
}

/**
 * 聊天消息列表滚动状态（CompositionLocal 下发）：
 * 滚动中暂停动图/延迟新图解码，降低 fling 期间的解码与绘制压力。
 * 由 ChatDetailMaterial/Miuix 用 snapshotFlow(listState.isScrollInProgress) 写入，气泡读取。
 */
internal class ChatListScrollState {
    var isScrolling: Boolean by androidx.compose.runtime.mutableStateOf(false)
}

internal val LocalChatListScrollState = compositionLocalOf<ChatListScrollState?> { null }

/** 当前聊天是否是 DataLine 设备会话（0=普通；1/2/3/4 见 DataLine）。聊天消息头像据此渲染设备图标。 */
internal val LocalChatDataLineKind = androidx.compose.runtime.staticCompositionLocalOf { 0 }

/** 聊天列表滚动锚点（用于加载更早消息时保持视口）。 */
internal data class ChatScrollAnchor(
    val count: Int,
    val lastId: String?,
    val atBottom: Boolean,
)

/**
 * 合并「已加载的更早消息」与「最新一页 + 本地发送」：按 id 去重并保持升序，
 * 然后用 timestampMs 重新计算时间分隔条（跨批次衔接正确）。
 */
internal fun mergeHistoryMessages(
    older: List<ChatMessage>,
    latest: List<ChatMessage>,
): List<ChatMessage> {
    if (older.isEmpty() && latest.none { it.id.startsWith("local_") }) return latest
    val realMessages = latest.filterNot { it.id.startsWith("local_") }
    val pendingLocal = latest.filter { it.id.startsWith("local_") }
    // 真实消息（含引用）已经出现在服务端列表里后，同内容的本地区气泡要去掉，避免双气泡。
    // 但真实媒体消息可能暂时缺路径：先把本地预览合并进真实消息，再隐藏本地气泡，避免图片/视频闪没。
    val adoptedReal = HashMap<String, ChatMessage>()
    val activeLocal = pendingLocal.filter { local ->
        val matched = realMessages
            .filter { isOptimisticEcho(local, it, windowMs = 15_000L) }
            .minByOrNull { kotlin.math.abs(it.timestampMs - local.timestampMs) }
        if (matched != null) {
            adoptedReal[matched.id] = matched.withLocalMediaFallback(local)
            false
        } else {
            true
        }
    }
    val all = latest
        .filterNot { it.id.startsWith("local_") }
        .map { adoptedReal[it.id] ?: it } + activeLocal
    val seen = HashSet<String>(older.size + all.size)
    val merged = ArrayList<ChatMessage>(older.size + all.size)
    older.forEach { if (seen.add(it.id)) merged.add(it) }
    all.forEach { if (seen.add(it.id)) merged.add(it) }

    // 乐观消息必须和真实消息一起按时间排序，不能简单把 local 追加到末尾：
    // 否则自己发的消息会一直卡在最底部，别人后发的消息反而显示在它上方。
    // 同时间戳时：真实消息按 seq 排；local_xxx 按发送序号排；最后用 id 保证稳定。
    val ordered = merged.sortedWith(
        compareBy<ChatMessage> { it.timestampMs }
            .thenBy { it.seq }
            .thenBy { message ->
                if (message.id.startsWith("local_")) {
                    message.id.removePrefix("local_").toIntOrNull() ?: Int.MAX_VALUE
                } else {
                    -1
                }
            }
            .thenBy { it.id },
    )

    var previousTime = 0L
    return ordered.map { message ->
        val time = message.timestampMs
        if (time <= 0L) {
            message
        } else {
            val needSeparator = previousTime == 0L || time - previousTime >= 5 * 60 * 1000L
            previousTime = time
            if (needSeparator) {
                message.copy(timeSeparator = formatHistorySeparator(time))
            } else {
                message.copy(timeSeparator = null)
            }
        }
    }
}

/** 历史消息时间分隔条文案（今天/昨天/M月d日 + HH:mm）。 */
internal fun formatHistorySeparator(timeMillis: Long): String {
    val now = java.util.Calendar.getInstance()
    val target = java.util.Calendar.getInstance().apply { this.timeInMillis = timeMillis }
    val sameYear = now.get(java.util.Calendar.YEAR) == target.get(java.util.Calendar.YEAR)
    val sameDay = sameYear &&
        now.get(java.util.Calendar.DAY_OF_YEAR) == target.get(java.util.Calendar.DAY_OF_YEAR)
    val yesterday = run {
        val y = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -1) }
        sameYear && y.get(java.util.Calendar.DAY_OF_YEAR) == target.get(java.util.Calendar.DAY_OF_YEAR)
    }
    val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timeMillis))
    return when {
        sameDay -> "今天 $clock"
        yesterday -> "昨天 $clock"
        sameYear -> "${target.get(java.util.Calendar.MONTH) + 1}月${target.get(java.util.Calendar.DAY_OF_MONTH)}日 $clock"
        else -> SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.getDefault()).format(Date(timeMillis))
    }
}

/** 聊天详情加载占位：标题「群聊」+ 骨架/失败重试（群助手群解析期间不显示「聊天」空页）。 */
@Composable
private fun ChatDetailPlaceholder(
    loading: Boolean,
    failed: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    val color: Color
    val container: Color
    when (LocalUiMode.current) {
        UiMode.Material -> {
            color = MaterialTheme.colorScheme.onSurface
            container = MaterialTheme.colorScheme.surfaceContainer
        }

        UiMode.Miuix -> {
            color = MiuixTheme.colorScheme.onSurface
            container = MiuixTheme.colorScheme.background
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(container)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.chat_detail_back),
                tint = color,
            )
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.chat_group),
                color = color,
            )
            Spacer(Modifier.height(12.dp))
            if (failed) {
                Text(
                    text = stringResource(R.string.group_files_load_failed),
                    color = color,
                )
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.group_files_retry))
                }
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = color,
                )
            }
        }
    }
}

/** 会话不存在时的兜底页（正常导航链路不会走到这里）。 */
@Composable
internal fun MissingPage(title: String, onBack: () -> Unit) {
    val color: Color
    val container: Color
    when (LocalUiMode.current) {
        UiMode.Material -> {
            color = MaterialTheme.colorScheme.onSurface
            container = MaterialTheme.colorScheme.surfaceContainer
        }

        UiMode.Miuix -> {
            color = MiuixTheme.colorScheme.onSurface
            container = MiuixTheme.colorScheme.background
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(container)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.chat_detail_back),
                tint = color,
            )
        }
        Text(
            text = title,
            color = color,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** 单聊资料页里展示的示例 TIM 号。 */
internal fun sampleTimId(avatarSeed: Int): String =
    (avatarSeed.toLong() * 1111L + 31415926L).toString()

/** 群聊/单聊顶栏副标题。 */
@Composable
internal fun chatSubtitle(chat: ChatItem): String? = when {
    chat.dataLineKind != 0 -> stringResource(R.string.chat_dataline_subtitle)
    chat.isGroup && chat.memberCount > 0 -> stringResource(R.string.chat_member_count, chat.memberCount)
    chat.isOnline -> stringResource(R.string.chat_online)
    else -> null
}

/** 聊天页通用视觉常量（两种 UI 模式共用）。 */

/** 分组末尾头像下移量：让头像底边对齐气泡底边（跳过气泡下方的时间 / 已读行）。 */
internal val ChatAvatarMetaLift = 18.dp

/** 聊天加号「照片」多选上限（系统 Photo Picker 单次最多可选张数）。 */
private const val MAX_PICK_IMAGES = 9

/** 与 bridge 一致的日志 tag：视频/图片选择与发送链路。 */
private const val MediaLogTag = "Material3Tim"

/** 创建系统相机拍照输出用的 MediaStore Uri（无需 FileProvider）。 */
/**
 * ARK 卡片点击跳转（M3E/Miuix 共用）：
 * 1) 宿主要求优先走 TIM 的 JumpActivity（classLoader + 显式组件名两种方式）；
 * 2) 失败回退系统 ACTION_VIEW；
 * 3) 都失败 Toast 提示，不影响其它消息。
 */
internal fun openArkJump(context: Context, url: String) {
    if (url.isBlank()) return
    val uri = Uri.parse(url)
    // 普通 http(s) 链接直接交给系统浏览器/对应 App；TIM JumpActivity 对 m.q.qq.com
    // 之类的小程序通用链接会立刻销毁、什么都不打开，所以 http(s) 不走它。
    if (uri.scheme?.startsWith("http", ignoreCase = true) == true) {
        val opened = runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.isSuccess
        if (opened) return
    }
    val jumpActivityName = "com.tencent.mobileqq.activity.JumpActivity"
    val byClassLoader = runCatching {
        val clazz = context.classLoader.loadClass(jumpActivityName)
        context.startActivity(
            Intent(context, clazz).apply {
                data = uri
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }.isSuccess
    if (byClassLoader) return
    val byComponent = runCatching {
        context.startActivity(
            Intent().apply {
                setClassName(context.packageName, jumpActivityName)
                data = uri
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }.isSuccess
    if (byComponent) return
    val byActionView = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }.isSuccess
    if (!byActionView) {
        android.widget.Toast.makeText(
            context,
            context.getString(R.string.feature_coming_soon),
            android.widget.Toast.LENGTH_SHORT,
        ).show()
    }
}

/** 红包已领取状态在 bridge 里的 grabState 值（暂定 1，构建后按实测调整）。 */
private const val RedPacketGrabStateGrabbed = 1

/** 红包是否带可领取数据（billNo + authkey 都由 bridge 解析出来时才能点击打开原生领取）。 */
internal fun ChatMessage.canOpenRedPacket(): Boolean =
    redPacketBillNo.isNotBlank() && redPacketAuthkey.isNotBlank()

/** 红包是否已领取：已领取金额 > 0 或 grabState 表示已领取。 */
internal fun ChatMessage.isRedPacketGrabbed(): Boolean =
    redPacketGrabbedAmount > 0L || redPacketGrabState == RedPacketGrabStateGrabbed

/** 录像输出 uri：MediaStore.Video 预创建 M3TIM_<ts>.mp4（video/mp4），供 CaptureVideo 写入。 */
private fun createCameraVideoUri(context: Context): Uri? = runCatching {
    val values = ContentValues().apply {
        put(
            MediaStore.Video.Media.DISPLAY_NAME,
            "M3TIM_${System.currentTimeMillis()}.mp4",
        )
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
    }
    context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
}.getOrNull()

private fun createCameraImageUri(context: Context): Uri? = runCatching {
    val values = ContentValues().apply {
        put(
            MediaStore.Images.Media.DISPLAY_NAME,
            "M3TIM_${System.currentTimeMillis()}.jpg",
        )
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
    }
    context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
}.getOrNull()

/** 把选择器返回的 Uri 复制到 cacheDir，返回本地文件（TIM 内核发送需要本地路径）。 */
private fun copyUriToCache(context: Context, uri: Uri, fallbackName: String): File? = runCatching {
    val displayName = queryDisplayName(context, uri)?.takeIf { it.isNotBlank() } ?: fallbackName
    val safeName = displayName.replace('/', '_').replace('\\', '_')
    // 每个文件单独一个子目录，文件名保持原始名字：
    // TIM 的 createFileElement(path) 会直接用文件名当消息里的文件名，前缀会显示到对方/PC 上。
    // 目录带 nanoTime：多选同一毫秒拷贝多张图时也不会互相覆盖（文件名仍保留原显示名）。
    val dir = File(
        context.cacheDir,
        "chat_media/${System.currentTimeMillis()}_${System.nanoTime()}",
    ).apply { mkdirs() }
    val target = File(dir, safeName)
    context.contentResolver.openInputStream(uri)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    } ?: return@runCatching null
    target
}.getOrNull()

/**
 * 相册选中的视频复制到缓存：文件名保留原显示名的 base + 按 MIME 推断的正确扩展名，
 * 绝不把视频写成 .jpg（copyAndSendPickedImage 的命名只用于图片）。
 */
private fun copyPickedVideoToCache(context: Context, uri: Uri, index: Int, mime: String): File? {
    val displayName = queryDisplayName(context, uri)
    val extension = videoExtensionFor(mime, displayName)
    val baseName = displayName
        ?.substringBeforeLast('.')
        ?.replace('/', '_')
        ?.replace('\\', '_')
        ?.takeIf { it.isNotBlank() }
        ?: "video_${System.nanoTime()}_$index"
    val dir = File(
        context.cacheDir,
        "chat_media/${System.currentTimeMillis()}_${System.nanoTime()}",
    ).apply { mkdirs() }
    val target = File(dir, baseName + extension)
    Log.i(
        MediaLogTag,
        "copyVideo start: uri=$uri mime=$mime displayName=$displayName ext=$extension " +
            "target=${target.absolutePath}",
    )
    val copied = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return@runCatching null
        target
    }.onFailure {
        Log.w(MediaLogTag, "copyVideo failed: uri=$uri target=${target.absolutePath}", it)
    }.getOrNull()
    Log.i(
        MediaLogTag,
        "copyVideo done: path=${copied?.absolutePath} size=${copied?.length() ?: -1L}",
    )
    return copied
}

/** 视频常见扩展名（MIME 为空时的兜底判断）。 */
private val VideoFileExtensions = setOf("mp4", "mov", "3gp", "3gpp", "webm", "mkv", "avi", "m4v")

/** 显示名是否像视频文件（扩展名判断）。 */
private fun isVideoDisplayName(displayName: String?): Boolean {
    val ext = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
    return ext in VideoFileExtensions
}

/** 视频缓存文件扩展名：优先 MIME，其次显示名自带扩展名，兜底 .mp4。 */
private fun videoExtensionFor(mime: String, displayName: String?): String {
    val lower = mime.lowercase()
    when {
        lower.contains("mp4") -> return ".mp4"
        lower.contains("quicktime") || lower.contains("mov") -> return ".mov"
        lower.contains("3gpp") -> return ".3gp"
        lower.contains("webm") -> return ".webm"
        lower.contains("matroska") || lower.contains("mkv") -> return ".mkv"
        lower.contains("avi") -> return ".avi"
    }
    val nameExt = displayName
        ?.substringAfterLast('.', "")
        ?.takeIf { ext -> ext.length in 2..5 && ext.all { ch -> ch.isLetterOrDigit() } }
    return if (nameExt != null) ".$nameExt" else ".mp4"
}

private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
    }
}.getOrNull()

private fun decodeImageSize(file: File): Pair<Int, Int> = runCatching {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, options)
    options.outWidth to options.outHeight
}.getOrDefault(0 to 0)

// ─────────────── 输入区外部内容：拖放 & 剪贴板图片粘贴 ───────────────

/**
 * 聊天页拖放目标：**无条件声明可接收**——厂商框架（荣耀 HnContentReg 等）要求拖入区有
 * 接收者才放行跨应用拖拽，且部分厂商拖拽 DRAG_STARTED 时不带 ClipData，不能拿它当门槛。
 * [onHoverChanged]：拖影进入/离开页面（输入框变色提示「可放到这」）。
 * 全事件日志（tag Material3Tim，前缀 chat-drop:），用于定位拖拽事件是否到达本页。
 */
@Composable
internal fun chatMediaDropModifier(
    onExternalContent: (List<Uri>, String?) -> Unit,
    onHoverChanged: (Boolean) -> Unit = {},
): Modifier {
    // onDrop 等是普通回调，Activity 需在组合期捕获。
    val activity = LocalContext.current as? android.app.Activity
    val target = remember {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                Log.d("Material3Tim", "chat-drop: started ${clipInfoSafe(event)}")
            }

            override fun onEntered(event: DragAndDropEvent) {
                Log.d("Material3Tim", "chat-drop: entered")
                onHoverChanged(true)
            }

            override fun onExited(event: DragAndDropEvent) {
                Log.d("Material3Tim", "chat-drop: exited")
                onHoverChanged(false)
            }

            override fun onEnded(event: DragAndDropEvent) {
                Log.d("Material3Tim", "chat-drop: ended")
                onHoverChanged(false)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                val dragEvent = event.toAndroidDragEvent()
                val clip = dragEvent?.clipData
                Log.d("Material3Tim", "chat-drop: drop ${clipInfoSafe(event)}")
                if (clip == null) return false
                val uris = (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
                val text = (0 until clip.itemCount)
                    .map { clip.getItemAt(it).coerceToText(null) }
                    .firstOrNull { !it.isNullOrBlank() }
                    ?.toString()
                if (uris.isEmpty() && text == null) return false
                // 跨应用拖入的 URI 要显式申请读权限，复制到缓存才读得出来。
                if (uris.isNotEmpty()) {
                    activity?.let { runCatching { it.requestDragAndDropPermissions(dragEvent) } }
                }
                onExternalContent(uris, text)
                return true
            }
        }
    }
    return Modifier.dragAndDropTarget(
        shouldStartDragAndDrop = { event ->
            Log.d("Material3Tim", "chat-drop: shouldStart ${clipInfoSafe(event)}")
            true
        },
        target = target,
    )
}

private fun clipInfoSafe(event: DragAndDropEvent): String {
    val clip = runCatching { event.toAndroidDragEvent()?.clipData }.getOrNull() ?: return "clip=null"
    val desc = clip.description
    val mimes = (0 until desc.mimeTypeCount).joinToString { desc.getMimeType(it) }
    return "items=${clip.itemCount} mime=[$mimes] firstUri=${clip.getItemAt(0)?.uri}"
}

/** 剪贴板是否含图片：只读 primaryClipDescription，不触发系统「已粘贴」提示。 */
private fun clipboardHasImageDescription(context: Context): Boolean = runCatching {
    val cm = context.getSystemService(android.content.ClipboardManager::class.java) ?: return false
    cm.primaryClipDescription?.hasMimeType("image/*") == true
}.getOrDefault(false)

/** 读剪贴板里的第一个图片 Uri（用户点「粘贴」时才读，此时读剪贴板是用户意图）。 */
private fun primaryClipImageUri(context: Context): Uri? {
    val cm = context.getSystemService(android.content.ClipboardManager::class.java) ?: return null
    val clip = runCatching { cm.primaryClip }.getOrNull() ?: return null
    return (0 until clip.itemCount)
        .map { clip.getItemAt(it) }
        .firstOrNull { it.uri != null }
        ?.uri
}

/**
 * 长按工具栏的图片粘贴拦截：剪贴板含图片时「粘贴」= 图片进待发条（[onPasteImage] 返回
 * true 表示已消费），否则回落默认文本粘贴（富文本自动降级纯文本）。value 版
 * BasicTextField 不支持 contentReceiver，就地图片粘贴经此实现。
 */
internal class ImagePasteTextToolbar(
    private val delegate: androidx.compose.ui.platform.TextToolbar,
    private val onPasteImage: () -> Boolean,
) : androidx.compose.ui.platform.TextToolbar {
    override fun showMenu(
        rect: androidx.compose.ui.geometry.Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        val paste = if (onPasteRequested == null) {
            null
        } else {
            {
                if (!onPasteImage()) onPasteRequested()
            }
        }
        delegate.showMenu(rect, onCopyRequested, paste, onCutRequested, onSelectAllRequested)
    }

    override fun hide() = delegate.hide()

    override val status: androidx.compose.ui.platform.TextToolbarStatus
        get() = delegate.status
}

internal fun formatMediaSize(bytes: Long): String = when {
    bytes <= 0L -> ""
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
    bytes < 1024L * 1024L * 1024L ->
        String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> String.format(Locale.getDefault(), "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}
