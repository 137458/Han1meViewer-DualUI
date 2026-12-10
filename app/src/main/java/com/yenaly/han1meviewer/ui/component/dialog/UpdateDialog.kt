package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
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
import com.yenaly.han1meviewer.ui.coui.component.couiLinkColor
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.github.Latest
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
 * 弹窗实现按皮肤分派（HyperOS 走 Miuix，ColorOS 走 COUI），对话框自负窗口，不依赖 Scaffold 宿主；
 * 正文内的链接色取当前皮肤的主色角色。
 */
@Composable
fun UpdateDialog(
    latest: Latest,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val updateContentLabel = stringResource(R.string.update_content)
    // 链接色跟随皮肤：COUI 弹窗底色由 COUI 色板决定，用 Miuix 主色会与按钮强调色分成两套
    val linkColor = if (LocalUiSkin.current == UiSkin.COLOROS) {
        couiLinkColor()
    } else {
        MiuixTheme.colorScheme.primary
    }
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

    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    SkinDialogFrame(
        visible = true,
        title = stringResource(R.string.new_version_found),
        onDismissRequest = onDismiss,
        // 正文自带限高滚动：两种皮肤都用同一份 DialogBody，COUI 侧由骨架再套同源限高
        content = {
            DialogBody(windowHeightPx, Modifier.fillMaxWidth()) {
                SelectionContainer {
                    Text(text = changelog)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        },
        actions = listOf(
            DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
            DialogAction(text = stringResource(R.string.update), onClick = onConfirm, primary = true),
        ),
        windowHeightPx = windowHeightPx,
    )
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
