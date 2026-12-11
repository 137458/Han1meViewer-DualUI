package com.yenaly.han1meviewer.ui.component.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.theme.HanimeSpring
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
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

/** 猫爪开关的轨道与拇指尺寸，与 M3 Switch 的默认几何一致。 */
private val PawSwitchWidth = 52.dp
private val PawSwitchHeight = 32.dp
private val PawSwitchMinTouchTarget = 48.dp
private val PawSwitchThumbSize = 20.dp
private val PawSwitchInset = 6.dp
private val PawSwitchThumbTravel = PawSwitchWidth - PawSwitchThumbSize - PawSwitchInset * 2
private val PawSwitchIconSize = 16.dp

/** 禁用态透明度，与 M3 Switch 的禁用视觉一致。 */
private const val DisabledAlpha = 0.38f

/**
 * 猫爪撞墙的第一段时长：极短促的冲击，慢于此值就只剩「漂移」而没有「撞」。
 *
 * 只有本组件用到，因此留作私有常量；跨组件复用的弹簧规格见 [HanimeSpring]。
 */
private const val PawSwitchImpactMillis = 70

/** 按压态透明度：按下时轨道与拇指整体变淡，作为没有 indication 时的按压反馈。 */
private const val PawSwitchPressedAlpha = 0.7f

/** 设置行卡片圆角，与 Miuix CardDefaults.CornerRadius（16.dp）一致。 */
private val SettingRowCornerRadius = 16.dp

/**
 * 带猫爪图标的开关。
 *
 * 切换时猫爪会「撞墙摇晃」：先顺着拇指滑动的方向快速倾倒、撞上轨道边缘，
 * 再高弹性地来回晃几下回正。
 *
 * Miuix 的 [top.yukonga.miuix.kmp.basic.Switch] 是固定轨道 + 固定拇指的组合，没有拇指插槽，
 * 承载不了猫爪拇指与倾倒动画，因此这里用 foundation 的基础件按同一套几何尺寸自绘：
 * 52×32dp 轨道 + 20dp 拇指，语义（Role.Switch + toggleable）与 Miuix Switch 一致。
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
        pawRotation.animateTo(wall, tween(durationMillis = PawSwitchImpactMillis))
        // 第二段：低阻尼弹性摇晃着回正。
        pawRotation.animateTo(targetValue = 0f, animationSpec = HanimeSpring.BouncyReturn)
    }
    // 补间值只在绘制阶段读取（见下方的 graphicsLayer / drawBehind），切换过程中不触发重组
    val trackColor = animateColorAsState(
        if (checked) MiuixTheme.colorScheme.primary
        else MiuixTheme.colorScheme.surfaceContainerHighest,
        label = "pawSwitchTrack",
    )
    val thumbColor = animateColorAsState(
        if (checked) MiuixTheme.colorScheme.onPrimary
        else MiuixTheme.colorScheme.outline,
        label = "pawSwitchThumb",
    )
    val thumbOffset = animateDpAsState(
        targetValue = if (checked) PawSwitchThumbTravel else 0.dp,
        label = "pawSwitchThumbOffset",
    )
    val interactionSource = remember { MutableInteractionSource() }
    // 按压反馈自己画：Miuix indication 是整块 alpha 遮罩，叠在 52×32dp 轨道上会把猫爪拇指一起盖住；
    // 改为按 isPressed 调轨道透明度，按下瞬间即可见（T-c-16 / T-g-06）。
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressAlpha = animateFloatAsState(
        targetValue = if (isPressed) PawSwitchPressedAlpha else 1f,
        label = "pawSwitchPressAlpha",
    )
    // 外层容器承载 48dp 最小点击热区与禁用态透明度；视觉轨道与拇指包裹在内部保持 52×32dp。
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = PawSwitchWidth, minHeight = PawSwitchMinTouchTarget)
            .alpha(if (enabled) 1f else DisabledAlpha)
            .toggleable(
                value = checked,
                enabled = enabled && onCheckedChange != null,
                role = Role.Switch,
                interactionSource = interactionSource,
                // 按压反馈由上面的 pressAlpha 提供，这里不再叠加 indication 遮罩
                indication = null,
                onValueChange = { onCheckedChange?.invoke(it) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = PawSwitchWidth, height = PawSwitchHeight)
                .clip(CircleShape)
                // 轨道与拇指整体一起变淡：alpha 作用于这一层（与 .alpha() 同为绘制层，含轨道底色）
                .graphicsLayer { alpha = pressAlpha.value }
                .drawBehind { drawRect(trackColor.value) }
                .padding(
                    horizontal = PawSwitchInset,
                    vertical = (PawSwitchHeight - PawSwitchThumbSize) / 2,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(PawSwitchThumbSize)
                    .graphicsLayer { translationX = thumbOffset.value.toPx() }
                    .clip(CircleShape)
                    .drawBehind { drawRect(thumbColor.value) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_paw_24),
                    contentDescription = null,
                    tint = if (checked) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surface,
                    modifier = Modifier
                        .size(PawSwitchIconSize)
                        .graphicsLayer { rotationZ = pawRotation.value },
                )
            }
        }
    }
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
    Icon(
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
    // 与 SettingSwitchItem / SettingNavigationItem / SettingSliderItem 的参数表对齐（T-e-43）
    enabled: Boolean = true,
) {
    val startAction: (@Composable () -> Unit)? = if (iconRes != null) {
        { SettingStartIcon(iconRes = iconRes, enabled = enabled) }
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
            enabled = enabled,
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
    summaryForValue: ((Int) -> String)? = null,
    iconRes: Int? = null,
    // 依赖前置开关的滑块在开关关闭时应置灰（T-e-29）
    enabled: Boolean = true,
) {
    // Miuix 的 steps 语义与 M3 一致：端点之间的离散档位数。
    val totalSteps = if (step > 0) {
        ((valueRange.last - valueRange.first) / step) - 1
    } else {
        0
    }
    val safeStep = step.coerceAtLeast(1)
    val clampedValue = value.coerceIn(valueRange.first, valueRange.last)
    // 拖动期只在内存维护草稿值，抬手后再回调 onValueChange 落盘（T-e-57）
    var draftValue by remember(clampedValue) { mutableIntStateOf(clampedValue) }
    var hasPendingCommit by remember(clampedValue) { mutableStateOf(false) }
    val resolvedSummary = (summaryForValue?.invoke(draftValue) ?: summary)?.takeIf { it.isNotBlank() }

    val startAction: (@Composable () -> Unit)? = if (iconRes != null) {
        { SettingStartIcon(iconRes = iconRes, enabled = enabled) }
    } else {
        null
    }
    SettingRowCard(modifier) {
        SliderPreference(
            value = draftValue.toFloat(),
            onValueChange = { raw ->
                val snapped = ((raw / safeStep).roundToInt() * safeStep)
                    .coerceIn(valueRange.first, valueRange.last)
                draftValue = snapped
                hasPendingCommit = true
            },
            onValueChangeFinished = {
                if (hasPendingCommit) {
                    hasPendingCommit = false
                    if (draftValue != clampedValue) {
                        onValueChange(draftValue)
                    }
                }
            },
            title = title,
            summary = resolvedSummary,
            startAction = startAction,
            valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
            steps = totalSteps.coerceAtLeast(0),
            enabled = enabled,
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
    // 与其余 Setting*Item 的参数表对齐（T-e-43）
    enabled: Boolean = true,
) {
    val startAction: (@Composable () -> Unit)? = if (iconRes != null) {
        { SettingStartIcon(iconRes = iconRes, enabled = enabled) }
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
            enabled = enabled,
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
