// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.component.video

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 图片重试参数拼接测试（T-00-D5）。
 *
 * 断言覆盖：无 query 用 ?、已有 query 用 &、fragment 保持在末尾、以 ? / & 结尾时不重复分隔符。
 */
class RetryableImageRetryTest {

    @Test
    fun `appends question mark when the url has no query`() {
        assertEquals("https://cdn.example.com/a.jpg?retry=1", "https://cdn.example.com/a.jpg".withRetryParam(1))
    }

    @Test
    fun `appends ampersand when the url already has a query`() {
        assertEquals(
            "https://cdn.example.com/a.jpg?sign=abc&retry=2",
            "https://cdn.example.com/a.jpg?sign=abc".withRetryParam(2),
        )
    }

    @Test
    fun `keeps the fragment at the end`() {
        assertEquals(
            "https://cdn.example.com/a.jpg?sign=abc&retry=3#section",
            "https://cdn.example.com/a.jpg?sign=abc#section".withRetryParam(3),
        )
    }

    @Test
    fun `does not double the separator when the url ends with a query marker`() {
        assertEquals("https://cdn.example.com/a.jpg?retry=4", "https://cdn.example.com/a.jpg?".withRetryParam(4))
    }
}
