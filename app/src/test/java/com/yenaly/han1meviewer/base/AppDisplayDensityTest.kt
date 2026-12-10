// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.base

import android.content.res.Configuration
import android.util.DisplayMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.roundToInt

/**
 * 「显示大小」兼容密度：窗口像素宽度 / 整屏像素宽度决定是否降 density。
 *
 * 窗口宽度只接受调用方给出的真实窗口像素宽度（分屏 / 小窗 / 画中画下就是窗口自身宽度），
 * [AppDisplayDensity.applyTo] 不再按配置里的 dp 反推——独立窗口的底配置是整屏口径。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AppDisplayDensityTest {

    /** 常规机型：1080px 宽，系统「显示大小」把 density 放大到 3.4，逻辑宽度只剩 318dp。 */
    private val screenWidthPx = 1080
    private val inflatedDensity = 3.4f

    /** 宽屏机型：1440px 宽，系统「显示大小」放大到 4.5，逻辑宽度 320dp。 */
    private val wideScreenPx = 1440
    private val wideInflatedDensity = 4.5f

    // ---- resolve：四类窗口 + 比例边界 ----

    @Test
    fun `全屏窗口按最小逻辑宽度降低 density`() {
        assertEquals(
            3.0f,
            AppDisplayDensity.resolve(
                currentDensity = inflatedDensity,
                windowWidthPx = screenWidthPx,
                displayWidthPx = screenWidthPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    @Test
    fun `分屏对半窗口不降低 density`() {
        assertEquals(
            inflatedDensity,
            AppDisplayDensity.resolve(
                currentDensity = inflatedDensity,
                windowWidthPx = screenWidthPx / 2,
                displayWidthPx = screenWidthPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    @Test
    fun `小窗窗口不降低 density`() {
        assertEquals(
            inflatedDensity,
            AppDisplayDensity.resolve(
                currentDensity = inflatedDensity,
                windowWidthPx = 810,
                displayWidthPx = screenWidthPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    @Test
    fun `画中画窗口不降低 density`() {
        assertEquals(
            inflatedDensity,
            AppDisplayDensity.resolve(
                currentDensity = inflatedDensity,
                windowWidthPx = 360,
                displayWidthPx = screenWidthPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    @Test
    fun `窗口宽度恰为屏宽九成时按全屏处理`() {
        // 972 / 360dp
        assertEquals(
            2.7f,
            AppDisplayDensity.resolve(
                currentDensity = inflatedDensity,
                windowWidthPx = (screenWidthPx * 0.9f).roundToInt(),
                displayWidthPx = screenWidthPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    @Test
    fun `窗口宽度低于屏宽九成时不降 density`() {
        assertEquals(
            inflatedDensity,
            AppDisplayDensity.resolve(
                currentDensity = inflatedDensity,
                windowWidthPx = (screenWidthPx * 0.9f).roundToInt() - 1,
                displayWidthPx = screenWidthPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    // ---- resolve：第二组差异数据（宽屏机型，逻辑宽度本来就不低于 360dp） ----

    @Test
    fun `宽屏机型全屏且逻辑宽度足够时不降 density`() {
        assertEquals(
            3.0f,
            AppDisplayDensity.resolve(
                currentDensity = 3.0f,
                windowWidthPx = wideScreenPx,
                displayWidthPx = wideScreenPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    @Test
    fun `逻辑宽度恰为 360dp 时不降 density`() {
        assertEquals(
            4.0f,
            AppDisplayDensity.resolve(
                currentDensity = 4.0f,
                windowWidthPx = wideScreenPx,
                displayWidthPx = wideScreenPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    @Test
    fun `宽屏机型全屏且逻辑宽度不足时降低 density`() {
        assertEquals(
            4.0f,
            AppDisplayDensity.resolve(
                currentDensity = wideInflatedDensity,
                windowWidthPx = wideScreenPx,
                displayWidthPx = wideScreenPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    @Test
    fun `宽屏机型分屏对半仍不降 density`() {
        assertEquals(
            wideInflatedDensity,
            AppDisplayDensity.resolve(
                currentDensity = wideInflatedDensity,
                windowWidthPx = wideScreenPx / 2,
                displayWidthPx = wideScreenPx,
                enabled = true,
            ),
            DELTA,
        )
    }

    @Test
    fun `小屏机型全屏按自身宽度降低 density`() {
        assertEquals(
            2.0f,
            AppDisplayDensity.resolve(
                currentDensity = 3.2f,
                windowWidthPx = 720,
                displayWidthPx = 720,
                enabled = true,
            ),
            DELTA,
        )
    }

    // ---- resolve：开关与非法输入 ----

    @Test
    fun `关闭兼容开关时不降 density`() {
        assertEquals(
            inflatedDensity,
            AppDisplayDensity.resolve(
                currentDensity = inflatedDensity,
                windowWidthPx = screenWidthPx,
                displayWidthPx = screenWidthPx,
                enabled = false,
            ),
            DELTA,
        )
    }

    @Test
    fun `窗口或屏宽非法时保持当前 density`() {
        assertEquals(
            inflatedDensity,
            AppDisplayDensity.resolve(inflatedDensity, 0, screenWidthPx, true),
            DELTA,
        )
        assertEquals(
            inflatedDensity,
            AppDisplayDensity.resolve(inflatedDensity, screenWidthPx, 0, true),
            DELTA,
        )
    }

    // ---- applyTo：判定输入是窗口宽度，不是配置里的整屏 dp ----

    @Test
    fun `全屏窗口把 density 压到最小逻辑宽度并重算 dp`() {
        val config = configOf(screenWidthDp = 318, screenHeightDp = 686)
        val metrics = metricsOf(inflatedDensity)

        val changed = AppDisplayDensity.applyTo(
            config = config,
            metrics = metrics,
            windowWidthPx = screenWidthPx,
            displayWidthPx = screenWidthPx,
            enabled = true,
        )

        assertTrue(changed)
        assertEquals(480, config.densityDpi)
        assertEquals(360, config.screenWidthDp)
        assertEquals(777, config.screenHeightDp)
        assertEquals(360, config.smallestScreenWidthDp)
    }

    @Test
    fun `分屏窗口按窗口宽度判定且不写回配置`() {
        // 底配置是整屏口径（318dp × 3.4 ≈ 1080px），实际窗口只占一半
        val config = configOf(screenWidthDp = 318, screenHeightDp = 686)

        val changed = AppDisplayDensity.applyTo(
            config = config,
            metrics = metricsOf(inflatedDensity),
            windowWidthPx = 540,
            displayWidthPx = screenWidthPx,
            enabled = true,
        )

        assertFalse(changed)
        assertEquals(544, config.densityDpi)
        assertEquals(318, config.screenWidthDp)
        assertEquals(686, config.screenHeightDp)
    }

    @Test
    fun `窗口占屏宽恰为九成时写回配置`() {
        val config = configOf(screenWidthDp = 318, screenHeightDp = 686)

        val changed = AppDisplayDensity.applyTo(
            config = config,
            metrics = metricsOf(inflatedDensity),
            windowWidthPx = (screenWidthPx * 0.9f).roundToInt(),
            displayWidthPx = screenWidthPx,
            enabled = true,
        )

        assertTrue(changed)
        // 972 / 360dp × 160
        assertEquals(432, config.densityDpi)
        assertEquals(360, config.screenWidthDp)
    }

    @Test
    fun `写回后窗口像素宽度保持不变`() {
        val config = configOf(screenWidthDp = 318, screenHeightDp = 686)
        val metrics = metricsOf(inflatedDensity)

        assertTrue(
            AppDisplayDensity.applyTo(
                config = config,
                metrics = metrics,
                windowWidthPx = 1000,
                displayWidthPx = screenWidthPx,
                enabled = true,
            )
        )

        // dp × density 仍是窗口宽度，回读配置不会逐次漂移（densityDpi 取整允许 1px 误差）
        val windowPx = config.screenWidthDp * config.densityDpi / DisplayMetrics.DENSITY_DEFAULT.toFloat()
        assertEquals(1000f, windowPx, 1f)
    }

    @Test
    fun `宽屏机型按窗口宽度写回`() {
        val config = configOf(screenWidthDp = 320, screenHeightDp = 640)

        assertTrue(
            AppDisplayDensity.applyTo(
                config = config,
                metrics = metricsOf(wideInflatedDensity),
                windowWidthPx = wideScreenPx,
                displayWidthPx = wideScreenPx,
                enabled = true,
            )
        )

        assertEquals(640, config.densityDpi)
        assertEquals(360, config.screenWidthDp)
    }

    @Test
    fun `关闭开关时不写回配置`() {
        val config = configOf(screenWidthDp = 318, screenHeightDp = 686)

        val changed = AppDisplayDensity.applyTo(
            config = config,
            metrics = metricsOf(inflatedDensity),
            windowWidthPx = screenWidthPx,
            displayWidthPx = screenWidthPx,
            enabled = false,
        )

        assertFalse(changed)
        assertEquals(544, config.densityDpi)
        assertEquals(318, config.screenWidthDp)
    }

    @Test
    fun `窗口宽度非法时不写回配置`() {
        val config = configOf(screenWidthDp = 318, screenHeightDp = 686)

        val changed = AppDisplayDensity.applyTo(
            config = config,
            metrics = metricsOf(inflatedDensity),
            windowWidthPx = 0,
            displayWidthPx = screenWidthPx,
            enabled = true,
        )

        assertFalse(changed)
        assertEquals(544, config.densityDpi)
    }

    @Test
    fun `配置缺失窗口宽度时不写回配置`() {
        val config = configOf(screenWidthDp = 318, screenHeightDp = 686)
        config.screenWidthDp = Configuration.SCREEN_WIDTH_DP_UNDEFINED

        val changed = AppDisplayDensity.applyTo(
            config = config,
            metrics = metricsOf(inflatedDensity),
            windowWidthPx = screenWidthPx,
            displayWidthPx = screenWidthPx,
            enabled = true,
        )

        assertFalse(changed)
        assertEquals(544, config.densityDpi)
    }

    // ---- windowWidthPx：窗口 dp × 当前 density ----

    @Test
    fun `窗口像素宽度由窗口 dp 与当前 density 换算`() {
        assertEquals(540, AppDisplayDensity.windowWidthPx(configOf(196, 0), 2.755f))
        assertEquals(1081, AppDisplayDensity.windowWidthPx(configOf(318, 686), inflatedDensity))
    }

    @Test
    fun `窗口宽度未定义时返回 0`() {
        val undefined = Configuration().apply {
            screenWidthDp = Configuration.SCREEN_WIDTH_DP_UNDEFINED
        }
        assertEquals(0, AppDisplayDensity.windowWidthPx(undefined, inflatedDensity))
        assertEquals(0, AppDisplayDensity.windowWidthPx(configOf(318, 686), 0f))
    }

    private fun configOf(screenWidthDp: Int, screenHeightDp: Int): Configuration =
        Configuration().apply {
            this.screenWidthDp = screenWidthDp
            this.screenHeightDp = screenHeightDp
            this.smallestScreenWidthDp = screenWidthDp
            this.densityDpi = 544
        }

    private fun metricsOf(density: Float): DisplayMetrics = DisplayMetrics().apply {
        this.density = density
        this.densityDpi = (density * DisplayMetrics.DENSITY_DEFAULT).roundToInt()
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
