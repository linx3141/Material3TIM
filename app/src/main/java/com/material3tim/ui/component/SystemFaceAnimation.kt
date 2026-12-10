package com.material3tim.ui.component

import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import com.material3tim.data.source.AppDataSources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * QQ 系统小黄脸：
 * - 平时显示 TIM 静态 PNG（与旧逻辑一致）；
 * - 用户点一下，尝试用 TIM 的 APNG/GIF Drawable 播放一次动画，播完/超时回静态图。
 *
 * [serverId] 用于从 TIM 资源管理器取动画 Drawable；取不到时保持静态，不影响原有渲染。
 */
@Composable
fun SystemFaceAnimation(
    imagePath: String?,
    serverId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    clickToPlay: Boolean = true,
    /** 外部（整个表情气泡）点击时递增，播放一次动画。 */
    playToken: Int = 0,
) {
    var clickToken by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var animDrawable by remember(serverId) { mutableStateOf<Drawable?>(null) }

    LaunchedEffect(clickToken, playToken) {
        if ((clickToken == 0 && playToken == 0) || serverId <= 0) return@LaunchedEffect
        val drawable = withContext(Dispatchers.IO) {
            runCatching { AppDataSources.emojiSource?.loadSystemFaceAnimDrawable(serverId) }.getOrNull()
        }
        if (drawable != null) {
            animDrawable = drawable
            playing = true
        }
    }

    val clickModifier = if (clickToPlay) {
        modifier.clickable(
            role = Role.Button,
            onClickLabel = "播放表情动画",
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
        ) { clickToken += 1 }
    } else {
        modifier
    }

    Box(modifier = clickModifier, contentAlignment = Alignment.Center) {
        if (playing && animDrawable != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setImageDrawable(animDrawable)
                    }
                },
                update = { view ->
                    if (view.drawable !== animDrawable) view.setImageDrawable(animDrawable)
                    (view.drawable as? Animatable)?.start()
                },
                onRelease = { view ->
                    (view.drawable as? Animatable)?.stop()
                    view.setImageDrawable(null)
                },
            )
            LaunchedEffect(animDrawable) {
                // APNG/GIF 通常一轮 ~0.8-1.5s；没有结束回调，按上限回退到静态 PNG。
                delay(1500)
                (animDrawable as? Animatable)?.stop()
                playing = false
                animDrawable = null
            }
        } else {
            val bitmap = rememberLocalImage(imagePath, maxDimension = 256)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize())
            }
        }
    }
}
