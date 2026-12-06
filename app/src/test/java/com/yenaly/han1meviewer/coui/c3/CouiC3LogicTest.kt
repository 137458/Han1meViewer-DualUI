// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui.c3

import com.yenaly.han1meviewer.ui.coui.page.getchu.couiMonthOptions
import com.yenaly.han1meviewer.ui.coui.page.getchu.couiSelectedMonthIndex
import com.yenaly.han1meviewer.ui.coui.page.search.CouiSearchCriterionKind
import com.yenaly.han1meviewer.ui.coui.page.search.CouiSearchCriterionLabels
import com.yenaly.han1meviewer.ui.coui.page.search.couiSearchCriteria
import org.junit.Assert.assertEquals
import org.junit.Test

/** P4-C3 纯逻辑：搜索条件胶囊的顺序/格式，Getchu 月份候选集的标签与选中下标。 */
class CouiC3LogicTest {

    private val labels = CouiSearchCriterionLabels(
        genre = "類型",
        tag = "標籖",
        sort = "排序方式",
        releaseDate = "發佈日期",
        duration = "影片長度",
        brand = "品牌",
        broad = "模糊搜尋",
    )

    @Test
    fun `no criteria yields no chips`() {
        val chips = couiSearchCriteria(
            genreLabel = null, tagCount = 0, sortLabel = null, releaseDate = null,
            durationLabel = null, brandCount = 0, broad = false, labels = labels,
        )
        assertEquals(emptyList<Any>(), chips)
    }

    @Test
    fun `all criteria keep the hyperos order and label format`() {
        val chips = couiSearchCriteria(
            genreLabel = "巨乳",
            tagCount = 2,
            sortLabel = "最新",
            releaseDate = "2024 年 5 月",
            durationLabel = "10-30分",
            brandCount = 3,
            broad = true,
            labels = labels,
        )
        assertEquals(
            listOf(
                CouiSearchCriterionKind.Genre to "類型: 巨乳",
                CouiSearchCriterionKind.Tag to "標籖 (2)",
                CouiSearchCriterionKind.Sort to "排序方式: 最新",
                CouiSearchCriterionKind.ReleaseDate to "發佈日期: 2024 年 5 月",
                CouiSearchCriterionKind.Duration to "影片長度: 10-30分",
                CouiSearchCriterionKind.Brand to "品牌 (3)",
                CouiSearchCriterionKind.Broad to "模糊搜尋",
            ),
            chips.map { it.kind to it.label },
        )
    }

    @Test
    fun `zero counts are hidden while single criterion keeps its own label`() {
        val chips = couiSearchCriteria(
            genreLabel = null, tagCount = 0, sortLabel = "最新", releaseDate = null,
            durationLabel = null, brandCount = 0, broad = false, labels = labels,
        )
        assertEquals(
            listOf(CouiSearchCriterionKind.Sort to "排序方式: 最新"),
            chips.map { it.kind to it.label },
        )
    }

    @Test
    fun `month options cover 24 shifted months around the center`() {
        val options = couiMonthOptions("202401")
        assertEquals(25, options.size)
        // 中心是本月，前后各 12 个月，最前与最后跨越年份边界。
        assertEquals("202301", options.first().code)
        assertEquals("202401", options[12].code)
        assertEquals("202501", options.last().code)
        assertEquals("2023/1", options.first().label)
        assertEquals("2024/1", options[12].label)
        assertEquals("2025/1", options.last().label)
    }

    @Test
    fun `selected month index resolves the exact code`() {
        val options = couiMonthOptions("202401")
        assertEquals(12, couiSelectedMonthIndex(options, "202401"))
        assertEquals(0, couiSelectedMonthIndex(options, "202301"))
        assertEquals(24, couiSelectedMonthIndex(options, "202501"))
    }

    @Test
    fun `unknown month falls back to the window center and empty list yields minus one`() {
        val options = couiMonthOptions("202401")
        assertEquals(12, couiSelectedMonthIndex(options, "199912"))
        assertEquals(-1, couiSelectedMonthIndex(emptyList(), "202401"))
    }
}
