package com.yenaly.han1meviewer.ui.settings.screen

import android.util.Base64
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputField
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.navigation.settings.LocalSettingsContentPadding
import com.yenaly.han1meviewer.ui.navigation.settings.rememberSettingsListContentPadding
import com.yenaly.han1meviewer.ui.player.PlayerUtils
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import kotlinx.serialization.json.Json
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class HKeyframeDialog {
    EditEntity,
    ShareEntity,
    DeleteEntity,
    EditKeyframe,
    DeleteKeyframe,
}

/** 扁平化后的列表项：实体头与关键帧各自成为懒加载的 item（T-e-35）。 */
private sealed interface HKeyframeListItem {
    val key: String

    data class Entity(val entity: HKeyframeEntity) : HKeyframeListItem {
        override val key: String = "entity:${entity.videoCode}"
    }

    data class Keyframe(
        val entity: HKeyframeEntity,
        val keyframe: HKeyframeEntity.Keyframe,
        val index: Int,
    ) : HKeyframeListItem {
        override val key: String = "keyframe:${entity.videoCode}:$index"
    }
}

@Composable
fun HKeyframesScreen(
    items: List<HKeyframeEntity>,
    onOpenVideo: (String) -> Unit,
    onDeleteEntity: (HKeyframeEntity) -> Unit,
    onUpdateEntityTitle: (HKeyframeEntity, String) -> Unit,
    onDeleteKeyframe: (String, HKeyframeEntity.Keyframe) -> Unit,
    onUpdateKeyframe: (String, HKeyframeEntity.Keyframe, HKeyframeEntity.Keyframe) -> Unit,
    onCopyShareContent: (String) -> Unit,
) {
    // 实体 / 关键帧都只存标识，旋转后按标识从最新数据里重查，避免把实体整个塞进 Bundle（T-e-15）
    var selectedEntityCode by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedKeyframeCode by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedKeyframePosition by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedKeyframePrompt by rememberSaveable { mutableStateOf<String?>(null) }
    var activeDialog by rememberSaveable { mutableStateOf<HKeyframeDialog?>(null) }

    val selectedEntity = remember(selectedEntityCode, items) {
        items.firstOrNull { it.videoCode == selectedEntityCode }
    }
    val selectedKeyframe = remember(
        selectedKeyframeCode,
        selectedKeyframePosition,
        selectedKeyframePrompt,
        items,
    ) {
        selectedKeyframePosition?.let { position ->
            items.firstOrNull { it.videoCode == selectedKeyframeCode }
                ?.keyframes
                ?.firstOrNull { keyframe ->
                    keyframe.position == position &&
                        keyframe.prompt.orEmpty() == selectedKeyframePrompt.orEmpty()
                }
                ?.let { keyframe -> (selectedKeyframeCode ?: "") to keyframe }
        }
    }
    val clearSelection: () -> Unit = {
        selectedEntityCode = null
        selectedKeyframeCode = null
        selectedKeyframePosition = null
        selectedKeyframePrompt = null
    }

    selectedEntity?.takeIf { activeDialog == HKeyframeDialog.EditEntity }?.let { entity ->
        EditEntityDialog(
            entity = entity,
            onDismiss = {
                activeDialog = null
                clearSelection()
            },
            onConfirm = { newTitle ->
                onUpdateEntityTitle(entity, newTitle)
                activeDialog = null
                clearSelection()
            },
        )
    }

    selectedEntity?.takeIf { activeDialog == HKeyframeDialog.DeleteEntity }?.let { entity ->
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.sure_to_delete),
            message = entity.title,
            confirmText = stringResource(R.string.confirm),
            dismissText = stringResource(R.string.cancel),
            onDismiss = {
                activeDialog = null
                clearSelection()
            },
            onConfirm = {
                onDeleteEntity(entity)
                activeDialog = null
                clearSelection()
            },
        )
    }

    selectedEntity?.takeIf { activeDialog == HKeyframeDialog.ShareEntity }?.let { entity ->
        ShareEntityDialog(
            entity = entity,
            onDismiss = {
                activeDialog = null
                clearSelection()
            },
            onCopy = {
                onCopyShareContent(it)
                activeDialog = null
                clearSelection()
            },
        )
    }

    selectedKeyframe?.takeIf { activeDialog == HKeyframeDialog.EditKeyframe }
        ?.let { (videoCode, keyframe) ->
            EditKeyframeDialog(
                keyframe = keyframe,
                onDismiss = {
                    activeDialog = null
                    clearSelection()
                },
                onConfirm = { newKeyframe ->
                    onUpdateKeyframe(videoCode, keyframe, newKeyframe)
                    activeDialog = null
                    clearSelection()
                },
            )
        }

    selectedKeyframe?.takeIf { activeDialog == HKeyframeDialog.DeleteKeyframe }
        ?.let { (videoCode, keyframe) ->
            ConfirmDialog(
                visible = true,
                title = stringResource(R.string.sure_to_delete),
                message = PlayerUtils.stringForTime(keyframe.position),
                confirmText = stringResource(R.string.confirm),
                dismissText = stringResource(R.string.cancel),
                onDismiss = {
                    activeDialog = null
                    clearSelection()
                },
                onConfirm = {
                    onDeleteKeyframe(videoCode, keyframe)
                    activeDialog = null
                    clearSelection()
                },
            )
        }

    if (items.isEmpty()) {
        // 与下载 / 观看历史页一致：空态居中，不贴左上角（T-e-33）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(LocalSettingsContentPadding.current),
            contentAlignment = Alignment.Center,
        ) {
            EmptyContent(hint = stringResource(R.string.here_is_empty))
        }
        return
    }

    // 每个关键帧独立成 item，关键帧再多也只组合视口内的部分（T-e-35）
    val listItems = remember(items) {
        buildList<HKeyframeListItem> {
            items.forEach { entity ->
                add(HKeyframeListItem.Entity(entity))
                entity.keyframes.forEachIndexed { index, keyframe ->
                    add(HKeyframeListItem.Keyframe(entity, keyframe, index + 1))
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = rememberSettingsListContentPadding(
            extraHorizontal = 12.dp,
            extraTop = 12.dp,
            extraBottom = 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(listItems, key = { it.key }) { item ->
            when (item) {
                is HKeyframeListItem.Entity -> HKeyframeEntityCard(
                    entity = item.entity,
                    onOpenVideo = { onOpenVideo(item.entity.videoCode) },
                    onEdit = {
                        selectedEntityCode = item.entity.videoCode
                        activeDialog = HKeyframeDialog.EditEntity
                    },
                    onDelete = {
                        selectedEntityCode = item.entity.videoCode
                        activeDialog = HKeyframeDialog.DeleteEntity
                    },
                    onShare = {
                        selectedEntityCode = item.entity.videoCode
                        activeDialog = HKeyframeDialog.ShareEntity
                    },
                )

                is HKeyframeListItem.Keyframe -> HKeyframeRow(
                    index = item.index,
                    keyframe = item.keyframe,
                    onEdit = {
                        selectedKeyframeCode = item.entity.videoCode
                        selectedKeyframePosition = item.keyframe.position
                        selectedKeyframePrompt = item.keyframe.prompt
                        activeDialog = HKeyframeDialog.EditKeyframe
                    },
                    onDelete = {
                        selectedKeyframeCode = item.entity.videoCode
                        selectedKeyframePosition = item.keyframe.position
                        selectedKeyframePrompt = item.keyframe.prompt
                        activeDialog = HKeyframeDialog.DeleteKeyframe
                    },
                )
            }
        }
    }
}

@Composable
private fun HKeyframeEntityCard(
    entity: HKeyframeEntity,
    onOpenVideo: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = entity.title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(text = stringResource(R.string.edit), onClick = onEdit)
                    TextButton(text = stringResource(R.string.delete), onClick = onDelete)
                    TextButton(text = stringResource(R.string.share), onClick = onShare)
                }
            }

            Text(
                text = stringResource(R.string.settings_audit_video_code_label, entity.videoCode),
                modifier = Modifier.clickable(onClick = onOpenVideo),
                color = MiuixTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun HKeyframeRow(
    index: Int,
    keyframe: HKeyframeEntity.Keyframe,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = PlayerUtils.stringForTime(keyframe.position),
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "#$index",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                keyframe.prompt?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = "➥ $it",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(text = stringResource(R.string.edit), onClick = onEdit)
                TextButton(text = stringResource(R.string.delete), onClick = onDelete)
            }
        }
    }
}

@Composable
private fun EditEntityDialog(
    entity: HKeyframeEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val titleRequired = stringResource(R.string.settings_audit_title_required)
    TextInputDialog(
        visible = true,
        title = stringResource(R.string.modify_h_keyframe),
        fields = listOf(
            TextInputField(
                label = stringResource(R.string.title),
                initialValue = entity.title,
                // 空标题写回后会变成无标题条目，先在这里拦下（T-e-35）
                errorText = { value -> titleRequired.takeIf { value.isBlank() } },
            ),
            TextInputField(
                label = stringResource(R.string.video_code),
                initialValue = entity.videoCode,
                readOnly = true,
            ),
        ),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss,
        confirmEnabled = { values -> values[0].isNotBlank() },
        onConfirm = { onConfirm(it[0].trim()) },
    )
}

@Composable
private fun EditKeyframeDialog(
    keyframe: HKeyframeEntity.Keyframe,
    onDismiss: () -> Unit,
    onConfirm: (HKeyframeEntity.Keyframe) -> Unit,
) {
    val positionInvalid = stringResource(R.string.settings_audit_position_invalid)
    TextInputDialog(
        visible = true,
        title = stringResource(R.string.modify_h_keyframe),
        fields = listOf(
            TextInputField(
                label = stringResource(R.string.position_ms),
                initialValue = keyframe.position.toString(),
                keyboardType = KeyboardType.Number,
                inputFilter = { it.isDigit() },
                // 空位置过去会被静默丢弃、沿用旧值，用户看不到任何反馈（T-e-35）
                errorText = { value ->
                    positionInvalid.takeIf { value.toLongOrNull() == null }
                },
            ),
            TextInputField(
                label = stringResource(R.string.prompt),
                initialValue = keyframe.prompt.orEmpty(),
            ),
        ),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss,
        confirmEnabled = { values -> values[0].toLongOrNull() != null },
        onConfirm = { values ->
            val position = values[0].toLongOrNull()
            if (position != null) {
                onConfirm(
                    HKeyframeEntity.Keyframe(
                        position = position,
                        prompt = values[1],
                    )
                )
            }
        },
    )
}

@Composable
private fun ShareEntityDialog(
    entity: HKeyframeEntity,
    onDismiss: () -> Unit,
    onCopy: (String) -> Unit,
) {
    val content = remember(entity) {
        val toJson = Json.encodeToString(entity)
        val toBase64 = toJson.encodeToByteArray().let {
            Base64.encodeToString(it, Base64.NO_WRAP)
        }
        ">>>${toBase64}<<<"
    }
    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.share_to_others),
        message = null,
        confirmText = stringResource(R.string.copy_),
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss,
        content = {
            // 分享串是整段 base64：限高超出的部分滚动查看，避免撑破弹窗（T-e-35）
            Box(
                modifier = Modifier
                    .heightIn(max = 120.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(text = stringResource(R.string.share_to_others_tip, content))
            }
        },
        onConfirm = { onCopy(content) },
    )
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun HKeyframesScreenPreview() {
    ComponentPreview {
        HKeyframesScreen(
            items = listOf(
                HKeyframeEntity(
                    videoCode = "123456",
                    title = "図書室ノ彼女 THE ANIMATION",
                    keyframes = mutableListOf(
                        HKeyframeEntity.Keyframe(12_000, "进入正题"),
                        HKeyframeEntity.Keyframe(36_000, "高能部分"),
                    ),
                    createdTime = System.currentTimeMillis(),
                )
            ),
            onOpenVideo = {},
            onDeleteEntity = {},
            onUpdateEntityTitle = { _, _ -> },
            onDeleteKeyframe = { _, _ -> },
            onUpdateKeyframe = { _, _, _ -> },
            onCopyShareContent = {},
        )
    }
}
