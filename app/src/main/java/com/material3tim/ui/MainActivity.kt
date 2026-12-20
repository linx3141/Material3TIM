package com.material3tim.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults.flingBehavior
import androidx.compose.foundation.pager.PagerDefaults.pageNestedScrollConnection
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.material3tim.BuildConfig
import com.material3tim.R
import com.material3tim.data.model.AccountEntry
import com.material3tim.data.repository.ChatRepository
import com.material3tim.data.repository.LiveChats
import com.material3tim.data.repository.LiveContacts
import com.material3tim.data.repository.LiveProfile
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.data.source.AppDataSources
import com.material3tim.ui.component.LocalImageCache
import com.material3tim.ui.screen.profile.clearChannelWebAuthState
import com.material3tim.ui.component.bottombar.BottomBar
import com.material3tim.ui.component.bottombar.BottomBarStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme as MiuixThemeColors
import com.material3tim.ui.component.material.OffsetAnchoredExpressiveMenu
import com.material3tim.ui.component.miuix.glass.GlassMenuEntry
import com.material3tim.ui.component.miuix.glass.GlassMenuHost
import com.material3tim.ui.component.miuix.glass.GlassMenuState
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import com.material3tim.ui.component.bottombar.MainPagerState
import com.material3tim.ui.component.bottombar.NavigationBadgeState
import com.material3tim.ui.component.bottombar.SideRail
import com.material3tim.ui.component.bottombar.rememberMainPagerState
import com.material3tim.ui.component.bottombar.useNavigationRail
import com.material3tim.ui.screen.chat.SplitChatPaneContainer
import com.material3tim.ui.util.shouldShowSplitPane
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.navigation3.Navigator
import com.material3tim.ui.navigation3.Route
import com.material3tim.ui.navigation3.rememberNavigator
import com.material3tim.ui.screen.about.AboutScreen
import com.material3tim.ui.screen.chat.ChatDetailScreen
import com.material3tim.ui.screen.chat.ChatInfoScreen
import com.material3tim.ui.screen.chat.ChatMessagePreviewCache
import com.material3tim.ui.screen.chat.ChatPager
import com.material3tim.ui.screen.colorpalette.ColorPaletteScreen
import com.material3tim.ui.screen.contacts.ContactDetailScreen
import com.material3tim.ui.screen.contacts.ContactsPager
import com.material3tim.ui.screen.contacts.GroupChatsScreen
import com.material3tim.ui.screen.contacts.NewFriendsScreen
import com.material3tim.ui.screen.contacts.OfficialAccountsScreen
import com.material3tim.ui.screen.contacts.TagsScreen
import com.material3tim.ui.screen.profile.EditProfileScreen
import com.material3tim.ui.screen.profile.FavoritesScreen
import com.material3tim.ui.screen.profile.FilesScreen
import com.material3tim.ui.screen.profile.ProfilePager
import com.material3tim.ui.screen.profile.ServicesScreen
import com.material3tim.ui.screen.profile.WalletScreen
import com.material3tim.ui.screen.settings.SettingPager
import com.material3tim.ui.theme.LocalColorMode
import com.material3tim.ui.theme.LocalEnableBlur
import com.material3tim.ui.theme.LocalBottomBarStyle
import com.material3tim.ui.theme.LocalEnableFloatingBottomBarBlur
import com.material3tim.ui.theme.LocalEnableNavigationBadge
import com.material3tim.ui.theme.LocalShowNavigationBar
import com.material3tim.ui.theme.M3TimTheme
import com.material3tim.ui.util.rememberBlurBackdrop
import com.material3tim.ui.util.rememberContentReady
import com.material3tim.ui.viewmodel.MainActivityViewModel
import com.material3tim.ui.viewmodel.MainPagerConfig
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride

class MainActivity : ComponentActivity() {

    private var contentReady = false
    private var splashStartedAt = 0L
    private val splashAnimationDurationMs = 500L

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashStartedAt = SystemClock.uptimeMillis()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition {
            !contentReady || SystemClock.uptimeMillis() - splashStartedAt < splashAnimationDurationMs
        }

        setContent {
            val viewModel = viewModel<MainActivityViewModel>()
            M3TimRoot(
                viewModel = viewModel,
                qaRoute = intent?.getStringExtra("qa_route"),
                onDarkModeChanged = { dark -> applySystemBars(dark) },
                onContentReady = { contentReady = true },
            )
        }
    }

    /** 状态栏 / 导航栏透明 + 图标明暗跟随主题。 */
    private fun applySystemBars(darkMode: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ) { darkMode },
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ) { darkMode },
        )
        window.isNavigationBarContrastEnforced = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

val LocalMainPagerState = staticCompositionLocalOf<MainPagerState> { error("LocalMainPagerState not provided") }

/**
 * 底栏「消息」重复点击（已经在消息页）时的列表跳转事件：递增计数器。
 * 聊天列表页（M3E ChatPagerMaterial / Miuix ChatPagerMiuix）监听该计数，
 * 每次自增跳到「下一个未读会话」（排除免打扰，与底栏角标口径一致）并循环。
 */
object ChatListJumpRequests {
    private val _requests = MutableStateFlow(0L)
    val requests: StateFlow<Long> = _requests.asStateFlow()

    fun requestJump() {
        _requests.value = _requests.value + 1L
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MainScreen(
    initialPage: Int = 0,
    pagerInterceptionMode: Int = PagerInterceptionMode.CrossAxis.ordinal,
    onPageChanged: (Int) -> Unit = {},
) {
    val navController = LocalNavigator.current
    val enableBlur = LocalEnableBlur.current
    val bottomBarStyle = BottomBarStyle.fromValue(LocalBottomBarStyle.current)
    val enableFloatingBottomBarBlur = LocalEnableFloatingBottomBarBlur.current
    // 悬浮风格（悬浮Miuix/悬浮MD/悬浮iOS-like）宽屏时不切侧栏，保持悬浮底栏。
    val floatingBottomBar = bottomBarStyle.value >= BottomBarStyle.MiuixFloating.value
    val uiMode = LocalUiMode.current
    // 「显示底栏」关闭：底栏和宽屏侧栏都不渲染（内容 bottom padding 由 Scaffold insets 自然给出）。
    // 该设置只属于 Miuix 设置页（M3E 保持自己的底栏不变，避免切到 M3E 后无法从 M3E 设置页改回）。
    val showNavigationBar = LocalShowNavigationBar.current || uiMode == UiMode.Material
    val useNavigationRail = useNavigationRail(floatingBottomBar) && showNavigationBar
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { MainPagerConfig.PAGE_COUNT })
    val mainPagerState = rememberMainPagerState(
        pagerState = pagerState,
        animatePageChanges = !useNavigationRail,
    )
    val pagerMode = PagerInterceptionMode.entries.getOrElse(pagerInterceptionMode) {
        PagerInterceptionMode.Native
    }

    // ---- 多账号切换：长按底栏「我的」 ----
    val accountScope = rememberCoroutineScope()
    val localContext = LocalContext.current
    val localView = LocalView.current
    val accountSource = AppDataSources.accountSource
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var switchAccounts by remember { mutableStateOf<List<AccountEntry>>(emptyList()) }
    // Miuix 走现有 GlassMenuHost（与聊天卡片长按菜单同一套）；M3E 走 OffsetAnchoredExpressiveMenu。
    val accountGlassMenu = remember { GlassMenuState() }
    val accountMenuOwner = remember { Any() }
    val accountMiuixHighlightColor = MiuixThemeColors.colorScheme.primary
    val menuDensity = LocalDensity.current
    val accountGlassAnchor = rememberGlassPopupAnchor()
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val navBottomPx = with(menuDensity) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().roundToPx()
    }
    val bottomBarHeightPx = with(menuDensity) { 80.dp.roundToPx() }
    // 弹菜单锚点：底栏「我的」标签上方中心。展开后菜单底边贴在底栏顶部，不会飘到半空。
    val menuAnchorX = if (rootSize.width > 0) rootSize.width * 5 / 6 else 0
    val menuAnchorY = if (rootSize.height > 0) {
        (rootSize.height - navBottomPx - bottomBarHeightPx).coerceAtLeast(0)
    } else {
        0
    }
    val onSelectAccount: (AccountEntry) -> Unit = select@ { account ->
        showAccountSwitcher = false
        if (account.isCurrent) return@select
        accountScope.launch {
            val started = withContext(Dispatchers.IO) {
                runCatching { accountSource?.switchAccount(account.uin) == true }.getOrDefault(false)
            }
            if (!started) {
                Toast.makeText(
                    localContext,
                    R.string.account_switch_failed,
                    Toast.LENGTH_SHORT,
                ).show()
                return@launch
            }
            // 立即清掉旧账号的会话/预览缓存；资料等新账号 profile 轮询到再替换，
            // 避免短暂显示独立 App 的示例「Linx」头像。
            LiveChats.update(null)
            LiveContacts.update(null)
            ChatMessagePreviewCache.clear()
            LocalImageCache.clear()
            // 清掉双栏里旧账号的选中会话，避免切号后详情栏还渲染旧账号聊天。
            com.material3tim.ui.screen.chat.ChatPaneState.clear()
            // 频道 WebView 的 Cookie/localStorage 必须清掉，否则切号后仍用旧账号身份。
            clearChannelWebAuthState()
            withContext(Dispatchers.IO) {
                runCatching { accountSource?.resetAfterAccountSwitch() }
            }
            // TIM 切换是异步的：轮询到新账号资料后刷新，再重建宿主 Activity 让所有页面重新取数。
            var newProfile: com.material3tim.data.model.UserProfile? = null
            for (attempt in 0 until 20) {
                delay(600L)
                val loaded = withContext(Dispatchers.IO) {
                    runCatching { accountSource?.loadCurrentProfile() }.getOrNull()
                }
                // 必须等到目标账号的资料，不能把旧账号的 profile 当成切换结果。
                if (loaded != null && loaded.timId == account.uin) {
                    newProfile = loaded
                    break
                }
            }
            if (newProfile != null) LiveProfile.update(newProfile)
            withContext(Dispatchers.IO) { runCatching { LiveChats.refresh() } }
            runCatching { localView.context.findHostActivity()?.recreate() }
        }
    }

    val onProfileLongPress: () -> Unit = {
        if (accountSource == null) {
            Toast.makeText(
                localContext,
                R.string.account_switch_unavailable,
                Toast.LENGTH_SHORT,
            ).show()
        } else {
            accountScope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching { accountSource.listAccounts() }.getOrNull().orEmpty()
                }
                if (uiMode == UiMode.Miuix) {
                    val entries = if (loaded.isEmpty()) {
                        listOf(
                            GlassMenuEntry(
                                label = "未找到可切换账号",
                                enabled = false,
                                onClick = {},
                            ),
                        )
                    } else {
                        loaded.map { account ->
                            GlassMenuEntry(
                                label = account.displayName,
                                contentColor = if (account.isCurrent) {
                                    accountMiuixHighlightColor
                                } else {
                                    null
                                },
                                onClick = { onSelectAccount(account) },
                            )
                        }
                    }
                    accountGlassMenu.show(
                        owner = accountMenuOwner,
                        anchor = accountGlassAnchor,
                        entries = entries,
                        backdrop = null,
                        onDismiss = { },
                    )
                } else {
                    switchAccounts = loaded
                    showAccountSwitcher = true
                }
            }
        }
    }
    val interceptPagerGestures = pagerMode == PagerInterceptionMode.CrossAxis

    val enableNavigationBadge = LocalEnableNavigationBadge.current
    // 底栏未读角标：宿主(TIM 进程)里订阅 [LiveChats.liveFlow] 计算真实未读；独立 App(无数据源)
    // 才用示例会话兜底；开关关闭时固定 0。[LiveChats.liveFlow] 在独立 App 恒为 null，
    // 订阅它不会产生额外刷新。列表每次推送都会替换实例，用 derivedStateOf 收敛成未读总数，
    // 只有总数真正变化时才让 MainScreen 重组。
    val liveChatsState = LiveChats.liveFlow.collectAsStateWithLifecycle()
    val chatUnreadCount by remember(enableNavigationBadge) {
        derivedStateOf {
            when {
                !enableNavigationBadge -> 0
                AppDataSources.hasLiveDataSource ->
                    liveChatsState.value.orEmpty().sumOf { chat ->
                        // 只统计正常通知的未读，排除免打扰会话（否则数字会非常大）。
                        if (chat.unreadCount > 0 && !chat.isMuted) chat.unreadCount else 0
                    }
                else -> ChatRepository.sampleChats.sumOf { chat ->
                    if (chat.unreadCount > 0 && !chat.isMuted) chat.unreadCount else 0
                }
            }
        }
    }

    val navigationBadge = NavigationBadgeState(unreadChatCount = chatUnreadCount)
    val surfaceColor = when (uiMode) {
        UiMode.Material -> MaterialTheme.colorScheme.surface
        UiMode.Miuix -> MiuixTheme.colorScheme.surface
    }
    // 全局 blurBackdrop 只服务于「底栏 Miuix」标准底栏的磨砂（BottomBarMiuix 的 BlurredBar）。
    // 悬浮风格用页面/悬浮栏自己的 backdrop；之前无条件录制会把 pager 整层录进 GraphicsLayer，
    // 是首页滑动卡顿的主要来源之一。
    val blurBackdrop = rememberBlurBackdrop(
        enableBlur && uiMode == UiMode.Miuix && bottomBarStyle == BottomBarStyle.MiuixStandard,
    )

    val backdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)

    val settledPage = mainPagerState.pagerState.settledPage
    LaunchedEffect(settledPage) {
        onPageChanged(settledPage)
    }

    val currentPage = mainPagerState.pagerState.currentPage
    LaunchedEffect(currentPage) {
        mainPagerState.syncPage()
    }

    MainScreenBackHandler(mainPagerState, navController)

    CompositionLocalProvider(
        LocalMainPagerState provides mainPagerState
    ) {
        // 实测窗口度量：供双栏判定（shouldShowSplitPane/isSplitPaneActive）与悬浮底栏宽度。
        // LocalWindowInfo.containerSize 在宿主里不随折叠/展开可靠更新，以根布局实测为准。
        val windowDensity = androidx.compose.ui.platform.LocalResources.current.displayMetrics.density
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates ->
                    rootSize = coordinates.size
                    com.material3tim.ui.screen.chat.AppWindowMetrics.update(
                        widthPx = coordinates.size.width,
                        heightPx = coordinates.size.height,
                        density = windowDensity,
                    )
                },
        ) {
        val contentReady = rememberContentReady()
        // 新 API：pagerGestureOverride 需要与 HorizontalPager 共用同一个 flingBehavior。
        val pagerFlingBehavior = flingBehavior(
            state = mainPagerState.pagerState,
            snapAnimationSpec = PagerNavigationSpringSpec,
        )
        val pagerContent = @Composable { bottomInnerPadding: Dp ->
            Box(modifier = if (blurBackdrop != null) Modifier.layerBackdrop(blurBackdrop) else Modifier) {
                HorizontalPager(
                    modifier = Modifier
                        .pagerGestureOverride(
                            pagerState = mainPagerState.pagerState,
                            flingBehavior = pagerFlingBehavior,
                            mode = pagerMode,
                            enabled = true,
                        )
                        .then(
                            if (floatingBottomBar && enableFloatingBottomBarBlur) {
                                Modifier.layerBackdrop(backdrop)
                            } else Modifier
                        ),
                    state = mainPagerState.pagerState,
                    beyondViewportPageCount = if (contentReady) 3 else 0,
                    overscrollEffect = null,
                    userScrollEnabled = !interceptPagerGestures,
                    pageNestedScrollConnection = if (interceptPagerGestures) {
                        PagerGestureNestedScrollConnection
                    } else {
                        pageNestedScrollConnection(
                            state = mainPagerState.pagerState,
                            orientation = androidx.compose.foundation.gestures.Orientation.Horizontal,
                        )
                    },
                    flingBehavior = pagerFlingBehavior,
                ) { page ->
                    val isCurrentPage = page == settledPage
                    when (page) {
                        0 -> if (contentReady || isCurrentPage) ChatPager(navController, bottomInnerPadding, isCurrentPage)
                        1 -> if (contentReady || isCurrentPage) ContactsPager(navController, bottomInnerPadding, isCurrentPage)
                        2 -> if (contentReady || isCurrentPage) ProfilePager(navController, bottomInnerPadding, isCurrentPage)
                    }
                }
            }
        }

        if (useNavigationRail) {
            val startInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Start)
            val navBarBottomPadding = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

            when (uiMode) {
                UiMode.Material -> androidx.compose.material3.Scaffold(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row {
                        SideRail(navigationBadge)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .consumeWindowInsets(startInsets)
                        ) {
                            // 宽屏：三个主页面在左栏，右侧为资料栏（聊天/资料/群信息）。
                            if (shouldShowSplitPane()) {
                                SplitChatPaneContainer { pagerContent(navBarBottomPadding) }
                            } else {
                                pagerContent(navBarBottomPadding)
                            }
                        }
                    }
                }

                UiMode.Miuix -> Scaffold { _ ->
                    Row {
                        SideRail(navigationBadge)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .consumeWindowInsets(startInsets)
                        ) {
                            if (shouldShowSplitPane()) {
                                SplitChatPaneContainer { pagerContent(navBarBottomPadding) }
                            } else {
                                pagerContent(navBarBottomPadding)
                            }
                        }
                    }
                }
            }
        } else {
            // showNavigationBar=false 时 bottomBar 组合为空（等价 Scaffold bottomBar = {}），
            // innerPadding 底部退化为系统导航栏 inset，页面内容 bottom padding 随之为 0。
            val bottomBar = @Composable {
                if (showNavigationBar) {
                    // 宽屏双栏 + 悬浮风格：悬浮底栏固定在左侧列表栏宽度内（不横跨右侧详情栏）；
                    // 栏宽由 ChatPager 发布（双栏未激活时为 null，全宽展示）。
                    val paneListWidth = com.material3tim.ui.screen.chat.ChatPaneState.listPaneWidth
                    if (paneListWidth != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .width(paneListWidth),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                BottomBar(
                                    style = bottomBarStyle,
                                    blurBackdrop = blurBackdrop,
                                    backdrop = backdrop,
                                    navigationBadge = navigationBadge,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onProfileLongPress = onProfileLongPress,
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            BottomBar(
                                style = bottomBarStyle,
                                blurBackdrop = blurBackdrop,
                                backdrop = backdrop,
                                navigationBadge = navigationBadge,
                                modifier = Modifier.align(Alignment.BottomCenter),
                                onProfileLongPress = onProfileLongPress,
                            )
                        }
                    }
                }
            }

            // 双栏未激活时清空已发布的列表栏宽度（悬浮底栏回退全宽）。
            if (!shouldShowSplitPane()) {
                androidx.compose.runtime.SideEffect {
                    com.material3tim.ui.screen.chat.ChatPaneState.updateListPaneWidth(null)
                }
            }
            when (uiMode) {
                UiMode.Material -> androidx.compose.material3.Scaffold(
                    bottomBar = bottomBar,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) { innerPadding ->
                    if (shouldShowSplitPane()) {
                        SplitChatPaneContainer { pagerContent(innerPadding.calculateBottomPadding()) }
                    } else {
                        pagerContent(innerPadding.calculateBottomPadding())
                    }
                }

                UiMode.Miuix -> Scaffold(bottomBar = bottomBar) { innerPadding ->
                    if (shouldShowSplitPane()) {
                        SplitChatPaneContainer { pagerContent(innerPadding.calculateBottomPadding()) }
                    } else {
                        pagerContent(innerPadding.calculateBottomPadding())
                    }
                }
            }
        }

        when (uiMode) {
            // 必须常驻组合、用 expanded 控制显隐，否则收起时 composable 被直接移除，退出动画会丢失。
            UiMode.Material -> OffsetAnchoredExpressiveMenu(
                expanded = showAccountSwitcher,
                onDismissRequest = { showAccountSwitcher = false },
                anchorOffset = IntOffset(menuAnchorX, menuAnchorY),
            ) {
                    if (switchAccounts.isEmpty()) {
                        SelectableDropdownMenuItem(
                            text = { Text("未找到可切换账号") },
                            selected = false,
                            enabled = false,
                            shapes = MenuDefaults.itemShape(index = 0, count = 1),
                            onClick = {},
                        )
                    } else {
                        switchAccounts.forEachIndexed { index, account ->
                            SelectableDropdownMenuItem(
                                text = {
                                    // M3E 不做当前账号文字上色；当前账号颜色区分只在 Miuix Glass 菜单里。
                                    Text(text = account.displayName)
                                },
                                selected = account.isCurrent,
                                shapes = MenuDefaults.itemShape(
                                    index = index,
                                    count = switchAccounts.size,
                                ),
                                onClick = {
                                    showAccountSwitcher = false
                                    onSelectAccount(account)
                                },
                            )
                        }
                    }
                }

            UiMode.Miuix -> {
                // 1dp morph 锚点：位置=底栏「我的」上方中心，GlassTransformPopup 从这里展开。
                Box(
                    modifier = Modifier
                        .offset { IntOffset(menuAnchorX, menuAnchorY) }
                        .size(1.dp)
                        .glassPopupAnchor(
                            anchor = accountGlassAnchor,
                            cornerRadius = 24.dp,
                            floating = true,
                        ),
                )
                GlassMenuHost(accountGlassMenu)
            }
        }
        }
    }
}

/** 从模块 Context 向上找宿主 Activity（账号切换后重建 UI 用）。 */
private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
private fun MainScreenBackHandler(
    mainState: MainPagerState,
    navController: Navigator,
) {
    val isPagerBackHandlerEnabled by remember {
        derivedStateOf {
            navController.current() is Route.Main && navController.backStackSize() == 1 &&
                mainState.selectedPage != 0
        }
    }

    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)

    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = isPagerBackHandlerEnabled,
        onBackCompleted = {
            mainState.animateToPage(0)
        }
    )
}
