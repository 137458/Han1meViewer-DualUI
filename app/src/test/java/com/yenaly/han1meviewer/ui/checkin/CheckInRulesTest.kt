package com.yenaly.han1meviewer.ui.checkin

import com.yenaly.han1meviewer.ui.checkin.model.CheckInEgg
import com.yenaly.han1meviewer.ui.checkin.model.checkInEggFor
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [checkInEggFor] 的判定约定：固定次数 3/4/6 各有专属彩蛋，
 * 其余逢十触发「整十」彩蛋，参数是包含本次在内的累计次数。
 */
class CheckInRulesTest {

    @Test
    fun `fixed counts hit their own eggs`() {
        assertEquals(CheckInEgg.THREE, checkInEggFor(3))
        assertEquals(CheckInEgg.FOUR, checkInEggFor(4))
        assertEquals(CheckInEgg.GOD, checkInEggFor(6))
    }

    @Test
    fun `round counts trigger the tenth egg`() {
        assertEquals(CheckInEgg.ROUND, checkInEggFor(10))
        assertEquals(CheckInEgg.ROUND, checkInEggFor(20))
        assertEquals(CheckInEgg.ROUND, checkInEggFor(30))
        assertEquals(CheckInEgg.ROUND, checkInEggFor(100))
    }

    @Test
    fun `non matching counts stay silent`() {
        assertEquals(CheckInEgg.NONE, checkInEggFor(0))
        assertEquals(CheckInEgg.NONE, checkInEggFor(1))
        assertEquals(CheckInEgg.NONE, checkInEggFor(2))
        assertEquals(CheckInEgg.NONE, checkInEggFor(5))
        // 9 与 11 是「整十」的边界两侧，都不应触发
        assertEquals(CheckInEgg.NONE, checkInEggFor(9))
        assertEquals(CheckInEgg.NONE, checkInEggFor(11))
        // 6 是专属彩蛋，19/21 之类也不该被整十规则吞掉
        assertEquals(CheckInEgg.NONE, checkInEggFor(19))
        assertEquals(CheckInEgg.NONE, checkInEggFor(21))
    }
}
