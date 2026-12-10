package com.material3tim.ui.screen.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.material3tim.R
import com.material3tim.data.model.PendingImage
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.component.AnimatedOrStaticImage
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 输入框下方的待发送图片预览：正方形、从左到右排列、可左右滚动，右上角叉移除。
 */
@Composable
internal fun ChatPendingImageStrip(
    images: List<PendingImage>,
    onRemove: (PendingImage) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (images.isEmpty()) return
    // 关闭按钮跟随主题（Monet/MaterialKolor 动态取色）：primary 底 + onPrimary 图标。
    val closeBackground = when (LocalUiMode.current) {
        UiMode.Material -> MaterialTheme.colorScheme.primary
        UiMode.Miuix -> MiuixTheme.colorScheme.primary
    }
    val closeContent = when (LocalUiMode.current) {
        UiMode.Material -> MaterialTheme.colorScheme.onPrimary
        UiMode.Miuix -> MiuixTheme.colorScheme.onPrimary
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        images.forEach { image ->
            Box(modifier = Modifier.size(64.dp)) {
                AnimatedOrStaticImage(
                    path = image.path,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    animate = false,
                    maxDimension = 256,
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(closeBackground)
                        .clickable { onRemove(image) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.chat_pending_image_remove),
                        tint = closeContent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
