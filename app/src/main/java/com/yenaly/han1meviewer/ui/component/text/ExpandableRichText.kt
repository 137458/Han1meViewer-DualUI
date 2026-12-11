package com.yenaly.han1meviewer.ui.component.text

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.longText
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val UrlAnnotationTag = "url"
private val UrlRegex = Regex("""(https?://\S+)""")
private val ExpandableRichTextPadding = 12.dp

@Composable
fun ExpandableRichText(
    text: String,
    modifier: Modifier = Modifier,
    maxCollapsedLines: Int = 4,
    onLinkClick: ((String) -> Unit)? = null,
) {
    if (text.isBlank()) return

    val uriHandler = LocalUriHandler.current
    val linkColor = MiuixTheme.colorScheme.primary
    // 颜色进 key：切换主题 / 动态取色后链接色要重建，否则正文链接仍用旧色
    val annotatedText = remember(text, linkColor) { buildLinkAnnotatedString(text, linkColor) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var hasOverflow by remember { mutableStateOf(false) }
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Card(
        modifier = modifier.fillMaxWidth(),
        // 复刻 M3 Card 默认形状（controlCorner = 12.dp）与内部无内边距，几何不变。
        cornerRadius = currentSkinShapes().controlCorner,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surface,
            contentColor = MiuixTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(ExpandableRichTextPadding)) {
            AnimatedContent(
                targetState = expanded,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "expandable-rich-text",
            ) { isExpanded ->
                SelectionContainer {
                    // bodyMedium 的几何原样保留：折叠判定依赖字号与行高。
                    Text(
                        text = annotatedText,
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = HanimeTypeScale.BodyMedium.fontSize,
                        lineHeight = HanimeTypeScale.BodyMedium.lineHeight,
                        letterSpacing = HanimeTypeScale.BodyMedium.letterSpacing,
                        maxLines = if (isExpanded) Int.MAX_VALUE else maxCollapsedLines,
                        overflow = if (isExpanded) TextOverflow.Clip else TextOverflow.Ellipsis,
                        onTextLayout = { result ->
                            layoutResult = result
                            if (!isExpanded) {
                                hasOverflow = result.hasVisualOverflow
                            }
                        },
                        modifier = Modifier.pointerInput(annotatedText, layoutResult) {
                            detectTapGestures { tapOffset ->
                                val result = layoutResult ?: return@detectTapGestures
                                val offset = result.getOffsetForPosition(tapOffset)
                                annotatedText
                                    .getStringAnnotations(UrlAnnotationTag, offset, offset)
                                    .firstOrNull()
                                    ?.item
                                    ?.let { url ->
                                        if (onLinkClick != null) onLinkClick(url)
                                        else uriHandler.openUri(url)
                                    }
                            }
                        },
                    )
                }
            }
            if (!expanded && hasOverflow) {
                Text(
                    text = stringResource(R.string.expand),
                    color = linkColor,
                    fontSize = HanimeTypeScale.BodyMedium.fontSize,
                    lineHeight = HanimeTypeScale.BodyMedium.lineHeight,
                    letterSpacing = HanimeTypeScale.BodyMedium.letterSpacing,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentWidth(Alignment.End)
                        // padding 放在 clickable 之后，按压区域才包含这段留白：
                        // 20dp 行高 + 上下各 14dp = 48dp 触达区，文字仍居中、位置不变。
                        .clickable { expanded = true }
                        .padding(horizontal = 4.dp, vertical = 14.dp)
                )
            }

            if (expanded) {
                Text(
                    text = stringResource(R.string.collapse),
                    color = linkColor,
                    fontSize = HanimeTypeScale.BodyMedium.fontSize,
                    lineHeight = HanimeTypeScale.BodyMedium.lineHeight,
                    letterSpacing = HanimeTypeScale.BodyMedium.letterSpacing,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentWidth(Alignment.End)
                        // 与上方“展开”同口径：可点区域 48dp，文字居中不变。
                        .clickable { expanded = false }
                        .padding(horizontal = 4.dp, vertical = 14.dp)
                )
            }
        }
    }
}

/**
 * 把正文里的 http(s) 链接标注成可点片段。
 *
 * [linkColor] 与「展开/收起」按钮同色：只靠下划线区分时，纯黑主题或低对比度下
 * 链接与正文几乎无法区分（T-c-10）。
 */
internal fun buildLinkAnnotatedString(text: String, linkColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var currentIndex = 0
        UrlRegex.findAll(text).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            if (start > currentIndex) {
                append(text.substring(currentIndex, start))
            }
            val url = match.value
            pushStringAnnotation(tag = UrlAnnotationTag, annotation = url)
            pushStyle(
                SpanStyle(
                    color = linkColor,
                    textDecoration = TextDecoration.Underline,
                )
            )
            append(url)
            pop()
            pop()
            currentIndex = end
        }
        if (currentIndex < text.length) {
            append(text.substring(currentIndex))
        }
    }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun ExpandableRichTextPreview() {
    ComponentPreview {
        ExpandableRichText(
            text = longText
        )
    }
}
