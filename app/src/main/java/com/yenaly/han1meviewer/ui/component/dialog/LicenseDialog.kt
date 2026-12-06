package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.style.LibraryActionBadges
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryBadges
import com.yenaly.han1meviewer.R
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 开源许可列表对话框。
 *
 * 基于 Miuix [WindowDialog]，对话框自负窗口，不依赖 Miuix Scaffold 宿主；
 * 列表本身由 aboutlibraries 的 Compose 容器提供。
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

            LibrariesContainer(
                libraries = libraries,
                modifier = Modifier.fillMaxSize(),
                badges = LibraryBadges(description = true, funding = true),
                actionLabels = LibraryActionBadges(sourceEnabled = false)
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
