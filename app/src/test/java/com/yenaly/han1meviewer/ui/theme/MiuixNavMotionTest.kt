// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 验证 Miuix 官方程序化导航缓动曲线（response=0.8f, damping=0.95f）的数学性质：
 * 端点精确对齐、1/5 处约为 0.48、区间 [0, 1] 单调递增且无过冲。
 */
class MiuixNavMotionTest {

    @Test
    fun `programmatic easing matches miuix nav settle curve`() {
        val easing = HanimeMotion.MiuixNavProgrammaticEasing

        assertEquals(0f, easing.transform(0f), 1e-6f)
        assertEquals(1f, easing.transform(1f), 1e-6f)

        val atFifth = easing.transform(0.2f)
        assertTrue("1/5 处应落在 0.45..0.52，实际=$atFifth", atFifth in 0.45f..0.52f)

        var prev = 0f
        for (i in 1..100) {
            val fraction = i / 100f
            val value = easing.transform(fraction)
            assertTrue("fraction=$fraction 时应单调递增: prev=$prev, value=$value", value >= prev)
            assertTrue("fraction=$fraction 时不应过冲: value=$value", value <= 1f)
            prev = value
        }
    }
}
