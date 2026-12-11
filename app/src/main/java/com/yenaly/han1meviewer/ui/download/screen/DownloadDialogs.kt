package com.yenaly.han1meviewer.ui.download.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.sharp.Create
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.entity.download.VideoWithCategories
import com.yenaly.han1meviewer.logic.model.DownloadHeaderNode
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.DialogAction
import com.yenaly.han1meviewer.ui.component.dialog.DialogBody
import com.yenaly.han1meviewer.ui.component.dialog.SkinDialogFrame
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.list.verticalScrollbar
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 新建/管理分组对话框。
 *
 * @param visible 是否可见
 * @param groups 当前所有分组
 * @param onDismiss 关闭回调
 * @param onConfirm 确认创建回调
 * @param onDeleteGroup 删除分组回调
 */
@Composable
fun CreateGroupDialog(
    visible: Boolean,
    groups: List<DownloadGroupEntity>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onDeleteGroup: (DownloadGroupEntity) -> Unit,
) {
    if (!visible) return
    var name by remember { mutableStateOf("") }
    var pendingDeleteGroup by remember { mutableStateOf<DownloadGroupEntity?>(null) }
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    if (pendingDeleteGroup != null) {
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.delete_group),
            message = stringResource(R.string.delete_group_confirm, pendingDeleteGroup!!.name),
            confirmText = stringResource(R.string.confirm),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                pendingDeleteGroup?.let { onDeleteGroup(it) }
                pendingDeleteGroup = null
            },
            onDismiss = { pendingDeleteGroup = null },
        )
    }

    SkinDialogFrame(
        visible = true,
        title = stringResource(R.string.create_new_group),
        onDismissRequest = onDismiss,
        content = {
            DialogBody(windowHeightPx) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (groups.isNotEmpty()) {
                        val scrollState = rememberLazyListState()
                        LazyColumn(
                            state = scrollState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScrollbar(
                                    state = scrollState,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.4f),
                                    width = 4.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(items = groups, key = { it.id }) { group ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = group.name,
                                        style = MiuixTheme.textStyles.body1,
                                        color = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val isDefaultGroup =
                                        group.id == DownloadGroupEntity.DEFAULT_GROUP_ID
                                    HanimeIconButton(
                                        onClick = { pendingDeleteGroup = group },
                                        modifier = Modifier.size(30.dp),
                                        enabled = !isDefaultGroup,
                                        backgroundColor = MiuixTheme.colorScheme.errorContainer,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = stringResource(R.string.delete_group),
                                            modifier = Modifier.size(18.dp),
                                            tint = MiuixTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    val nameState = rememberSyncedTextFieldState(name) { name = it }
                    TextField(
                        state = nameState,
                        label = stringResource(R.string.new_group_name),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        // 空名也照常提交：分组名的校验与提示统一由 Route 的 OnCreateGroup 给出，避免这里静默吞掉
                        onKeyboardAction = KeyboardActionHandler { onConfirm(name.trim()) },
                    )
                }
            }
        },
        actions = listOf(
            DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
            DialogAction(
                text = stringResource(R.string.confirm),
                onClick = { onConfirm(name.trim()) },
                primary = true,
            ),
        ),
        windowHeightPx = windowHeightPx,
    )
}

/**
 * 分组重命名对话框。
 *
 * @param header 目标分组节点
 * @param groups 当前所有分组
 * @param onDismiss 关闭回调
 * @param onConfirm 确认重命名回调
 * @param onDelete 删除此分组回调
 */
@Composable
fun GroupRenameDialog(
    header: DownloadHeaderNode?,
    groups: List<DownloadGroupEntity>,
    onDismiss: () -> Unit,
    onConfirm: (DownloadHeaderNode, String) -> Unit,
    onDelete: (DownloadHeaderNode) -> Unit,
) {
    if (header == null) return
    var name by remember(header.groupKey) { mutableStateOf(header.groupKey) }
    var pendingDelete by remember(header.groupKey) { mutableStateOf(false) }
    val group = groups.find { it.id == header.groupId }
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    // 与 CreateGroupDialog 的删除保持同一确认级别：DAO 会把组内视频搬回默认分组，不可撤销
    if (pendingDelete) {
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.delete_group),
            message = stringResource(R.string.delete_group_confirm, header.groupKey),
            confirmText = stringResource(R.string.confirm),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                pendingDelete = false
                onDelete(header)
            },
            onDismiss = { pendingDelete = false },
        )
    }

    SkinDialogFrame(
        visible = true,
        title = stringResource(R.string.rename_group),
        onDismissRequest = onDismiss,
        content = {
            DialogBody(windowHeightPx) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.current_group_name, header.groupKey),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    val renameState = rememberSyncedTextFieldState(name) { name = it }
                    TextField(
                        state = renameState,
                        label = stringResource(R.string.new_group_name),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        actions = buildList {
            if (group != null && group.id != DownloadGroupEntity.DEFAULT_GROUP_ID) {
                add(DialogAction(text = stringResource(R.string.delete_group), onClick = { pendingDelete = true }))
            }
            add(DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss))
            add(
                DialogAction(
                    text = stringResource(R.string.confirm),
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isNotBlank() && trimmed != header.groupKey) {
                            onConfirm(header, trimmed)
                        }
                    },
                    primary = true,
                ),
            )
        },
        windowHeightPx = windowHeightPx,
    )
}

/**
 * 移动视频到其他分组对话框。
 *
 * @param video 目标视频
 * @param groups 当前所有分组
 * @param onDismiss 关闭回调
 * @param onConfirm 确认移动回调
 */
@Composable
fun MoveGroupDialog(
    video: VideoWithCategories?,
    groups: List<DownloadGroupEntity>,
    onDismiss: () -> Unit,
    onConfirm: (VideoWithCategories, Int) -> Unit,
) {
    if (video == null) return
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    SkinDialogFrame(
        visible = true,
        title = stringResource(R.string.modify_video_group, video.video.title),
        onDismissRequest = onDismiss,
        content = {
            DialogBody(windowHeightPx) {
                if (groups.isNotEmpty()) {
                    val scrollState = rememberLazyListState()
                    LazyColumn(
                        state = scrollState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .clip(RoundedCornerShape(currentSkinShapes().controlCorner))
                            .verticalScrollbar(
                                state = scrollState,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.4f),
                                width = 4.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(items = groups, key = { it.id }) { group ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onConfirm(video, group.id) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Sharp.Create,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = group.name,
                                    style = MiuixTheme.textStyles.body1,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
        actions = listOf(DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss)),
        windowHeightPx = windowHeightPx,
    )
}
