package com.material3tim.ui.component.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 机器人 Markdown 渲染（共享组件：M3E / Miuix 各传主题色与 Text 实现）。
 *
 * 支持子集（QQ 机器人 MarkdownElement.content 实测形态）：
 * 块级：# 标题（1-6）、> 引用、无序/有序列表、``` 代码块、--- 分隔线、段落；
 * 行内：**粗体**、*斜体*、~~删除线~~、`行内代码`、[链接](url)、![图片](url)（占位文本）。
 * 不做的：表格列对齐（等宽段落原样）、嵌套列表、HTML。
 *
 * 链接点击走 [androidx.compose.ui.platform.LocalUriHandler]
 * （调用方 provide linkifyContent 同款的 openLinkHandler）。
 * [onText] 由两套 UI 提供（M3 Text / Miuix Text），本组件只负责解析与排版。
 */

/** 块级结构。 */
private sealed class MdBlock {
    data class Paragraph(val text: String) : MdBlock()
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Quote(val text: String) : MdBlock()
    data class ListItem(val ordinal: String?, val text: String) : MdBlock()
    data class CodeBlock(val content: String) : MdBlock()
    /** 图片（bot 语法 ![image #Wpx #Hpx](url)：尺寸按 dp 渲染，0 表示未知/按比例）。 */
    data class Image(val url: String, val widthDp: Int, val heightDp: Int) : MdBlock()
    /** 内联命令按钮（官方渲染为胶囊按钮，独立行）。 */
    data class InlineButton(val label: String, val url: String) : MdBlock()
    data object Divider : MdBlock()
}

private val HeadingRegex = Regex("^(#{1,6})\\s+(.*)$")
private val BulletRegex = Regex("^[-*+]\\s+(.*)$")
private val OrderedRegex = Regex("^\\d{1,3}\\.\\s+(.*)$")
private val LinkRegex = Regex("\\[([^\\]]*)\\]\\(([^)]+)\\)")
private val ImageRegex = Regex("!\\[([^\\]]*)\\]\\(([^)]+)\\)")
/** bot 图片 alt 尺寸标记：image #200px #175px。 */
private val ImageSizeRegex = Regex("#(\\d+)px")

private fun parseBlocks(raw: String): List<MdBlock> {
    val blocks = ArrayList<MdBlock>()
    val lines = raw.lines()
    val paragraph = StringBuilder()
    val quote = StringBuilder()
    val listItems = ArrayList<String>()
    var listOrdered = false

    fun flushParagraph() {
        if (paragraph.isNotBlank()) blocks.add(MdBlock.Paragraph(paragraph.toString().trim()))
        paragraph.setLength(0)
    }

    fun flushQuote() {
        if (quote.isNotBlank()) blocks.add(MdBlock.Quote(quote.toString().trim()))
        quote.setLength(0)
    }

    fun flushList() {
        if (listItems.isEmpty()) return
        listItems.forEachIndexed { i, item ->
            blocks.add(MdBlock.ListItem(if (listOrdered) "${i + 1}." else null, item))
        }
        listItems.clear()
    }

    fun flushAll() {
        flushParagraph(); flushQuote(); flushList()
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        when {
            // ``` 代码块（```lang 开头，``` 结束）
            trimmed.startsWith("```") -> {
                flushAll()
                val code = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    code.appendLine(lines[i])
                    i++
                }
                blocks.add(MdBlock.CodeBlock(code.toString().trimEnd()))
            }
            trimmed == "---" || trimmed == "***" -> {
                flushAll()
                blocks.add(MdBlock.Divider)
            }
            HeadingRegex.matchEntire(trimmed)?.let { m ->
                flushAll()
                blocks.add(MdBlock.Heading(m.groupValues[1].length, m.groupValues[2]))
            } != null -> Unit
            trimmed.startsWith(">") -> {
                flushParagraph(); flushList()
                quote.appendLine(trimmed.removePrefix(">").trim())
            }
            // bot 内联命令按钮：整行只有 [text](mqqapi://aio/inlinecmd...) → 胶囊按钮
            trimmed.startsWith("[") && trimmed.endsWith(")") -> {
                val m = LinkRegex.find(trimmed)
                if (m != null && m.groupValues[2].startsWith("mqqapi://aio/inlinecmd") &&
                    m.range.first == 0 && m.range.last == trimmed.length - 1
                ) {
                    flushAll()
                    blocks.add(MdBlock.InlineButton(m.groupValues[1], m.groupValues[2]))
                } else {
                    flushQuote(); flushList()
                    paragraph.appendLine(line)
                }
            }
            // bot 图片：![image #Wpx #Hpx](url)——统一拆段（单图/多图同行/与文本混排
            // 全兼容）。此前「整行必须是单图」的校验把多图同行整行降级成文本，
            // 显示成「🖼 图片 #170px」占位永远不变。
            trimmed.startsWith("![") -> {
                flushQuote(); flushList()
                var rest = line
                var m = ImageRegex.find(rest)
                while (m != null) {
                    val before = rest.substring(0, m.range.first).trim()
                    if (before.isNotEmpty()) {
                        paragraph.appendLine(before)
                        flushParagraph()
                    }
                    val sizes = ImageSizeRegex.findAll(m.groupValues[1])
                        .map { it.groupValues[1].toIntOrNull() ?: 0 }
                        .toList()
                    blocks.add(
                        MdBlock.Image(
                            m.groupValues[2],
                            sizes.getOrElse(0) { 0 },
                            sizes.getOrElse(1) { 0 },
                        ),
                    )
                    rest = rest.substring(m.range.last + 1)
                    m = ImageRegex.find(rest)
                }
                if (rest.isNotBlank()) paragraph.appendLine(rest.trim())
            }
            BulletRegex.matchEntire(trimmed)?.let { m ->
                if (listOrdered) flushList()
                flushParagraph(); flushQuote()
                listOrdered = false
                listItems.add(m.groupValues[1])
            } != null -> Unit
            OrderedRegex.matchEntire(trimmed)?.let { m ->
                if (!listOrdered && listItems.isNotEmpty()) flushList()
                flushParagraph(); flushQuote()
                listOrdered = true
                listItems.add(m.groupValues[1])
            } != null -> Unit
            trimmed.isEmpty() -> flushAll()
            // 行内混排图片（如「文本 ![image #170px](url) 文本」）：拆段渲染成真图片——
            // 行内占位文本「🖼 image #170px」会一直挂着，看起来像卡死。
            "![" in trimmed -> {
                flushQuote(); flushList()
                var rest = line
                var m = ImageRegex.find(rest)
                while (m != null) {
                    val before = rest.substring(0, m.range.first).trim()
                    if (before.isNotEmpty()) {
                        paragraph.appendLine(before)
                        flushParagraph()
                    }
                    val sizes = ImageSizeRegex.findAll(m.groupValues[1])
                        .map { it.groupValues[1].toIntOrNull() ?: 0 }
                        .toList()
                    blocks.add(
                        MdBlock.Image(
                            m.groupValues[2],
                            sizes.getOrElse(0) { 0 },
                            sizes.getOrElse(1) { 0 },
                        ),
                    )
                    rest = rest.substring(m.range.last + 1)
                    m = ImageRegex.find(rest)
                }
                if (rest.isNotBlank()) paragraph.appendLine(rest.trim())
            }
            else -> {
                flushQuote(); flushList()
                paragraph.appendLine(line)
            }
        }
        i++
    }
    flushAll()
    return blocks
}

/** 行内解析：**粗**、*斜*、~~删~~、`码`、[链](url)、![图](url)；
 * [x](mqqapi://aio/inlinecmd...) 为行内命令按钮（胶囊底色 + 可点）。 */
private fun parseInline(
    text: String,
    linkColor: Color,
    codeColor: Color,
    codeBackground: Color,
    buttonBackground: Color,
    onInlineCommand: (String, Boolean) -> Unit,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    fun plain(endExclusive: Int) {
        if (endExclusive > i) append(text.substring(i, endExclusive))
    }
    while (i < text.length) {
        when {
            text.startsWith("![", i) -> {
                val m = ImageRegex.find(text, i)
                if (m != null && m.range.first == i) {
                    plain(i)
                    append("🖼 ${m.groupValues[1].ifBlank { "图片" }}")
                    i = m.range.last + 1
                } else { append(text[i]); i++ }
            }
            text[i] == '[' -> {
                val m = LinkRegex.find(text, i)
                if (m != null && m.range.first == i) {
                    plain(i)
                    val url = m.groupValues[2]
                    val label = m.groupValues[1].ifBlank { url }
                    when {
                        // bot @人：官方渲染为 @ 高亮文本（无下划线、不跳转）。
                        url.startsWith("mqqapi://markdown/mention") -> {
                            withStyle(
                                SpanStyle(
                                    color = linkColor,
                                    fontWeight = FontWeight.Medium,
                                ),
                            ) { append(label) }
                        }
                        // bot 内联命令：官方渲染为按钮（与正文混排也生效）——胶囊底 +
                        // 链接色文字，点击走命令回调（填入输入框 / enter 自动发送）。
                        url.startsWith("mqqapi://aio/inlinecmd") -> {
                            pushLink(
                                LinkAnnotation.Clickable(
                                    tag = "inlinecmd",
                                    styles = TextLinkStyles(
                                        SpanStyle(
                                            color = linkColor,
                                            fontWeight = FontWeight.Medium,
                                            background = buttonBackground,
                                        ),
                                    ),
                                ) {
                                    parseInlineCmd(url)?.let { (command, autoSend) ->
                                        onInlineCommand(command, autoSend)
                                    }
                                },
                            )
                            append(" $label ")
                            pop()
                        }
                        else -> {
                            pushLink(
                                LinkAnnotation.Url(
                                    url = url,
                                    styles = TextLinkStyles(
                                        SpanStyle(
                                            color = linkColor,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = TextDecoration.Underline,
                                        ),
                                    ),
                                ),
                            )
                            append(label)
                            pop()
                        }
                    }
                    i = m.range.last + 1
                } else { append(text[i]); i++ }
            }
            text.startsWith("**", i) -> {
                val close = text.indexOf("**", i + 2)
                if (close > 0) {
                    plain(i)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, close))
                    }
                    i = close + 2
                } else { append(text[i]); i++ }
            }
            text.startsWith("~~", i) -> {
                val close = text.indexOf("~~", i + 2)
                if (close > 0) {
                    plain(i)
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append(text.substring(i + 2, close))
                    }
                    i = close + 2
                } else { append(text[i]); i++ }
            }
            text[i] == '`' -> {
                val close = text.indexOf('`', i + 1)
                if (close > 0) {
                    plain(i)
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = codeColor,
                            background = codeBackground,
                        ),
                    ) {
                        append(text.substring(i + 1, close))
                    }
                    i = close + 1
                } else { append(text[i]); i++ }
            }
            text[i] == '*' -> {
                val close = text.indexOf('*', i + 1)
                if (close > i + 1) {
                    plain(i)
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, close))
                    }
                    i = close + 1
                } else { append(text[i]); i++ }
            }
            else -> { append(text[i]); i++ }
        }
    }
    plain(text.length)
}

/** Markdown 渲染颜色（由两套 UI 按各自主题提供）。 */
data class MarkdownColors(
    val link: Color,
    /** 行内/块级命令按钮的胶囊底色。 */
    val buttonBackground: Color,
    /** 代码高亮：字符串 / 数字 / 注释。 */
    val codeString: Color,
    val codeNumber: Color,
    val codeComment: Color,
    val codeText: Color,
    val codeBackground: Color,
    val quoteBar: Color,
    val divider: Color,
    val heading: Color,
)

/**
 * [onText] 由两套 UI 提供（M3 Text / Miuix Text）；modifier 用于列表项 weight 换行。
 * [onImage] 同理（M3E / Miuix 的 AsyncImage 或 Bitmap 渲染），传 bitmap + 尺寸 dp；
 * bitmap 为 null 表示下载中/失败（占位框）。
 */
@Composable
fun MarkdownText(
    markdown: String,
    colors: MarkdownColors,
    bodyStyle: TextStyle,
    modifier: Modifier = Modifier,
    onText: @Composable (text: AnnotatedString, style: TextStyle, modifier: Modifier) -> Unit,
    onImage: @Composable (
        bitmap: android.graphics.Bitmap?,
        widthDp: Int,
        heightDp: Int,
        url: String,
        localPath: String?,
    ) -> Unit = { _, _, _, _, _ -> },
    onInlineCommand: (command: String, autoSend: Boolean) -> Unit = { _, _ -> },
    /** 内联命令按钮（胶囊样式随 UI 风格；点击调用 onInlineCommand(command, autoSend)）。 */
    onButton: @Composable (label: String, onInvoke: () -> Unit) -> Unit = { _, _ -> },
) {
    val blocks = remember(markdown) { parseBlocks(markdown) }
    val inline: @Composable (String, TextStyle, Modifier) -> Unit = { text, style, m ->
        onText(
            parseInline(
                text,
                colors.link,
                colors.codeText,
                colors.codeBackground,
                colors.buttonBackground,
                onInlineCommand,
            ),
            style,
            m,
        )
    }
    Column(modifier = modifier) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is MdBlock.Paragraph -> inline(block.text, bodyStyle, Modifier.fillMaxWidth())
                is MdBlock.Heading -> {
                    val size = listOf(20f, 17f, 15.5f, 14.5f, 14f, 13.5f)[block.level - 1]
                    inline(
                        block.text,
                        bodyStyle.copy(
                            fontSize = size.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.heading,
                        ),
                        Modifier.fillMaxWidth(),
                    )
                }
                is MdBlock.Quote -> inline(
                    block.text,
                    bodyStyle,
                    Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawRect(
                                color = colors.quoteBar,
                                topLeft = Offset(0f, 0f),
                                size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height),
                            )
                        }
                        .padding(start = 10.dp),
                )
                is MdBlock.ListItem -> Row(modifier = Modifier.fillMaxWidth()) {
                    inline(block.ordinal ?: "•", bodyStyle, Modifier)
                    Spacer(Modifier.width(6.dp))
                    inline(block.text, bodyStyle, Modifier.weight(1f))
                }
                is MdBlock.CodeBlock -> CodeBlockView(block, colors)
                is MdBlock.Image -> MarkdownImage(block) { bmp, w, h, url, local ->
                    onImage(bmp, w, h, url, local)
                }
                is MdBlock.InlineButton -> onButton(block.label) {
                    parseInlineCmd(block.url)?.let { (command, autoSend) ->
                        onInlineCommand(command, autoSend)
                    }
                }
                MdBlock.Divider -> androidx.compose.material3.HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = colors.divider,
                )
            }
            if (index != blocks.lastIndex) Spacer(Modifier.height(4.dp))
        }
    }
}


/**
 * bot 内联命令回调（command, autoSend）：由聊天页 provide——点击按钮填入输入框
 * （官方 QQ 语义：enter=false 填入，enter=true 填入并自动发送）。
 */
val LocalMarkdownInlineCmd =
    androidx.compose.runtime.compositionLocalOf<(String, Boolean, com.material3tim.data.model.ChatMessage) -> Unit> {
        { _, _, _ -> }
    }

/**
 * 气泡用：组合期读出命令回调，返回普通闭包（避免在非 Composable lambda 里读 Local）。
 */
@Composable
fun inlineCmdSender(message: com.material3tim.data.model.ChatMessage): (String, Boolean) -> Unit {
    val handler = LocalMarkdownInlineCmd.current
    return { command, autoSend -> handler(command, autoSend, message) }
}

/** 官方同款解析：mqqapi://aio/inlinecmd?command=..&enter=..&reply=.. → (URL 解码命令, 是否自动发送)。 */
internal fun parseInlineCmd(url: String): Pair<String, Boolean>? {
    if (!url.startsWith("mqqapi://aio/inlinecmd?")) return null
    val kv = url.removePrefix("mqqapi://aio/inlinecmd?")
        .split("&")
        .mapNotNull { part ->
            part.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
        }
        .toMap()
    val command = kv["command"] ?: return null
    val decoded = runCatching { java.net.URLDecoder.decode(command, "UTF-8") }.getOrDefault(command)
    return decoded to (kv["enter"] == "true")
}

/**
 * 简单代码高亮（bot 消息里多为 shell/kotlin/python 片段）：注释灰斜体、字符串绿、
 * 数字青、关键字主题色粗体——单正则从左到右非重叠扫描。
 */
private val codeTokenRegex = Regex(
    // raw string（"""）：正则内引号/反斜杠无需双重转义；单引号用 \x27 避免歧义
    """//[^\n]*|/\*[\s\S]*?\*/|#[^\n]*|--[^\n]*""" +
        """"[^"\\]*(?:\\.[^"\\]*)*"|\x27[^\x27\\]*(?:\\.[^\x27\\])*\x27""" +
        """\b0x[0-9A-Fa-f]+\b|\b\d+(?:\.\d+)?\b""" +
        """\b(fun|val|var|const|if|else|elif|for|while|return|class|object|interface|enum|struct|import|package|public|private|protected|static|final|void|int|long|float|double|bool|boolean|char|byte|short|string|String|new|null|nil|None|true|false|True|False|def|lambda|async|await|yield|try|catch|except|finally|throw|raise|switch|case|break|continue|default|extends|implements|this|super|in|is|not|and|or|print|echo|export|let|type|fn|match|suspend|data|override|abstract)\b""",
)

private fun highlightCode(
    content: String,
    keywordColor: Color,
    stringColor: Color,
    numberColor: Color,
    commentColor: Color,
): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (m in codeTokenRegex.findAll(content)) {
        if (m.range.first > last) append(content.substring(last, m.range.first))
        val token = m.value
        when {
            token.startsWith("//") || token.startsWith("/*") || token.startsWith("#") ||
                token.startsWith("--") ->
                withStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic)) { append(token) }
            token.startsWith("\"") || token.startsWith("'") ->
                withStyle(SpanStyle(color = stringColor)) { append(token) }
            token[0].isDigit() ->
                withStyle(SpanStyle(color = numberColor)) { append(token) }
            else -> withStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold)) { append(token) }
        }
        last = m.range.last + 1
    }
    if (last < content.length) append(content.substring(last))
}

/** bot 图片缓存：内存 Lru + cacheDir/m3tim_md_img/<md5> 磁盘缓存。 */
private val mdImageMemory = object : androidx.collection.LruCache<String, android.graphics.Bitmap>(24) {}

private fun md5Of(input: String): String = java.security.MessageDigest.getInstance("MD5")
    .digest(input.toByteArray(Charsets.UTF_8))
    .joinToString("") { "%02x".format(it) }

/**
 * bot 图片：URL → 磁盘/内存缓存 → Bitmap（IO 线程下载，长边压 1600px 防 OOM）。
 * [onImage] 收到 bitmap=null 表示下载中/失败（调用方渲染占位框）；尺寸标记 0 时
 * 调用方按 bitmap 宽高比自适应显示。
 */
@Composable
private fun MarkdownImage(
    block: MdBlock.Image,
    onImage: @Composable (android.graphics.Bitmap?, Int, Int, String, String?) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bitmap = remember(block.url) {
        androidx.compose.runtime.mutableStateOf(mdImageMemory.get(block.url))
    }
    // 本地缓存路径（下载成功即存在）：UI 点击进图片预览用。
    val localPath = remember(block.url) {
        java.io.File(java.io.File(context.cacheDir, "m3tim_md_img"), md5Of(block.url) + ".img")
            .let { if (it.isFile && it.length() > 0L) it.absolutePath else null }
    }
    androidx.compose.runtime.LaunchedEffect(block.url) {
        if (bitmap.value != null) return@LaunchedEffect
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                mdImageMemory.get(block.url)?.let {
                    bitmap.value = it
                    return@runCatching
                }
                val dir = java.io.File(context.cacheDir, "m3tim_md_img")
                dir.mkdirs()
                val target = java.io.File(dir, md5Of(block.url) + ".img")
                if (!target.isFile || target.length() == 0L) {
                    val conn = java.net.URL(block.url).openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 5_000
                    conn.readTimeout = 8_000
                    conn.instanceFollowRedirects = true
                    conn.setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 16) Mobile Safari/537.36",
                    )
                    conn.inputStream.use { input ->
                        java.io.FileOutputStream(target).use { output -> input.copyTo(output) }
                    }
                    conn.disconnect()
                }
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(target.absolutePath, bounds)
                val sample = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / 1600)
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = android.graphics.BitmapFactory.decodeFile(target.absolutePath, opts)
                if (bmp != null) {
                    mdImageMemory.put(block.url, bmp)
                    bitmap.value = bmp
                } else {
                    // probe：下载成功但解码失败（webp/avif 或错误页）——之前静默导致占位框
                    // 永远灰色。文件头魔数帮助定位真实格式。
                    val head = target.inputStream().use { it.readNBytes(16) }
                        .joinToString(" ") { b -> "%02x".format(b) }
                    android.util.Log.w(
                        "Material3Tim",
                        "md image decode failed: url=${block.url.take(90)} size=${target.length()} head=$head",
                    )
                }
            }.onFailure {
                android.util.Log.w("Material3Tim", "md image failed: ${block.url.take(80)} ${it.message}")
            }
        }
    }
    onImage(bitmap.value, block.widthDp, block.heightDp, block.url, localPath)
}



/**
 * 代码块：不折行（保持原排版）；仅内容超宽时启用横向滚动（derivedStateOf 读布局后
 * 的 maxValue）——短代码块不消费横向手势，左滑引用不被抢走。背景实色 + 细边框
 * 突显；单击复制全文。直接用 material3 Text（不折行需控制 softWrap，两套 UI 的
 * onText 回调只承担正文字体）。
 */
@Composable
private fun CodeBlockView(
    block: MdBlock.CodeBlock,
    colors: MarkdownColors,
) {
    val scroll = rememberScrollState()
    val overflow = remember { androidx.compose.runtime.derivedStateOf { scroll.maxValue > 0 } }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val highlighted = remember(block.content) {
        highlightCode(
            block.content, colors.link, colors.codeString, colors.codeNumber, colors.codeComment,
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.codeBackground)
            .border(0.5.dp, colors.codeComment.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .horizontalScroll(scroll, enabled = overflow.value)
            .clickable {
                clipboard.setText(AnnotatedString(block.content))
                android.widget.Toast.makeText(
                    context,
                    context.getString(com.material3tim.R.string.chat_info_copied),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
            .padding(10.dp),
    ) {
        androidx.compose.material3.Text(
            text = highlighted,
            softWrap = false,
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
            ),
        )
    }
}
