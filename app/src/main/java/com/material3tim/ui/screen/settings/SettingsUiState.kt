package com.material3tim.ui.screen.settings

import androidx.compose.runtime.Immutable
import com.material3tim.ui.theme.PaletteStyle
import com.material3tim.ui.theme.ColorSpecVersion
import com.material3tim.ui.UiMode

@Immutable
data class SettingsUiState(
    val uiMode: String = UiMode.DEFAULT_VALUE,
    val themeMode: Int = 0,
    val miuixMonet: Boolean = false,
    val keyColor: Int = 0,
    val colorStyle: String = PaletteStyle.TonalSpot.name,
    val colorSpec: String = ColorSpecVersion.SPEC_2025.name,
    val enablePredictiveBack: Boolean = false,
    val enableSwipeDismiss: Boolean = true,
    val pagerInterceptionMode: Int = 1,
    val enableBlur: Boolean = true,
    /** 底栏风格：0=底栏Miuix，1=底栏MD，2=悬浮Miuix，3=悬浮MD，4=悬浮iOS-like。 */
    val bottomBarStyle: Int = 0,
    val enableFloatingBottomBarBlur: Boolean = false,
    val enableNavigationBadge: Boolean = true,
    /** 双击加一：气泡右侧 +1 / 双击复读。 */
    val enableDoubleTapPlusOne: Boolean = false,
    /** 聊天页顶栏名称左侧显示头像。 */
    val showChatTopBarAvatar: Boolean = true,
    /** 首页消息列表显示「频道」入口卡片。 */
    val showChannelOnHome: Boolean = false,
    /** 允许拖动聊天列表/输入栏呼出或收起输入法。 */
    val enableImeDrag: Boolean = true,

    /** 通知快捷回复常用语（换行分隔）。 */
    val quickReplyTexts: String = "",
    /** 是否显示顶栏（Miuix 页面通用）。 */
    val showTopAppBar: Boolean = true,
    /** 顶栏风格：0=Original（普通 TopAppBar），1=Glass（GlassTopAppBar）。 */
    val topAppBarStyle: Int = 1,
    /** 是否显示底栏/侧栏（Miuix 主导航）。 */
    val showNavigationBar: Boolean = true,
    /** 底部导航栏显示模式（底栏 Miuix 风格）：0=图标+文本，1=仅图标，2=选中项显示文本。 */
    val navigationBarMode: Int = 0,
    val pageScale: Float = 1.0f,
    /** 导航转场风格：0=Miuix 默认，1=AOSP 跨应用/预测性返回风格。 */
    val navTransitionStyle: Int = 0,
)

@Immutable
data class SettingsScreenActions(
    val onOpenTheme: () -> Unit,
    val onSetUiModeIndex: (Int) -> Unit,
    val onOpenAbout: () -> Unit,
    val onSetDoubleTapPlusOne: (Boolean) -> Unit,
    val onSetShowChatTopBarAvatar: (Boolean) -> Unit,
    val onSetShowChannelOnHome: (Boolean) -> Unit,
    val onSetEnableImeDrag: (Boolean) -> Unit,
    val onSaveQuickReply: (String, Map<String, Int>) -> Unit,
)
