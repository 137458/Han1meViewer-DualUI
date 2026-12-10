package com.yenaly.han1meviewer.ui.video.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.KeyboardType
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputField
import com.yenaly.han1meviewer.ui.player.PlayerUtils

/** 取消订阅某位画师的确认对话框。 */
@Composable
internal fun UnsubscribeArtistConfirmDialog(
    activity: MainActivity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        visible = true,
        title = activity.getString(R.string.unsubscribe_artist),
        message = activity.getString(R.string.sure_to_unsubscribe),
        confirmText = activity.getString(R.string.sure),
        dismissText = activity.getString(R.string.no),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/** 修改 H 关键帧（时间点 / 提示词）的对话框。 */
@Composable
internal fun EditHKeyframeDialog(
    activity: MainActivity,
    keyframe: HKeyframeEntity.Keyframe,
    onConfirm: (position: Long, prompt: String) -> Unit,
    onDismiss: () -> Unit,
) {
    TextInputDialog(
        visible = true,
        title = activity.getString(R.string.modify_h_keyframe),
        fields = listOf(
            TextInputField(
                label = activity.getString(R.string.position_ms),
                initialValue = keyframe.position.toString(),
                keyboardType = KeyboardType.Number,
                inputFilter = { it.isDigit() },
                // 超长数字会让 toLongOrNull() 返回 null：就地说明原因，别让用户以为改成功（T-g-12）
                errorText = { value ->
                    if (value.toLongOrNull() == null) {
                        activity.getString(R.string.component_audit_invalid_position)
                    } else {
                        null
                    }
                },
            ),
            TextInputField(
                label = activity.getString(R.string.prompt),
                initialValue = keyframe.prompt.orEmpty(),
            ),
        ),
        confirmText = activity.getString(R.string.confirm),
        dismissText = activity.getString(R.string.cancel),
        // 位置非法时禁用「确认」，配合输入框下方的错误提示；不再静默回退旧值（T-g-12）
        confirmEnabled = { values ->
            values.getOrNull(0)?.toLongOrNull() != null
        },
        onConfirm = { values ->
            val pos = values.getOrNull(0)?.toLongOrNull() ?: return@TextInputDialog
            val prompt = values.getOrElse(1) { keyframe.prompt.orEmpty() }
            onConfirm(pos, prompt)
        },
        onDismiss = onDismiss,
    )
}

/** 删除 H 关键帧的确认对话框。 */
@Composable
internal fun DeleteHKeyframeDialog(
    activity: MainActivity,
    keyframe: HKeyframeEntity.Keyframe,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        visible = true,
        title = activity.getString(R.string.sure_to_delete),
        message = PlayerUtils
            .stringForTime(keyframe.position),
        confirmText = activity.getString(R.string.confirm),
        dismissText = activity.getString(R.string.cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/** 新增 H 关键帧的确认对话框。 */
@Composable
internal fun AddHKeyframeDialog(
    activity: MainActivity,
    positionMs: Long,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        visible = true,
        title = activity.getString(R.string.add_to_h_keyframe),
        message = buildString {
            appendLine(activity.getString(R.string.sure_to_add_to_h_keyframe))
            append(activity.getString(R.string.current_position_d_ms, positionMs))
        },
        confirmText = activity.getString(R.string.confirm),
        dismissText = activity.getString(R.string.cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
