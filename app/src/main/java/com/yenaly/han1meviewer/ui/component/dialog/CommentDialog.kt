package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.ReportReason
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog


/**
 * 评论输入对话框。
 *
 * 用于输入评论内容的弹窗，包含输入框和确认/取消按钮。
 *
 * @param text 输入框当前文本状态
 * @param onTextChange 文本变化回调
 * @param onSend 发送回调
 * @param placeholder 输入框 hint
 * @param modifier 修饰器
 *
 */

@Composable
internal fun CommentReplyBar(
    text: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(8.dp)
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = { Text(placeholder) },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .padding(start = 14.dp),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    minLines = 1,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                )
                IconButton(
                    onClick = onSend,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_send_24),
                        contentDescription = stringResource(R.string.submit),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

/**
 * 举报理由选择对话框：单选列表 + 「提交」/「取消」。未选中任何理由时提交不可点。
 *
 * 基于 Miuix [WindowDialog]，对话框自负窗口，不依赖 Miuix Scaffold 宿主。
 */
@Composable
internal fun CommentReportDialog(
    reportReasons: List<ReportReason>,
    selectedReasonIndex: Int,
    onSelectReason: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    WindowDialog(
        show = true,
        title = stringResource(R.string.whats_wrong_with_him),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            reportReasons.forEachIndexed { index, reason ->
                val isSelected = selectedReasonIndex == index
                // 选项卡片用 Miuix Card 以与 HyperOS 对话框统一，选中态只换配色与图标
                MiuixCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { selected = isSelected },
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = MiuixCardDefaults.defaultColors(
                        color = if (isSelected) {
                            MiuixTheme.colorScheme.secondaryContainer
                        } else {
                            MiuixTheme.colorScheme.surfaceContainer
                        },
                        contentColor = if (isSelected) {
                            MiuixTheme.colorScheme.onSecondaryContainer
                        } else {
                            MiuixTheme.colorScheme.onSurfaceContainer
                        },
                    ),
                    onClick = { onSelectReason(index) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isSelected) {
                                    R.drawable.ic_baseline_check_circle_24
                                } else {
                                    R.drawable.baseline_remove_circle_24
                                }
                            ),
                            contentDescription = null,
                            tint = if (isSelected) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceSecondary
                            },
                        )
                        MiuixText(text = reason.value)
                    }
                }
            }
        }
        DialogActions(
            listOf(
                DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
                DialogAction(
                    text = stringResource(R.string.submit),
                    onClick = onConfirm,
                    enabled = selectedReasonIndex >= 0,
                    primary = true,
                ),
            ),
        )
    }
}

@Preview
@Composable
fun CommentReplyBarPreview() {
    CommentReplyBar(
        text = TextFieldValue("文本"),
        onTextChange = { },
        onSend = { },
        placeholder = "这是hint",
        modifier = Modifier
    )
}
