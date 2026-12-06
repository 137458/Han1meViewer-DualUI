// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

/**
 * 主题设置的纯数据视图。刻意不 import androidx.compose.runtime，也不依赖
 * Material 3：解析逻辑必须能在普通 JVM 单测里跑（见总计划书 §3.2 / §3.4 R5）。
 */
data class AppThemeSettings(
    val darkMode: String = DARK_MODE_ALWAYS_OFF,
    val pureBlack: Boolean = false,
    val useDynamicColor: Boolean = false,
    val paletteStyle: ThemePaletteStyle = ThemePaletteStyle.TonalSpot,
    val colorSpec: ThemeColorSpec = ThemeColorSpec.Spec2021,
    val keyColor: Color? = null,
) {
    companion object {
        const val DARK_MODE_ALWAYS_ON = "always_on"
        const val DARK_MODE_ALWAYS_OFF = "always_off"
    }
}

/**
 * 解析结果：Miuix [ThemeController] 的全部入参 + 最终明暗。
 * [lightColors] / [darkColors] 由 ui/theme 从既有 10 套 M3 色板换算而来，这里不做二次色板计算。
 */
data class AppThemeSpec(
    val colorSchemeMode: ColorSchemeMode,
    val keyColor: Color?,
    val paletteStyle: ThemePaletteStyle,
    val colorSpec: ThemeColorSpec,
    val pureBlack: Boolean,
    val resolvedDark: Boolean,
    val lightColors: Colors,
    val darkColors: Colors,
) {
    fun colors(): Colors = if (resolvedDark) darkColors else lightColors

    fun toThemeController(): ThemeController = ThemeController(
        colorSchemeMode = colorSchemeMode,
        lightColors = lightColors,
        darkColors = darkColors,
        keyColor = keyColor,
        colorSpec = colorSpec,
        paletteStyle = paletteStyle,
        isDark = resolvedDark,
    )
}

/**
 * 把设置解析成可装配的 [AppThemeSpec]。
 *
 * - 明暗：always_on / always_off 强制，其余跟随 [systemInDarkTheme]。
 * - 配色模式：动态取色（SYSTEM 预设）走 Monet 三态，手写色板走 Light / Dark。
 */
fun resolveAppThemeSpec(
    settings: AppThemeSettings,
    systemInDarkTheme: Boolean,
    lightColors: Colors,
    darkColors: Colors,
): AppThemeSpec {
    val resolvedDark = when (settings.darkMode) {
        AppThemeSettings.DARK_MODE_ALWAYS_ON -> true
        AppThemeSettings.DARK_MODE_ALWAYS_OFF -> false
        else -> systemInDarkTheme
    }
    val followsSystem = settings.darkMode != AppThemeSettings.DARK_MODE_ALWAYS_ON &&
        settings.darkMode != AppThemeSettings.DARK_MODE_ALWAYS_OFF
    val mode = when {
        settings.useDynamicColor -> if (followsSystem) {
            ColorSchemeMode.MonetSystem
        } else if (resolvedDark) {
            ColorSchemeMode.MonetDark
        } else {
            ColorSchemeMode.MonetLight
        }

        resolvedDark -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.Light
    }
    return AppThemeSpec(
        colorSchemeMode = mode,
        keyColor = settings.keyColor,
        paletteStyle = settings.paletteStyle,
        colorSpec = settings.colorSpec,
        pureBlack = settings.pureBlack && resolvedDark,
        resolvedDark = resolvedDark,
        lightColors = lightColors,
        darkColors = darkColors,
    )
}
