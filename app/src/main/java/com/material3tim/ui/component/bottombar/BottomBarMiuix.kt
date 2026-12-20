package com.material3tim.ui.component.bottombar

import androidx.annotation.StringRes
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.ui.LocalMainPagerState
import com.material3tim.ui.component.FloatingBottomBar
import com.material3tim.ui.component.FloatingBottomBarItem
import com.material3tim.ui.theme.LocalEnableFloatingBottomBarBlur
import com.material3tim.ui.theme.LocalNavigationBarMode
import com.material3tim.ui.util.BlurredBar
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix 风格底栏（按统一「底栏风格」设置分发，可搭配任一 UI 模式）：
 * - [BottomBarStyle.MiuixStandard] 标准底栏：[NavigationBar]，显示模式 = 图标+文本 / 仅图标 / 选中项显示文本；
 * - [BottomBarStyle.MiuixFloating] 悬浮 Glass：miuix-glass [GlassNavigationBar]（HyperOS4 默认观感）；
 * - [BottomBarStyle.IosLike] 悬浮 iOS-like：自定义液体玻璃 [FloatingBottomBar]（从 v0.5.267 恢复）。
 */
@Composable
fun BottomBarMiuix(
    style: BottomBarStyle,
    blurBackdrop: LayerBackdrop?,
    backdrop: Backdrop,
    navigationBadge: NavigationBadgeState,
    modifier: Modifier,
    onProfileLongPress: () -> Unit = {},
) {
    val mainState = LocalMainPagerState.current
    val enableFloatingBottomBarBlur = LocalEnableFloatingBottomBarBlur.current
    val navigationBarMode = LocalNavigationBarMode.current

    val items = BottomBarDestination.entries.map { destination ->
        NavigationItem(
            label = stringResource(destination.label),
            icon = destination.icon,
        )
    }
    if (style == BottomBarStyle.MiuixStandard) {
        BlurredBar(blurBackdrop) {
            NavigationBar(
                modifier = modifier,
                color = if (blurBackdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
                // 0=图标+文本，1=仅图标，2=选中项显示文本（枚举顺序与设置项一致）。
                mode = NavigationBarDisplayMode.entries[navigationBarMode.coerceIn(0, 2)],
                content = {
                    items.forEachIndexed { index, item ->
                        NavigationBarItem(
                            modifier = Modifier.weight(1f).then(
                                if (index == BottomBarDestination.Profile.ordinal) {
                                    Modifier.longPressTab(onProfileLongPress)
                                } else {
                                    Modifier
                                },
                            ),
                            icon = item.icon,
                            label = item.label,
                            selected = mainState.selectedPage == index,
                            onClick = {
                                mainState.animateToPage(index)
                            },
                            badge = navigationBadgeFor(index, navigationBadge),
                        )
                    }
                }
            )
        }
    } else {
        when (style) {
            BottomBarStyle.MiuixFloating -> {
                val glassItems = BottomBarDestination.entries.mapIndexed { index, destination ->
                    val label = stringResource(destination.label)
                    GlassNavigationItem(
                        icon = destination.icon,
                        label = label,
                        contentDescription = label,
                        badge = navigationBadgeFor(index, navigationBadge),
                    )
                }
                GlassNavigationBar(
                    items = glassItems,
                    selectedIndex = mainState.selectedPage,
                    onSelect = { mainState.animateToPage(it) },
                    backdrop = if (enableFloatingBottomBarBlur) backdrop else null,
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .longPressTab(onProfileLongPress),
                )
            }

            // iOS-like：自定义液体玻璃浮动底栏（与 v0.5.267 的用法一致：
            // 手动 bottom padding + pointerInput 吞掉空白处点击 + FloatingBottomBar 的拖拽选择）。
            else -> {
                val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    .let { inset -> if (inset != 0.dp) 8.dp + inset else 28.dp }
                FloatingBottomBar(
                    modifier = modifier
                        .pointerInput(Unit) {
                            detectTapGestures { }
                        }
                        .padding(start = 28.dp, end = 28.dp, bottom = bottomPadding),
                    selectedIndex = mainState.selectedPage,
                    onSelected = { mainState.animateToPage(it) },
                    backdrop = backdrop,
                    tabsCount = items.size,
                    isBlurEnabled = enableFloatingBottomBarBlur,
                ) { activateTab ->
                    items.forEachIndexed { index, item ->
                        FloatingBottomBarItem(
                            selected = mainState.selectedPage == index,
                            onClick = {
                                activateTab(index)
                            },
                            modifier = Modifier.defaultMinSize(minWidth = 76.dp).then(
                                if (index == BottomBarDestination.Profile.ordinal) {
                                    Modifier.longPressTab(onProfileLongPress)
                                } else {
                                    Modifier
                                },
                            ),
                        ) {
                            // Icon and label take LocalContentColor so the FloatingBottomBar backdrop copy
                            // can recolor them to the accent tone inside the indicator pill.
                            val badge = navigationBadgeFor(index, navigationBadge, floating = true)
                            val icon: @Composable () -> Unit = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                )
                            }
                            if (badge != null) {
                                BadgedBox(badge = { badge() }) { icon() }
                            } else {
                                icon()
                            }
                            Text(
                                text = item.label,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class BottomBarDestination(
    @get:StringRes val label: Int,
    val icon: ImageVector,
) {
    Chat(R.string.tab_chats, Icons.AutoMirrored.Rounded.Chat),
    Contacts(R.string.tab_contacts, Icons.Rounded.Contacts),
    Profile(R.string.tab_profile, Icons.Rounded.Person),
}

internal fun navigationBadgeFor(
    index: Int,
    state: NavigationBadgeState,
    floating: Boolean = false,
): (@Composable () -> Unit)? {
    val badge = badgeFor(index, state) ?: return null
    return when (badge.tone) {
        BadgeTone.Alert -> {
            {
                Badge {
                    Text(badge.count.toString())
                }
            }
        }

        BadgeTone.Accent -> {
            {
                Badge(
                    containerColor = if (floating) MiuixTheme.colorScheme.primaryContainer else MiuixTheme.colorScheme.primary,
                    contentColor = if (floating) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onPrimary,
                ) {
                    Text(badge.count.toString())
                }
            }
        }
    }
}
