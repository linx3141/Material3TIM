package com.material3tim.ui.component.bottombar

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.material3tim.ui.LocalMainPagerState
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.util.shouldShowSplitPane
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.utils.springAnimateToPage

class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
    private val animatePageChanges: Boolean,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) {
            // 已经在目标页：若目标页是「消息」(index 0) 且当前确实停在消息页，
            // 重复点击 = 请求聊天列表跳到下一个未读会话（不再重复切页）。
            if (targetIndex == 0 && pagerState.currentPage == 0 && !isNavigating) {
                com.material3tim.ui.ChatListJumpRequests.requestJump()
            }
            return
        }

        navJob?.cancel()

        selectedPage = targetIndex
        isNavigating = true

        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                if (animatePageChanges) {
                    pagerState.springAnimateToPage(targetIndex)
                } else {
                    pagerState.scrollToPage(targetIndex)
                }
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) {
                        selectedPage = pagerState.currentPage
                    }
                }
            }
        }
    }

    fun syncPage() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    animatePageChanges: Boolean = true,
): MainPagerState {
    return remember(pagerState, coroutineScope, animatePageChanges) {
        MainPagerState(pagerState, coroutineScope, animatePageChanges)
    }
}

@Immutable
data class NavigationBadgeState(
    val unreadChatCount: Int = 0,
)

internal enum class BadgeTone { Alert, Accent }

@Immutable
internal data class NavBadge(val count: Int, val tone: BadgeTone)

internal fun badgeFor(index: Int, state: NavigationBadgeState): NavBadge? = when (index) {
    BottomBarDestination.Chat.ordinal ->
        state.unreadChatCount.takeIf { it > 0 }?.let { NavBadge(it, BadgeTone.Accent) }

    else -> null
}

/** 底栏风格值（与设置 bottom_bar_style 一一对应，不跟随 UI 模式）。 */
enum class BottomBarStyle(val value: Int) {
    /** 底栏 Miuix（miuix NavigationBar）。 */
    MiuixStandard(0),

    /** 底栏 MD（material3 ShortNavigationBar）。 */
    MaterialStandard(1),

    /** 悬浮 Miuix（miuix-glass GlassNavigationBar）。 */
    MiuixFloating(2),

    /** 悬浮 MD（Launcher3 微件页同款可滚动工具条）。 */
    MaterialFloating(3),

    /** 悬浮 iOS-like（自定义液体玻璃 FloatingBottomBar）。 */
    IosLike(4);

    companion object {
        fun fromValue(value: Int): BottomBarStyle =
            entries.firstOrNull { it.value == value } ?: MaterialStandard
    }
}

@Composable
fun useNavigationRail(floatingBottomBar: Boolean): Boolean {
    return shouldShowSplitPane() && !floatingBottomBar
}

@Composable
fun BottomBar(
    style: BottomBarStyle,
    blurBackdrop: LayerBackdrop?,
    backdrop: Backdrop,
    navigationBadge: NavigationBadgeState,
    modifier: Modifier = Modifier,
    onProfileLongPress: () -> Unit = {},
) {
    when (style) {
        // M3E 模式下没有 miuix 主题：用同一套 AppSettings 取色补局部 MiuixTheme。
        BottomBarStyle.MiuixStandard, BottomBarStyle.MiuixFloating, BottomBarStyle.IosLike ->
            WithMiuixTheme {
                BottomBarMiuix(
                    style = style,
                    blurBackdrop = blurBackdrop,
                    backdrop = backdrop,
                    navigationBadge = navigationBadge,
                    modifier = modifier,
                    onProfileLongPress = onProfileLongPress,
                )
            }

        // Miuix 模式下没有 material3 主题：补局部 MaterialExpressiveTheme。
        BottomBarStyle.MaterialStandard -> WithMaterialTheme {
            BottomBarMaterial(navigationBadge, onProfileLongPress)
        }

        BottomBarStyle.MaterialFloating -> WithMaterialTheme {
            val mainState = LocalMainPagerState.current
            LauncherFloatingBottomBar(
                navigationBadge = navigationBadge,
                selectedPage = mainState.selectedPage,
                onSelectPage = { mainState.animateToPage(it) },
                modifier = modifier,
                onProfileLongPress = onProfileLongPress,
            )
        }
    }
}

/** 跨 UI 模式自由搭配底栏风格：在对方模式下渲染时补齐对应主题，保证颜色正确。 */
@Composable
private fun WithMiuixTheme(content: @Composable () -> Unit) {
    if (LocalUiMode.current == UiMode.Miuix) {
        content()
    } else {
        val controller = com.material3tim.ui.theme.buildMiuixThemeController(
            com.material3tim.ui.theme.ThemeController.getAppSettings(),
            // MD 模式下对齐 Material 取色：keyColor==0 也回落系统 Monet 种子，
            // 底栏强调色与全局 MD 主题同源。
            matchMaterial = true,
        )
        top.yukonga.miuix.kmp.theme.MiuixTheme(controller = controller, content = content)
    }
}

@Composable
private fun WithMaterialTheme(content: @Composable () -> Unit) {
    if (LocalUiMode.current == UiMode.Material) {
        content()
    } else {
        val appSettings = com.material3tim.ui.theme.ThemeController.getAppSettings()
        val dark = com.material3tim.ui.theme.isInDarkTheme()
        androidx.compose.material3.MaterialExpressiveTheme(
            colorScheme = com.material3tim.ui.theme.rememberM3TimColorScheme(
                seedColor = if (appSettings.keyColor == 0) androidx.compose.ui.graphics.Color.Unspecified
                else androidx.compose.ui.graphics.Color(appSettings.keyColor),
                isDark = dark,
                isAmoled = appSettings.colorMode.isAmoled,
                paletteStyle = appSettings.paletteStyle,
                colorSpec = appSettings.colorSpec,
            ),
            content = content,
        )
    }
}

@Composable
fun SideRail(
    navigationBadge: NavigationBadgeState,
    modifier: Modifier = Modifier,
) {
    when (LocalUiMode.current) {
        UiMode.Miuix -> NavigationRailMiuix(navigationBadge, modifier)
        UiMode.Material -> NavigationRailMaterial(navigationBadge, modifier)
    }
}
