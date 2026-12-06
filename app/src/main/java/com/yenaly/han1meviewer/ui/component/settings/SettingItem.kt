package com.yenaly.han1meviewer.ui.component.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置行卡片的左右外边距。
 *
 * 与 [SmallTitle] 默认的 28.dp 左右内边距对齐：12.dp（卡片外边距）+ 16.dp（行内边距）= 28.dp，
 * 因此分组标题与卡片内的行标题会在同一条竖线上。
 */
private val SettingRowHorizontalMargin = 12.dp

/** 设置行图标尺寸。 */
private val SettingIconSize = 22.dp

/** 设置行卡片圆角，与 Miuix CardDefaults.CornerRadius（16.dp）一致。 */
private val SettingRowCornerRadius = 16.dp

/**
 * 带猫爪图标的 M3 开关。
 *
 * 切换时猫爪会「撞墙摇晃」：先顺着拇指滑动的方向快速倾倒、撞上轨道边缘，
 * 再高弹性地来回晃几下回正。
 *
 * 保留 M3 实现的原因：Miuix 的 [top.yukonga.miuix.kmp.basic.Switch] 是固定轨道 + 固定拇指的
 * 组合，没有 thumbContent 插槽，无法承载猫爪拇指与倾倒动画。设置行已改用 Miuix 的
 * [SwitchPreference]，本组件仅服务于非设置行的 4 处调用点。
 */
@Composable
fun PawSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val pawRotation = remember { Animatable(0f) }
    // 首次组合时不播动画，只在用户切换时摇晃。
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(checked) {
        if (!settled) {
            settled = true
            return@LaunchedEffect
        }
        // 开启时拇指向右滑（撞右墙、顺时针倾倒），关闭时相反。
        val wall = if (checked) 50f else -50f
        // 第一段：快速冲向墙。
        pawRotation.animateTo(wall, tween(durationMillis = 70))
        // 第二段：低阻尼弹性摇晃着回正。
        pawRotation.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioHighBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedIconColor = MiuixTheme.colorScheme.primary,
        ),
        thumbContent = {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_paw_24),
                contentDescription = null,
                modifier = Modifier
                    .size(SwitchDefaults.IconSize)
                    .graphicsLayer { rotationZ = pawRotation.value },
            )
        },
    )
}

/**
 * 单行设置卡片。
 *
 * 调用方都是 flat 的 LazyColumn，每行各自占一个 item，行与行之间无法共享同一张卡片，
 * 因此卡片化按行落地：每行是一张左右各留 [SettingRowHorizontalMargin] 的圆角卡片，
 * 卡片自身不设内边距，由行组件（Miuix Preference / [BasicComponent]）提供 16.dp 内边距。
 */
@Composable
private fun SettingRowCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SettingRowHorizontalMargin),
        cornerRadius = SettingRowCornerRadius,
        insideMargin = PaddingValues(0.dp),
        content = content,
    )
}

/** 设置行的起始图标，颜色跟随 Miuix 主题。 */
@Composable
private fun SettingStartIcon(iconRes: Int, enabled: Boolean = true) {
    MiuixIcon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = if (enabled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.disabledPrimary,
        modifier = Modifier.size(SettingIconSize),
    )
}

/** 设置行末端的取值文字。 */
@Composable
private fun RowScope.SettingValueText(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body2,
        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun SettingSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    iconRes: Int? = null,
    enabled: Boolean = true,
) {
    val startAction: (@Composable () -> Unit)? = if (iconRes != null) {
        { SettingStartIcon(iconRes = iconRes, enabled = enabled) }
    } else {
        null
    }
    SettingRowCard(modifier) {
        SwitchPreference(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = title,
            summary = summary?.takeIf { it.isNotBlank() },
            startAction = startAction,
            enabled = enabled,
        )
    }
}

@Composable
fun SettingNavigationItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    valueText: String? = null,
    iconRes: Int? = null,
    enabled: Boolean = true,
) {
    val startAction: (@Composable () -> Unit)? = if (iconRes != null) {
        { SettingStartIcon(iconRes = iconRes, enabled = enabled) }
    } else {
        null
    }
    SettingRowCard(modifier) {
        ArrowPreference(
            title = title,
            summary = summary?.takeIf { it.isNotBlank() },
            startAction = startAction,
            endActions = {
                valueText?.takeIf { it.isNotBlank() }?.let { SettingValueText(it) }
            },
            onClick = onClick,
            enabled = enabled,
        )
    }
}

@Composable
fun SettingInfoItem(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    valueText: String? = null,
    iconRes: Int? = null,
) {
    val startAction: (@Composable () -> Unit)? = if (iconRes != null) {
        { SettingStartIcon(iconRes = iconRes) }
    } else {
        null
    }
    SettingRowCard(modifier) {
        BasicComponent(
            title = title,
            summary = summary?.takeIf { it.isNotBlank() },
            startAction = startAction,
            endActions = {
                valueText?.takeIf { it.isNotBlank() }?.let { SettingValueText(it) }
            },
        )
    }
}

@Composable
fun SettingSliderItem(
    title: String,
    value: Int,
    valueRange: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
    summary: String? = null,
    iconRes: Int? = null,
) {
    // Miuix 的 steps 语义与 M3 一致：端点之间的离散档位数。
    val totalSteps = if (step > 0) {
        ((valueRange.last - valueRange.first) / step) - 1
    } else {
        0
    }
    val startAction: (@Composable () -> Unit)? = if (iconRes != null) {
        { SettingStartIcon(iconRes = iconRes) }
    } else {
        null
    }
    SettingRowCard(modifier) {
        SliderPreference(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            title = title,
            summary = summary?.takeIf { it.isNotBlank() },
            startAction = startAction,
            valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
            steps = totalSteps.coerceAtLeast(0),
        )
    }
}

@Composable
fun SettingChoiceItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    iconRes: Int? = null,
) {
    val startAction: (@Composable () -> Unit)? = if (iconRes != null) {
        { SettingStartIcon(iconRes = iconRes) }
    } else {
        null
    }
    SettingRowCard(modifier) {
        RadioButtonPreference(
            title = title,
            selected = selected,
            onClick = onClick,
            summary = summary?.takeIf { it.isNotBlank() },
            startAction = startAction,
            radioButtonLocation = RadioButtonLocation.End,
        )
    }
}

@Composable
fun SettingsGroupTitle(title: String) {
    SmallTitle(
        text = title,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Preview(showBackground = true)
@Composable
private fun SettingSwitchItemPreview() {
    ComponentPreview {
        SettingSwitchItem(
            title = "启用动态取色",
            summary = "Android 12 及以上可使用系统取色",
            checked = true,
            onCheckedChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingNavigationItemPreview() {
    ComponentPreview {
        SettingNavigationItem(
            title = "播放器内核",
            summary = "当前使用 ExoPlayer",
            valueText = "ExoPlayer",
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingInfoItemPreview() {
    ComponentPreview {
        SettingInfoItem(
            title = "当前版本",
            summary = "Han1meViewer",
            valueText = "v1.0.0",
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingSliderItemPreview() {
    ComponentPreview {
        SettingSliderItem(
            title = "检查更新跳出视窗间隔天数",
            summary = "7天\n最近还没跳出过更新视窗哦",
            value = 7,
            valueRange = 0..30,
            onValueChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingChoiceItemPreview() {
    ComponentPreview {
        SettingChoiceItem(
            title = "跟随系统",
            selected = true,
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsGroupTitlePreview() {
    ComponentPreview {
        SettingsGroupTitle(
            title = "系统"
        )
    }
}
