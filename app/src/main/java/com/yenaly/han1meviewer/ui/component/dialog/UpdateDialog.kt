package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.github.Latest
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private val urlPattern =
    Regex("(https?://[\\w-]+(\\.[\\w-]+)+([\\w.,@?^=%&:/~+#-]*[\\w@?^=%&/~+#-])?)")

private fun cleanUrl(url: String): String {
    var cleaned = url
    while (cleaned.endsWith(")") || cleaned.endsWith("]") || cleaned.endsWith("}") ||
        cleaned.endsWith(",") || cleaned.endsWith(".")
    ) {
        cleaned = cleaned.dropLast(1)
    }
    return cleaned
}

/**
 * 新版本提示对话框：版本号 + 更新日志（正文内链接可点），「更新」/「取消」。
 *
 * 基于 Miuix [WindowDialog]，对话框自负窗口，不依赖 Miuix Scaffold 宿主。
 */
@Composable
fun UpdateDialog(
    latest: Latest,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val updateContentLabel = stringResource(R.string.update_content)
    val linkColor = MiuixTheme.colorScheme.primary
    val changelog = remember(latest, linkColor) {
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp)) {
                append(latest.version)
            }
            append("\n\n")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(updateContentLabel)
            }
            append("\n")
            var lastIndex = 0
            urlPattern.findAll(latest.changelog).forEach { match ->
                val start = match.range.first
                append(latest.changelog.substring(lastIndex, start))
                val url = cleanUrl(match.value)
                withLink(
                    LinkAnnotation.Url(
                        url = url,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                            ),
                        ),
                    ),
                ) {
                    append(url)
                }

                lastIndex = match.range.last + 1
            }
            append(latest.changelog.substring(lastIndex))
        }
    }

    WindowDialog(
        show = true,
        title = stringResource(R.string.new_version_found),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            SelectionContainer {
                Text(text = changelog)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        DialogActions(
            listOf(
                DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
                DialogAction(text = stringResource(R.string.update), onClick = onConfirm, primary = true),
            ),
        )
    }
}


@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun UpdateDialogPreview(){
    ComponentPreview {
        UpdateDialog(
            latest = Latest(
                version = "V1.1.1",
                changelog = "更新日志\n1、修复了一些问题......",
                downloadLink = "https://www.baidu.com",
                nodeId = "abcde"
            ),
            onDismiss = { },
            onConfirm = { }
        )
    }
}
