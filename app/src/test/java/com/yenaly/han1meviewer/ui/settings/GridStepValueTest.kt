package com.yenaly.han1meviewer.ui.settings

import com.yenaly.han1meviewer.ui.settings.screen.GRID_MAX_VALUE
import com.yenaly.han1meviewer.ui.settings.screen.GRID_MIN_VALUE
import com.yenaly.han1meviewer.ui.settings.screen.stepGridValue
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 栅格配置弹窗「减 / 加」按钮的步进计算（T-e-38）。
 *
 * 断言的是夹取后的业务输出值：按钮连点必须止步于 1..12，
 * 而不是越过上限后只靠确认按钮拦住。
 */
class GridStepValueTest {

    @Test
    fun `常规整数步进在区间内正常增减`() {
        assertEquals(
            "整数模式下加一档",
            6f,
            stepGridValue(current = 5f, step = 1f, isIncrement = true),
            0.0001f,
        )
        assertEquals(
            "整数模式下减一档",
            4f,
            stepGridValue(current = 5f, step = 1f, isIncrement = false),
            0.0001f,
        )
    }

    @Test
    fun `小数步进按 0_1 递增`() {
        assertEquals(
            "小数模式（卡片数）加一档",
            4.3f,
            stepGridValue(current = 4.2f, step = 0.1f, isIncrement = true),
            0.0001f,
        )
        assertEquals(
            "小数模式（卡片数）减一档",
            4.1f,
            stepGridValue(current = 4.2f, step = 0.1f, isIncrement = false),
            0.0001f,
        )
    }

    @Test
    fun `边界加号在上限处不再增长`() {
        assertEquals(
            "已在 12 时继续加仍为 12",
            GRID_MAX_VALUE,
            stepGridValue(current = GRID_MAX_VALUE, step = 1f, isIncrement = true),
            0.0001f,
        )
        assertEquals(
            "11 加一档正好到上限 12",
            GRID_MAX_VALUE,
            stepGridValue(current = 11f, step = 1f, isIncrement = true),
            0.0001f,
        )
    }

    @Test
    fun `边界减号在下限处不再下降`() {
        assertEquals(
            "已在 1 时继续减仍为 1",
            GRID_MIN_VALUE,
            stepGridValue(current = GRID_MIN_VALUE, step = 1f, isIncrement = false),
            0.0001f,
        )
        assertEquals(
            "输入框残留 0 时减一档回到下限 1",
            GRID_MIN_VALUE,
            stepGridValue(current = 0f, step = 1f, isIncrement = false),
            0.0001f,
        )
    }

    @Test
    fun `边界小数步进同样受上下限约束`() {
        assertEquals(
            "小数模式在上限处不再增长",
            GRID_MAX_VALUE,
            stepGridValue(current = GRID_MAX_VALUE, step = 0.1f, isIncrement = true),
            0.0001f,
        )
        assertEquals(
            "小数模式在下限处不再下降",
            GRID_MIN_VALUE,
            stepGridValue(current = GRID_MIN_VALUE, step = 0.1f, isIncrement = false),
            0.0001f,
        )
    }
}
