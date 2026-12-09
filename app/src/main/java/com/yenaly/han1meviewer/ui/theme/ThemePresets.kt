package com.yenaly.han1meviewer.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.theme.platformDynamicColors

/**
 * 配色来源：只保留动态取色与组件库默认色板，不再维护手写色板。
 *
 * [key] 是 AppSettings.themeColor 持久化的小写字符串；旧版手写色板键在读取时
 * 统一回落到 [DEFAULT]。
 */
enum class ThemeColorPreset(
    val displayNameRes: Int,
    val key: String,
) {
    /** 跟随系统动态取色（Monet）。 */
    SYSTEM(R.string.theme_color_system, "system"),

    /** 组件库（Miuix）提供的默认色板。 */
    DEFAULT(R.string.theme_color_default, "default");

    companion object {
        fun fromKey(key: String?): ThemeColorPreset =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** 组件库默认色板，两套皮肤共用同一份颜色。 */
fun libraryColors(dark: Boolean): Colors =
    if (dark) darkColorScheme() else lightColorScheme()

/** 跟随系统动态取色；低版本系统由组件库内部回落到默认种子色。 */
@Composable
fun dynamicColors(dark: Boolean): Colors = platformDynamicColors(dark = dark)

/**
 * 纯黑（OLED）模式：只替换背景与表面层级，其余角色保持组件库原值。
 */
fun Colors.toPureBlackColors(): Colors = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF1B1B1B),
    surfaceContainerHighest = Color(0xFF242424),
)
