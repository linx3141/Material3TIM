package com.material3tim.ui.screen.chat

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos

/**
 * 聊天列表「滚动到底部」的统一实现（自动跟随新消息 / 点回到底部按钮共用）：
 *
 * - 距离底部 0~1 条：用调用方传入的 UI 弹簧做一次单段动画；
 * - 距离较远：分帧受限的平滑缓动（避免单帧组合太多消息卡顿），目标故意略超底部由 LazyList clamp；
 * - 动画后若仍未到底，继续用弹簧补齐**剩余的真实距离**，绝不调用 scrollToItem 瞬移，
 *   否则就是用户看到的「弹簧一段没到底 → 突然瞬移到最底部」。
 */
internal suspend fun LazyListState.animateToBottomWithSpring(
    spec: AnimationSpec<Float>,
    fallbackLastIndex: Int,
) {
    if (fallbackLastIndex < 0) return
    withFrameNanos { }
    if (!canScrollForward) return
    val layout = layoutInfo
    val visible = layout.visibleItemsInfo
    val lastVisible = visible.lastOrNull() ?: return
    val viewport = layout.viewportSize.height.toFloat().coerceAtLeast(1f)
    val contentBottom = layout.viewportEndOffset - layout.afterContentPadding
    val itemsBelow = (fallbackLastIndex - lastVisible.index).coerceAtLeast(0)

    if (itemsBelow <= 1) {
        // 底部附近：只跑**一段**弹簧。距离用当前真实底边/上一条高度估算，
        // 结束后如果误差只剩很小一截，直接瞬时补齐，绝不再启动第二段弹簧。
        val gap = (lastVisible.offset + lastVisible.size - contentBottom).coerceAtLeast(0)
        val delta = if (lastVisible.index >= fallbackLastIndex) {
            (lastVisible.offset + lastVisible.size - contentBottom).toFloat()
        } else {
            (gap + lastVisible.size).toFloat()
        }
        if (delta > 1f) {
            animateScrollBy(delta, spec)
        }
        if (canScrollForward) {
            val latest = layoutInfo
            val last = latest.visibleItemsInfo.lastOrNull()
            if (last?.index == fallbackLastIndex) {
                val remaining = (last.offset + last.size -
                    (latest.viewportEndOffset - latest.afterContentPadding)).toFloat()
                // 误差一般只有几 px：瞬时补齐，避免出现第二段弹簧。
                if (remaining > 0f && remaining <= last.size * 0.6f) {
                    scrollBy(remaining)
                }
            }
        }
        return
    }

    // 距离较远：分帧受限的平滑缓动（避免单帧组合太多消息卡顿）。
    repeat(3) {
        if (!canScrollForward) return
        val current = layoutInfo
        val visibleItems = current.visibleItemsInfo
        if (visibleItems.isEmpty()) return
        val currentViewport = current.viewportSize.height.toFloat().coerceAtLeast(1f)
        val currentContentBottom = current.viewportEndOffset - current.afterContentPadding
        val last = visibleItems.last()
        val below = (fallbackLastIndex - last.index).coerceAtLeast(0)
        if (below <= 1) {
            val gap = (last.offset + last.size - currentContentBottom).coerceAtLeast(0)
            val delta = if (last.index >= fallbackLastIndex) {
                (last.offset + last.size - currentContentBottom).toFloat()
            } else {
                (gap + last.size).toFloat()
            }
            if (delta > 1f) animateScrollBy(delta, spec)
            return
        }
        val maxItem = visibleItems.maxOf { it.size }.toFloat().coerceAtLeast(1f)
        val gap = (currentContentBottom - (last.offset + last.size)).coerceAtLeast(0)
        val estimated = below * maxItem + gap + currentViewport * 0.15f
        val target = estimated * 1.35f
        val maxStep = (currentViewport * 0.12f).coerceAtLeast(1f)
        val frames = (target / maxStep).toInt().coerceIn(12, 120)
        animateScrollBy(
            target,
            tween(durationMillis = frames * 16, easing = FastOutSlowInEasing),
        )
    }
}
