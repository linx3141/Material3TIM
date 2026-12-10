package com.material3tim.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.material3tim.ui.component.rememberLocalImage
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.material3tim.R
import com.material3tim.ui.UiMode
import com.material3tim.ui.component.QqFaceVisualTransformation
import com.material3tim.ui.component.material.ExpressiveInputDialog
import com.material3tim.ui.component.material.ExpressiveScaffold
import com.material3tim.ui.component.material.SegmentedColumn
import com.material3tim.ui.component.material.SegmentedDropdownItem
import com.material3tim.ui.component.material.SegmentedListItem
import com.material3tim.ui.component.material.SegmentedSwitchItem
import com.material3tim.ui.component.material.TopBarBackButton
import com.material3tim.ui.component.material.expressiveTopAppBarColors
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.screen.chat.EmojiGridMaterial
import com.material3tim.ui.screen.chat.rememberEmojiPanelData

/**
 * 设置页（Material 3 Expressive 风格）。
 * 只保留与 UI 有关的设置：界面风格、主题、关于。
 */
@Composable
fun SettingPagerMaterial(
    uiState: SettingsUiState,
    actions: SettingsScreenActions,
) {
    val navigator = LocalNavigator.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var showQuickReply by remember { mutableStateOf(false) }
    val emojiData = rememberEmojiPanelData()

    ExpressiveScaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    TopBarBackButton(onClick = { navigator.pop() })
                },
                colors = expressiveTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        ),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 13.dp),
                content = listOf(
                    {
                        SegmentedDropdownItem(
                            icon = Icons.Filled.DisplaySettings,
                            title = stringResource(id = R.string.settings_ui_mode),
                            summary = stringResource(id = R.string.settings_ui_mode_summary),
                            items = UiMode.entries.map { it.name },
                            selectedIndex = if (uiState.uiMode == UiMode.Material.value) 1 else 0,
                            onItemSelected = actions.onSetUiModeIndex,
                        )
                    },
                    {
                        SegmentedListItem(
                            onClick = actions.onOpenTheme,
                            headlineContent = { Text(stringResource(id = R.string.settings_theme)) },
                            supportingContent = {
                                Text(stringResource(id = R.string.settings_theme_summary))
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = stringResource(id = R.string.settings_theme),
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                )
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            icon = Icons.Filled.TouchApp,
                            title = stringResource(id = R.string.settings_double_tap_plus_one),
                            summary = stringResource(id = R.string.settings_double_tap_plus_one_summary),
                            checked = uiState.enableDoubleTapPlusOne,
                            onCheckedChange = actions.onSetDoubleTapPlusOne,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            icon = Icons.Filled.AccountCircle,
                            title = stringResource(id = R.string.settings_chat_top_bar_avatar),
                            summary = stringResource(id = R.string.settings_chat_top_bar_avatar_summary),
                            checked = uiState.showChatTopBarAvatar,
                            onCheckedChange = actions.onSetShowChatTopBarAvatar,
                        )
                    },
                    {
                        SegmentedListItem(
                            onClick = { showQuickReply = true },
                            headlineContent = { Text(stringResource(R.string.settings_quick_reply)) },
                            supportingContent = {
                                Text(
                                    uiState.quickReplyTexts
                                        .split('\n')
                                        .filter { it.isNotBlank() }
                                        .joinToString("、")
                                        .ifBlank { stringResource(R.string.settings_quick_reply_unset) },
                                )
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Filled.Chat,
                                    contentDescription = null,
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                )
                            },
                        )
                    },
                    {
                        SegmentedListItem(
                            onClick = actions.onOpenAbout,
                            headlineContent = { Text(stringResource(id = R.string.about)) },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = stringResource(id = R.string.about),
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                )
                            },
                        )
                    },
                ),
            )
            Text(
                text = stringResource(R.string.settings_coming_soon),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            Spacer(
                Modifier.height(
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
                )
            )
        }
    }

    var draft by remember(showQuickReply) { mutableStateOf(uiState.quickReplyTexts) }
    val pickedFaceIds = remember(showQuickReply) { mutableStateMapOf<String, Int>() }
    fun appendToken(token: String) {
        val clean = token.trim()
        if (clean.isBlank()) return
        val exists = draft.split('\n').any { it.trim() == clean }
        if (!exists) {
            draft = (draft.trimEnd() + "\n" + clean).trimStart('\n')
        }
    }
    com.material3tim.ui.component.material.ExpressiveAlertDialog(
        show = showQuickReply,
        onDismissRequest = { showQuickReply = false },
    ) {
        Text(
            text = stringResource(R.string.settings_quick_reply_dialog_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 5,
            visualTransformation = QqFaceVisualTransformation,
            placeholder = { Text(stringResource(R.string.settings_quick_reply_placeholder)) },
        )
        val faceTokens = Regex("""\[([^\[\]]{1,12})\]""")
            .findAll(draft)
            .map { it.groupValues[1].trim().removePrefix("/") }
            .distinct()
            .toList()
        val facePreviews = faceTokens.take(6).mapNotNull { name ->
            val superPath = emojiData.superEmojis
                .firstOrNull { it.desc.trim().removePrefix("/") == name }
                ?.imagePath
            val facePath = emojiData.systemFaces
                .firstOrNull { it.desc.trim().removePrefix("/") == name }
                ?.imagePath
            (superPath ?: facePath)?.let { name to it }
        }
        if (facePreviews.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(facePreviews) { (name, path) ->
                    // 复用项目统一解码缓存：缩略预览按 96px 解码，避免整张表情图进内存。
                    val bitmap = rememberLocalImage(path, maxDimension = 96)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = name,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { showQuickReply = false }) {
                Text(stringResource(R.string.cancel))
            }
            TextButton(
                onClick = {
                    actions.onSaveQuickReply(draft.trim(), pickedFaceIds.toMap())
                    showQuickReply = false
                },
            ) {
                Text(stringResource(R.string.save))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_quick_reply_add_face_hint),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        EmojiGridMaterial(
            onEmojiClick = { token -> appendToken(token) },
            superEmojis = emojiData.superEmojis,
            onSuperEmojiClick = { item ->
                val name = item.desc.trim()
                    .removePrefix("/")
                    .removePrefix("[")
                    .removeSuffix("]")
                    .ifBlank { "表情${item.serverId}" }
                appendToken("[$name]")
                pickedFaceIds[name] = item.serverId
            },
            systemFaces = emojiData.systemFaces,
            onSystemFaceClick = { item ->
                val name = item.desc.trim()
                    .removePrefix("/")
                    .removePrefix("[")
                    .removeSuffix("]")
                    .ifBlank { "表情${item.serverId}" }
                appendToken("[$name]")
                pickedFaceIds[name] = item.serverId
            },
            modifier = Modifier.height(180.dp),
        )
    }
}
