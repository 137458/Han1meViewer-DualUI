package com.yenaly.han1meviewer.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * [PlayerUtils]、[PlayerDefaults] 与 [PlayerUiState] 核心状态测试。
 */
class PlayerUtilsAndStateTest {

    @Test
    fun `stringForTime formats zero, sub-hour, and multi-hour durations`() {
        assertEquals("00:00", PlayerUtils.stringForTime(0L))
        assertEquals("00:59", PlayerUtils.stringForTime(59_999L))
        assertEquals("01:05", PlayerUtils.stringForTime(65_000L))
        assertEquals("59:59", PlayerUtils.stringForTime(3_599_000L))
        assertEquals("1:00:00", PlayerUtils.stringForTime(3_600_000L))
        assertEquals("2:03:04", PlayerUtils.stringForTime((2 * 3600 + 3 * 60 + 4) * 1000L))
    }

    @Test
    fun `player default sensitivity and state defaults remain consistent`() {
        assertEquals(1, PlayerDefaults.toRealSensitivity(1))
        assertEquals(5, PlayerDefaults.toRealSensitivity(5))
        assertEquals(7, PlayerDefaults.toRealSensitivity(6))
        assertEquals(40, PlayerDefaults.toRealSensitivity(9))
        assertEquals(PlayerDefaults.DEF_PROGRESS_SLIDE_SENSITIVITY, PlayerDefaults.toRealSensitivity(99))

        val initial = PlayerUiState()
        assertEquals(PlayerState.IDLE, initial.state)
        assertEquals(PlayerDefaults.DEF_SPEED_INDEX, initial.speedIndex)
        assertEquals(1.0f, PlayerDefaults.speedArray[initial.speedIndex], 0.0001f)
        assertFalse(initial.isLooping)
        assertFalse(initial.isGestureLocked)
        assertFalse(initial.hasMedia)
        assertNull(initial.posterUrl)
    }
}
