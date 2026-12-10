package com.material3tim.ui.component

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * 快捷回复输入框实时预览：把 `[微笑]` 这类 QQ 表情 token 在显示层替换成 Unicode emoji。
 * 原始文本仍保留 token，保存/发送时不变；光标偏移做单调映射，避免编辑时炸掉。
 */
object QqFaceVisualTransformation : VisualTransformation {

    private val tokenRegex = Regex("""\[([^\[\]]{1,12})\]""")

    private val unicode = com.material3tim.data.model.QqFaceEmoji.unicode

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if ('[' !in raw) return TransformedText(text, OffsetMapping.Identity)
        val out = StringBuilder(raw.length)
        val originalToTransformed = IntArray(raw.length + 1)
        var index = 0
        while (index < raw.length) {
            val match = tokenRegex.find(raw, index)
            if (match != null && match.range.first == index) {
                val name = match.groupValues[1].trim().removePrefix("/")
                val emoji = unicode[name]
                    ?: com.material3tim.data.model.QqFaceEmoji.superUnicode[name]
                if (emoji != null) {
                    val start = out.length
                    out.append(emoji)
                    originalToTransformed[index] = start
                    for (offset in index + 1..match.range.last + 1) {
                        originalToTransformed[offset] = start
                    }
                    index = match.range.last + 1
                    continue
                }
            }
            originalToTransformed[index] = out.length
            out.append(raw[index])
            index++
            originalToTransformed[index] = out.length
        }
        if (out.toString() == raw) return TransformedText(text, OffsetMapping.Identity)
        val transformedToOriginal = IntArray(out.length + 1)
        var original = 0
        for (transformed in 0..out.length) {
            while (original < raw.length && originalToTransformed[original] < transformed) {
                original++
            }
            transformedToOriginal[transformed] = original
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                originalToTransformed[offset.coerceIn(0, raw.length)]

            override fun transformedToOriginal(offset: Int): Int =
                transformedToOriginal[offset.coerceIn(0, out.length)]
        }
        return TransformedText(AnnotatedString(out.toString()), offsetMapping)
    }
}
