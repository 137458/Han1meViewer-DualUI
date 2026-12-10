package com.yenaly.han1meviewer.ui.component.video

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 标签圆角，与原 RoundedCornerShape(10.dp) 一致。 */
private val SelectableTagCornerRadius = 10.dp

/**
 * 标签内边距：水平沿用原 padding 的 16dp，垂直取 14dp，
 * 让「14sp/20sp 文字 + 28dp 内边距」正好达到 48dp 无障碍触达下限。
 */
private val SelectableTagInsideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp)

/**
 * 可选中标签：选中态与未选中态的底色/文字色都带过渡动画。
 *
 * 载体为 Miuix [Card]（圆角、内边距、按压反馈与卡片族一致），选中态配色走
 * [MiuixTheme] 色板；标签文字用显式度量复刻原 Material 3 labelLarge（14/20/0.1sp/Medium）。
 * 选中态除配色外还写入 [semantics] 的 selected，读屏才会播报“已选中”。
 */
@Composable
fun SelectableTag(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) MiuixTheme.colorScheme.primaryContainer else MiuixTheme.colorScheme.surfaceContainerHighest,
        label = "backgroundColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (selected) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onSurfaceContainerHighest,
        label = "contentColor"
    )
    Card(
        modifier = modifier.semantics { this.selected = selected },
        cornerRadius = SelectableTagCornerRadius,
        insideMargin = SelectableTagInsideMargin,
        colors = CardDefaults.defaultColors(
            color = backgroundColor,
            contentColor = contentColor,
        ),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
        )
    }
}

@Preview
@Composable
private fun SelectableTagPreview() {
    ComponentPreview {
        Column {
            SelectableTag(
                text = "TAG1",
                selected = false,
                onClick = {}
            )
            SelectableTag(
                text = "TAG2",
                selected = true,
                onClick = {}
            )
        }

    }
}
