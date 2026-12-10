package com.yenaly.han1meviewer.ui.component.video

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.base.AppDisplayDensity
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.ui.theme.SpacingLarge
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import com.yenaly.han1meviewer.ui.theme.VideoNormalCardMinWidth

/**
 * 视频/播放列表网格所在容器的可用宽度。
 *
 * 双栏、多栏布局中应在详情容器外层通过 [CompositionLocalProvider] 提供实际面板宽度；
 * 未提供时回退到整个窗口宽度。
 */
val LocalVideoGridAvailableWidth = compositionLocalOf<Dp?> { null }

/**
 * 双栏详情面板中允许的最小视频卡片宽度。
 *
 * 比全屏单栏的 145dp 略小，避免在 300dp 左右的面板里直接退化成单列，
 * 同时仍能阻止三列或更多列被挤进狭窄区域。
 */
private val SplitPaneMinVideoCardWidth = 120.dp

@Composable
fun getColumnCount(
    itemWidth: Int,
    contentPadding: Dp = SpacingNormal,
    itemSpacing: Dp = SpacingNormal,
): Int {
    val availableWidthDp = currentGridAvailableWidthDp()
    val usableWidth = (availableWidthDp - contentPadding * 2).coerceAtLeast(0.dp)
    return maxOf(
        1,
        ((usableWidth + itemSpacing) / (itemWidth.dp + itemSpacing)).toInt(),
    )
}

@Composable
fun rememberCardResponsiveWidth(
    horizontalPadding: Dp = SpacingLarge,
    itemSpacing: Dp = SpacingNormal,
    availableWidth: Dp = currentWindowWidthDp(),
): Pair<Dp, Float> {
    val isPreview = LocalInspectionMode.current
    // 读 DataStore 的可观察状态而不是同步 getter：在设置里改「横向卡片数」后，
    // 正在显示的卡片行必须重组才能用上新值（T-c-15）。预览环境没有 DataStore，跳过读取。
    val cardCountConfig = if (isPreview) {
        null
    } else {
        AppDataStore.settings.state.collectAsStateWithLifecycle().value.home.horizontalCardCount
    }
    return remember(availableWidth, horizontalPadding, itemSpacing, isPreview, cardCountConfig) {
        val configuredItemsToShow = if (cardCountConfig != null) {
            cardCountConfig.countForWidthDp(availableWidth.value.toInt())
        } else {
            val estimatedCardWidth = VideoNormalCardMinWidth
            maxOf(1f, ((availableWidth - (horizontalPadding * 2)) / (estimatedCardWidth + itemSpacing)))
        }

        val metrics = horizontalCardMetrics(
            availableWidthDp = availableWidth.value,
            configuredItemsToShow = configuredItemsToShow,
            horizontalPaddingDp = horizontalPadding.value,
            itemSpacingDp = itemSpacing.value,
            minCardWidthDp = VideoNormalCardMinWidth.value,
        )
        Pair(metrics.cardWidthDp.dp, metrics.itemsToShow)
    }
}

/**
 * 计算视频网格列数。
 *
 * 设置中的网格列数作为个性化偏好，并按**实际可用宽度**与最小卡片宽度修正：
 * 手机、平板与双栏窄面板走同一套规则——列数取设置值，但不超过按最小卡片宽度
 * 算出的可用列数，避免卡片被挤成细长条。
 */
@Composable
fun rememberVideoGridColumns(minCardWidth: Dp = VideoNormalCardMinWidth): Int {
    val windowWidthDp = currentWindowWidthDp()
    val availableWidthDp = LocalVideoGridAvailableWidth.current ?: windowWidthDp
    val isPreview = LocalInspectionMode.current
    val isNarrowedContainer = availableWidthDp < windowWidthDp
    val fittingMinWidth = if (isNarrowedContainer) {
        minOf(minCardWidth, SplitPaneMinVideoCardWidth)
    } else {
        minCardWidth
    }
    if (isPreview) {
        return maxOf(
            2,
            maxFittingColumns(
                availableWidthDp = availableWidthDp.value,
                contentPaddingDp = SpacingNormal.value,
                minCardWidthDp = fittingMinWidth.value,
                itemSpacingDp = SpacingNormal.value,
            ),
        )
    }

    // 同上：列数设置来自 DataStore 的可观察状态，改设置后正在显示的网格立即重组（T-c-15）
    val columnsConfig = AppDataStore.settings.state.collectAsStateWithLifecycle().value.home.searchGridColumns
    return remember(availableWidthDp, fittingMinWidth, columnsConfig) {
        val preferredColumns = columnsConfig
            .columnsForWidthDp(availableWidthDp.value.toInt())
            .coerceAtLeast(1)
        resolveVideoGridColumns(
            availableWidthDp = availableWidthDp.value,
            preferredColumns = preferredColumns,
            minCardWidthDp = fittingMinWidth.value,
        )
    }
}

@Composable
private fun currentWindowWidthDp(): Dp {
    // 窗口宽度只认 AppDisplayDensity.windowWidthPx 这一个来源（density 判定也用它），
    // LocalWindowInfo 仅在取不到窗口配置时兜底，避免两套口径算出不同的 dp 宽度。
    val context = LocalContext.current
    val windowWidthPx = AppDisplayDensity.windowWidthPx(context)
    val containerWidthPx = LocalWindowInfo.current.containerSize.width
    val widthPx = if (windowWidthPx > 0) windowWidthPx else containerWidthPx
    return with(LocalDensity.current) { widthPx.toDp() }
}

@Composable
private fun currentGridAvailableWidthDp(): Dp {
    val windowWidthDp = currentWindowWidthDp()
    return LocalVideoGridAvailableWidth.current ?: windowWidthDp
}

/** 横向卡片行的列数与卡片宽度（dp），是 [rememberCardResponsiveWidth] 的计算部分。 */
internal data class HorizontalCardMetrics(
    val itemsToShow: Float,
    val cardWidthDp: Float,
)

/**
 * 横向卡片行在给定可用宽度下的列数与卡片宽度。
 *
 * [configuredItemsToShow] 来自用户设置，可为小数（露出半张卡片暗示可横向滚动）；
 * 卡片宽度按可用宽度反算。
 */
internal fun horizontalCardMetrics(
    availableWidthDp: Float,
    configuredItemsToShow: Float,
    horizontalPaddingDp: Float,
    itemSpacingDp: Float,
    minCardWidthDp: Float,
): HorizontalCardMetrics {
    val usableWidth = (availableWidthDp - horizontalPaddingDp * 2f).coerceAtLeast(0f)
    // 卡片不得窄于最小卡片宽度：先按最小宽度反算这一行最多能放几张，
    // 用户设置的张数只在这个上限内生效（设置可调到 12 张，窄屏上会退化成细长条）。
    // 命中上限时保留小数张数（露出下一张卡片的一部分暗示可横向滚动），卡片宽度正好取最小宽度。
    val configured = configuredItemsToShow.coerceAtLeast(1f)
    val configuredWidth = (usableWidth - itemSpacingDp * (configured - 1f)) / configured
    if (configuredWidth >= minCardWidthDp) {
        return HorizontalCardMetrics(itemsToShow = configured, cardWidthDp = configuredWidth)
    }
    val cappedItems = (usableWidth + itemSpacingDp) / (minCardWidthDp + itemSpacingDp)
    return HorizontalCardMetrics(
        itemsToShow = cappedItems.coerceAtLeast(1f),
        cardWidthDp = minCardWidthDp,
    )
}

/** 可用宽度下按最小卡片宽度最多能放几列，结果至少为 1。 */
internal fun maxFittingColumns(
    availableWidthDp: Float,
    contentPaddingDp: Float,
    minCardWidthDp: Float,
    itemSpacingDp: Float,
): Int {
    val usableWidth = (availableWidthDp - contentPaddingDp * 2f).coerceAtLeast(0f)
    return maxOf(
        1,
        ((usableWidth + itemSpacingDp) / (minCardWidthDp + itemSpacingDp)).toInt(),
    )
}

/**
 * 合并用户设置列数与最小卡片宽度约束后的视频网格列数。
 *
 * [preferredColumns] 由设置里的「网格列数」按可用宽度档位取档。
 */
internal fun resolveVideoGridColumns(
    availableWidthDp: Float,
    preferredColumns: Int,
    minCardWidthDp: Float,
    contentPaddingDp: Float = SpacingNormal.value,
    itemSpacingDp: Float = SpacingNormal.value,
): Int {
    val maxFitting = maxFittingColumns(
        availableWidthDp = availableWidthDp,
        contentPaddingDp = contentPaddingDp,
        minCardWidthDp = minCardWidthDp,
        itemSpacingDp = itemSpacingDp,
    )
    return minOf(preferredColumns.coerceAtLeast(1), maxFitting.coerceAtLeast(1))
}
