package com.yenaly.han1meviewer.ui.library.screen

import android.os.Parcelable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import kotlinx.coroutines.flow.Flow
import kotlinx.parcelize.Parcelize
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 观看历史列表区的对话框状态；同一时刻只会出现一个。 */
@Parcelize
private sealed interface HistoryListDialog : Parcelable {
    @Parcelize data object Help : HistoryListDialog
    @Parcelize data object DeleteAll : HistoryListDialog
}

@Composable
fun WatchHistoryScreen(
    historiesFlow: Flow<List<WatchHistoryEntity>>,
    onBack: (() -> Unit)?,
    onOpenVideo: (WatchHistoryEntity) -> Unit,
    onDeleteHistory: (WatchHistoryEntity) -> Unit,
    onDeleteAllHistories: () -> Unit,
    useScaffold: Boolean = true,
    showHelpAction: Boolean = true,
    showDeleteAllAction: Boolean = true,
) {
    val histories by historiesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    WatchHistoryScreen(
        histories = histories,
        onBack = onBack,
        onOpenVideo = onOpenVideo,
        onDeleteHistory = onDeleteHistory,
        onDeleteAllHistories = onDeleteAllHistories,
        useScaffold = useScaffold,
        showHelpAction = showHelpAction,
        showDeleteAllAction = showDeleteAllAction,
    )
}

@Composable
internal fun WatchHistoryScreen(
    histories: List<WatchHistoryEntity>,
    onBack: (() -> Unit)?,
    onOpenVideo: (WatchHistoryEntity) -> Unit,
    onDeleteHistory: (WatchHistoryEntity) -> Unit,
    onDeleteAllHistories: () -> Unit,
    useScaffold: Boolean,
    showHelpAction: Boolean,
    showDeleteAllAction: Boolean,
) {
    var pendingDelete by remember { mutableStateOf<WatchHistoryEntity?>(null) }
    // 列表区的对话框互斥，可随配置变更保存
    var dialog by rememberSaveable { mutableStateOf<HistoryListDialog?>(null) }

    ConfirmDialog(
        visible = pendingDelete != null,
        title = stringResource(R.string.delete_history),
        message = stringResource(R.string.sure_to_delete_s, pendingDelete?.title.orEmpty()),
        confirmText = stringResource(R.string.delete),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            pendingDelete?.let(onDeleteHistory)
            pendingDelete = null
        },
        onDismiss = { pendingDelete = null },
    )

    ConfirmDialog(
        visible = dialog == HistoryListDialog.DeleteAll,
        title = stringResource(R.string.watch_history_delete_all_title),
        message = stringResource(R.string.sure_to_delete_all_histories),
        confirmText = stringResource(R.string.watch_history_clear_all),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            onDeleteAllHistories()
            dialog = null
        },
        onDismiss = { dialog = null },
    )

    ConfirmDialog(
        visible = dialog == HistoryListDialog.Help,
        title = stringResource(R.string.help),
        message = stringResource(R.string.long_press_to_delete_all_histories),
        confirmText = stringResource(R.string.ok),
        dismissText = stringResource(R.string.close),
        onConfirm = { dialog = null },
        onDismiss = { dialog = null },
    )

    val content: @Composable (PaddingValues) -> Unit = { paddingValues ->
        if (histories.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                EmptyContent(
                    hint = stringResource(R.string.watch_history_empty_title),
                    subHint = stringResource(R.string.watch_history_empty_description),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(paddingValues),
                contentPadding = PaddingValues(
                    start = SpacingMedium,
                    end = SpacingMedium,
                    top = paddingValues.calculateTopPadding() + SpacingMedium,
                    bottom = paddingValues.calculateBottomPadding() + SpacingMedium,
                ),
                verticalArrangement = Arrangement.spacedBy(SpacingMedium),
            ) {
                items(histories, key = { it.id }) { history ->
                    WatchHistoryCard(
                        history = history,
                        onClick = { onOpenVideo(history) },
                        onLongClick = { pendingDelete = history },
                    )
                }
            }
        }
    }

    if (useScaffold) {
        val scrollBehavior = rememberPinnedAppBarScrollBehavior()
        HanimeScaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            title = stringResource(R.string.watch_history),
            scrollBehavior = scrollBehavior,
            subtitle = {
                Text(
                    text = stringResource(R.string.watch_history_total_count, histories.size),
                    fontSize = HanimeTypeScale.LabelLarge.fontSize,
                    lineHeight = HanimeTypeScale.LabelLarge.lineHeight,
                    letterSpacing = HanimeTypeScale.LabelLarge.letterSpacing,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            },
            onBack = onBack,
            actions = {
                if (showHelpAction) {
                    HanimeIconButton(
                        onClick = { dialog = HistoryListDialog.Help },
                        backgroundColor = MiuixTheme.colorScheme.primary,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_help_24),
                            contentDescription = stringResource(R.string.help),
                            tint = MiuixTheme.colorScheme.onPrimary,
                        )
                    }
                }
                if (showDeleteAllAction) {
                    HanimeIconButton(
                        onClick = { dialog = HistoryListDialog.DeleteAll },
                        enabled = histories.isNotEmpty(),
                        backgroundColor = MiuixTheme.colorScheme.primary,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_delete_24),
                            contentDescription = stringResource(R.string.watch_history_clear_all),
                            tint = MiuixTheme.colorScheme.onPrimary,
                        )
                    }
                }
            },
        ) { paddingValues ->
            content(paddingValues)
        }
    } else {
        content(PaddingValues())
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun WatchHistoryScreenPreview() {
    val previews = fakeHomePageVideos.take(3).mapIndexed { index, item ->
        WatchHistoryEntity(
            id = index + 1,
            title = item.title,
            coverUrl = item.coverUrl,
            videoCode = item.videoCode,
            releaseDate = System.currentTimeMillis() - (index + 10) * 86_400_000L,
            watchDate = System.currentTimeMillis() - index * 3_600_000L,
            progress = (index + 1) * 12L * 60_000L,
        )
    }
    ComponentPreview {
        WatchHistoryScreen(
            histories = previews,
            onBack = {},
            onOpenVideo = {},
            onDeleteHistory = {},
            onDeleteAllHistories = {},
            useScaffold = true,
            showHelpAction = true,
            showDeleteAllAction = true,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WatchHistoryEmptyPreview() {
    ComponentPreview {
        WatchHistoryScreen(
            histories = emptyList(),
            onBack = {},
            onOpenVideo = {},
            onDeleteHistory = {},
            onDeleteAllHistories = {},
            useScaffold = true,
            showHelpAction = true,
            showDeleteAllAction = true,
        )
    }
}
