package com.material3tim.ui.screen.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.material3tim.data.model.ChatItem
import com.material3tim.ui.component.SuperEmojiAnimation
import com.material3tim.ui.component.rememberLocalImage

/**
 * 会话列表摘要里的小黄脸/超级表情 inline 内容，id 与
 * [chatSummaryAnnotated] 中 appendInlineContent 的 id 对应。
 */
@Composable
internal fun chatPreviewInlineContent(
    chat: ChatItem,
    size: TextUnit = 16.sp,
): Map<String, InlineTextContent> {
    if (chat.previewParts.isEmpty() || chat.draft != null) return emptyMap()
    return remember(chat.previewParts, size) {
        chat.previewParts.mapIndexedNotNull { index, part ->
            val isFace = part.imagePath != null || part.isSuperEmoji
            if (!isFace) return@mapIndexedNotNull null
            "chat_preview_face_$index" to InlineTextContent(
                Placeholder(
                    width = size,
                    height = size,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                ),
            ) {
                if (part.isSuperEmoji) {
                    SuperEmojiAnimation(
                        lottiePath = part.superEmojiLottiePath,
                        imagePath = part.superEmojiImagePath,
                        contentDescription = part.description,
                        fallbackText = "🙂",
                        modifier = Modifier.fillMaxSize(),
                        animate = false,
                    )
                } else {
                    // 小黄脸/超级表情都是静态 PNG，直接读 bitmap 缓存，避免每个表情启动 ImageDecoder。
                    val bitmap = rememberLocalImage(part.imagePath, maxDimension = 128)
                    if (bitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = bitmap,
                            contentDescription = part.description,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }.toMap()
    }
}
