// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.messageinput.CouiMessageInputAction
import com.itos.coui.messageinput.MessageInputBar
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldStateWithSelection

/**
 * ColorOS 评论 / 回复输入条。
 *
 * API 34 起使用 COUI 官方 [MessageInputBar]（玻璃浮层 + 发送主操作）；API 31–33
 * 降级为同几何的实心胶囊输入框，回调与发送语义保持一致。
 *
 * 根节点自行消费 COUI 的 IME 占位（[rememberCouiImeInsets]），键盘弹出时整条输入栏上移到键盘之上；
 * 宿主页面不要再叠加 `imePadding`。
 */
@Composable
fun CouiCommentReplyBar(
    text: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    // 官方 MessageInputBar 内部管理焦点，没有 autoFocus 参数；把 FocusRequester 挂在
    // 输入条根节点上，进入组合后请求焦点并由 Compose 焦点搜索落到内部输入框，
    // 恢复与旧回复条一致的「弹出即输入」行为。降级分支复用同一套焦点逻辑。
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    // 键盘占位由输入条自己让出：调用方都把它直接贴在窗口底缘，宿主页面没有可挂
    // imePadding 的容器。COUI 的 IME 占位在窗口失焦时只允许减小，别的窗口的键盘
    // 不会把本页抬高；消费该 inset 同时把所在窗口切到 adjustResize（见 CouiImeInsets）。
    val imeInsets = rememberCouiImeInsets()
    val focusModifier = modifier
        .windowInsetsPadding(imeInsets)
        .focusRequester(focusRequester)
    if (Build.VERSION.SDK_INT >= CouiMaterialTier.FLOATING_MIN_SDK) {
        CouiFloatingReplyBar(
            text = text.text,
            onTextChange = { updated, selection -> onTextChange(TextFieldValue(updated, selection)) },
            placeholder = placeholder,
            onSend = onSend,
            modifier = focusModifier,
        )
    } else {
        CouiFlatReplyBar(
            value = text.text,
            onValueChange = { updated, selection -> onTextChange(TextFieldValue(updated, selection)) },
            placeholder = placeholder,
            onSend = onSend,
            modifier = focusModifier,
        )
    }
}

@RequiresApi(34)
@Composable
private fun CouiFloatingReplyBar(
    text: String,
    onTextChange: (String, TextRange) -> Unit,
    placeholder: String,
    onSend: () -> Unit,
    modifier: Modifier,
) {
    val state = rememberSyncedTextFieldStateWithSelection(text, onTextChange)
    // 输入条只在回复/写评论时出现。CouiFloatingRenderer 没有公开的释放 API（内部只持有
    // RenderEffect 与 RuntimeShader），实例随组合销毁由 GC 回收，这里不注册 DisposableEffect。
    val renderer = remember { CouiFloatingRenderer() }
    val sendIcon = rememberVectorPainter(CouiIcons.Filled.Send)
    val backdrop = rememberCouiBackdrop()
    Box(modifier.fillMaxWidth()) {
        // 输入条自身的玻璃材质需要同级采样源；页面其余正文由 CouiScaffold 提供，
        // 这里用页面底色作为输入条后方的最小采样面。
        Box(
            Modifier
                .matchParentSize()
                .couiBackdrop(backdrop)
                .background(CouiTheme.colorScheme.background),
        )
        MessageInputBar(
            modifier = Modifier.fillMaxWidth(),
            state = state,
            onSubmit = onSend,
            dark = CouiTheme.isDark,
            backdrop = backdrop,
            renderer = renderer,
            placeholder = placeholder,
            primaryAction = CouiMessageInputAction(
                icon = sendIcon,
                contentDescription = stringResource(R.string.submit),
                onClick = onSend,
            ),
            lineLimits = TextFieldLineLimits.MultiLine(
                minHeightInLines = 1,
                maxHeightInLines = 5,
            ),
        )
    }
}

/** API 31–33 的实心降级条。 */
@Composable
private fun CouiFlatReplyBar(
    value: String,
    onValueChange: (String, TextRange) -> Unit,
    placeholder: String,
    onSend: () -> Unit,
    modifier: Modifier,
) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    // 降级分支同样走选区回写：外部 TextFieldValue 的光标位置不能被每次按键重置。
    val state = rememberSyncedTextFieldStateWithSelection(value, onValueChange)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.background)
            .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CouiTextField(
            state = state,
            placeholder = placeholder,
            modifier = Modifier.weight(1f),
            singleLine = false,
            // 与 API 34 的 MessageInputBar 对齐：多行输入最多撑到 5 行，避免长文本把发送按钮挤出屏幕。
            lineLimits = TextFieldLineLimits.MultiLine(
                minHeightInLines = 1,
                maxHeightInLines = 5,
            ),
        )
        Spacer(Modifier.width(CouiDimens.Space8))
        Box(
            modifier = Modifier
                .size(CouiDimens.MinTouchTarget)
                .clip(CouiCapsuleShape)
                .couiButtonFeedback(CouiTheme.isDark, interaction)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onSend,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = rememberVectorPainter(CouiIcons.Filled.Send),
                contentDescription = stringResource(R.string.submit),
                modifier = Modifier.size(CouiDimens.Space24),
                colorFilter = ColorFilter.tint(scheme.accent),
            )
        }
    }
}
