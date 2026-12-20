package com.material3tim.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults.flingBehavior
import androidx.compose.foundation.pager.PagerDefaults.pageNestedScrollConnection
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.material3tim.BuildConfig
import com.material3tim.R
import com.material3tim.data.repository.ChatRepository
import com.material3tim.ui.component.bottombar.BottomBar
import com.material3tim.ui.component.bottombar.MainPagerState
import com.material3tim.ui.component.bottombar.NavigationBadgeState
import com.material3tim.ui.component.bottombar.SideRail
import com.material3tim.ui.component.bottombar.rememberMainPagerState
import com.material3tim.ui.component.bottombar.useNavigationRail
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.navigation3.Navigator
import com.material3tim.ui.navigation3.CrossActivityTransition
import com.material3tim.ui.navigation3.Route
import com.material3tim.ui.navigation3.rememberNavigator
import com.material3tim.ui.screen.chat.toPaneEntry
import com.material3tim.ui.screen.chat.toRoute
import com.material3tim.ui.screen.chat.ChatPager
import com.material3tim.ui.screen.contacts.ContactsPager
import com.material3tim.ui.screen.profile.ProfilePager
import com.material3tim.ui.theme.LocalColorMode
import com.material3tim.ui.theme.LocalEnableBlur
import com.material3tim.ui.theme.LocalBottomBarStyle
import com.material3tim.ui.theme.LocalEnableFloatingBottomBarBlur
import com.material3tim.ui.theme.LocalEnableNavigationBadge
import com.material3tim.ui.theme.LocalShowNavigationBar
import com.material3tim.ui.theme.LocalShowTopAppBar
import com.material3tim.ui.theme.LocalTopAppBarStyle
import com.material3tim.ui.theme.LocalNavigationBarMode
import com.material3tim.ui.theme.M3TimTheme
import com.material3tim.ui.util.rememberBlurBackdrop
import com.material3tim.ui.util.rememberContentReady
import com.material3tim.ui.viewmodel.MainActivityViewModel
import com.material3tim.ui.viewmodel.MainPagerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride

/**
 * Material3 TIM 的根 Compose 内容。
 *
 * 独立 App（[MainActivity]）与 Xposed 宿主（TIM 进程里的 ComposeView）共用这一份 UI：
 * 宿主侧通过 [com.material3tim.xposed.UiHost] 提供模块 Resources / Context / 只读远端设置。
 */
@androidx.compose.runtime.Composable
fun M3TimRoot(
    viewModel: MainActivityViewModel,
    qaRoute: String? = null,
    onDarkModeChanged: (Boolean) -> Unit = {},
    onContentReady: () -> Unit = {},
    monetContext: android.content.Context? = null,
    activityResultRegistryOwner: androidx.activity.result.ActivityResultRegistryOwner? = null,
) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val selectedMainPage by viewModel.selectedMainPage.collectAsStateWithLifecycle()
        val appSettings = uiState.appSettings
        val uiMode = uiState.uiMode
        val darkMode = appSettings.colorMode.isDark ||
            (appSettings.colorMode.isSystem && isSystemInDarkTheme())

        LaunchedEffect(darkMode) { onDarkModeChanged(darkMode) }

        val navigator = rememberNavigator(Route.Main)
        // 折叠/展开智能迁移：宽窄切换时把当前页面栈在「整页路由」与「右侧栏」之间搬运，
        // 用户停留在同一内容上（窄屏整页聊天 → 展开进右栏；右栏内容 → 折叠变整页压栈）。
        val splitPaneNow = com.material3tim.ui.util.shouldShowSplitPane()
        LaunchedEffect(splitPaneNow) {
            if (splitPaneNow) {
                // 窄 → 宽：栈顶连续的聊天/资料/群信息整页路由拉回右侧栏（保持原顺序）。
                val migratable = navigator.backStack.toList()
                    .filterIsInstance<Route>()
                    .drop(1)
                    .takeLastWhile { it.toPaneEntry() != null }
                if (migratable.isNotEmpty()) {
                    repeat(migratable.size) { navigator.pop() }
                    com.material3tim.ui.screen.chat.ChatPaneState.migrate(
                        migratable.mapNotNull { it.toPaneEntry() },
                    )
                }
            } else {
                // 宽 → 窄：右侧栏栈自底向上压成整页路由，保持返回链。
                val entries = com.material3tim.ui.screen.chat.ChatPaneState.backStack.toList()
                if (entries.isNotEmpty()) {
                    com.material3tim.ui.screen.chat.ChatPaneState.clear()
                    entries.forEach { entry -> navigator.push(entry.toRoute()) }
                }
            }
        }
        // 通知点击跳转：TimUiHook 从 Intent 里取出会话 id 后在这里消费并打开聊天页。
        val pendingChatId by
            com.material3tim.data.source.NavigationRequests.requests.collectAsStateWithLifecycle()
        LaunchedEffect(pendingChatId) {
            val id = pendingChatId ?: return@LaunchedEffect
            com.material3tim.data.source.NavigationRequests.consume(id)
            // 宽屏双栏：通知点击直接落到右侧详情栏；窄屏压栈整页聊天。
            com.material3tim.ui.screen.chat.openChatDetail(navigator, id)
        }
        // 前后台状态（通知/后台提醒用来判断是否需要在通知栏提醒）。
        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                when (event) {
                    androidx.lifecycle.Lifecycle.Event.ON_START ->
                        com.material3tim.data.source.AppUiState.isForeground = true
                    androidx.lifecycle.Lifecycle.Event.ON_STOP ->
                        com.material3tim.data.source.AppUiState.isForeground = false
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        val context = LocalContext.current
        val uriHandler = LocalUriHandler.current
        val systemDensity = LocalDensity.current
        val density = remember(systemDensity, uiState.pageScale) {
            Density(systemDensity.density * uiState.pageScale, systemDensity.fontScale)
        }

        CompositionLocalProvider(
            LocalUriHandler provides object : UriHandler {
                override fun openUri(uri: String) {
                    try {
                        uriHandler.openUri(uri)
                    } catch (_: IllegalArgumentException) {
                        Toast.makeText(context, R.string.external_link_open_failed, Toast.LENGTH_SHORT)
                            .show()
                    }
                }
            },
            LocalNavigator provides navigator,
            LocalDensity provides density,
            LocalColorMode provides appSettings.colorMode.value,
            LocalEnableBlur provides uiState.enableBlur,
            LocalBottomBarStyle provides uiState.bottomBarStyle,
            LocalEnableFloatingBottomBarBlur provides uiState.enableFloatingBottomBarBlur,
            LocalEnableNavigationBadge provides uiState.enableNavigationBadge,
            LocalShowTopAppBar provides uiState.showTopAppBar,
            LocalTopAppBarStyle provides uiState.topAppBarStyle,
            LocalShowNavigationBar provides uiState.showNavigationBar,
            LocalNavigationBarMode provides uiState.navigationBarMode,
            LocalUiMode provides uiMode,
            com.material3tim.ui.theme.LocalMonetContext provides monetContext,
            androidx.activity.compose.LocalActivityResultRegistryOwner provides
                (activityResultRegistryOwner
                    ?: requireNotNull(androidx.activity.compose.LocalActivityResultRegistryOwner.current)),
        ) {
            M3TimTheme(appSettings = appSettings, uiMode = uiMode) {
                val swipeDismiss = if (uiState.enableSwipeDismiss) {
                    if (LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl) {
                        NavSwipeDirection.RightToLeft
                    } else {
                        NavSwipeDirection.LeftToRight
                    }
                } else {
                    NavSwipeDirection.None
                }
                val mainScreenEntry = @Composable {
                    MainScreen(
                        initialPage = selectedMainPage,
                        pagerInterceptionMode = uiState.pagerInterceptionMode,
                        onPageChanged = viewModel::setSelectedMainPage,
                    )
                }

                val navDisplay = @Composable {
                    // 导航转场：Miuix 默认（整页滑动+视差）或 AOSP 跨应用/预测性返回风格（example 同款实现）。
                    val navTransition = if (uiState.navTransitionStyle == 1) {
                        CrossActivityTransition
                    } else {
                        NavTransitions.MiuixDefault
                    }
                    NavDisplay(
                        backStack = navigator.backStack,
                        transition = navTransition,
                        effects = NavDisplayEffects(cornerClipRadius = rememberNavSystemCornerRadius()),
                        onBack = { navigator.pop() },
                    ) {
                        entry<Route.Main>(swipeDismiss = swipeDismiss) { mainScreenEntry() }
                        entry<Route.Settings>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.SupportDevelopment>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ColorPalette>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.About>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatDetail>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.GroupAssistant>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ForwardGroupAssistant>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatSearch>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.GlobalSearch>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.AddFriend>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ScanQr>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.AddFriendVerify>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.CreateGroup>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatInfo>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatMembers>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatNotice>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatNoticeDetail>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatFiles>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatRecord>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.Forward>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatImage>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ChatVideo>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.ContactDetail>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.NewFriends>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.GroupChats>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.Tags>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.OfficialAccounts>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.EditProfile>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.Channels>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.Favorites>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.Files>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.Wallet>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                        entry<Route.Services>(swipeDismiss = swipeDismiss) { key -> RouteContent(key) }
                    }
                }

                // 调试/QA 用：debug 包可以通过 intent extra 直接深链到某个页面：
                // adb shell am start -n <pkg>/com.material3tim.ui.MainActivity --es qa_route wallet
                if (BuildConfig.DEBUG && qaRoute != null) {
                    LaunchedEffect(qaRoute) {
                        when (qaRoute) {
                            "chat" -> navigator.push(Route.ChatDetail("chat_project"))
                            "chatinfo" -> navigator.push(Route.ChatInfo("chat_project"))
                            "contact" -> navigator.push(Route.ContactDetail("c_baba"))
                            "newfriends" -> navigator.push(Route.NewFriends)
                            "groupchats" -> navigator.push(Route.GroupChats)
                            "tags" -> navigator.push(Route.Tags)
                            "official" -> navigator.push(Route.OfficialAccounts)
                            "editprofile" -> navigator.push(Route.EditProfile)
                            "channels" -> navigator.push(Route.Channels)
                            "favorites" -> navigator.push(Route.Favorites)
                            "files" -> navigator.push(Route.Files)
                            "wallet" -> navigator.push(Route.Wallet)
                            "services" -> navigator.push(Route.Services)
                            "settings" -> navigator.push(Route.Settings)
                            "theme" -> navigator.push(Route.ColorPalette)
                            "about" -> navigator.push(Route.About)
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (uiMode) {
                        UiMode.Material -> androidx.compose.material3.Scaffold(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) { navDisplay() }

                        UiMode.Miuix -> Scaffold { navDisplay() }
                    }
                }
                SideEffect { onContentReady() }
            }
        }
}
