package com.material3tim.ui.screen.profile

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.material3tim.R
import com.material3tim.ui.component.material.TopBarBackButton
import com.material3tim.ui.component.material.expressiveTopAppBarColors

/** 「频道」页（Material 3 Expressive）：页面内嵌官方频道 H5，不再跳内置浏览器。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChannelsMaterial(
    onBack: (() -> Unit)? = null,
    bottomPadding: Dp = 0.dp,
) {
    val controller = remember { ChannelWebController() }
    val onBackAction: () -> Unit = {
        if (controller.canGoBack) controller.goBack() else onBack?.invoke()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_channels)) },
                navigationIcon = {
                    if (onBack != null) TopBarBackButton(onClick = onBackAction)
                },
                colors = expressiveTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        ChannelWebContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(bottom = bottomPadding),
            controller = controller,
        )
    }
}
