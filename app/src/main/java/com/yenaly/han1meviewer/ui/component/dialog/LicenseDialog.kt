package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryListScaffold
import com.yenaly.han1meviewer.R
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 开源许可列表对话框。
 *
 * 基于 Miuix [WindowDialog]，对话框自负窗口，不依赖 Miuix Scaffold 宿主；列表滚动与条目
 * 复用由 aboutlibraries 的 [LibraryListScaffold] 提供，每一行的排版由本文件的
 * [LicenseRow] 决定（项目自己的 Miuix 排版，不引入第三方主题）。
 */
@Composable
fun LicenseDialog(
    onDismiss: () -> Unit
) {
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
                .heightIn(max = 420.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MiuixTheme.colorScheme.surfaceContainer),
        ) {
            val libraries by produceLibraries(R.raw.aboutlibraries)

            LibraryListScaffold(
                libraries = libraries?.libraries.orEmpty(),
                modifier = Modifier.fillMaxSize(),
                row = { _, library, _, _ -> LicenseRow(library) },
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
}

/** 单条许可：库名一行，版本与许可协议一行。 */
@Composable
private fun LicenseRow(library: Library) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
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
