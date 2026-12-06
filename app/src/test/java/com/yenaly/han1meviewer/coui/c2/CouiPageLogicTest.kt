// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui.c2

import com.yenaly.han1meviewer.logic.model.OnlineWatchHistorySort
import com.yenaly.han1meviewer.ui.coui.page.library.couiHistoryProgressMinutes
import com.yenaly.han1meviewer.ui.coui.page.library.couiHistoryTimestampMillis
import com.yenaly.han1meviewer.ui.coui.page.library.couiLibraryEntryLocked
import com.yenaly.han1meviewer.ui.coui.page.library.couiLibraryGridColumns
import com.yenaly.han1meviewer.ui.coui.page.library.couiOnlineSortAt
import com.yenaly.han1meviewer.ui.coui.page.library.couiOnlineSortIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P4-C2 页面的纯计算：入口登录门槛、入口网格列数、在线历史排序映射、历史时间与进度归一。
 *
 * 每条规则都用两组以上数据（常规 + 边界）验证，避免针对入参特化。
 */
class CouiPageLogicTest {

    @Test
    fun `locked entries require login only when logged out`() {
        assertTrue(couiLibraryEntryLocked(requiresLogin = true, isLoggedIn = false))
        assertFalse(couiLibraryEntryLocked(requiresLogin = true, isLoggedIn = true))
        assertFalse(couiLibraryEntryLocked(requiresLogin = false, isLoggedIn = false))
        assertFalse(couiLibraryEntryLocked(requiresLogin = false, isLoggedIn = true))
    }

    @Test
    fun `grid columns spread cards across the available width`() {
        // 412dp 手机：可用 380dp，(380+12)/(150+12)=2.41 → 2 列
        assertEquals(2, couiLibraryGridColumns(412f))
        // 840dp 平板：可用 808dp，(808+12)/162=5.06 → 5 列
        assertEquals(5, couiLibraryGridColumns(840f))
    }

    @Test
    fun `grid columns never drop below two or go negative`() {
        // 320dp 窄屏只放得下 1 张卡，但入口卡最少保持两列
        assertEquals(2, couiLibraryGridColumns(320f))
        // 0 宽（测量前）同样落到下限，不出现 0 列
        assertEquals(2, couiLibraryGridColumns(0f))
    }

    @Test
    fun `online sort index follows the visible chip order`() {
        assertEquals(0, couiOnlineSortIndex(OnlineWatchHistorySort.Latest))
        assertEquals(1, couiOnlineSortIndex(OnlineWatchHistorySort.Popular))
        assertEquals(2, couiOnlineSortIndex(OnlineWatchHistorySort.Oldest))
    }

    @Test
    fun `online sort at index falls back to latest when out of range`() {
        assertEquals(OnlineWatchHistorySort.Latest, couiOnlineSortAt(0))
        assertEquals(OnlineWatchHistorySort.Popular, couiOnlineSortAt(1))
        assertEquals(OnlineWatchHistorySort.Oldest, couiOnlineSortAt(2))
        assertEquals(OnlineWatchHistorySort.Latest, couiOnlineSortAt(7))
        assertEquals(OnlineWatchHistorySort.Latest, couiOnlineSortAt(-1))
    }

    @Test
    fun `progress minutes floor sub-minute progress to zero`() {
        assertEquals(0L, couiHistoryProgressMinutes(0L))
        assertEquals(0L, couiHistoryProgressMinutes(59_999L))
        assertEquals(1L, couiHistoryProgressMinutes(60_000L))
        assertEquals(60L, couiHistoryProgressMinutes(3_600_000L))
    }

    @Test
    fun `negative progress is clamped to zero`() {
        assertEquals(0L, couiHistoryProgressMinutes(-6_000L))
    }

    @Test
    fun `history timestamps stored in seconds are lifted to millis`() {
        assertEquals(1_700_000_000_000L, couiHistoryTimestampMillis(1_700_000_000L))
        // 已经是毫秒的记录保持原值
        assertEquals(1_700_000_000_000L, couiHistoryTimestampMillis(1_700_000_000_000L))
        // 阈值边界：不小于 9999999999 的一律按毫秒处理，比它小 1 的仍按秒放大
        assertEquals(9_999_999_999L, couiHistoryTimestampMillis(9_999_999_999L))
        assertEquals(9_999_999_998_000L, couiHistoryTimestampMillis(9_999_999_998L))
    }
}
