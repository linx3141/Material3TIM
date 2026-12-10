package com.material3tim.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 首页「频道」入口固定头像：与群助手 / 我的电脑 / 我的平板 同风格的图标圆底，
 * 不使用默认「首字渐变」头像。
 */
@Composable
fun ChannelEntryAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val container = when (LocalUiMode.current) {
        UiMode.Material -> MaterialTheme.colorScheme.primaryContainer
        UiMode.Miuix -> MiuixTheme.colorScheme.primaryContainer
    }
    val content = when (LocalUiMode.current) {
        UiMode.Material -> MaterialTheme.colorScheme.onPrimaryContainer
        UiMode.Miuix -> MiuixTheme.colorScheme.onPrimaryContainer
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Forum,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(size * 0.54f),
        )
    }
}
