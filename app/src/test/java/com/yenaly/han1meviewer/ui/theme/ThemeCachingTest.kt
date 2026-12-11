// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.theme

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper
import com.yenaly.han1meviewer.ui.skin.AppThemeSettings
import com.yenaly.han1meviewer.ui.skin.LocalSkinTokens
import com.yenaly.han1meviewer.ui.skin.SkinTokens
import com.yenaly.han1meviewer.ui.skin.UiSkin
import com.yenaly.han1meviewer.ui.skin.resolveAppThemeSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * T-b-17：验证无关重组下不再重算 Monet 动态色板，也不重建 [ThemePalette] 与 [SkinTokens]。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class ThemeCachingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
    }

    @Test
    fun `unrelated recompositions reuse theme palette and skin tokens without rerunning monet`() {
        var unrelatedTick by mutableIntStateOf(0)
        var darkMode by mutableStateOf(false)
        var dynamicCalls = 0
        val observedPalettes = mutableListOf<ThemePalette>()
        val observedTokens = mutableListOf<SkinTokens>()

        composeRule.setContent {
            val tick = unrelatedTick
            val input = ThemePaletteInput(
                preset = ThemeColorPreset.SYSTEM,
                isDark = darkMode,
                pureBlack = false,
                systemDarkMode = darkMode,
            )
            val palette = rememberThemePalette(
                input = input,
                dynamicColorProvider = { isDark ->
                    dynamicCalls++
                    libraryColors(dark = isDark)
                },
            )
            observedPalettes.add(palette)
            val spec = resolveAppThemeSpec(
                settings = AppThemeSettings(
                    darkMode = if (darkMode) {
                        AppThemeSettings.DARK_MODE_ALWAYS_ON
                    } else {
                        AppThemeSettings.DARK_MODE_ALWAYS_OFF
                    },
                    useDynamicColor = true,
                ),
                systemInDarkTheme = darkMode,
                lightColors = palette.light,
                darkColors = palette.dark,
            )
            AppThemeHost(
                density = Density(1f),
                themeSpec = spec,
                skin = UiSkin.HYPEROS,
                skinColorsLight = palette.light,
                skinColorsDark = palette.dark,
            ) {
                @Suppress("UNUSED_VARIABLE")
                val forceRead = tick
                observedTokens.add(requireNotNull(LocalSkinTokens.current))
            }
        }
        composeRule.waitForIdle()
        assertEquals(1, dynamicCalls)
        val firstPalette = observedPalettes.last()
        val firstTokens = observedTokens.last()

        // 连续触发两次无关重组：Monet 计数不变，Palette 与 SkinTokens 实例完全复用
        composeRule.runOnUiThread { unrelatedTick = 1 }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { unrelatedTick = 2 }
        composeRule.waitForIdle()

        assertEquals("unrelated recomposition must not rerun dynamicColorProvider", 1, dynamicCalls)
        assertSame(firstPalette, observedPalettes.last())
        assertSame(firstTokens, observedTokens.last())

        // 切换深色模式：输入变化后必须重新计算并返回新实例
        composeRule.runOnUiThread { darkMode = true }
        composeRule.waitForIdle()

        assertEquals("changing dark mode must recompute dynamic palette", 2, dynamicCalls)
        assertNotSame(firstPalette, observedPalettes.last())
        assertNotSame(firstTokens, observedTokens.last())
    }
}
