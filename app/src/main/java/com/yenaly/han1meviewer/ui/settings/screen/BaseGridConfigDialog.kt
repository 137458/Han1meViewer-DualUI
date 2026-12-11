package com.yenaly.han1meviewer.ui.settings.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.dialog.DialogAction
import com.yenaly.han1meviewer.ui.component.dialog.DialogBody
import com.yenaly.han1meviewer.ui.component.dialog.SkinDialogFrame
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.settings.model.GridRangeOption
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale

/** 栅格配置的合法取值下界，与两个具体配置的校验区间一致。 */
internal const val GRID_MIN_VALUE = 1f

/** 栅格配置的合法取值上界，与 SearchGridColumnsConfig / HorizontalCardCountConfig 的 1..12 一致。 */
internal const val GRID_MAX_VALUE = 12f

/**
 * 「减 / 加」按钮的步进计算：结果必须夹在合法区间内，
 * 否则连点「加」可以越过上限、落到确认按钮拦不住的值（T-e-38）。
 */
internal fun stepGridValue(
    current: Float,
    step: Float,
    isIncrement: Boolean,
    minValue: Float = GRID_MIN_VALUE,
    maxValue: Float = GRID_MAX_VALUE,
): Float {
    val stepped = if (isIncrement) current + step else current - step
    return stepped.coerceIn(minValue, maxValue)
}

/**
 * 栅格配置弹窗骨架：说明卡片 + 若干「减 / 数值 / 加」行。
 *
 * 弹窗实现按皮肤分派（HyperOS 走 Miuix，ColorOS 走 COUI），对话框自负窗口，不依赖 Scaffold 宿主。
 */
@Composable
fun BaseGridConfigDialog(
    title: String,
    hintText: String,
    widthHintText: String,
    bucketHintText: String,
    options: List<GridRangeOption>,
    isDecimal: Boolean,
    canConfirm: Boolean,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onConfirm: () -> Unit,
) {
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    SkinDialogFrame(
        visible = true,
        title = title,
        onDismissRequest = onDismiss,
        content = {
            DialogBody(windowHeightPx) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        color = MiuixTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = hintText,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            Text(
                                text = widthHintText,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            Text(
                                text = bucketHintText,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.primary
                            )
                        }
                    }

                    options.forEach { option ->
                        GridConfigInputRow(
                            option = option,
                            isDecimal = isDecimal,
                            minValue = GRID_MIN_VALUE,
                            maxValue = GRID_MAX_VALUE,
                        )
                    }
                }
            }
        },
        actions = listOf(
            DialogAction(text = stringResource(R.string.reset), onClick = onReset),
            DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
            DialogAction(
                text = stringResource(R.string.confirm),
                onClick = onConfirm,
                enabled = canConfirm,
                primary = true,
            ),
        ),
        windowHeightPx = windowHeightPx,
    )
}

@Composable
private fun GridConfigInputRow(
    option: GridRangeOption,
    isDecimal: Boolean,
    minValue: Float,
    maxValue: Float,
) {
    val containerColor = if (option.isHighlighted) {
        MiuixTheme.colorScheme.surfaceContainerHigh
    } else {
        MiuixTheme.colorScheme.surfaceContainer
    }

    val borderStroke = if (option.isHighlighted) {
        BorderStroke(1.5.dp, MiuixTheme.colorScheme.primary.copy(alpha = 0.7f))
    } else {
        null
    }

    val step = if (isDecimal) 0.1f else 1.0f
    val convertAndStep = { isIncrement: Boolean ->
        val currentValue = option.value.toFloatOrNull() ?: minValue
        val finalValue = stepGridValue(currentValue, step, isIncrement, minValue, maxValue)

        val textValue = if (isDecimal) {
            String.format(Locale.US, "%.1f", finalValue)
        } else {
            finalValue.toInt().toString()
        }
        option.onValueChange(textValue)
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = borderStroke,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(
                            if (option.isHighlighted) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.dividerLine
                            }
                        )
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.label,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = if (option.isHighlighted) FontWeight.Bold else FontWeight.Normal,
                        color = if (option.isHighlighted) {
                            MiuixTheme.colorScheme.primary
                        } else {
                            MiuixTheme.colorScheme.onSurface
                        },
                    )

                    if (option.highlightLabels.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            option.highlightLabels.forEach { text ->
                                Surface(
                                    color = MiuixTheme.colorScheme.primaryContainer,
                                    contentColor = MiuixTheme.colorScheme.onPrimaryContainer,
                                    shape = RoundedCornerShape(4.dp),
                                ) {
                                    Text(
                                        text = text,
                                        style = MiuixTheme.textStyles.footnote2,
                                        modifier = Modifier.padding(
                                            horizontal = 6.dp,
                                            vertical = 2.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp) // 控件之间的间距
                ) {
                    HanimeIconButton(
                        onClick = { convertAndStep(false) },
                        modifier = Modifier.size(48.dp),
                        minWidth = 48.dp,
                        minHeight = 48.dp,
                        backgroundColor = MiuixTheme.colorScheme.surfaceVariant,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.decrease),
                            tint = MiuixTheme.colorScheme.onSurfaceSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    val optionState = rememberSyncedTextFieldState(option.value) { input ->
                        option.onValueChange(input)
                    }
                    BasicTextField(
                        state = optionState,
                        inputTransformation = InputTransformation {
                            val current = asCharSequence().toString()
                            val isValid = if (isDecimal) {
                                current.isEmpty() || current.matches(Regex("^\\d*(\\.\\d*)?$"))
                            } else {
                                current.isEmpty() || current.all(Char::isDigit)
                            }
                            if (!isValid) {
                                revertAllChanges()
                            }
                        },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        textStyle = MiuixTheme.textStyles.body2.copy(
                            textAlign = TextAlign.Center,
                            color = MiuixTheme.colorScheme.onSurface
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number
                        ),
                        decorator = { innerTextField ->
                            Box(
                                // 40dp 装不下两位数，数值会被裁切（T-e-38）
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(32.dp)
                                    .border(
                                        width = 1.dp,
                                        color = if (option.isError) {
                                            MiuixTheme.colorScheme.error
                                        } else {
                                            MiuixTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                innerTextField()
                            }
                        }
                    )

                    HanimeIconButton(
                        onClick = { convertAndStep(true) },
                        modifier = Modifier.size(48.dp),
                        minWidth = 48.dp,
                        minHeight = 48.dp,
                        backgroundColor = MiuixTheme.colorScheme.primaryContainer,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.increase),
                            tint = MiuixTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun BaseGridConfigDialogPreview() {
    ComponentPreview {
        BaseGridConfigDialog(
            title = "标题",
            hintText = "Hint",
            widthHintText = "100px",
            bucketHintText = "200",
            options = listOf(
                GridRangeOption(
                    label = "300px",
                    value = "2",
                    onValueChange = { },
                    isError = false,
                    isHighlighted = false,
                    highlightLabels = listOf("hints")
                ),
                GridRangeOption(
                    label = "100px",
                    value = "2",
                    onValueChange = { },
                    isError = true,
                    isHighlighted = true,
                    highlightLabels = listOf("hints")
                )
            ),
            isDecimal = true,
            canConfirm = true,
            onDismiss = {},
            onReset = {},
            onConfirm = {}
        )
    }
}
