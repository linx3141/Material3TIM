package com.material3tim.ui.screen.chat

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.material3tim.data.model.ChatMessage
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.component.material.OffsetAnchoredExpressiveMenu
import com.material3tim.ui.component.miuix.glass.GlassMenuEntry
import com.material3tim.ui.component.miuix.glass.LocalGlassMenu
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor

/** 聊天头像长按菜单动作。 */
internal enum class AvatarMenuAction(val label: String, val icon: ImageVector) {
    SEND_MESSAGE("发送消息", Icons.AutoMirrored.Filled.Chat),
    MENTION("at对方", Icons.Filled.AlternateEmail),
    VIEW_PROFILE("查看资料", Icons.Filled.Person),
}

internal val LocalAvatarMenuAction =
    compositionLocalOf<((AvatarMenuAction, ChatMessage) -> Unit)?> { null }

/**
 * 头像长按菜单宿主：在头像上检测长按，弹出「发送消息 / @ / 查看资料」。
 * - M3E：Expressive 下拉锚定在长按位置；
 * - Miuix：交给根级 GlassMenuHost（GlassTransformPopup）从长按点 morph 展开。
 * 自己发的消息只保留「查看资料」；@ 仅在群聊且对方有 uid 时显示。
 */
@Composable
internal fun ChatAvatarMenuHost(
    message: ChatMessage,
    canMention: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val onAction = LocalAvatarMenuAction.current
    // 系统消息 / 无发送者 uid 的消息：不提供头像菜单。
    if (onAction == null || message.senderUid.isBlank() ||
        message.type == com.material3tim.data.model.ChatMessageType.SYSTEM
    ) {
        content()
        return
    }
    var show by remember(message.id) { mutableStateOf(false) }
    var pressOffset by remember(message.id) { mutableStateOf(IntOffset.Zero) }
    var pressPosition by remember(message.id) { mutableStateOf(Offset.Zero) }
    val menuAnchor = rememberGlassPopupAnchor()
    val haptic = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val actions = remember(message.id, canMention) {
        buildList {
            if (!message.isMe) {
                add(AvatarMenuAction.SEND_MESSAGE)
                if (canMention) add(AvatarMenuAction.MENTION)
            }
            add(AvatarMenuAction.VIEW_PROFILE)
        }
    }
    Box(
        modifier = modifier.pointerInput(message.id, canMention) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var movedBeyondSlop = false
                val releasedBeforeLongPress = withTimeoutOrNull(
                    viewConfiguration.longPressTimeoutMillis,
                ) {
                    var finished = false
                    while (!finished) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            finished = true
                        } else if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            movedBeyondSlop = true
                            finished = true
                        }
                    }
                    true
                } != null
                if (!releasedBeforeLongPress && !movedBeyondSlop) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pressPosition = down.position
                    pressOffset = IntOffset(
                        down.position.x.roundToInt(),
                        down.position.y.roundToInt(),
                    )
                    show = true
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) break
                    }
                }
            }
        },
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(pressPosition.x.roundToInt(), pressPosition.y.roundToInt()) }
                .size(1.dp)
                .glassPopupAnchor(anchor = menuAnchor, cornerRadius = 24.dp, floating = true),
        )
        content()
        when (LocalUiMode.current) {
            UiMode.Miuix -> MiuixAvatarMenu(
                message = message,
                actions = actions,
                show = show,
                anchor = menuAnchor,
                onDismiss = { show = false },
                onAction = { show = false; onAction(it, message) },
            )
            UiMode.Material -> MaterialAvatarMenu(
                message = message,
                actions = actions,
                show = show,
                pressOffset = pressOffset,
                onDismiss = { show = false },
                onAction = { show = false; onAction(it, message) },
            )
        }
    }
}

@Composable
private fun MaterialAvatarMenu(
    message: ChatMessage,
    actions: List<AvatarMenuAction>,
    show: Boolean,
    pressOffset: IntOffset,
    onDismiss: () -> Unit,
    onAction: (AvatarMenuAction) -> Unit,
) {
    // M3E 的 Popup 会抢焦点导致 IME 收起；弹出菜单后把键盘重新拉起（与 Miuix 行为一致）。
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(show) {
        if (show) {
            withFrameNanos { }
            withFrameNanos { }
            keyboard?.show()
        }
    }
    OffsetAnchoredExpressiveMenu(
        expanded = show,
        onDismissRequest = onDismiss,
        anchorOffset = pressOffset,
    ) {
        actions.forEachIndexed { index, action ->
            SelectableDropdownMenuItem(
                text = { Text(action.label) },
                selected = false,
                leadingIcon = {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                    )
                },
                shapes = MenuDefaults.itemShape(index = index, count = actions.size),
                onClick = { onAction(action) },
            )
        }
    }
}

@Composable
private fun MiuixAvatarMenu(
    message: ChatMessage,
    actions: List<AvatarMenuAction>,
    show: Boolean,
    anchor: GlassPopupAnchor,
    onDismiss: () -> Unit,
    onAction: (AvatarMenuAction) -> Unit,
) {
    val glassMenu = LocalGlassMenu.current
    val pageBackdrop = LocalPageBackdrop.current
    val menuOwner = remember { Any() }
    val entries = remember(message.id, actions) {
        actions.map { action ->
            GlassMenuEntry(
                label = action.label,
                icon = action.icon,
                isDanger = false,
                onClick = { onAction(action) },
            )
        }
    }
    DisposableEffect(menuOwner) {
        onDispose { glassMenu?.hideIfOwner(menuOwner) }
    }
    LaunchedEffect(show) {
        if (!show) return@LaunchedEffect
        withFrameNanos { }
        glassMenu?.show(
            owner = menuOwner,
            anchor = anchor,
            entries = entries,
            backdrop = pageBackdrop,
            onDismiss = onDismiss,
        )
    }
}
