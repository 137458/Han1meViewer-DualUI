package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.ReportReason
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldStateWithSelection
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.Surface as MiuixSurface
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults as MiuixTextFieldDefaults
import top.yukonga.miuix.kmp.material.EdgeStrokes
import top.yukonga.miuix.kmp.material.edgeStroke
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme


/**
 * 评论输入对话框。
 *
 * 用于输入评论内容的弹窗，包含输入框和确认/取消按钮。
 *
 * @param text 输入框当前文本状态
 * @param onTextChange 文本变化回调：回写的 [TextFieldValue] 携带输入框当前的光标选区，调用方可直接覆盖自身状态
 * @param onSend 发送回调
 * @param placeholder 输入框 hint
 * @param modifier 组件根节点修饰符：布局与手势修饰符（对齐、`clickable` 等）作用于整条输入栏容器；
 *   键盘避让已在根节点内部处理，调用方不要再叠加 `imePadding`。
 * @param isSubmitting 提交进行中：发送按钮置灰，避免重复提交
 *
 */

@Composable
internal fun CommentReplyBar(
    text: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isSubmitting: Boolean = false,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val replyState = rememberSyncedTextFieldStateWithSelection(text.text) { updated, selection ->
        onTextChange(TextFieldValue(updated, selection))
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    // 键盘占位放在根节点：输入栏贴在窗口底缘，弹出键盘时必须整条上移到键盘之上，
    // 否则输入框与发送按钮都会被遮挡。放在根节点而不是调用方，是为了让三个调用点
    // （评论页、子评论面板、预览页）都无需各写一次。

    // miuix-material 的 EdgeStroke 试水（T-F-09）：只接在这条自带圆角形状的输入条上。
    // edgeStroke 沿 CornerBasedShape 的轮廓绘制（矩形/南瓜形轮廓会被直接跳过），
    // 库内部已用 isRuntimeShaderSupported() 自门控，这里再显式判一次：
    // API 31–32 连 Modifier 节点都不建，不产生任何绘制开销。
    val surfaceShape = RoundedCornerShape(currentSkinShapes().dialogCorner)
    val edgeStrokeModifier = if (isRuntimeShaderSupported()) {
        Modifier.edgeStroke(shape = surfaceShape, stroke = EdgeStrokes.SmallLight)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .imePadding()
            .background(MiuixTheme.colorScheme.surfaceVariant)
            .padding(8.dp)
    ) {
        MiuixSurface(
            modifier = Modifier.fillMaxWidth().then(edgeStrokeModifier),
            shape = surfaceShape,
            color = MiuixTheme.colorScheme.surface,
            contentColor = MiuixTheme.colorScheme.onSurface,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Miuix 的 TextField 没有 placeholder 插槽，用 label + useLabelAsPlaceholder
                // 让 hint 以「框内占位」的形式出现（与 TextInputDialog 保持同一写法）。
                MiuixTextField(
                    state = replyState,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .padding(start = 14.dp),
                    insideMargin = DpSize(16.dp, 16.dp),
                    colors = MiuixTextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.surface,
                        labelColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        borderColor = MiuixTheme.colorScheme.surface,
                    ),
                    cornerRadius = currentSkinShapes().dialogCorner,
                    label = placeholder,
                    useLabelAsPlaceholder = true,
                    textStyle = HanimeTypeScale.BodyLarge,
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 5),
                    cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                    // 键盘右下角改为「发送」并直接触发发送，否则只能先收起键盘再点按钮（T-g-08）
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    onKeyboardAction = KeyboardActionHandler { onSend() },
                )
                HanimeIconButton(
                    onClick = onSend,
                    enabled = !isSubmitting,
                    modifier = Modifier.size(48.dp),
                ) {
                    MiuixIcon(
                        painter = painterResource(R.drawable.ic_baseline_send_24),
                        contentDescription = stringResource(R.string.submit),
                        tint = MiuixTheme.colorScheme.primary,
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
 * 弹窗实现按皮肤分派（HyperOS 走 Miuix，ColorOS 走 COUI），对话框自负窗口，不依赖 Scaffold 宿主。
 */
@Composable
internal fun CommentReportDialog(
    reportReasons: List<ReportReason>,
    selectedReasonIndex: Int,
    onSelectReason: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    SkinDialogFrame(
        visible = true,
        title = stringResource(R.string.whats_wrong_with_him),
        onDismissRequest = onDismiss,
        content = {
            DialogBody(windowHeightPx = windowHeightPx) {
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
                                MiuixIcon(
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
            }
        },
        actions = listOf(
            DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
            DialogAction(
                text = stringResource(R.string.submit),
                onClick = onConfirm,
                enabled = selectedReasonIndex >= 0,
                primary = true,
            ),
        ),
        windowHeightPx = windowHeightPx,
    )
}

@Preview
@Composable
private fun CommentReplyBarPreview() {
    ComponentPreview {
        CommentReplyBar(
            text = TextFieldValue("文本"),
            onTextChange = { },
            onSend = { },
            placeholder = "这是hint",
        )
    }
}
