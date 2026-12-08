package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryListScaffold
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/** 许可列表占父窗口可用高度的最大比例。 */
private const val LICENSE_LIST_MAX_HEIGHT_FRACTION = 0.55f

/**
 * 开源许可列表对话框。
 *
 * 基于 Miuix [WindowDialog]，对话框自负窗口，不依赖 Miuix Scaffold 宿主；列表滚动与条目
 * 复用由 aboutlibraries 的 [LibraryListScaffold] 提供，每一行的排版由本文件的
 * [LicenseRow] 决定（项目自己的 Miuix 排版，不引入第三方主题）。点击条目可展开许可正文与主页。
 */
@Composable
fun LicenseDialog(
    onDismiss: () -> Unit
) {
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val maxListHeight = if (windowHeightPx <= 0) {
        420.dp
    } else {
        with(LocalDensity.current) { (windowHeightPx * LICENSE_LIST_MAX_HEIGHT_FRACTION).toDp() }
    }
    var selectedLibrary by remember { mutableStateOf<Library?>(null) }

    WindowDialog(
        show = true,
        title = stringResource(R.string.open_source_license),
        onDismissRequest = onDismiss,
        // 许可条目是长列表，用更宽的对话框承载
        maxWidth = 480.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxListHeight)
                .clip(RoundedCornerShape(currentSkinShapes().controlCorner))
                .background(MiuixTheme.colorScheme.surfaceContainer),
        ) {
            val libraries by produceLibraries(R.raw.aboutlibraries)

            LibraryListScaffold(
                libraries = libraries?.libraries.orEmpty(),
                modifier = Modifier.fillMaxSize(),
                row = { _, library, _, _ ->
                    LicenseRow(
                        library = library,
                        onClick = { selectedLibrary = library },
                    )
                },
            )
        }
        DialogActions(
            listOf(
                DialogAction(
                    text = stringResource(R.string.close),
                    onClick = onDismiss,
                    primary = true,
                ),
            ),
        )
    }

    selectedLibrary?.let { library ->
        LicenseDetailDialog(
            library = library,
            windowHeightPx = windowHeightPx,
            onDismiss = { selectedLibrary = null },
        )
    }
}

/** 单条许可：库名一行，版本与许可协议一行，支持点击查看完整许可协议。 */
@Composable
private fun LicenseRow(
    library: Library,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = library.name,
            style = MiuixTheme.textStyles.body1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val licenses = library.licenses.joinToString(", ") { it.name }
        val detail = listOfNotNull(
            library.artifactVersion?.takeIf { it.isNotBlank() },
            licenses.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (detail.isNotEmpty()) {
            Text(
                text = detail,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 单库许可详情弹窗：展示版本、描述、主页链接与各许可正文，超长内容在 [DialogBody] 内滚动。 */
@Composable
private fun LicenseDetailDialog(
    library: Library,
    windowHeightPx: Int,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val website = library.website?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    WindowDialog(
        show = true,
        title = library.name,
        onDismissRequest = onDismiss,
        maxWidth = 480.dp,
    ) {
        DialogBody(windowHeightPx = windowHeightPx) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val version = library.artifactVersion?.takeIf { it.isNotBlank() }
                if (version != null) {
                    Text(
                        text = version,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                    )
                }
                library.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(
                        text = desc,
                        style = MiuixTheme.textStyles.body2,
                    )
                }
                if (website != null) {
                    Text(
                        text = website,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) {
                                runCatching { uriHandler.openUri(website) }
                            }
                            .padding(vertical = 4.dp),
                    )
                }
                library.licenses.forEach { license ->
                    Text(
                        text = license.name,
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                    )
                    license.url?.takeIf { it.isNotBlank() }?.let { url ->
                        Text(
                            text = url,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    runCatching { uriHandler.openUri(url) }
                                }
                                .padding(vertical = 2.dp),
                        )
                    }
                    license.licenseContent?.takeIf { it.isNotBlank() }?.let { content ->
                        Text(
                            text = content,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                        )
                    }
                }
            }
        }
        DialogActions(
            listOf(
                DialogAction(
                    text = stringResource(R.string.close),
                    onClick = onDismiss,
                    primary = true,
                ),
            ),
        )
    }
}
