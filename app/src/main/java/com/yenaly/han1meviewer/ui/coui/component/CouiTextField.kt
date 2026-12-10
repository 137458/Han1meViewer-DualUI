package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

/**
 * COUI 风格的表单输入框。
 *
 * COUI-Kit 没有公开 TextField，这里按 COUI 材质用 Foundation `BasicTextField(state)` 拼装：
 * 单行为胶囊、多行为 12dp 圆角，容器底色 + 描边，光标取主题强调色。
 *
 * @param lineLimits 多行输入的行数约束；为 null 时按 [singleLine] 取单行或不限行。
 *   多行场景应传入带 `maxHeightInLines` 的 [TextFieldLineLimits.MultiLine]，否则输入越长容器越高。
 */
@Composable
fun CouiTextField(
    state: TextFieldState,
    placeholder: String?,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    outputTransformation: OutputTransformation? = null,
    lineLimits: TextFieldLineLimits? = null,
) {
    val scheme = CouiTheme.colorScheme
    val shape = remember(singleLine) {
        if (singleLine) CouiCapsuleShape else CouiShape(CouiDimens.Space12, 3f)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(scheme.container)
            .border(1.dp, scheme.outlineVariant, shape)
            .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space12),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (state.text.isEmpty() && placeholder != null) {
            Text(
                text = placeholder,
                kind = CouiTextKind.ItemSummary,
                color = scheme.onSurfaceVariant,
            )
        }
        BasicTextField(
            state = state,
            modifier = Modifier.fillMaxWidth().wrapContentHeight(),
            textStyle = CouiTheme.typography.body.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(scheme.accent),
            keyboardOptions = keyboardOptions,
            lineLimits = lineLimits
                ?: if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
            outputTransformation = outputTransformation,
        )
    }
}

/**
 * 受控字符串版本：外部持有 String 状态时使用，内部维护 [TextFieldState] 并双向同步。
 */
@Composable
fun CouiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String?,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    outputTransformation: OutputTransformation? = null,
    lineLimits: TextFieldLineLimits? = null,
) {
    val state = rememberTextFieldState(initialText = value)
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .collect { text ->
                if (text != latestValue) {
                    latestOnValueChange(text)
                }
            }
    }
    CouiTextField(
        state = state,
        placeholder = placeholder,
        modifier = modifier,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        outputTransformation = outputTransformation,
        lineLimits = lineLimits,
    )
}
