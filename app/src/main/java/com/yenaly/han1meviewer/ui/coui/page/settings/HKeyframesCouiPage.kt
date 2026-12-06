// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.Dialog
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.coui.component.CouiAlertDialog
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiEmptyState
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingDivider
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.page.settings.component.CouiTopBarTextAction
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframesRoute
import com.yenaly.han1meviewer.ui.player.PlayerUtils
import com.yenaly.han1meviewer.ui.settings.viewmodel.SettingsViewModel
import com.yenaly.han1meviewer.util.clip.copyToClipboard
import kotlinx.serialization.json.Json
import java.util.Base64

/** 关键帧列表中互斥的弹窗；0 表示没有弹窗。 */
private const val DIALOG_NONE = 0
private const val DIALOG_EDIT_ENTITY = 1
private const val DIALOG_SHARE_ENTITY = 2
private const val DIALOG_DELETE_ENTITY = 3
private const val DIALOG_EDIT_KEYFRAME = 4
private const val DIALOG_DELETE_KEYFRAME = 5

/**
 * 分享码编解码：与 HyperOS 版同一线上格式（`>>>base64(json)<<<`）。
 *
 * 抽成纯函数（不依赖 Android Base64）以便单测：编解码必须对既有分享码保持兼容，
 * 因此使用标准 Base64（带 padding）与 UTF-8，和 `android.util.Base64.NO_WRAP` 等价。
 */
internal fun couiEncodeShareContent(entity: HKeyframeEntity): String {
    val json = Json.encodeToString(entity)
    val encoded = Base64.getEncoder().encodeToString(json.toByteArray(Charsets.UTF_8))
    return ">>>$encoded<<<"
}

/** 从分享文本解析关键帧；格式不符或 JSON 损坏时返回 null（同 HyperOS 版行为）。 */
internal fun couiParseSharedHKeyframe(content: String): HKeyframeEntity? = runCatching {
    val match = SHARE_REGEX.find(content) ?: return@runCatching null
    val payload = String(Base64.getDecoder().decode(match.groupValues[1]), Charsets.UTF_8)
    Json.decodeFromString<HKeyframeEntity>(payload)
}.getOrNull()

private val SHARE_REGEX = Regex(">>>(.+)<<<")

/**
 * H 关键帧管理（ColorOS 版）。
 *
 * 走 A 路线：列表是「视频卡片 + 关键帧行」，COUI 卡片即可表达；编辑类弹窗按 COUI
 * 组件重构（[Dialog] 双字段表单 / [CouiAlertDialog] 确认），数据仍来自同一个
 * [SettingsViewModel]。
 */
@Composable
fun CouiHKeyframesScreen(key: HKeyframesRoute) {
    val navigator = rememberCouiNavigator()
    val context = LocalContext.current
    val viewModel: SettingsViewModel = hiltViewModel()
    UiEffectHost(effects = viewModel.effects)
    val items by viewModel.loadAllHKeyframes()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var importDialogVisible by remember { mutableStateOf(false) }
    var detectedEntity by remember { mutableStateOf<HKeyframeEntity?>(null) }

    val notDetected = stringResource(R.string.h_keyframes_shared_by_other_not_detected)
    val copied = stringResource(R.string.copy_to_clipboard)

    CouiScaffold(
        title = stringResource(R.string.h_keyframe_manage),
        onBack = { navigator.couiGoBack() },
        actions = {
            CouiTopBarTextAction(
                text = stringResource(R.string.h_keyframes_import_shared),
                onClick = { importDialogVisible = true },
            )
        },
    ) { padding ->
        CouiHKeyframesContent(
            items = items,
            onOpenVideo = { code -> navigator?.navigateSafely(VideoRoute(code)) },
            onDeleteEntity = { viewModel.deleteHKeyframes(it) },
            onUpdateEntityTitle = { entity, newTitle ->
                viewModel.updateHKeyframes(entity.copy(title = newTitle))
            },
            onDeleteKeyframe = { videoCode, keyframe -> viewModel.removeHKeyframe(videoCode, keyframe) },
            onUpdateKeyframe = { videoCode, oldKeyframe, newKeyframe ->
                viewModel.modifyHKeyframe(videoCode, oldKeyframe, newKeyframe)
            },
            onCopyShareContent = { content ->
                content.copyToClipboard()
                GlobalToasts.show(copied, level = GlobalToasts.ToastLevel.INFO)
            },
            modifier = Modifier.padding(padding),
        )
    }

    if (importDialogVisible) {
        CouiImportSharedDialog(
            onDismiss = { importDialogVisible = false },
            onConfirm = { content ->
                val entity = couiParseSharedHKeyframe(content)
                if (entity == null) {
                    GlobalToasts.show(notDetected, level = GlobalToasts.ToastLevel.WARNING)
                } else {
                    detectedEntity = entity
                    importDialogVisible = false
                }
            },
        )
    }

    val entity = detectedEntity
    CouiAlertDialog(
        visible = entity != null,
        title = stringResource(R.string.h_keyframes_shared_by_other_detected),
        message = entity?.let {
            stringResource(
                R.string.shared_h_keyframe_detected_msg,
                it.title,
                it.videoCode,
                it.keyframes.size,
            ).trimIndent()
        },
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            entity?.let {
                viewModel.insertHKeyframes(it.copy(lastModifiedTime = System.currentTimeMillis()))
            }
            detectedEntity = null
        },
        onDismiss = { detectedEntity = null },
    )
}

/** 无状态关键帧列表：只吃不可变列表 + 回调（编辑/删除弹窗属于列表自身 UI 状态）。 */
@Composable
fun CouiHKeyframesContent(
    items: List<HKeyframeEntity>,
    onOpenVideo: (String) -> Unit,
    onDeleteEntity: (HKeyframeEntity) -> Unit,
    onUpdateEntityTitle: (HKeyframeEntity, String) -> Unit,
    onDeleteKeyframe: (String, HKeyframeEntity.Keyframe) -> Unit,
    onUpdateKeyframe: (String, HKeyframeEntity.Keyframe, HKeyframeEntity.Keyframe) -> Unit,
    onCopyShareContent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dialog by rememberSaveable { mutableIntStateOf(DIALOG_NONE) }
    var selectedEntity by remember { mutableStateOf<HKeyframeEntity?>(null) }
    var selectedKeyframe by remember {
        mutableStateOf<Pair<String, HKeyframeEntity.Keyframe>?>(null)
    }

    selectedEntity?.let { entity ->
        if (dialog == DIALOG_DELETE_ENTITY) {
            CouiAlertDialog(
                visible = true,
                title = stringResource(R.string.sure_to_delete),
                message = entity.title,
                confirmText = stringResource(R.string.confirm),
                dismissText = stringResource(R.string.cancel),
                onConfirm = {
                    onDeleteEntity(entity)
                    dialog = DIALOG_NONE
                    selectedEntity = null
                },
                onDismiss = {
                    dialog = DIALOG_NONE
                    selectedEntity = null
                },
            )
        }
        if (dialog == DIALOG_SHARE_ENTITY) {
            val content = remember(entity) { couiEncodeShareContent(entity) }
            CouiAlertDialog(
                visible = true,
                title = stringResource(R.string.share_to_others),
                message = stringResource(R.string.share_to_others_tip, content),
                confirmText = stringResource(R.string.copy_),
                dismissText = stringResource(R.string.cancel),
                onConfirm = {
                    onCopyShareContent(content)
                    dialog = DIALOG_NONE
                    selectedEntity = null
                },
                onDismiss = {
                    dialog = DIALOG_NONE
                    selectedEntity = null
                },
            )
        }
        if (dialog == DIALOG_EDIT_ENTITY) {
            var title by remember(entity) { mutableStateOf(entity.title) }
            Dialog(
                onDismissRequest = {
                    dialog = DIALOG_NONE
                    selectedEntity = null
                },
                title = stringResource(R.string.modify_h_keyframe),
                message = stringResource(R.string.video_code) + "：" + entity.videoCode,
                confirmAction = CouiDialogAction(
                    text = stringResource(R.string.confirm),
                    onClick = {
                        onUpdateEntityTitle(entity, title)
                        dialog = DIALOG_NONE
                        selectedEntity = null
                    },
                    style = CouiDialogActionStyle.Primary,
                ),
                dismissAction = CouiDialogAction(
                    text = stringResource(R.string.cancel),
                    onClick = {
                        dialog = DIALOG_NONE
                        selectedEntity = null
                    },
                ),
                content = {
                    CouiDialogTextField(
                        label = stringResource(R.string.title),
                        value = title,
                        onValueChange = { title = it },
                    )
                },
            )
        }
    }

    selectedKeyframe?.let { (videoCode, keyframe) ->
        if (dialog == DIALOG_DELETE_KEYFRAME) {
            CouiAlertDialog(
                visible = true,
                title = stringResource(R.string.sure_to_delete),
                message = PlayerUtils.stringForTime(keyframe.position),
                confirmText = stringResource(R.string.confirm),
                dismissText = stringResource(R.string.cancel),
                onConfirm = {
                    onDeleteKeyframe(videoCode, keyframe)
                    dialog = DIALOG_NONE
                    selectedKeyframe = null
                },
                onDismiss = {
                    dialog = DIALOG_NONE
                    selectedKeyframe = null
                },
            )
        }
        if (dialog == DIALOG_EDIT_KEYFRAME) {
            CouiKeyframeEditDialog(
                keyframe = keyframe,
                onDismiss = {
                    dialog = DIALOG_NONE
                    selectedKeyframe = null
                },
                onConfirm = { newKeyframe ->
                    onUpdateKeyframe(videoCode, keyframe, newKeyframe)
                    dialog = DIALOG_NONE
                    selectedKeyframe = null
                },
            )
        }
    }

    if (items.isEmpty()) {
        CouiEmptyState(modifier = modifier, hint = stringResource(R.string.here_is_empty))
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(CouiDimens.Space16),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        enableItemAnimation = false,
    ) {
        items(items, key = { it.videoCode }) { entity ->
            CouiCard {
                Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
                    Text(text = entity.title, kind = CouiTextKind.ItemTitle)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            modifier = Modifier.clickable { onOpenVideo(entity.videoCode) },
                            text = stringResource(R.string.h_keyframe_title_prefix) + entity.videoCode,
                            kind = CouiTextKind.ItemSummary,
                            color = CouiTheme.colorScheme.accent,
                        )
                    }
                    CouiSettingDivider()
                    entity.keyframes.forEachIndexed { index, keyframe ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = PlayerUtils.stringForTime(keyframe.position),
                                    kind = CouiTextKind.ItemTitle,
                                )
                                Text(
                                    text = "#${index + 1}",
                                    kind = CouiTextKind.ItemSummary,
                                    color = CouiTheme.colorScheme.onSurfaceVariant,
                                )
                                keyframe.prompt?.takeIf { it.isNotBlank() }?.let { prompt ->
                                    Text(
                                        text = "➥ $prompt",
                                        kind = CouiTextKind.ItemSummary,
                                        color = CouiTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12)) {
                                CouiCardTextAction(
                                    text = stringResource(R.string.edit),
                                    onClick = {
                                        selectedKeyframe = entity.videoCode to keyframe
                                        dialog = DIALOG_EDIT_KEYFRAME
                                    },
                                )
                                CouiCardTextAction(
                                    text = stringResource(R.string.delete),
                                    onClick = {
                                        selectedKeyframe = entity.videoCode to keyframe
                                        dialog = DIALOG_DELETE_KEYFRAME
                                    },
                                )
                            }
                        }
                    }
                    CouiSettingDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12)) {
                        CouiCardTextAction(
                            text = stringResource(R.string.edit),
                            onClick = {
                                selectedEntity = entity
                                dialog = DIALOG_EDIT_ENTITY
                            },
                        )
                        CouiCardTextAction(
                            text = stringResource(R.string.delete),
                            onClick = {
                                selectedEntity = entity
                                dialog = DIALOG_DELETE_ENTITY
                            },
                        )
                        CouiCardTextAction(
                            text = stringResource(R.string.share),
                            onClick = {
                                selectedEntity = entity
                                dialog = DIALOG_SHARE_ENTITY
                            },
                        )
                    }
                }
            }
        }
    }
}

/** 卡片内文字操作：强调色文字 + 可点区域，替代 HyperOS 的 TextButton。 */
@Composable
private fun CouiCardTextAction(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = CouiDimens.Space4, vertical = CouiDimens.Space6),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, kind = CouiTextKind.ItemSummary, color = CouiTheme.colorScheme.accent)
    }
}

/** 双字段编辑：COUI Dialog + 基础输入框（COUI 未提供多字段表单组件）。 */
@Composable
private fun CouiKeyframeEditDialog(
    keyframe: HKeyframeEntity.Keyframe,
    onDismiss: () -> Unit,
    onConfirm: (HKeyframeEntity.Keyframe) -> Unit,
) {
    var position by remember(keyframe) { mutableStateOf(keyframe.position.toString()) }
    var prompt by remember(keyframe) { mutableStateOf(keyframe.prompt.orEmpty()) }
    Dialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.modify_h_keyframe),
        confirmAction = CouiDialogAction(
            text = stringResource(R.string.confirm),
            onClick = {
                onConfirm(
                    HKeyframeEntity.Keyframe(
                        position = position.toLongOrNull() ?: keyframe.position,
                        prompt = prompt,
                    ),
                )
            },
            style = CouiDialogActionStyle.Primary,
        ),
        dismissAction = CouiDialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
        content = {
            CouiDialogTextField(
                label = stringResource(R.string.position_ms),
                value = position,
                onValueChange = { input -> position = input.filter { it.isDigit() } },
                keyboardType = KeyboardType.Number,
            )
            CouiDialogTextField(
                label = stringResource(R.string.prompt),
                value = prompt,
                onValueChange = { prompt = it },
            )
        },
    )
}

/** 分享码导入：COUI 输入弹窗。 */
@Composable
private fun CouiImportSharedDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var content by remember { mutableStateOf("") }
    Dialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.h_keyframes_import_shared),
        confirmAction = CouiDialogAction(
            text = stringResource(R.string.confirm),
            onClick = { onConfirm(content) },
            style = CouiDialogActionStyle.Primary,
        ),
        dismissAction = CouiDialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
        content = {
            CouiDialogTextField(
                label = stringResource(R.string.h_keyframes_import_shared_hint),
                value = content,
                onValueChange = { content = it },
            )
        },
    )
}

/** 弹窗内单行输入：COUI 没有公开 TextField，用 Foundation BasicTextField + 主题色下划线。 */
@Composable
private fun CouiDialogTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space6)) {
        Text(
            text = label,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = CouiTheme.colorScheme.onSurface, fontSize = 16.sp),
            cursorBrush = SolidColor(CouiTheme.colorScheme.accent),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = CouiDimens.Space6)
                .height(1.dp)
                .background(CouiTheme.colorScheme.outlineVariant),
        )
    }
}
