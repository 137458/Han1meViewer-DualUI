package com.yenaly.han1meviewer.ui.search.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun <T> WheelLikeColumn(
    title: String,
    values: List<T>,
    selectedValue: T,
    modifier: Modifier = Modifier,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            text = title,
            style = MiuixTheme.textStyles.title3,
            color = MiuixTheme.colorScheme.primary,
        )
        // 打开时直接把选中项滚进可视区：列表上限 240dp 只露出约 4 项，选 1990 这类靠前的年份
        // 以前要手动往上滑才看得到高亮项。放在第 2 行是为了避开顶部 32dp 的淡出边。
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = (values.indexOf(selectedValue) - 1).coerceAtLeast(0),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .heightIn(max = 240.dp)
                .fadingEdges(fadeHeight = 32.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            itemsIndexed(
                items = values,
                key = { index, value -> "$index-${label(value)}" },
            ) { _, value ->
                val isSelected = value == selectedValue
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(currentSkinShapes().controlCorner),
                    color = if (isSelected) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)
                    },
                    onClick = { onSelect(value) },
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label(value),
                            color = if (isSelected) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                        )
                    }
                }
            }
        }
    }
}

fun Modifier.fadingEdges(fadeHeight: Dp): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val fadeGradient = Brush.verticalGradient(
            0.0f to Color.Transparent,
            (fadeHeight.toPx() / size.height) to Color.Black,
            1.0f - (fadeHeight.toPx() / size.height) to Color.Black,
            1.0f to Color.Transparent
        )
        drawRect(
            brush = fadeGradient,
            blendMode = BlendMode.DstIn
        )
    }

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun WheelLikeColumnPreview(){
    ComponentPreview {
        Row {
            WheelLikeColumn(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.year),
                values = (1990..2026).toList(),
                selectedValue = 1992,
                label = { value -> value.toString() },
                onSelect = { },
            )
            WheelLikeColumn(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.month),
                values = (1..12).toList(),
                selectedValue = 2,
                label = { value -> value.toString() },
                onSelect = { },
            )
        }
    }
}