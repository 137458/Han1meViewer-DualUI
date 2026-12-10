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

/**
 * 组件库默认色板，两套皮肤共用同一份颜色。
 *
 * 库默认色板有 6 组前景/背景配对低于 WCAG AA 4.5:1（浅色 6 组、深色 5 组），
 * 这里集中用 copy 覆盖这些前景角色；每行末尾是覆盖后的对比度
 * （前景 / 该角色实际承载的背景角色）。
 * 覆盖只在 [ThemeColorPreset.DEFAULT] 生效：[ThemeColorPreset.SYSTEM] 走
 * [dynamicColors]，颜色由平台 Monet 色板决定，不消费这里的值。
 */
fun libraryColors(dark: Boolean): Colors =
    if (dark) {
        // 库缺陷补偿，miuix 升级后复核移除。
        darkColorScheme().copy(
            onSurfaceContainerHigh = Color(0xFF8B8B8B), // 4.56:1 / surfaceContainerHigh
            onSecondaryContainer = Color(0xFFB0B0B0), // 4.56:1 / secondaryContainer
            onSurfaceContainerVariant = Color(0xFF8F8F8F), // 4.80:1 / surfaceContainer
            onBackgroundVariant = Color(0xFF838AA4), // 4.54:1 / background
            disabledOnSurface = Color(0xFF757575), // 4.56:1 / surface
        )
    } else {
        // 库缺陷补偿，miuix 升级后复核移除。
        lightColorScheme().copy(
            onSurfaceContainerHigh = Color(0xFF686868), // 4.55:1 / surfaceContainerHigh
            onSecondaryContainer = Color(0xFF6D6D6D), // 4.54:1 / secondaryContainer
            onSurfaceContainerVariant = Color(0xFF767676), // 4.54:1 / surfaceContainer
            onBackgroundVariant = Color(0xFF6E748B), // 4.63:1 / background
            disabledOnSurface = Color(0xFF717171), // 4.56:1 / surface
            primary = Color(0xFF2C72E0), // 4.58:1 / background
        )
    }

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
