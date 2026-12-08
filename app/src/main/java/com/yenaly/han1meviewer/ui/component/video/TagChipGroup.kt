package com.yenaly.han1meviewer.ui.component.video

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeTagList2
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import kotlin.math.roundToInt
import kotlin.random.Random

/** 标签胶囊圆角，与原 AssistChip 的 8dp 形状一致。 */
private val TagChipCornerRadius = 8.dp

/**
 * 标签胶囊内边距。
 *
 * 水平 12dp：Miuix [Card] 的内边距就是胶囊内边距（原 AssistChip 自带更紧凑的内边距），
 * 16dp 时每个胶囊比迁移前宽约 8dp，第二行可放下的数量从 6 个掉到 4 个；收到 12dp 把密度拉回来。
 */
private val TagChipInsideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp)

/** 胶囊描边宽度：让胶囊与页面底色可区分（Miuix [Card] 自身没有 border 参数）。 */
private val TagChipBorderWidth = 1.dp

/**
 * 标签组组件。
 *
 * 支持流式排列、点击回调，以及可选的“超过两行折叠/展开”模式。
 *
 * Miuix 没有 Chip 类组件（basic 包只有 Button/TextButton/IconButton/Card），
 * 因此标签胶囊用 [Card] + 文本自建：圆角、内边距、按压反馈与 Miuix 卡片族一致。
 */
@Composable
fun TagChipGroup(
    tags: List<String>,
    modifier: Modifier = Modifier,
    onTagClick: ((String) -> Unit)? = null,
    collapsible: Boolean = false,
    collapsedMaxLines: Int = 2,
    headerTitle: String? = null,
) {
    require(!collapsible || collapsedMaxLines > 0)

    val tagColors = rememberTagChipColors(tags)
    var expanded by rememberSaveable(tags, collapsible, collapsedMaxLines) { mutableStateOf(false) }
    var chipContentHeightTarget by remember(
        tags,
        collapsible,
        collapsedMaxLines
    ) { mutableIntStateOf(0) }
    // 高度补间用 Animatable 手动驱动：首次出现直接 snap 到位——
    // animateIntAsState 的 0→h 入场动画会让所在列表在数据到达后的每一帧
    // 都重排（播放页进场的连续掉帧来源之一）；仅展开/收起时播放补间。
    val heightAnimatable = remember(tags, collapsible, collapsedMaxLines) {
        Animatable(-1f)
    }
    LaunchedEffect(chipContentHeightTarget) {
        if (chipContentHeightTarget <= 0) return@LaunchedEffect
        if (heightAnimatable.value < 0f) {
            heightAnimatable.snapTo(chipContentHeightTarget.toFloat())
        } else {
            heightAnimatable.animateTo(
                chipContentHeightTarget.toFloat(),
                animationSpec = tween(durationMillis = 240),
            )
        }
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "tag-arrow-rotation",
    )

    SubcomposeLayout(modifier = modifier.fillMaxWidth()) { constraints ->
        val contentConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val spacingX = 8.dp.roundToPx()
        val spacingY = 8.dp.roundToPx()
        val maxWidth =
            constraints.maxWidth.takeUnless { it == Constraints.Infinity } ?: Int.MAX_VALUE

        val chipPlaceables = subcompose(TagChipSlot.Chips) {
            tags.forEach { tag ->
                TagChip(
                    tag = tag,
                    onTagClick = onTagClick,
                    colors = tagColors[tag] ?: CardDefaults.defaultColors(),
                )
            }
        }.map { measurable -> measurable.measure(contentConstraints) }

        data class ChipPosition(
            val index: Int,
            val line: Int,
            val x: Int,
            val y: Int,
        )

        data class FlowLayoutResult(
            val positions: List<ChipPosition>,
            val lineHeights: List<Int>,
            val lineTops: List<Int>,
            val contentWidth: Int,
        ) {
            val lineCount: Int
                get() = lineHeights.size

            val height: Int
                get() = if (lineCount > 0) lineTops.last() + lineHeights.last() else 0
        }

        fun calculateFlowLayout(placeables: List<Placeable>): FlowLayoutResult {
            if (placeables.isEmpty()) {
                return FlowLayoutResult(
                    positions = emptyList(),
                    lineHeights = emptyList(),
                    lineTops = emptyList(),
                    contentWidth = 0,
                )
            }

            val positions = mutableListOf<ChipPosition>()
            val lineHeights = mutableListOf(0)
            val lineTops = mutableListOf(0)
            var line = 0
            var x = 0
            var y = 0

            placeables.forEachIndexed { index, placeable ->
                val shouldWrap =
                    x > 0 && maxWidth != Int.MAX_VALUE && x + placeable.width > maxWidth
                if (shouldWrap) {
                    y += lineHeights[line] + spacingY
                    line += 1
                    x = 0
                    lineHeights += 0
                    lineTops += y
                }

                positions += ChipPosition(index = index, line = line, x = x, y = y)
                lineHeights[line] = maxOf(lineHeights[line], placeable.height)
                x += placeable.width + spacingX
            }

            val contentWidth = positions.maxOfOrNull { position ->
                position.x + placeables[position.index].width
            } ?: 0

            return FlowLayoutResult(
                positions = positions,
                lineHeights = lineHeights,
                lineTops = lineTops,
                contentWidth = contentWidth,
            )
        }

        val chipLayout = calculateFlowLayout(chipPlaceables)
        val hasOverflow = collapsible && chipLayout.lineCount > collapsedMaxLines
        val togglePlaceable = if (hasOverflow) {
            subcompose(TagChipSlot.Toggle) {
                HanimeIconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(
                            if (expanded) R.string.collapse else R.string.expand
                        ),
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.graphicsLayer {
                            rotationZ = arrowRotation
                        },
                    )
                }
            }.single().measure(contentConstraints)
        } else {
            null
        }

        val contentPlaceables: List<Placeable>
        val contentLayout: FlowLayoutResult

        if (togglePlaceable != null) {
            if (expanded) {
                contentPlaceables = chipPlaceables + togglePlaceable
                contentLayout = calculateFlowLayout(contentPlaceables)
            } else {
                // 二分查找折叠态最多能放下的 chip 数（线性逐个回退为 O(n²)，
                // 且「行数随 chip 数单调不减」，二分安全）
                var lo = 0
                var hi = chipPlaceables.size
                var bestCount = -1
                while (lo <= hi) {
                    val mid = (lo + hi) / 2
                    val candidatePlaceables = chipPlaceables.take(mid) + togglePlaceable
                    val candidateLayout = calculateFlowLayout(candidatePlaceables)
                    if (candidateLayout.lineCount <= collapsedMaxLines) {
                        bestCount = mid
                        lo = mid + 1
                    } else {
                        hi = mid - 1
                    }
                }
                contentPlaceables = if (bestCount >= 0) {
                    chipPlaceables.take(bestCount) + togglePlaceable
                } else {
                    listOf(togglePlaceable)
                }
                contentLayout = calculateFlowLayout(contentPlaceables)
            }
        } else {
            contentPlaceables = chipPlaceables
            contentLayout = chipLayout
        }

        val chipContentHeight = contentLayout.height
        if (chipContentHeightTarget != chipContentHeight) {
            chipContentHeightTarget = chipContentHeight
        }

        // 首次出现（动画尚未就位）直接用目标高度，之后用补间值
        val displayChipHeight = if (heightAnimatable.value >= 0f) {
            heightAnimatable.value.roundToInt()
        } else {
            chipContentHeight
        }

        val headerPlaceables = if (!headerTitle.isNullOrBlank()) {
            subcompose(TagChipSlot.Header) {
                Text(
                    text = headerTitle,
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    color = MiuixTheme.colorScheme.onBackground,
                )
            }.map { measurable -> measurable.measure(contentConstraints) }
        } else {
            emptyList()
        }

        val headerHeight = headerPlaceables.maxOfOrNull { it.height } ?: 0
        val headerSpacing =
            if (headerPlaceables.isNotEmpty() && displayChipHeight > 0) spacingY else 0
        val contentWidth = contentLayout.contentWidth
        val headerWidth = headerPlaceables.maxOfOrNull { it.width } ?: 0
        val layoutWidth = (constraints.maxWidth.takeUnless { it == Constraints.Infinity }
            ?: maxOf(contentWidth, headerWidth))
            .coerceAtLeast(constraints.minWidth)
        val layoutHeight = (headerHeight + headerSpacing + displayChipHeight)
            .coerceAtLeast(constraints.minHeight)

        layout(layoutWidth, layoutHeight) {
            headerPlaceables.forEach { placeable ->
                placeable.placeRelative(0, 0)
            }
            val yOffset = headerHeight + headerSpacing
            contentLayout.positions.forEach { position ->
                contentPlaceables[position.index].placeRelative(position.x, position.y + yOffset)
            }
        }
    }
}

private enum class TagChipSlot {
    Header,
    Chips,
    Toggle,
}

@Composable
private fun TagChip(
    tag: String,
    onTagClick: ((String) -> Unit)?,
    colors: CardColors,
) {
    Card(
        // Miuix Card 没有 border 参数，用标准 Modifier.border 在胶囊边缘补一圈描边；
        // 形状取与 cornerRadius 相同的圆角，测试环境（squircle 关闭）下两者完全重合。
        modifier = Modifier.border(
            width = TagChipBorderWidth,
            color = MiuixTheme.colorScheme.outline,
            shape = RoundedCornerShape(TagChipCornerRadius),
        ),
        cornerRadius = TagChipCornerRadius,
        insideMargin = TagChipInsideMargin,
        colors = colors,
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = { onTagClick?.invoke(tag) },
    ) {
        Text(
            text = tag,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
            fontWeight = FontWeight.Medium,
            color = colors.contentColor,
        )
    }
}

/**
 * 标签胶囊配色。
 *
 * 只收录「容器色 → 该容器上的前景色」且实测对比度足够（WCAG 相对亮度，正文 14sp 需要 ≥ 4.5:1）的配对，
 * 亮/暗两套色板都达标才留下——胶囊在暗色主题下同样使用这张表。
 *
 * 注释里的数值为亮色/暗色两套 [Colors] 的对比度实测值。未收录的候选（都因对比度不足被丢弃）：
 * onPrimaryContainer 2.76/3.39、onSecondaryContainer 2.06/2.37、onSecondaryContainerVariant 2.00/2.13、
 * onTertiaryContainer 3.22/3.36、onSurfaceContainerHigh 2.08/2.70、
 * 主色 alpha 底配同色实心字（primary 2.95/3.16、error 3.07/3.22）、
 * primaryContainer 配 onSurfaceContainerHighest（亮 7.60 达标但暗 2.79 不达标）。
 */
@Composable
private fun rememberTagChipColors(tags: List<String>): Map<String, CardColors> {
    val colorScheme = MiuixTheme.colorScheme
    val palette = remember(colorScheme) {
        listOf(
            // 16.04 / 14.21
            colorScheme.errorContainer to colorScheme.onErrorContainer,
            // 18.64 / 9.32
            colorScheme.tertiaryContainer to colorScheme.onSurfaceContainerHighest,
            // 17.46 / 10.68（12% 主色叠在页面底色上的实测值）
            colorScheme.primary.copy(alpha = 0.16f) to colorScheme.onSurfaceContainerHighest,
            // 16.94 / 11.30
            colorScheme.error.copy(alpha = 0.16f) to colorScheme.onSurfaceContainerHighest,
            // 18.43 / 8.15
            colorScheme.secondaryContainer to colorScheme.onSurfaceContainerHighest,
            // 11.58 / 7.01
            colorScheme.secondaryVariant to colorScheme.onSecondaryVariant,
            // 17.14 / 11.34
            colorScheme.surfaceContainerHighest to colorScheme.onSurfaceContainerHighest,
        )
    }
    val assignedPalette = remember(tags, palette) {
        assignPaletteWithoutAdjacentRepeats(tags.distinct(), palette)
    }
    // CardDefaults.defaultColors 是 @Composable 工厂，无法整体 remember；
    // CardColors 为轻量数据类，逐次创建开销可忽略。
    return assignedPalette.mapValues { (_, pair) ->
        CardDefaults.defaultColors(
            color = pair.first,
            contentColor = pair.second,
        )
    }
}

private fun assignPaletteWithoutAdjacentRepeats(
    tags: List<String>,
    palette: List<Pair<Color, Color>>,
): Map<String, Pair<Color, Color>> {
    if (tags.isEmpty()) return emptyMap()
    val shuffled = palette.shuffled(Random(tags.joinToString("|").hashCode()))
    val result = LinkedHashMap<String, Pair<Color, Color>>(tags.size)
    var paletteIndex = 0
    var previous: Pair<Color, Color>? = null

    tags.forEach { tag ->
        var chosen = shuffled[paletteIndex % shuffled.size]
        if (chosen == previous && shuffled.size > 1) {
            chosen = shuffled[(paletteIndex + 1) % shuffled.size]
            paletteIndex += 1
        }
        result[tag] = chosen
        previous = chosen
        paletteIndex += 1
    }
    return result
}

@Preview(showSystemUi = true, showBackground = true)
@Composable
fun TagChipGroupPreview() {
    ComponentPreview {
        TagChipGroup(
            tags = fakeTagList2,
            collapsible = true,
            headerTitle = "TAGs",
        )
    }
}
