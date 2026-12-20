package com.material3tim.data.repository

import android.content.Context
import androidx.core.content.edit
import com.material3tim.appContext
import com.material3tim.ui.UiMode
import com.material3tim.ui.theme.PaletteStyle
import com.material3tim.ui.theme.ColorSpecVersion

private const val SETTINGS_PREFS = "settings"

/** 首页是否显示「频道」入口卡片（设置页开关 / ChatViewModel 监听）。 */
internal const val KEY_SHOW_CHANNEL_ON_HOME = "show_channel_on_home"

/** 底栏风格（0=底栏Miuix，1=底栏MD，2=悬浮Miuix，3=悬浮MD，4=悬浮iOS-like）。 */
internal const val KEY_BOTTOM_BAR_STYLE = "bottom_bar_style"

class SettingsRepositoryImpl : SettingsRepository {

    private val prefs by lazy {
        appContext().getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
    }

    override var uiMode: String
        get() = prefs.getString("ui_mode", UiMode.DEFAULT_VALUE) ?: UiMode.DEFAULT_VALUE
        set(value) = prefs.edit { putString("ui_mode", value) }

    override var themeMode: Int
        get() = prefs.getInt("color_mode", 0)
        set(value) = prefs.edit { putInt("color_mode", value) }

    override var miuixMonet: Boolean
        get() = prefs.getBoolean("miuix_monet", false)
        set(value) = prefs.edit { putBoolean("miuix_monet", value) }

    override var keyColor: Int
        get() = prefs.getInt("key_color", 0)
        set(value) = prefs.edit { putInt("key_color", value) }

    override var colorStyle: String
        get() = prefs.getString("color_style", PaletteStyle.TonalSpot.name) ?: PaletteStyle.TonalSpot.name
        set(value) = prefs.edit { putString("color_style", value) }

    override var colorSpec: String
        get() = prefs.getString("color_spec", ColorSpecVersion.SPEC_2025.name)
            ?: ColorSpecVersion.SPEC_2025.name
        set(value) = prefs.edit { putString("color_spec", value) }

    override var enablePredictiveBack: Boolean
        get() = prefs.getBoolean("enable_predictive_back", false)
        set(value) = prefs.edit { putBoolean("enable_predictive_back", value) }

    override var enableSwipeDismiss: Boolean
        get() = prefs.getBoolean("enable_swipe_dismiss", true)
        set(value) = prefs.edit { putBoolean("enable_swipe_dismiss", value) }

    override var pagerInterceptionMode: Int
        get() = prefs.getInt("pager_interception_mode", 1)
        set(value) = prefs.edit { putInt("pager_interception_mode", value.coerceIn(0, 2)) }

    override var enableBlur: Boolean
        get() = prefs.getBoolean("enable_blur", false)
        set(value) = prefs.edit { putBoolean("enable_blur", value) }

    override var bottomBarStyle: Int
        get() {
            // 一次性迁移：旧「悬浮底栏开关 + 悬浮风格 / Launcher 工具条开关」→ 统一风格值。
            if (!prefs.contains(KEY_BOTTOM_BAR_STYLE)) {
                val migrated = when {
                    prefs.getBoolean("enable_launcher_floating_toolbar", false) -> 3
                    prefs.getBoolean("enable_floating_bottom_bar", false) ->
                        when (prefs.getInt("floating_navigation_bar_style", 1).coerceIn(0, 2)) {
                            2 -> 4
                            else -> 2
                        }
                    prefs.getString("ui_mode", UiMode.DEFAULT_VALUE) == UiMode.Miuix.value -> 0
                    else -> 1
                }
                prefs.edit { putInt(KEY_BOTTOM_BAR_STYLE, migrated) }
                return migrated
            }
            return prefs.getInt(KEY_BOTTOM_BAR_STYLE, 1).coerceIn(0, 4)
        }
        set(value) = prefs.edit { putInt(KEY_BOTTOM_BAR_STYLE, value.coerceIn(0, 4)) }

    override var enableFloatingBottomBarBlur: Boolean
        get() = prefs.getBoolean("enable_floating_bottom_bar_blur", false)
        set(value) = prefs.edit { putBoolean("enable_floating_bottom_bar_blur", value) }

    override var enableNavigationBadge: Boolean
        get() = prefs.getBoolean("enable_navigation_badge", true)
        set(value) = prefs.edit { putBoolean("enable_navigation_badge", value) }

    override var enableDoubleTapPlusOne: Boolean
        get() = prefs.getBoolean("enable_double_tap_plus_one", false)
        set(value) = prefs.edit { putBoolean("enable_double_tap_plus_one", value) }

    override var quickReplyTexts: String
        get() = prefs.getString("quick_reply_texts", null).orEmpty()
        set(value) = prefs.edit { putString("quick_reply_texts", value) }

    override var quickReplyFaceIds: String
        get() = prefs.getString("quick_reply_face_ids", null).orEmpty()
        set(value) = prefs.edit { putString("quick_reply_face_ids", value) }

    override var showChatTopBarAvatar: Boolean
        get() = prefs.getBoolean("show_chat_top_bar_avatar", true)
        set(value) = prefs.edit { putBoolean("show_chat_top_bar_avatar", value) }

    override var showChannelOnHome: Boolean
        get() = prefs.getBoolean(KEY_SHOW_CHANNEL_ON_HOME, false)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_CHANNEL_ON_HOME, value) }

    override var enableImeDrag: Boolean
        get() = prefs.getBoolean("enable_ime_drag", true)
        set(value) = prefs.edit { putBoolean("enable_ime_drag", value) }

    override var showTopAppBar: Boolean
        get() = prefs.getBoolean("show_top_app_bar", true)
        set(value) = prefs.edit { putBoolean("show_top_app_bar", value) }

    override var topAppBarStyle: Int
        get() = prefs.getInt("top_app_bar_style", 1)
        set(value) = prefs.edit { putInt("top_app_bar_style", value.coerceIn(0, 1)) }

    override var showNavigationBar: Boolean
        get() = prefs.getBoolean("show_navigation_bar", true)
        set(value) = prefs.edit { putBoolean("show_navigation_bar", value) }

    override var navigationBarMode: Int
        get() = prefs.getInt("navigation_bar_mode", 0)
        set(value) = prefs.edit { putInt("navigation_bar_mode", value.coerceIn(0, 2)) }

    override var navTransitionStyle: Int
        get() = prefs.getInt("nav_transition_style", 0)
        set(value) = prefs.edit { putInt("nav_transition_style", value.coerceIn(0, 1)) }

    override var navigationRailExpanded: Boolean
        get() = prefs.getBoolean("nav_rail_expanded", false)
        set(value) = prefs.edit { putBoolean("nav_rail_expanded", value) }

    override var splitPaneListWidthDp: Float
        get() = prefs.getFloat("split_pane_list_width", 0f)
        set(value) = prefs.edit { putFloat("split_pane_list_width", value.coerceIn(0f, 720f)) }

    override var pageScale: Float
        get() = prefs.getFloat("page_scale", 1.0f)
        set(value) = prefs.edit { putFloat("page_scale", value) }
}

/** 监听 UI 相关设置项的变化。 */
val UI_SETTINGS_KEYS = setOf(
    "color_mode",
    "key_color",
    "color_style",
    "color_spec",
    "page_scale",
    "enable_blur",
    "bottom_bar_style",
    "enable_floating_bottom_bar_blur",
    "enable_navigation_badge",
    "show_top_app_bar",
    "top_app_bar_style",
    "show_navigation_bar",
    "navigation_bar_mode",
    "enable_swipe_dismiss",
    "pager_interception_mode",
    "nav_transition_style",
    "ui_mode",
)
