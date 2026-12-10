package com.yenaly.han1meviewer.ui.component.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 视频网格列数与横向卡片宽度的计算约束。
 */
class VideoGridMetricsTest {

    private val horizontalPaddingDp = 16f
    private val itemSpacingDp = 8f
    private val minCardWidthDp = 145f

    @Test
    fun `horizontal metrics keep the default fractional count when it already fits`() {
        val metrics = horizontalCardMetrics(
            availableWidthDp = 411f,
            configuredItemsToShow = 2.1f,
            horizontalPaddingDp = horizontalPaddingDp,
            itemSpacingDp = itemSpacingDp,
            minCardWidthDp = minCardWidthDp,
        )

        assertEquals(2.1f, metrics.itemsToShow, 0.001f)
        assertEquals(176.29f, metrics.cardWidthDp, 0.05f)
        assertTrue(metrics.cardWidthDp >= minCardWidthDp)
    }

    @Test
    fun `horizontal metrics cap the user count so cards never fall below the minimum width`() {
        val metrics = horizontalCardMetrics(
            availableWidthDp = 1000f,
            configuredItemsToShow = 12f,
            horizontalPaddingDp = horizontalPaddingDp,
            itemSpacingDp = itemSpacingDp,
            minCardWidthDp = minCardWidthDp,
        )

        assertTrue("列表项数应被最小宽度压下来，实际 ${metrics.itemsToShow}", metrics.itemsToShow < 12f)
        assertEquals(minCardWidthDp, metrics.cardWidthDp, 0.05f)
    }

    @Test
    fun `horizontal metrics follow the row width instead of the whole window`() {
        val wholeWindow = horizontalCardMetrics(
            availableWidthDp = 1280f,
            configuredItemsToShow = 5.1f,
            horizontalPaddingDp = horizontalPaddingDp,
            itemSpacingDp = itemSpacingDp,
            minCardWidthDp = minCardWidthDp,
        )
        // 1280dp 窗口左侧有导航轨时，分类行实际只有 1184dp
        val narrowedRow = horizontalCardMetrics(
            availableWidthDp = 1184f,
            configuredItemsToShow = 5.1f,
            horizontalPaddingDp = horizontalPaddingDp,
            itemSpacingDp = itemSpacingDp,
            minCardWidthDp = minCardWidthDp,
        )

        assertTrue(narrowedRow.cardWidthDp < wholeWindow.cardWidthDp)
        val rowWidthNeeded =
            narrowedRow.cardWidthDp * narrowedRow.itemsToShow + itemSpacingDp * (narrowedRow.itemsToShow - 1f)
        assertTrue(
            "卡片总宽 ${rowWidthNeeded}dp 不应超过行宽 1152dp",
            rowWidthNeeded <= 1184f - 2f * horizontalPaddingDp + 0.01f,
        )
    }

    @Test
    fun `phone width honours the compact column setting`() {
        assertEquals(
            1,
            resolveVideoGridColumns(
                availableWidthDp = 360f,
                preferredColumns = 1,
                minCardWidthDp = minCardWidthDp,
            ),
        )
        assertEquals(
            2,
            resolveVideoGridColumns(
                availableWidthDp = 360f,
                preferredColumns = 2,
                minCardWidthDp = minCardWidthDp,
            ),
        )
    }

    @Test
    fun `phone width still caps an oversized column setting to what fits`() {
        assertEquals(
            2,
            resolveVideoGridColumns(
                availableWidthDp = 360f,
                preferredColumns = 4,
                minCardWidthDp = minCardWidthDp,
            ),
        )
    }

    @Test
    fun `narrowed panel caps the user setting by the fitting count`() {
        assertEquals(
            2,
            resolveVideoGridColumns(
                availableWidthDp = 300f,
                preferredColumns = 5,
                minCardWidthDp = 120f,
            ),
        )
    }

    @Test
    fun `wide window keeps a setting that fits`() {
        assertEquals(
            5,
            resolveVideoGridColumns(
                availableWidthDp = 1280f,
                preferredColumns = 5,
                minCardWidthDp = minCardWidthDp,
            ),
        )
    }
}
