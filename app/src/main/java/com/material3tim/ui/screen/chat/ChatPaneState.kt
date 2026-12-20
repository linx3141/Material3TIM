package com.material3tim.ui.screen.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import com.material3tim.ui.navigation3.Navigator
import com.material3tim.ui.navigation3.Route

/**
 * 双栏右侧支持承载的页面类型（pane 内小返回栈的条目）。
 * 聊天详情重置栈；资料/群信息从聊天页打开时压栈（pane 返回键回到聊天）。
 */
sealed interface PaneEntry {
    data class Chat(
        val chatId: String,
        val jumpToSeq: Long = 0L,
        val jumpToMsgId: Long = 0L,
    ) : PaneEntry

    data class Contact(
        val contactId: String,
        val chatId: String,
        val uid: String,
        val uin: String,
    ) : PaneEntry

    data class GroupInfo(val chatId: String) : PaneEntry

    /** 通用整页路由进 pane（群成员/群文件/搜索/转发等）。 */
    data class Page(val route: Route) : PaneEntry
}

/**
 * 窗口尺寸快照：由 MainScreen 根布局 onGloballyPositioned 写入（每次布局后都是实测值；
 * LocalWindowInfo.containerSize 在宿主里不随折叠/展开可靠更新，曾导致双栏判定滞后一步）。
 */
object AppWindowMetrics {
    var widthPx by mutableIntStateOf(0)
    var heightPx by mutableIntStateOf(0)
    var density by mutableFloatStateOf(1f)

    val widthDp: Float get() = widthPx / density
    val heightDp: Float get() = heightPx / density

    fun update(widthPx: Int, heightPx: Int, density: Float) {
        this.widthPx = widthPx
        this.heightPx = heightPx
        this.density = density
    }
}

/** 宽屏（双栏/rail）阈值：>=840dp，或 >=600dp 的横屏比例。 */
internal fun isSplitPaneWidth(widthDp: Float, heightDp: Float): Boolean =
    widthDp >= 840f || (widthDp >= 600f && heightDp / widthDp < 1.2f)

/** 当前窗口是否处于宽屏双栏形态（非组合上下文可调，如点击回调/通知深链）。 */
fun isSplitPaneActive(): Boolean =
    isSplitPaneWidth(AppWindowMetrics.widthDp, AppWindowMetrics.heightDp)

/**
 * 宽屏双栏共享状态：右侧栏渲染在消息页（Route.Main）层级，而列表/全局搜索/资料页/
 * 群助手等入口分布在 NavDisplay 的兄弟页面上，CompositionLocal 无法跨树传递，走全局状态。
 */
object ChatPaneState {
    /** pane 内小返回栈：底 = 首次进入，顶 = 当前展示；空 = 右栏空态。 */
    var backStack by mutableStateOf<List<PaneEntry>>(emptyList())
        private set

    /** 列表高亮用：最近一次在 pane 打开的会话（栈顶是资料/群信息时仍高亮该会话）。 */
    var lastChatId by mutableStateOf<String?>(null)
        private set

    /** 双栏激活时发布的列表栏宽度；悬浮底栏据此固定在列表栏内。 */
    var listPaneWidth by mutableStateOf<Dp?>(null)
        private set

    /** 用户拖动把手设置的列表栏宽度（null = 默认 34%/480dp 上限）。 */
    var listWidthOverride by mutableStateOf<Dp?>(null)

    /** 会话选择是顶层动作：重置 pane 栈。 */
    fun openChat(chatId: String, jumpToSeq: Long = 0L, jumpToMsgId: Long = 0L) {
        backStack = listOf(PaneEntry.Chat(chatId, jumpToSeq, jumpToMsgId))
        lastChatId = chatId
    }

    /**
     * 资料/群信息：统一压栈（栈非空追加，如 群信息→成员→资料 链式返回；
     * 空栈时等同于作为首个页面）。打开会话（openChat）才是重置栈的顶层动作。
     */
    fun push(entry: PaneEntry) {
        if (backStack.lastOrNull() == entry) return
        backStack = if (backStack.isEmpty()) listOf(entry) else backStack + entry
    }

    /** pane 栈弹到会话页（转发完成后回来源聊天）。 */
    fun popUntilChat() {
        while (backStack.size > 1 && backStack.lastOrNull() !is PaneEntry.Chat) {
            backStack = backStack.dropLast(1)
        }
    }

    fun back() {
        if (backStack.isNotEmpty()) {
            backStack = backStack.dropLast(1)
        }
    }

    fun clear() {
        backStack = emptyList()
        lastChatId = null
    }

    fun updateListPaneWidth(width: Dp?) {
        listPaneWidth = width
    }

    /** 折叠/展开迁移：整批替换 pane 栈（窄→宽时把整页路由拉回右栏，保持原顺序）。 */
    fun migrate(entries: List<PaneEntry>) {
        if (entries.isEmpty()) return
        backStack = entries
        lastChatId = entries.lastOrNull { it is PaneEntry.Chat }
            ?.let { (it as PaneEntry.Chat).chatId }
            ?: lastChatId
    }
}

/** 整页路由 → pane 条目（不可迁移的返回 null）。 */
internal fun Route.toPaneEntry(): PaneEntry? = when (this) {
    is Route.ChatDetail -> PaneEntry.Chat(chatId, jumpToSeq, jumpToMsgId)
    is Route.ContactDetail -> PaneEntry.Contact(contactId, chatId, uid, uin)
    is Route.ChatInfo -> PaneEntry.GroupInfo(chatId)
    is Route.ChatMembers, is Route.ChatNotice, is Route.ChatNoticeDetail -> PaneEntry.Page(this)
    is Route.ChatSearch, is Route.ChatRecord, is Route.ChatFiles -> PaneEntry.Page(this)
    is Route.ForwardGroupAssistant, is Route.Forward -> PaneEntry.Page(this)
    else -> if (paneMigratableRoutes.contains(this)) PaneEntry.Page(this) else null
}

/** 允许进 pane 的整页路由（群成员/群文件/搜索/转发/群助手/通讯录二级页/我的二级页/全局搜索）。 */
private val paneMigratableRoutes: Set<Route> = setOf<Route>(
    Route.NewFriends, Route.GroupChats, Route.Tags, Route.OfficialAccounts,
    Route.GroupAssistant, Route.Channels,
    Route.EditProfile, Route.Favorites, Route.Files, Route.Wallet, Route.Services,
    Route.GlobalSearch,
)

/** pane 条目 → 整页路由。 */
internal fun PaneEntry.toRoute(): Route = when (this) {
    is PaneEntry.Chat -> Route.ChatDetail(chatId, jumpToSeq, jumpToMsgId)
    is PaneEntry.Contact -> Route.ContactDetail(contactId, chatId, uid, uin)
    is PaneEntry.GroupInfo -> Route.ChatInfo(chatId)
    is PaneEntry.Page -> route
}

private fun popToMain(navigator: Navigator) {
    navigator.popUntil { it is Route.Main }
}

/**
 * 打开会话的统一入口：宽屏双栏 → 回到消息页并写入右侧栏（重置 pane 栈）；
 * 窄屏 → 压栈整页聊天（原行为）。
 */
fun openChatDetail(
    navigator: Navigator,
    chatId: String,
    jumpToSeq: Long = 0L,
    jumpToMsgId: Long = 0L,
    /** 窄屏压栈时替换栈顶（创建群聊成功后「创建页 → 聊天页」，返回直接回列表）。 */
    replace: Boolean = false,
) {
    if (isSplitPaneActive()) {
        popToMain(navigator)
        ChatPaneState.openChat(chatId, jumpToSeq, jumpToMsgId)
    } else if (replace) {
        navigator.replace(Route.ChatDetail(chatId))
    } else {
        navigator.push(Route.ChatDetail(chatId, jumpToSeq, jumpToMsgId))
    }
}

/**
 * 打开用户资料页：宽屏双栏 → 右侧栏（从聊天页进入时压栈，返回回聊天；其它入口重置）；
 * 窄屏 → 压栈整页。
 */
fun openPaneProfile(
    navigator: Navigator,
    contactId: String,
    chatId: String = "",
    uid: String = "",
    uin: String = "",
) {
    if (isSplitPaneActive()) {
        popToMain(navigator)
        ChatPaneState.push(PaneEntry.Contact(contactId, chatId, uid, uin))
    } else {
        navigator.push(Route.ContactDetail(contactId, chatId, uid, uin))
    }
}

/** 打开群聊信息页（同 [openPaneProfile] 的双栏语义）。 */
fun openPaneGroupInfo(navigator: Navigator, chatId: String) {
    if (isSplitPaneActive()) {
        popToMain(navigator)
        ChatPaneState.push(PaneEntry.GroupInfo(chatId))
    } else {
        navigator.push(Route.ChatInfo(chatId))
    }
}

/**
 * 通用页面打开入口：宽屏双栏 → 回到消息页并压入 pane 返回栈；
 * 窄屏 → 压栈整页（原行为）。
 */
fun openPanePage(navigator: Navigator, route: Route) {
    if (isSplitPaneActive()) {
        popToMain(navigator)
        ChatPaneState.push(PaneEntry.Page(route))
    } else {
        navigator.push(route)
    }
}

/** 转发完成回来源聊天：宽屏弹 pane 栈到会话页；窄屏弹整页栈到 ChatDetail。 */
fun popBackToSourceChat(navigator: Navigator) {
    if (ChatPaneState.backStack.isNotEmpty()) {
        ChatPaneState.popUntilChat()
    } else {
        navigator.popUntil { it is Route.ChatDetail }
    }
}
