package com.yenaly.han1meviewer.ui.component.text

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [buildLinkAnnotatedString] 的链接着色：链接片段取主题链接色 + 下划线，链接以外的文本不受影响。
 */
class ExpandableRichTextLinkTest {

    private val linkColor = Color(0xFF6750A4)

    @Test
    fun `every link is colored and underlined, the rest keeps the body color`() {
        val source = "看这里 https://a.example.com/x 和 https://b.example.com"
        val annotated = buildLinkAnnotatedString(source, linkColor)

        // 正文文本一个字符都不能少：着色只加 span，不改内容
        assertEquals(source, annotated.text)
        // 两个链接 → 两个 span（中间的非链接片段不加样式）
        assertEquals(2, annotated.spanStyles.size)
        annotated.spanStyles.forEach { span ->
            assertEquals(linkColor, span.item.color)
            assertEquals(TextDecoration.Underline, span.item.textDecoration)
        }
        // span 覆盖的正是链接本身，而不是整段正文
        assertEquals(
            "https://a.example.com/x",
            source.substring(annotated.spanStyles[0].start, annotated.spanStyles[0].end),
        )
    }

    @Test
    fun `link at the very start and at the very end is handled at the boundaries`() {
        val leading = "https://a.example.com"
        val leadingAnnotated = buildLinkAnnotatedString(leading, linkColor)
        assertEquals(leading, leadingAnnotated.text)
        assertEquals(1, leadingAnnotated.spanStyles.size)
        assertEquals(0, leadingAnnotated.spanStyles[0].start)
        assertEquals(leading.length, leadingAnnotated.spanStyles[0].end)

        val trailing = "详情见 https://b.example.com"
        val trailingAnnotated = buildLinkAnnotatedString(trailing, linkColor)
        assertEquals(trailing, trailingAnnotated.text)
        assertEquals(1, trailingAnnotated.spanStyles.size)
        assertEquals(
            trailing.length,
            trailingAnnotated.spanStyles[0].end,
        )
    }

    @Test
    fun `plain text without any url keeps a single unstyled run`() {
        val plain = "没有任何链接的正文"
        val annotated = buildLinkAnnotatedString(plain, linkColor)

        assertEquals(plain, annotated.text)
        assertTrue("无链接时不应产生任何 span", annotated.spanStyles.isEmpty())
    }

    @Test
    fun `different link colors produce spans with that color`() {
        val source = "https://c.example.com"
        val other = Color(0xFFFF0000)
        val annotated = buildLinkAnnotatedString(source, other)

        assertEquals(1, annotated.spanStyles.size)
        assertEquals(other, annotated.spanStyles[0].item.color)
    }
}
