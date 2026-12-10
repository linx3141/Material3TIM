package com.material3tim.ui.screen.profile

import androidx.compose.runtime.Composable
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.navigation3.LocalNavigator

/** 「频道」页：按 [LocalUiMode] 分发 Material / Miuix，共用内置 WebView 内容。 */
@Composable
fun ChannelsScreen() {
    val navigator = LocalNavigator.current
    when (LocalUiMode.current) {
        UiMode.Miuix -> ChannelsMiuix(onBack = { navigator.pop() })
        UiMode.Material -> ChannelsMaterial(onBack = { navigator.pop() })
    }
}
