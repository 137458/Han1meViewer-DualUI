// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.download

import com.yenaly.han1meviewer.util.file.NoMediaPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 外部存储下载目录 .nomedia 落盘策略测试。
 *
 * 断言覆盖：已存在不重写、provider 改名副本清理、被隐藏时的兜底、
 * 以及"只有完全同名才算已存在"的判定边界。
 */
class NoMediaPolicyTest {

    @Test
    fun `plan keeps an existing nomedia untouched`() {
        val plan = NoMediaPolicy.plan(listOf(".nomedia", "ABC-123_1080P.mp4", "cover.jpg"))

        assertFalse(plan.shouldCreate)
        assertEquals(emptyList<String>(), plan.duplicateNames)
    }

    @Test
    fun `plan requests creation when the folder has no nomedia`() {
        val plan = NoMediaPolicy.plan(listOf("ABC-123_1080P.mp4", "cover.jpg"))

        assertTrue(plan.shouldCreate)
        assertEquals(emptyList<String>(), plan.duplicateNames)
    }

    @Test
    fun `plan reports provider renamed copies as duplicates`() {
        val plan = NoMediaPolicy.plan(
            listOf(".nomedia (1)", " (2).nomedia", ".nomedia", "cover.jpg")
        )

        assertEquals(listOf(".nomedia (1)", " (2).nomedia"), plan.duplicateNames)
        assertFalse(plan.shouldCreate)
    }

    @Test
    fun `plan still creates when only renamed copies survive a hidden listing`() {
        val plan = NoMediaPolicy.plan(listOf(".nomedia(3)"))

        assertTrue(plan.shouldCreate)
        assertEquals(listOf(".nomedia(3)"), plan.duplicateNames)
    }

    @Test
    fun `plan treats only the exact lowercase name as canonical`() {
        val plan = NoMediaPolicy.plan(listOf(".NOMEDIA", "nomedia", ".nomedia.bak"))

        assertTrue(plan.shouldCreate)
        assertEquals(emptyList<String>(), plan.duplicateNames)
    }

    @Test
    fun `provider rename check only accepts an exact echo of the requested name`() {
        assertFalse(NoMediaPolicy.isProviderRenamed(".nomedia"))
        assertTrue(NoMediaPolicy.isProviderRenamed(".nomedia (1)"))
        assertTrue(NoMediaPolicy.isProviderRenamed(".nomedia(2)"))
        assertFalse(NoMediaPolicy.isProviderRenamed(null))
    }
}
