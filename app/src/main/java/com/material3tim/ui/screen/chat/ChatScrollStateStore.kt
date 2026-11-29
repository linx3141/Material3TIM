package com.material3tim.ui.screen.chat

import androidx.compose.foundation.lazy.LazyListState

/**
 * 聊天页列表滚动状态的多页面持有者。
 *
 * 聊天页在打开聊天记录/图片查看器/资料页时可能被 NavDisplay 从组合中移除；
 * 如果每次都新建 [LazyListState]，返回时要靠 index/offset 手动恢复，容易因
 * 隐藏期间消息重载、图片加载导致 item 高度变化而出现错位/闪烁。
 *
 * 这里按 chatId 复用一个 [LazyListState]：页面被移除再重建时直接拿回同一个实例，
 * 滚动位置（首条可见消息 + offset、以及进行中的滚动）天然保持，不再需要复杂的恢复逻辑。
 *
 * 用 LRU 限制条目数，避免打开很多会话后常驻过多状态。
 */
internal class ChatScrollStateHolder(chatId: String) {
    val chatId: String = chatId
    val listState: LazyListState = LazyListState()
    /** 是否已经完成「首次进入滚到底部」定位（跨页面重建保持）。 */
    var initialScrollDone: Boolean = false

    /** 上一次离开聊天页是否前往子页面（聊天记录/图片/资料页等）：返回时保留位置，否则视为重新打开。 */
    var leftToChild: Boolean = false
}

internal object ChatScrollStateStore {
    private const val MAX_HOLDERS = 24
    private val holders = object : LinkedHashMap<String, ChatScrollStateHolder>(16, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, ChatScrollStateHolder>,
        ): Boolean = size > MAX_HOLDERS
    }

    @Synchronized
    fun holder(chatId: String): ChatScrollStateHolder =
        holders.getOrPut(chatId) { ChatScrollStateHolder(chatId) }
}
