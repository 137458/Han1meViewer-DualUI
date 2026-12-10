package com.yenaly.han1meviewer.ui.component.list.lazy

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.foundation.lazy.LazyColumn as FoundationLazyColumn
import androidx.compose.foundation.lazy.LazyRow as FoundationLazyRow
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid as FoundationLazyVerticalGrid

/**
 * 列表入场动画规格。
 *
 * 时长与错峰参数原先散落在三个入口的默认值与 [AnimatedLazyItemContainer] 里，改一处观感就会漂移；
 * 这里收敛成一份常量。转场类时长（MainNavHost / 首页 / 内容库 / 预览页）仍写在各自调用点，
 * 待后续批次与本节一起抽成同一套动效令牌。
 *
 * 本轮只统一规格，不翻转 [LazyColumn] / [LazyRow] / [LazyVerticalGrid] 的
 * `enableItemAnimation` 默认值——那会一次性改变全站列表观感。
 */
object HanimeMotion {
    /** item 入场淡入时长。 */
    const val ItemFadeMillis = 100

    /** item 入场缩放的时长：略长于淡入，收缩感更自然。 */
    const val ItemScaleMillis = 180

    /** 相邻 item 的错峰步长。 */
    const val ItemStaggerStepMillis = 12

    /** 错峰上限：靠后的 item 不再继续累加等待。 */
    const val ItemMaxStaggerIndex = 6

    /** 入场缩放的起始比例。 */
    const val ItemScaleFrom = 0.985f
}

/**
 * 无条目类型的列表（[AnimatedLazyListScope.items] 的 count 重载、可空条目）共用的复用类型键。
 *
 * contentType 只在同一个 LazyLayout 的复用池内比较，因此同一列表里的同构条目共用一个键即可；
 * 结构不同的条目（如卡片与头部）必须给出不同的键，否则会复用错组合槽。
 */
private const val AnimatedLazyItemContentType = "animated-lazy-item"

/**
 * 带通用 item 动画的 LazyColumn 封装。
 *
 * 目标是尽量兼容原生 `LazyColumn` / `LazyRow` / `LazyVerticalGrid` 的常用调用方式，
 * 并通过统一的轻量入场动画让列表在大多数页面里获得更自然的观感。
 */
@Composable
fun LazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical = if (!reverseLayout) Arrangement.Top else Arrangement.Bottom,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    userScrollEnabled: Boolean = true,
    enableItemAnimation: Boolean = false,
    staggerStepMillis: Int = HanimeMotion.ItemStaggerStepMillis,
    maxStaggerIndex: Int = HanimeMotion.ItemMaxStaggerIndex,
    content: AnimatedLazyListScope.() -> Unit,
) {
    FoundationLazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
        reverseLayout = reverseLayout,
        verticalArrangement = verticalArrangement,
        horizontalAlignment = horizontalAlignment,
        userScrollEnabled = userScrollEnabled,
    ) {
        AnimatedLazyListScope(
            scope = this,
            enableItemAnimation = enableItemAnimation,
            staggerStepMillis = staggerStepMillis,
            maxStaggerIndex = maxStaggerIndex,
        ).content()
    }
}

@Composable
fun LazyRow(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
    reverseLayout: Boolean = false,
    horizontalArrangement: Arrangement.Horizontal = if (!reverseLayout) Arrangement.Start else Arrangement.End,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    userScrollEnabled: Boolean = true,
    enableItemAnimation: Boolean = false,
    staggerStepMillis: Int = HanimeMotion.ItemStaggerStepMillis,
    maxStaggerIndex: Int = HanimeMotion.ItemMaxStaggerIndex,
    content: AnimatedLazyListScope.() -> Unit,
) {
    FoundationLazyRow(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
        reverseLayout = reverseLayout,
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = verticalAlignment,
        userScrollEnabled = userScrollEnabled,
    ) {
        AnimatedLazyListScope(
            scope = this,
            enableItemAnimation = enableItemAnimation,
            staggerStepMillis = staggerStepMillis,
            maxStaggerIndex = maxStaggerIndex,
        ).content()
    }
}

@Composable
fun LazyVerticalGrid(
    columns: GridCells,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(),
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    userScrollEnabled: Boolean = true,
    enableItemAnimation: Boolean = false,
    staggerStepMillis: Int = HanimeMotion.ItemStaggerStepMillis,
    maxStaggerIndex: Int = HanimeMotion.ItemMaxStaggerIndex,
    content: AnimatedLazyGridScope.() -> Unit,
) {
    FoundationLazyVerticalGrid(
        columns = columns,
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
        reverseLayout = reverseLayout,
        verticalArrangement = verticalArrangement,
        horizontalArrangement = horizontalArrangement,
        userScrollEnabled = userScrollEnabled,
    ) {
        AnimatedLazyGridScope(
            scope = this,
            enableItemAnimation = enableItemAnimation,
            staggerStepMillis = staggerStepMillis,
            maxStaggerIndex = maxStaggerIndex,
        ).content()
    }
}

class AnimatedLazyListScope internal constructor(
    private val scope: LazyListScope,
    private val enableItemAnimation: Boolean,
    private val staggerStepMillis: Int,
    private val maxStaggerIndex: Int,
) {
    fun item(
        key: Any? = null,
        contentType: Any? = null,
        content: @Composable LazyItemScope.() -> Unit,
    ) {
        scope.item(key = key, contentType = contentType) {
            AnimatedListItem(
                enableItemAnimation = enableItemAnimation,
                animationIndex = 0,
                staggerStepMillis = staggerStepMillis,
                maxStaggerIndex = maxStaggerIndex,
                content = content,
            )
        }
    }

    fun items(
        count: Int,
        key: ((index: Int) -> Any)? = null,
        contentType: (index: Int) -> Any? = { AnimatedLazyItemContentType },
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
    ) {
        scope.items(
            count = count,
            key = key,
            contentType = contentType,
        ) { index ->
            AnimatedListItem(
                enableItemAnimation = enableItemAnimation,
                animationIndex = index,
                staggerStepMillis = staggerStepMillis,
                maxStaggerIndex = maxStaggerIndex,
            ) { itemContent(index) }
        }
    }

    fun <T> items(
        items: List<T>,
        key: ((item: T) -> Any)? = null,
        contentType: (item: T) -> Any? = { item -> item?.let { it::class } ?: AnimatedLazyItemContentType },
        itemContent: @Composable LazyItemScope.(item: T) -> Unit,
    ) {
        scope.items(
            count = items.size,
            key = key?.let { itemKey -> { index -> itemKey(items[index]) } },
            contentType = { index -> contentType(items[index]) },
        ) { index ->
            AnimatedListItem(
                enableItemAnimation = enableItemAnimation,
                animationIndex = index,
                staggerStepMillis = staggerStepMillis,
                maxStaggerIndex = maxStaggerIndex,
            ) { itemContent(items[index]) }
        }
    }

    fun <T> itemsIndexed(
        items: List<T>,
        key: ((index: Int, item: T) -> Any)? = null,
        contentType: ((index: Int, item: T) -> Any?)? = { _, item ->
            item?.let { it::class } ?: AnimatedLazyItemContentType
        },
        itemContent: @Composable LazyItemScope.(index: Int, item: T) -> Unit,
    ) {
        scope.items(
            count = items.size,
            key = key?.let { itemKey -> { index -> itemKey(index, items[index]) } },
            contentType = { index -> contentType?.invoke(index, items[index]) },
        ) { index ->
            AnimatedListItem(
                enableItemAnimation = enableItemAnimation,
                animationIndex = index,
                staggerStepMillis = staggerStepMillis,
                maxStaggerIndex = maxStaggerIndex,
            ) { itemContent(index, items[index]) }
        }
    }
}

class AnimatedLazyGridScope internal constructor(
    private val scope: LazyGridScope,
    private val enableItemAnimation: Boolean,
    private val staggerStepMillis: Int,
    private val maxStaggerIndex: Int,
) {
    fun item(
        key: Any? = null,
        span: (LazyGridItemSpanScope.() -> GridItemSpan)? = null,
        contentType: Any? = null,
        content: @Composable LazyGridItemScope.() -> Unit,
    ) {
        scope.item(
            key = key,
            span = span,
            contentType = contentType,
        ) {
            AnimatedGridItem(
                enableItemAnimation = enableItemAnimation,
                animationIndex = 0,
                staggerStepMillis = staggerStepMillis,
                maxStaggerIndex = maxStaggerIndex,
                content = content,
            )
        }
    }

    fun items(
        count: Int,
        key: ((index: Int) -> Any)? = null,
        span: (LazyGridItemSpanScope.(index: Int) -> GridItemSpan)? = null,
        contentType: (index: Int) -> Any? = { AnimatedLazyItemContentType },
        itemContent: @Composable LazyGridItemScope.(index: Int) -> Unit,
    ) {
        scope.items(
            count = count,
            key = key,
            span = span,
            contentType = contentType,
        ) { index ->
            AnimatedGridItem(
                enableItemAnimation = enableItemAnimation,
                animationIndex = index,
                staggerStepMillis = staggerStepMillis,
                maxStaggerIndex = maxStaggerIndex,
            ) { itemContent(index) }
        }
    }

    fun <T> items(
        items: List<T>,
        key: ((item: T) -> Any)? = null,
        span: (LazyGridItemSpanScope.(item: T) -> GridItemSpan)? = null,
        contentType: (item: T) -> Any? = { item -> item?.let { it::class } ?: AnimatedLazyItemContentType },
        itemContent: @Composable LazyGridItemScope.(item: T) -> Unit,
    ) {
        scope.items(
            count = items.size,
            key = key?.let { itemKey -> { index -> itemKey(items[index]) } },
            span = span?.let { itemSpan -> { index -> itemSpan.invoke(this, items[index]) } },
            contentType = { index -> contentType(items[index]) },
        ) { index ->
            AnimatedGridItem(
                enableItemAnimation = enableItemAnimation,
                animationIndex = index,
                staggerStepMillis = staggerStepMillis,
                maxStaggerIndex = maxStaggerIndex,
            ) { itemContent(items[index]) }
        }
    }

    fun <T> itemsIndexed(
        items: List<T>,
        key: ((index: Int, item: T) -> Any)? = null,
        span: (LazyGridItemSpanScope.(index: Int, item: T) -> GridItemSpan)? = null,
        contentType: ((index: Int, item: T) -> Any?)? = { _, item ->
            item?.let { it::class } ?: AnimatedLazyItemContentType
        },
        itemContent: @Composable LazyGridItemScope.(index: Int, item: T) -> Unit,
    ) {
        scope.items(
            count = items.size,
            key = key?.let { itemKey -> { index -> itemKey(index, items[index]) } },
            span = span?.let { itemSpan ->
                { index ->
                    itemSpan.invoke(
                        this,
                        index,
                        items[index]
                    )
                }
            },
            contentType = { index -> contentType?.invoke(index, items[index]) },
        ) { index ->
            AnimatedGridItem(
                enableItemAnimation = enableItemAnimation,
                animationIndex = index,
                staggerStepMillis = staggerStepMillis,
                maxStaggerIndex = maxStaggerIndex,
            ) { itemContent(index, items[index]) }
        }
    }
}

@Composable
private fun LazyItemScope.AnimatedListItem(
    enableItemAnimation: Boolean,
    animationIndex: Int,
    staggerStepMillis: Int,
    maxStaggerIndex: Int,
    content: @Composable LazyItemScope.() -> Unit,
) {
    AnimatedLazyItemContainer(
        enableItemAnimation = enableItemAnimation,
        animationIndex = animationIndex,
        staggerStepMillis = staggerStepMillis,
        maxStaggerIndex = maxStaggerIndex,
    ) {
        content()
    }
}

@Composable
private fun LazyGridItemScope.AnimatedGridItem(
    enableItemAnimation: Boolean,
    animationIndex: Int,
    staggerStepMillis: Int,
    maxStaggerIndex: Int,
    content: @Composable LazyGridItemScope.() -> Unit,
) {
    AnimatedLazyItemContainer(
        enableItemAnimation = enableItemAnimation,
        animationIndex = animationIndex,
        staggerStepMillis = staggerStepMillis,
        maxStaggerIndex = maxStaggerIndex,
    ) {
        content()
    }
}

/**
 * item 的入场动画容器。
 *
 * 未开启动画时直接渲染 [content]，不加任何包装：调用方写在 item 根节点上的
 * Modifier.animateItem() 只有作用在 lazy item 根上才生效，多包一层 Box 会让放置动画失效（T-g-09）。
 */
@Composable
private fun AnimatedLazyItemContainer(
    enableItemAnimation: Boolean,
    animationIndex: Int,
    staggerStepMillis: Int,
    maxStaggerIndex: Int,
    content: @Composable () -> Unit,
) {
    if (!enableItemAnimation) {
        content()
        return
    }
    // rememberSaveable：item 滚出视口被销毁后，lazy 列表会保留其 saveable 状态，
    // 滚回来时恢复「已播放」，否则每次滚回都从 false 起跳、重播淡入 + 缩放（T-c-13）。
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val clampedIndex = animationIndex.coerceIn(0, maxStaggerIndex)
        val delayMillis = (clampedIndex * staggerStepMillis).coerceAtLeast(0)
        if (delayMillis > 0) {
            delay(delayMillis.toLong().milliseconds)
        }
        visible = true
    }
    // 动画值只在绘制阶段读取：入场动画每帧只重绘这一层，item 内容不参与重组
    val itemAlpha = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = HanimeMotion.ItemFadeMillis),
        label = "lazy-item-alpha",
    )
    val itemScale = animateFloatAsState(
        targetValue = if (visible) 1f else HanimeMotion.ItemScaleFrom,
        animationSpec = tween(durationMillis = HanimeMotion.ItemScaleMillis),
        label = "lazy-item-scale",
    )
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = itemAlpha.value
            scaleX = itemScale.value
            scaleY = itemScale.value
        }
    ) {
        content()
    }
}
