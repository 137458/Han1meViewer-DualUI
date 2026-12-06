package com.yenaly.han1meviewer.ui.settings.screen

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.dialog.DialogAction
import com.yenaly.han1meviewer.ui.component.dialog.DialogActions
import com.yenaly.han1meviewer.ui.component.dialog.DialogBody
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import com.yenaly.han1meviewer.ui.theme.colorScheme
import com.yenaly.han1meviewer.ui.theme.dynamicColorScheme
import com.yenaly.han1meviewer.util.ui.ThemeUtils
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/** 每行放几个预设色板（自适应栅格在 [DialogBody] 的滚动容器里无法测量，改用定宽行）。 */
private const val PRESET_COLUMNS = 4

/**
 * 预设配色选择弹窗。
 *
 * 使用四色圆盘预览每套配色，点击即可应用。
 *
 * 基于 Miuix [WindowDialog]，对话框自负窗口，不依赖 Miuix Scaffold 宿主。
 */
@Composable
fun ThemeColorPresetDialog(
    presets: List<ThemeColorPreset>,
    selectedKey: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    visible: Boolean = true,
) {
    if (!visible) return

    val context = LocalContext.current
    val darkTheme = remember(context) { ThemeUtils.isDarkTheme(context) }
    // “跟随系统”预览必须基于系统动态取色，而不是当前已选主题。
    val systemPreviewScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicColorScheme(darkTheme)
    } else {
        ThemeColorPreset.DEFAULT.colorScheme(darkTheme)
    }
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    WindowDialog(
        show = true,
        title = stringResource(R.string.theme_color_preset_title),
        summary = stringResource(R.string.theme_color_preset_subtitle),
        onDismissRequest = onDismiss,
    ) {
        DialogBody(windowHeightPx) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                presets.chunked(PRESET_COLUMNS).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowPresets.forEach { preset ->
                            val previewScheme = if (preset == ThemeColorPreset.SYSTEM) {
                                systemPreviewScheme
                            } else {
                                preset.colorScheme(darkTheme)
                            }
                            ThemePresetItem(
                                preset = preset,
                                selected = preset.key == selectedKey,
                                previewColors = listOf(
                                    previewScheme.primaryContainer,
                                    previewScheme.secondaryContainer,
                                    previewScheme.tertiaryContainer,
                                    previewScheme.primary,
                                ),
                                onClick = { onSelect(preset.key) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        // 末行不足列数时用空位占位，保持色板等宽
                        repeat(PRESET_COLUMNS - rowPresets.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        DialogActions(
            listOf(DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss)),
        )
    }
}

@Composable
private fun ThemePresetItem(
    preset: ThemeColorPreset,
    selected: Boolean,
    previewColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(72.dp),
            shape = shape,
            color = MiuixTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.outline.copy(alpha = 0.45f)
                },
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                ThemeColorPie(
                    colors = previewColors,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            }
        }
        Text(
            text = stringResource(preset.displayNameRes),
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ThemeColorPie(
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val segmentSize = Size(size.width, size.height)
        colors.forEachIndexed { index, color ->
            drawArc(
                color = color,
                startAngle = -90f + index * (360f / colors.size),
                sweepAngle = 360f / colors.size,
                useCenter = true,
                topLeft = Offset.Zero,
                size = segmentSize,
            )
        }
    }
}
