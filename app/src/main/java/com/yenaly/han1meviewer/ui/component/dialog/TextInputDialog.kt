package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.text.PasswordOutputMask
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 文本输入对话框的一个字段。
 *
 * @param label 输入框标签，可为空（此时通常配合 [placeholder]）
 * @param placeholder 为空时的占位提示
 * @param readOnly 只读展示，例如不可修改的视频代码
 * @param isPassword 密码输入：遮罩显示并切换到密码键盘
 * @param minLines 大于 1 时多行输入
 * @param maxChars 最大字数，设置后输入框下方显示 `n/max` 计数
 * @param inputFilter 输入过滤，例如只允许数字 `{ it.isDigit() }`
 * @param errorText 输入校验：返回非空文案时在输入框下方以错误色渲染，用于解释「确认」为何不可点
 */
data class TextInputField(
    val label: String? = null,
    val initialValue: String = "",
    val keyboardType: KeyboardType = KeyboardType.Text,
    val placeholder: String? = null,
    val readOnly: Boolean = false,
    val isPassword: Boolean = false,
    val minLines: Int = 1,
    val maxChars: Int? = null,
    val inputFilter: ((Char) -> Boolean)? = null,
    val errorText: ((String) -> String?)? = null,
)

/**
 * 把 [TextInputField.inputFilter] 与 [TextInputField.maxChars] 转成 Miuix/Compose 的输入变换：
 * 先剔除非法字符，再截断到最大字数。
 */
private fun inputTransformationOf(field: TextInputField): InputTransformation {
    val filter = field.inputFilter
    val maxChars = field.maxChars
    return InputTransformation {
        if (filter != null) {
            val current = asCharSequence()
            val filtered = current.filter(filter)
            if (filtered.length != current.length) {
                replace(0, length, filtered)
                placeCursorAfterCharAt(length.coerceAtLeast(0))
            }
        }
        if (maxChars != null && length > maxChars) {
            replace(maxChars, length, "")
            placeCursorAfterCharAt(maxChars)
        }
    }
}

/**
 * 多字段文本输入对话框。字段过多时正文在 [DialogBody] 内滚动。
 *
 * 基于 Miuix [WindowDialog] 与 [TextField]，对话框自负窗口，不依赖 Miuix Scaffold 宿主。
 *
 * @param enabled 为 false 时禁用所有输入框和按钮，例如提交中
 * @param confirmEnabled 根据当前输入决定确认按钮是否可用
 */
@Composable
fun TextInputDialog(
    visible: Boolean,
    title: String,
    fields: List<TextInputField>,
    confirmText: String,
    dismissText: String,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    enabled: Boolean = true,
    confirmEnabled: (List<String>) -> Boolean = { true },
) {
    // 不做可见性提前退出：保持组合，库才能播放退场动画，关闭后再打开时
    // 输入内容也不会被重置（T-c-12）。
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    // 字段里的 lambda 影响 data class 相等性，用初始值作 key
    val states = remember(fields.map { it.initialValue }) {
        fields.map { field -> TextFieldState(initialText = field.initialValue) }
    }

    WindowDialog(
        show = visible,
        title = title,
        onDismissRequest = onDismiss,
    ) {
        DialogBody(windowHeightPx) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                fields.forEachIndexed { index, field ->
                    val state = states[index]
                    // label 与 placeholder 同时存在时，label 作为字段小标题放在输入框上方，
                    // placeholder 用 Miuix 的 useLabelAsPlaceholder 渲染在框内
                    val labelAbove = field.label != null && field.placeholder != null
                    if (labelAbove) {
                        Text(
                            text = field.label.orEmpty(),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextField(
                            state = state,
                            modifier = Modifier.fillMaxWidth(),
                            label = when {
                                labelAbove -> field.placeholder.orEmpty()
                                field.label != null -> field.label
                                else -> field.placeholder.orEmpty()
                            },
                            useLabelAsPlaceholder = field.label == null,
                            enabled = enabled,
                            readOnly = field.readOnly,
                            inputTransformation = remember(field.inputFilter, field.maxChars) {
                                inputTransformationOf(field)
                            },
                            outputTransformation = if (field.isPassword) PasswordOutputMask else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (field.isPassword) KeyboardType.Password else field.keyboardType,
                            ),
                            lineLimits = if (field.minLines > 1) {
                                TextFieldLineLimits.MultiLine(minHeightInLines = field.minLines)
                            } else {
                                TextFieldLineLimits.SingleLine
                            },
                        )
                        TextFieldFooter(field = field, state = state)
                    }
                }
            }
        }
        TextInputDialogActions(
            states = states,
            confirmText = confirmText,
            dismissText = dismissText,
            enabled = enabled,
            confirmEnabled = confirmEnabled,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
    }
}

/**
 * 字段下方的校验提示与字数统计。
 *
 * 文本只在这里读取：输入时只有这块文本随文本失效重组，输入框与对话框正文不参与。
 */
@Composable
private fun TextFieldFooter(field: TextInputField, state: TextFieldState) {
    val text by remember(state) { derivedStateOf { state.text.toString() } }
    // 只禁用「确认」按钮而不解释原因，用户不知道改哪里（T-g-12）
    val errorMessage = field.errorText?.invoke(text)
    if (!errorMessage.isNullOrBlank()) {
        Text(
            text = errorMessage,
            modifier = Modifier.fillMaxWidth(),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.error,
        )
    }
    field.maxChars?.let { max ->
        Text(
            text = "${text.length}/$max",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
        )
    }
}

/**
 * 对话框按钮区。
 *
 * 字段值只在这里读取：输入时只有按钮区随文本失效重组（「确认」是否可点取决于文本），
 * 对话框正文与各输入框不参与。
 */
@Composable
private fun TextInputDialogActions(
    states: List<TextFieldState>,
    confirmText: String,
    dismissText: String,
    enabled: Boolean,
    confirmEnabled: (List<String>) -> Boolean,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val values by remember(states) { derivedStateOf { states.map { it.text.toString() } } }
    DialogActions(
        listOf(
            DialogAction(
                text = dismissText,
                onClick = onDismiss,
                enabled = enabled,
            ),
            DialogAction(
                text = confirmText,
                onClick = { onConfirm(states.map { it.text.toString() }) },
                enabled = enabled && confirmEnabled(values),
                primary = true,
            ),
        ),
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun TextInputDialogPreview() {
    ComponentPreview {
        TextInputDialog(
            visible = true,
            title = "创建新清单",
            fields = listOf(
                TextInputField(label = "标题"),
                TextInputField(label = "介绍", minLines = 3, maxChars = 200, placeholder = "写点什么"),
                TextInputField(label = "密码", isPassword = true),
                TextInputField(label = "位置", keyboardType = KeyboardType.Number, inputFilter = { it.isDigit() }),
            ),
            confirmText = "确认",
            dismissText = "取消",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
