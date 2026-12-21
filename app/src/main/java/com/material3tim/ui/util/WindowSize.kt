package com.material3tim.ui.util

import androidx.compose.runtime.Composable
import com.material3tim.ui.screen.chat.AppWindowMetrics
import com.material3tim.ui.screen.chat.isSplitPaneWidth

/**
 * 宽屏（双栏/rail）判定：读 [AppWindowMetrics]（MainScreen 根布局实测写入的快照）。
 * 不再用 LocalWindowInfo：其 containerSize 在宿主里不随折叠/展开可靠更新。
 */
@Composable
fun shouldShowSplitPane(): Boolean {
    return isSplitPaneWidth(AppWindowMetrics.widthDp, AppWindowMetrics.heightDp)
}
