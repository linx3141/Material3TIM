package com.material3tim.ui

import androidx.compose.runtime.Composable
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.navigation3.Route
import com.material3tim.ui.screen.about.AboutScreen
import com.material3tim.ui.screen.chat.AddFriendScreen
import com.material3tim.ui.screen.chat.AddFriendVerifyScreen
import com.material3tim.ui.screen.chat.ChatDetailScreen
import com.material3tim.ui.screen.chat.ChatImageScreen
import com.material3tim.ui.screen.chat.ChatInfoScreen
import com.material3tim.ui.screen.chat.ChatMembersScreen
import com.material3tim.ui.screen.chat.ChatNoticeDetailScreen
import com.material3tim.ui.screen.chat.ChatNoticeScreen
import com.material3tim.ui.screen.chat.ChatRecordScreen
import com.material3tim.ui.screen.chat.ChatSearchScreen
import com.material3tim.ui.screen.chat.ChatVideoScreen
import com.material3tim.ui.screen.chat.CreateGroupScreen
import com.material3tim.ui.screen.chat.GroupAssistantScreen
import com.material3tim.ui.screen.chat.GroupFilesScreen
import com.material3tim.ui.screen.chat.ScanQrScreen
import com.material3tim.ui.screen.colorpalette.ColorPaletteScreen
import com.material3tim.ui.screen.contacts.ContactDetailScreen
import com.material3tim.ui.screen.contacts.GroupChatsScreen
import com.material3tim.ui.screen.contacts.NewFriendsScreen
import com.material3tim.ui.screen.contacts.OfficialAccountsScreen
import com.material3tim.ui.screen.contacts.TagsScreen
import com.material3tim.ui.screen.forward.ForwardScreen
import com.material3tim.ui.screen.profile.ChannelsScreen
import com.material3tim.ui.screen.profile.EditProfileScreen
import com.material3tim.ui.screen.profile.FavoritesScreen
import com.material3tim.ui.screen.profile.FilesScreen
import com.material3tim.ui.screen.profile.ServicesScreen
import com.material3tim.ui.screen.profile.SupportDevelopmentScreen
import com.material3tim.ui.screen.profile.WalletScreen
import com.material3tim.ui.screen.search.GlobalSearchScreen
import com.material3tim.ui.screen.settings.SettingPager

/**
 * 整页路由的统一内容渲染：NavDisplay 的 entry 与宽屏右侧栏 pane 共用同一份映射，
 * 页面新增时只改这里，避免整页/pane 两份实现漂移。
 * Route.Main 不在此渲染（MainScreen 依赖 NavDisplay 外的参数，由 M3TimRoot 专属处理）。
 */
@Composable
internal fun RouteContent(route: Route) {
    val navigator = LocalNavigator.current
    when (route) {
        Route.Main -> Unit
        is Route.Settings -> SettingPager(navigator)
        is Route.SupportDevelopment -> SupportDevelopmentScreen()
        is Route.ColorPalette -> ColorPaletteScreen()
        is Route.About -> AboutScreen()
        is Route.ChatDetail -> ChatDetailScreen(route.chatId, route.jumpToSeq, route.jumpToMsgId)
        Route.GroupAssistant -> GroupAssistantScreen()
        is Route.ForwardGroupAssistant -> GroupAssistantScreen(
            forwardSrcChatId = route.srcChatId,
            forwardMsgIds = route.msgIds,
            forwardPreview = route.preview,
        )
        is Route.ChatSearch -> ChatSearchScreen(route.chatId)
        Route.GlobalSearch -> GlobalSearchScreen()
        Route.AddFriend -> AddFriendScreen()
        Route.ScanQr -> ScanQrScreen(onClose = { navigator.pop() })
        is Route.AddFriendVerify -> AddFriendVerifyScreen(
            uid = route.uid,
            uin = route.uin,
            name = route.name,
            detail = route.detail,
            phone = route.phone,
            token = route.token,
        )
        Route.CreateGroup -> CreateGroupScreen()
        is Route.ChatInfo -> ChatInfoScreen(route.chatId)
        is Route.ChatMembers -> ChatMembersScreen(route.chatId)
        is Route.ChatNotice -> ChatNoticeScreen(route.chatId)
        is Route.ChatNoticeDetail -> ChatNoticeDetailScreen(route.chatId, route.noticeId)
        is Route.ChatFiles -> GroupFilesScreen(
            chatId = route.chatId,
            initialFolderId = route.folderId,
            initialFolderName = route.folderName,
        )
        is Route.ChatRecord -> ChatRecordScreen(
            chatId = route.chatId,
            msgId = route.msgId,
            elementId = route.elementId,
            parentMsgId = route.parentMsgId,
            rootMsgId = route.rootMsgId,
        )
        is Route.Forward -> ForwardScreen(route.srcChatId, route.msgIds, route.preview, route.merged)
        is Route.ChatImage -> ChatImageScreen(
            imagePath = route.imagePath,
            chatId = route.chatId,
            msgId = route.msgId,
            elementId = route.elementId,
        )
        is Route.ChatVideo -> ChatVideoScreen(
            videoPath = route.videoPath,
            thumbnailPath = route.thumbnailPath,
            chatId = route.chatId,
            msgId = route.msgId,
            elementId = route.elementId,
            videoWidth = route.videoWidth,
            videoHeight = route.videoHeight,
        )
        is Route.ContactDetail -> ContactDetailScreen(
            contactId = route.contactId,
            chatId = route.chatId,
            uid = route.uid,
            uin = route.uin,
        )
        Route.NewFriends -> NewFriendsScreen()
        Route.GroupChats -> GroupChatsScreen()
        Route.Tags -> TagsScreen()
        Route.OfficialAccounts -> OfficialAccountsScreen()
        Route.EditProfile -> EditProfileScreen()
        Route.Channels -> ChannelsScreen()
        Route.Favorites -> FavoritesScreen()
        Route.Files -> FilesScreen()
        Route.Wallet -> WalletScreen()
        Route.Services -> ServicesScreen()
    }
}
