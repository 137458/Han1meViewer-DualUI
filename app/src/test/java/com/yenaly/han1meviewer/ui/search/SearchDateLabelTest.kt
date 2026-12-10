// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.search

import com.yenaly.han1meviewer.ui.search.model.formatSearchDateLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 发行日期展示文案测试（T-d-06 文案部分）。
 *
 * 展示文案随语言模板变化；发给服务端的 date 参数另有一份固定口径，不在本文件覆盖范围。
 */
class SearchDateLabelTest {

    private val yearMonthTemplate = "%1\$d 年 %2\$d 月"
    private val yearTemplate = "%1\$d 年"

    @Test
    fun `full year and month use the localized year-month template`() {
        assertEquals(
            "1990 年 3 月",
            formatSearchDateLabel(null, 1990, 3, yearMonthTemplate, yearTemplate),
        )
    }

    @Test
    fun `year only uses the localized year template`() {
        assertEquals(
            "1990 年",
            formatSearchDateLabel(null, 1990, null, yearMonthTemplate, yearTemplate),
        )
    }

    @Test
    fun `approximate range keeps the server supplied text verbatim`() {
        assertEquals(
            "過去 1 年",
            formatSearchDateLabel("過去 1 年", 1990, 3, yearMonthTemplate, yearTemplate),
        )
    }

    @Test
    fun `no date yields null so the chip falls back to the bare label`() {
        assertNull(formatSearchDateLabel(null, null, null, yearMonthTemplate, yearTemplate))
    }

    @Test
    fun `month without year is not displayable`() {
        assertNull(formatSearchDateLabel(null, null, 5, yearMonthTemplate, yearTemplate))
    }
}
