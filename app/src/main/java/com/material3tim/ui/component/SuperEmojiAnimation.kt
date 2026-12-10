package com.material3tim.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieAnimatable
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition

/**
 * 超级表情渲染：
 * - 默认只画静态 PNG 首帧（聊天里每个表情一个 Lottie、每帧独立动画会非常卡）；
 * - [clickToPlay] = true 时，用户点一下表情，播放一次 Lottie 动画，播完回到静态图。
 *
 * 没有 Lottie（只有静态图）时点击无动画，保持静态。
 */
@Composable
fun SuperEmojiAnimation(
    lottiePath: String?,
    imagePath: String?,
    contentDescription: String?,
    fallbackText: String,
    modifier: Modifier = Modifier,
    animate: Boolean = false,
    clickToPlay: Boolean = false,
    /** 外部（整个表情气泡）点击时递增，播放一次动画。 */
    playToken: Int = 0,
) {
    if (clickToPlay && !lottiePath.isNullOrBlank()) {
        ClickableSuperEmoji(
            lottiePath = lottiePath,
            imagePath = imagePath,
            contentDescription = contentDescription,
            fallbackText = fallbackText,
            modifier = modifier,
            playToken = playToken,
        )
        return
    }
    // 优先用 TIM 的静态 PNG：解码一次、绘制成本极低；Lottie 仅作兜底。
    if (!imagePath.isNullOrBlank()) {
        val bitmap = rememberLocalImage(imagePath, maxDimension = 256)
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = modifier,
            )
        }
        return
    }
    if (!lottiePath.isNullOrBlank()) {
        val composition by rememberLottieComposition(LottieCompositionSpec.File(lottiePath))
        if (composition != null) {
            if (animate) {
                LottieAnimation(
                    composition = composition,
                    iterations = LottieConstants.IterateForever,
                    modifier = modifier,
                    contentScale = ContentScale.Fit,
                )
            } else {
                LottieAnimation(
                    composition = composition,
                    progress = { 0f },
                    modifier = modifier,
                    contentScale = ContentScale.Fit,
                )
            }
            return
        }
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(text = fallbackText)
    }
}

@Composable
private fun ClickableSuperEmoji(
    lottiePath: String,
    imagePath: String?,
    contentDescription: String?,
    fallbackText: String,
    modifier: Modifier = Modifier,
    playToken: Int = 0,
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.File(lottiePath))
    val animatable = rememberLottieAnimatable()
    var clickToken by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(clickToken, playToken) {
        val comp = composition ?: return@LaunchedEffect
        if (clickToken == 0 && playToken == 0) return@LaunchedEffect
        playing = true
        runCatching {
            animatable.animate(
                composition = comp,
                iterations = 1,
            )
        }
        playing = false
    }
    val clickModifier = modifier.clickable(
        role = Role.Button,
        onClickLabel = "播放表情动画",
        indication = null,
        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
    ) {
        clickToken += 1
    }
    Box(modifier = clickModifier, contentAlignment = Alignment.Center) {
        if (playing && composition != null) {
            LottieAnimation(
                composition = composition,
                progress = { animatable.progress },
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        } else {
            val bitmap = rememberLocalImage(imagePath, maxDimension = 256)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (composition != null) {
                LottieAnimation(
                    composition = composition,
                    progress = { 0f },
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = fallbackText)
                }
            }
        }
    }
}
