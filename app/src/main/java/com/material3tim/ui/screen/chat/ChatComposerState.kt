package com.material3tim.ui.screen.chat

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import com.material3tim.data.model.PendingImage
import com.material3tim.data.source.AtTarget

/** 聊天页底部当前展开的面板（表情面板 / 附件面板互斥）。 */
internal enum class ChatPanel {
    None,
    Emoji,
    Attach,
}

/**
 * 聊天输入区的共享状态：输入文字 / 当前展开的面板 / 附件面板底部提示是否已关闭。
 *
 * 由 [ChatDetailScreen] 持有并传给 Material / Miuix 两套实现，切换 UI 模式时草稿与面板状态不丢。
 * 表情面板点击 emoji 直接往输入文字末尾追加，因此输入框状态必须放在两套 UI 之上。
 */
@Stable
internal class ChatComposerState(
    /** state 版文本框（BasicTextField(state=...)）：@ 插入按当前光标位置进行。 */
    val textFieldState: TextFieldState,
    panel: ChatPanel = ChatPanel.None,
    pendingImages: List<PendingImage> = emptyList(),
) {
    val text: String
        get() = textFieldState.text.toString()

    /** 程序写入（表情/@插入/清空/拖入文本）标记：观察者据此跳过 @ 面板逻辑，等价旧版不走 onValueChange。 */
    private var programmaticEdit = false

    /** 上次观察到的文本长度：判断「本次输入让文本变长」用。 */
    private var lastObservedLength = text.length

    private fun setText(newText: String, cursor: Int = newText.length) {
        programmaticEdit = true
        val clamped = cursor.coerceIn(0, newText.length)
        textFieldState.edit {
            replace(0, length, newText)
            selection = TextRange(clamped)
        }
    }

    /**
     * state 版文本框没有 onValueChange：输入栏用 snapshotFlow 观察 state.text 后调用本方法。
     * 群聊里用户输入以「@」结尾时打开成员选择面板，删除「@」/离开群聊时收起；
     * 手动清空输入文字时一并清空已选的 @ 目标。
     * 返回 true = 本次输入刚唤起 @ 面板（输入栏需收键盘 + 清焦点）。
     */
    fun onUserTextObserved(newText: String, isGroup: Boolean): Boolean {
        val oldLength = lastObservedLength
        lastObservedLength = newText.length
        if (programmaticEdit) {
            programmaticEdit = false
            return false
        }
        if (!isGroup) {
            atPickerOpen = false
            return false
        }
        // 部分输入法（含 adb input）会把 @ 转成全角 ＠，两种都识别。
        val endsAt = newText.endsWith("@") || newText.endsWith("＠")
        // 只要本次输入让文本变长且以 @ 结尾就打开（关闭 Sheet 后文本里残留 @ 时，
        // 再输入一个 @ 也要能重新唤起，而不是必须删光重输）。
        val typedAt = endsAt && newText.length > oldLength
        if (typedAt) {
            atPickerOpen = true
            // 键盘可见时表情/附件面板不应同时占位。
            panel = ChatPanel.None
            return true
        }
        if (atPickerOpen && !endsAt) {
            atPickerOpen = false
        }
        if (newText.isBlank() && atTargets.isNotEmpty()) {
            atTargets = emptyList()
        }
        return false
    }

    var panel: ChatPanel by mutableStateOf(panel)
        private set

    /** 输入框下方待发送的图片（选中相册图片后先预览，不立即发送）。 */
    var pendingImages: List<PendingImage> by mutableStateOf(pendingImages)
        private set

    fun addPendingImages(images: List<PendingImage>) {
        if (images.isNotEmpty()) pendingImages = pendingImages + images
    }

    fun removePendingImage(image: PendingImage) {
        pendingImages = pendingImages.filterNot { it.path == image.path }
    }

    fun clearPendingImages() {
        pendingImages = emptyList()
    }

    /** 待发送的 @ 目标（@成员 / @全体成员）；发送成功后由页面清空。 */
    var atTargets: List<AtTarget> by mutableStateOf(emptyList())
        private set

    /** 群聊 @ 成员选择面板是否展开（输入框以「@」结尾时自动打开）。 */
    var atPickerOpen: Boolean by mutableStateOf(false)
        private set

    val isPanelOpen: Boolean
        get() = panel != ChatPanel.None

    fun onTextChange(value: String) {
        setText(value)
    }

    /**
     * 选择 @ 目标：把输入框末尾的「@」替换成「@昵称 」（没有末尾 @ 则直接追加），
     * 记录到 [atTargets]，并收起面板。
     */
    fun selectAt(target: AtTarget) {
        val insertion = target.display + " "
        val current = text
        val cursor = textFieldState.selection.end.coerceIn(0, current.length)
        val endsWithAt = cursor == current.length &&
            (current.endsWith("@") || current.endsWith("＠"))
        if (endsWithAt) {
            setText(current.dropLast(1) + insertion)
        } else {
            setText(
                current.substring(0, cursor) + insertion + current.substring(cursor),
                cursor + insertion.length,
            )
        }
        atTargets = atTargets + target
        atPickerOpen = false
    }

    /**
     * 底部 Sheet 多选确认：去掉输入框末尾的「@」/「＠」，按顺序依次追加每个目标的「@昵称 」，
     * 记录到 [atTargets] 并关闭面板。
     */
    fun selectAts(targets: List<AtTarget>) {
        atPickerOpen = false
        if (targets.isEmpty()) return
        val insertion = targets.joinToString(separator = "") { it.display + " " }
        val current = text
        val cursor = textFieldState.selection.end.coerceIn(0, current.length)
        val endsWithAt = cursor == current.length &&
            (current.endsWith("@") || current.endsWith("＠"))
        if (endsWithAt) {
            setText(current.dropLast(1) + insertion)
        } else {
            setText(
                current.substring(0, cursor) + insertion + current.substring(cursor),
                cursor + insertion.length,
            )
        }
        atTargets = atTargets + targets
    }

    fun dismissAtPicker() {
        atPickerOpen = false
    }

    fun clearAtTargets() {
        atTargets = emptyList()
    }

    /**
     * bot 内联命令填入：群聊自动前置 @bot（at 元素带真实 uid 才能唤醒），私聊纯命令。
     * 不走 selectAt（面板追加语义），整体设置；atTargets 与文本同步重建。
     */
    /** bot 内联命令填入后待唤醒 IME 的标志（输入栏消费：聚焦 + 拉起键盘，然后清零）。 */
    var pendingImeWake: Boolean by mutableStateOf(false)
        private set

    fun setInlineCommand(botAt: AtTarget?, command: String) {
        atTargets = botAt?.let { listOf(it) } ?: emptyList()
        setText(if (botAt != null) botAt.display + " " + command else command)
        pendingImeWake = true
    }

    fun consumePendingImeWake() {
        pendingImeWake = false
    }

    fun appendEmoji(emoji: String) {
        val current = text
        val cursor = textFieldState.selection.end.coerceIn(0, current.length)
        setText(
            current.substring(0, cursor) + emoji + current.substring(cursor),
            cursor + emoji.length,
        )
    }

    fun clearText() {
        setText("")
    }

    /** 点击图标：已展开则收起，否则展开目标面板。 */
    fun togglePanel(target: ChatPanel) {
        panel = if (panel == target) ChatPanel.None else target
    }

    /** 直接切到某个面板（用于附件面板里的“表情包”入口）。 */
    fun showPanel(target: ChatPanel) {
        panel = target
    }

    fun closePanels() {
        panel = ChatPanel.None
    }
}

@Composable
internal fun rememberChatComposerState(): ChatComposerState = rememberSaveable(saver = ChatComposerStateSaver) {
    ChatComposerState(TextFieldState())
}

private val ChatComposerStateSaver = listSaver<ChatComposerState, String>(
    save = { state ->
        listOf(
            state.text,
            state.panel.name,
            state.pendingImages.joinToString("\u0001") { "${it.path}\u0002${it.width}\u0002${it.height}" },
        )
    },
    restore = { values ->
        // 兼容旧保存格式（index 2 曾是 attachHintVisible）。
        val pending = values.getOrElse(if (values.size >= 4) 3 else 2) { "" }
            .split("\u0001")
            .mapNotNull { entry ->
                if (entry.isBlank()) return@mapNotNull null
                val parts = entry.split("\u0002")
                val path = parts.getOrNull(0).orEmpty()
                if (path.isBlank()) null else PendingImage(
                    path = path,
                    width = parts.getOrNull(1)?.toIntOrNull() ?: 0,
                    height = parts.getOrNull(2)?.toIntOrNull() ?: 0,
                )
            }
        ChatComposerState(
            textFieldState = TextFieldState(values.getOrElse(0) { "" }),
            panel = runCatching { ChatPanel.valueOf(values.getOrElse(1) { ChatPanel.None.name }) }
                .getOrDefault(ChatPanel.None),
            pendingImages = pending,
        )
    },
)
