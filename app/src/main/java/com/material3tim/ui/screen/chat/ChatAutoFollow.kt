package com.material3tim.ui.screen.chat

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext

/**
 * 聊天页「新消息自动到底部」的共享状态机（M3E / Miuix 共用，避免两套 UI 各写一份）。
 *
 * 规则：
 * - 自己发送的消息：无论当前在哪都跟随到底部；
 * - 别人发来的消息：只有当前确实在底部（`canScrollForward == false`）才跟随，翻历史时不打断；
 * - 聊天页不在导航栈顶层（正在看聊天记录/图片等）时不滚动；
 * - 跟随动画执行期间抑制「回到最底部」按钮，避免按钮闪一下。
 */
@Stable
internal class ChatAutoFollowState(
    val canScrollForward: Boolean,
    private val nearBottom: Boolean,
    private val suppressBottomButton: Boolean,
    /** 用户向上滚开后，下面新增（尚未看到）的新消息数量。 */
    val newMessagesBelowCount: Int,
) {
    /** 「回到最底部」按钮是否应显示：离真正底部超过「两个气泡高度」才显示。 */
    val bottomButtonVisible: Boolean
        get() = !nearBottom && !suppressBottomButton
}

/**
 * 距离底部是否不超过「两个正常一行文本气泡的高度」。
 *
 * 高度不硬编码：从当前可见的 TEXT 消息里取较短文本条目的高度中位数作为“一个气泡”；
 * 没有文本消息时退回可见 item 高度中位数。下方还有未组合的消息时按气泡数累计估算距离。
 */
private fun LazyListState.estimateBubbleHeightPx(messages: List<ChatMessage>): Float {
    if (messages.isEmpty()) return 1f
    val info = layoutInfo
    val textHeights = info.visibleItemsInfo.mapNotNull { visible ->
        val message = messages.getOrNull(visible.index)
        if (message?.type == ChatMessageType.TEXT && message.content.length <= 30) {
            visible.size
        } else {
            null
        }
    }.sorted()
    val allHeights = info.visibleItemsInfo.map { it.size }.sorted()
    return (
        textHeights.getOrNull(textHeights.size / 2)
            ?: allHeights.getOrNull(allHeights.size / 2)
            ?: 1
        ).toFloat().coerceAtLeast(1f)
}

private fun LazyListState.isNearBottom(messages: List<ChatMessage>): Boolean {
    if (!canScrollForward) return true
    val info = layoutInfo
    val lastVisible = info.visibleItemsInfo.lastOrNull() ?: return false
    if (messages.isEmpty()) return true
    val bubblePx = estimateBubbleHeightPx(messages)
    val contentBottom = info.viewportEndOffset - info.afterContentPadding
    val gap = (lastVisible.offset + lastVisible.size - contentBottom).coerceAtLeast(0)
    val itemsBelow = (messages.lastIndex - lastVisible.index).coerceAtLeast(0)
    val remainingPx = gap + itemsBelow * bubblePx
    return remainingPx <= bubblePx * 2f
}

/**
 * 新消息刚刚插入时的布局里，判断「插入前」是否在底部附近。
 * 直接看当前 nearBottom 会被新消息自身高度影响（一个很大的表情会把距离瞬间推超阈值），
 * 所以这里按插入前的消息数找到当时最后一条，判断它到视口底部的距离。
 */
private fun LazyListState.wasNearBottomBefore(prevCount: Int, messages: List<ChatMessage>): Boolean {
    if (!canScrollForward) return true
    val oldLastIndex = prevCount - 1
    if (oldLastIndex < 0) return true
    val info = layoutInfo
    val bubblePx = estimateBubbleHeightPx(messages)
    val oldLastInfo = info.visibleItemsInfo.firstOrNull { it.index == oldLastIndex }
        ?: return false
    val contentBottom = info.viewportEndOffset - info.afterContentPadding
    val gap = (oldLastInfo.offset + oldLastInfo.size - contentBottom).coerceAtLeast(0)
    return gap <= bubblePx * 2f
}

/** 跟随动画的弹簧/缓动由各 UI 传入（M3E spatial spring / Miuix folme spring）。 */
@Composable
internal fun rememberChatAutoFollow(
    chatId: String,
    listState: LazyListState,
    messages: List<ChatMessage>,
    isChatPageTop: Boolean,
    followSpec: AnimationSpec<Float>,
): ChatAutoFollowState {
    var canScrollForward by remember { mutableStateOf(false) }
    var nearBottom by remember { mutableStateOf(true) }
    val latestMessages = rememberUpdatedState(messages)
    var suppressBottomButton by remember(chatId) { mutableStateOf(false) }
    // 用递增 trigger 而不是 Boolean 作为 LaunchedEffect key：effect 内部写回 key 会取消当前协程。
    var followRequestId by remember(chatId) { mutableIntStateOf(0) }
    var followJob by remember(chatId) { mutableStateOf<Job?>(null) }
    // 用户离开底部时的最后一条消息 id：下面新增消息数量 = 它之后的消息数（不统计之前已有的历史）。
    var bottomAnchorMessageId by remember(chatId) { mutableStateOf<String?>(null) }
    var newMessagesBelowCount by remember(chatId) { mutableIntStateOf(0) }
    var scrollAnchor by remember(chatId) {
        mutableStateOf(ChatScrollAnchor(count = -1, lastId = null, atBottom = true))
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.canScrollForward }.collect { canScrollForward = it }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isNearBottom(latestMessages.value) }.collect { nearBottom = it }
    }
    LaunchedEffect(messages.size, messages.lastOrNull()?.id, canScrollForward) {
        val lastId = messages.lastOrNull()?.id
        if (nearBottom) {
            // 距底不超过两个气泡：视为在底部，同步锚点并清零角标。
            bottomAnchorMessageId = lastId
            newMessagesBelowCount = 0
        } else {
            val anchorId = bottomAnchorMessageId
            if (anchorId == null) {
                bottomAnchorMessageId = lastId
                newMessagesBelowCount = 0
            } else {
                val anchorIndex = messages.indexOfFirst { it.id == anchorId }
                if (anchorIndex >= 0) {
                    newMessagesBelowCount = (messages.size - anchorIndex - 1).coerceAtLeast(0)
                }
            }
        }
    }
    // 抑制按钮只是过渡态，到时间自动恢复（纯状态驱动，避免用 System.currentTimeMillis 判断导致不重组）。
    LaunchedEffect(suppressBottomButton) {
        if (suppressBottomButton) {
            kotlinx.coroutines.delay(2_000)
            suppressBottomButton = false
        }
    }
    LaunchedEffect(followRequestId) {
        if (followRequestId == 0) return@LaunchedEffect
        if (messages.isEmpty()) return@LaunchedEffect
        val job = currentCoroutineContext()[Job]
        followJob = job
        suppressBottomButton = true
        try {
            listState.animateToBottomWithSpring(followSpec, messages.lastIndex)
            kotlinx.coroutines.delay(120)
        } finally {
            if (followJob === job) followJob = null
            suppressBottomButton = false
        }
    }
    // 用户一上手拖动，立即取消正在执行的自动跟随动画：发送后短时间内往上滑不能被拉回底部。
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                followJob?.cancel()
                followJob = null
                suppressBottomButton = false
            }
        }
    }
    // 关键：在组合阶段抓一份「新消息插入前」的 nearBottom 快照。
    // effect 内直接读 nearBottom 时，布局已经按新消息重新计算过，大表情会把状态更新成 false，
    // 导致「插入前明明在底部附近」却被判定为不跟随。
    val nearBottomBeforeNewMessage = nearBottom
    LaunchedEffect(messages.size, messages.lastOrNull()?.id) {
        if (messages.isEmpty()) return@LaunchedEffect
        val prev = scrollAnchor
        val newLastId = messages.lastOrNull()?.id
        // 使用组合阶段抓到的插入前快照：大表情不会影响这个判断。
        val atBottomNow = nearBottomBeforeNewMessage
        if (prev.count >= 0 && newLastId != prev.lastId) {
            val lastIsMe = messages.lastOrNull()?.isMe == true
            if (isChatPageTop && (lastIsMe || atBottomNow)) {
                followRequestId += 1
                suppressBottomButton = true
            }
        }
        scrollAnchor = ChatScrollAnchor(
            count = messages.size,
            lastId = newLastId,
            atBottom = atBottomNow,
        )
    }

    return ChatAutoFollowState(
        canScrollForward = canScrollForward,
        nearBottom = nearBottom,
        suppressBottomButton = suppressBottomButton,
        newMessagesBelowCount = newMessagesBelowCount,
    )
}
