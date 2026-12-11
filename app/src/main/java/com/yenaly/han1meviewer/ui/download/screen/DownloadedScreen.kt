package com.yenaly.han1meviewer.ui.download.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.entity.download.VideoWithCategories
import com.yenaly.han1meviewer.logic.model.DownloadHeaderNode
import com.yenaly.han1meviewer.logic.model.DownloadItemNode
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeDownloadedGroups
import com.yenaly.han1meviewer.ui.component.preview.fakeDownloadedNodes
import com.yenaly.han1meviewer.ui.download.model.DownloadEvent
import com.yenaly.han1meviewer.ui.download.model.DownloadUiState
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 批量操作条浮在列表底部时的内容让位：操作条本身约 66dp，留出行高放大后的余量。 */
private val BatchActionBarBottomPadding = 96.dp

/**
 * 已下载 Tab 页面（Content 层）。
 *
 * 接收 [DownloadUiState] + [DownloadEvent] 回调，支持多选批量移动和删除。
 *
 * @param uiState 页面 UI 状态
 * @param onEvent 用户交互事件回调
 */
@Composable
fun DownloadedScreen(
    uiState: DownloadUiState,
    listState: LazyListState,
    onEvent: (DownloadEvent) -> Unit,
    horizontalPadding: Dp = SpacingMedium,
    bottomPadding: Dp = SpacingMedium,
) {
    var pendingRename by remember { mutableStateOf<DownloadHeaderNode?>(null) }
    var pendingMoveVideo by remember { mutableStateOf<VideoWithCategories?>(null) }
    var pendingBatchDeleteVideos by remember { mutableStateOf<List<VideoWithCategories>?>(null) }

    CreateGroupDialog(
        visible = uiState.showCreateGroupDialog,
        groups = uiState.displayGroups,
        onDismiss = { onEvent(DownloadEvent.OnCreateGroupDialogChange(false)) },
        onConfirm = {
            onEvent(DownloadEvent.OnCreateGroup(it))
            onEvent(DownloadEvent.OnCreateGroupDialogChange(false))
        },
        onDeleteGroup = { onEvent(DownloadEvent.OnDeleteGroup(it)) },
    )

    GroupRenameDialog(
        header = pendingRename,
        groups = uiState.displayGroups,
        onDismiss = { pendingRename = null },
        onConfirm = { header, newName ->
            uiState.displayGroups.find { it.id == header.groupId }?.let { group ->
                onEvent(DownloadEvent.OnRenameGroup(group.id, newName))
            }
            pendingRename = null
        },
        onDelete = { header ->
            uiState.displayGroups.find { it.id == header.groupId }
                ?.let { onEvent(DownloadEvent.OnDeleteGroup(it)) }
            pendingRename = null
        },
    )

    MoveGroupDialog(
        video = pendingMoveVideo,
        groups = uiState.displayGroups,
        onDismiss = { pendingMoveVideo = null },
        onConfirm = { video, groupId ->
            onEvent(DownloadEvent.OnMoveVideoGroup(video, groupId))
            pendingMoveVideo = null
        },
    )

    if (uiState.downloadedNodes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize()) {
            EmptyContent(
                hint = stringResource(R.string.empty_content),
                subHint = stringResource(R.string.downloaded),
            )
            // 多选态复位（DownloadSelectionState.syncTo）发生在条目变化之后，这一帧仍要有退出入口
            if (uiState.multiSelectMode) {
                BatchActionBar(
                    selectedCount = 0,
                    totalCount = 0,
                    onToggleSelectAll = {},
                    onExitMultiSelect = { onEvent(DownloadEvent.OnToggleMultiSelect) },
                    onDeleteSelected = {},
                    onMoveSelected = {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = SpacingMedium,
                bottom = if (uiState.multiSelectMode) {
                    BatchActionBarBottomPadding + bottomPadding
                } else {
                    bottomPadding
                },
            ),
            verticalArrangement = Arrangement.spacedBy(SpacingMedium),
        ) {
            items(
                uiState.downloadedNodes,
                key = {
                    when (it) {
                        is DownloadHeaderNode -> "header-${it.groupId}"
                        is DownloadItemNode -> "item-${it.parentKey}-${it.data.video.id}"
                    }
                },
                contentType = { if (it is DownloadHeaderNode) 0 else 1 },
            ) { node ->
                when (node) {
                    is DownloadHeaderNode -> {
                        DownloadGroupHeader(
                            header = node,
                            onToggle = { onEvent(DownloadEvent.OnToggleGroup(node.groupId)) },
                            onRename = {
                                if (node.groupId == DownloadGroupEntity.DEFAULT_GROUP_ID) {
                                    // 默认分组不可重命名
                                } else if (!uiState.multiSelectMode) {
                                    pendingRename = node
                                }
                            },
                        )
                    }

                    is DownloadItemNode -> {
                        val videoId = node.data.video.id
                        val isSelected = videoId in uiState.selectedVideoIds
                        DownloadedVideoCard(
                            item = node.data,
                            onOpenVideo = {
                                if (!uiState.multiSelectMode) {
                                    onEvent(DownloadEvent.OnOpenDownloadedVideo(node.data))
                                }
                            },
                            onLocalPlayback = {
                                if (!uiState.multiSelectMode) {
                                    onEvent(DownloadEvent.OnLocalPlayback(node.data))
                                }
                            },
                            onExternalPlayback = {
                                if (!uiState.multiSelectMode) {
                                    onEvent(DownloadEvent.OnExternalPlayback(node.data))
                                }
                            },
                            onDeleteVideo = {
                                if (!uiState.multiSelectMode) {
                                    onEvent(DownloadEvent.OnDeleteDownloadedVideo(node.data))
                                }
                            },
                            onMoveGroup = {
                                if (!uiState.multiSelectMode) {
                                    pendingMoveVideo = node.data
                                }
                            },
                            isMultiSelect = uiState.multiSelectMode,
                            isSelected = isSelected,
                            onToggleSelect = {
                                onEvent(DownloadEvent.OnToggleVideoSelection(videoId))
                            },
                        )
                    }
                }
            }
        }

        if (uiState.multiSelectMode) {
            val selectedVideos = uiState.downloadedNodes
                .filterIsInstance<DownloadItemNode>()
                .filter { it.data.video.id in uiState.selectedVideoIds }
                .map { it.data }

            BatchActionBar(
                selectedCount = selectedVideos.size,
                totalCount = uiState.downloadedNodes.filterIsInstance<DownloadItemNode>().size,
                onToggleSelectAll = {
                    val nodes = uiState.downloadedNodes.filterIsInstance<DownloadItemNode>()
                    if (selectedVideos.size == nodes.size) {
                        nodes.forEach { onEvent(DownloadEvent.OnToggleVideoSelection(it.data.video.id)) }
                    } else {
                        nodes.filter { it.data.video.id !in uiState.selectedVideoIds }
                            .forEach { onEvent(DownloadEvent.OnToggleVideoSelection(it.data.video.id)) }
                    }
                },
                onExitMultiSelect = { onEvent(DownloadEvent.OnToggleMultiSelect) },
                onDeleteSelected = {
                    if (selectedVideos.isNotEmpty()) {
                        pendingBatchDeleteVideos = selectedVideos
                    }
                },
                onMoveSelected = {
                    if (selectedVideos.isNotEmpty()) {
                        onEvent(DownloadEvent.OnBatchMoveRequest)
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    pendingBatchDeleteVideos?.let { videos ->
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.delete),
            message = stringResource(R.string.confirm_delete_videos, videos.size),
            confirmText = stringResource(R.string.confirm),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                onEvent(DownloadEvent.OnBatchDelete(videos))
                pendingBatchDeleteVideos = null
            },
            onDismiss = { pendingBatchDeleteVideos = null },
        )
    }
}

@Composable
private fun BatchActionBar(
    selectedCount: Int,
    totalCount: Int,
    onToggleSelectAll: () -> Unit,
    onExitMultiSelect: () -> Unit,
    onDeleteSelected: () -> Unit,
    onMoveSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 一条都没有时不能算"已全选"，否则空态下的操作条会显示"取消全选"
    val isAllSelected = totalCount > 0 && selectedCount == totalCount
    val hasSelection = selectedCount > 0

    Surface(
        // 操作条按页面内容底边对齐：底部导航栏留白已由页面壳（HanimeScaffold / CouiScaffold
        // 的 contentWindowInsets）计入正文 padding，这里再写 navigationBarsPadding 会重复叠加。
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(
            topStart = currentSkinShapes().cardCorner,
            topEnd = currentSkinShapes().cardCorner,
        ),
        shadowElevation = 12.dp,
        color = MiuixTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HanimeIconButton(onClick = onExitMultiSelect) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Text(
                    text = "${selectedCount}/${totalCount}",
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    text = if (isAllSelected) {
                        stringResource(R.string.deselect_all)
                    } else {
                        stringResource(R.string.select_all)
                    },
                    onClick = onToggleSelectAll,
                    colors = ButtonDefaults.textButtonColors(
                        color = Color.Transparent,
                        textColor = MiuixTheme.colorScheme.primary,
                    ),
                    textStyle = MiuixTheme.textStyles.body2,
                )

                Button(
                    onClick = onMoveSelected,
                    enabled = hasSelection,
                    colors = ButtonDefaults.buttonColors(
                        color = Color.Transparent,
                        disabledColor = Color.Transparent,
                        contentColor = MiuixTheme.colorScheme.primary,
                        disabledContentColor = MiuixTheme.colorScheme.disabledOnSurface.copy(alpha = 0.38f),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.move_group),
                        style = MiuixTheme.textStyles.body2,
                    )
                }
                Button(
                    onClick = onDeleteSelected,
                    enabled = hasSelection,
                    colors = ButtonDefaults.buttonColors(
                        color = Color.Transparent,
                        disabledColor = Color.Transparent,
                        contentColor = MiuixTheme.colorScheme.error,
                        disabledContentColor = MiuixTheme.colorScheme.disabledOnSurface.copy(alpha = 0.38f),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.delete),
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = if (hasSelection) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun DownloadedScreenPreview() {
    ComponentPreview {
        DownloadedScreen(
            uiState = DownloadUiState(
                downloadedNodes = fakeDownloadedNodes,
                displayGroups = fakeDownloadedGroups,
                multiSelectMode = true,
            ),
            listState = rememberLazyListState(),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun DownloadedScreenEmptyPreview() {
    ComponentPreview {
        DownloadedScreen(
            uiState = DownloadUiState(
                downloadedNodes = emptyList(),
                displayGroups = emptyList(),
            ),
            listState = rememberLazyListState(),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun BatchActionBarPreview() {
    ComponentPreview {
        BatchActionBar(
            selectedCount = 10,
            totalCount = 19,
            onToggleSelectAll = { },
            onExitMultiSelect = { },
            onDeleteSelected = { },
            onMoveSelected = { }
        )
    }
}
