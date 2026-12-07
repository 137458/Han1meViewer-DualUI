package com.yenaly.han1meviewer.ui.component.text

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/**
 * 把外部以 `String` 持有的输入值与 Miuix `TextField(state)` 双向同步。
 *
 * 用于替代已弃用的 `TextField(value, onValueChange)` 重载：调用方继续持有字符串状态
 * （如 `rememberSaveable`），内部通过 [TextFieldState] 驱动输入，避免 IME 同步问题。
 * 外部改写 [value]（例如清空、过滤换行）时，会把文本回写到状态并把光标移到末尾。
 */
@Composable
fun rememberSyncedTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(initialText = value)
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != currentValue) {
                currentOnValueChange(text)
            }
        }
    }
    return state
}

/** 密码掩码：逐字替换为圆点，长度不变，不会破坏光标偏移映射。 */
val PasswordOutputMask = OutputTransformation {
    for (index in 0 until length) {
        replace(index, index + 1, "•")
    }
}
