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
fun dynamicColors(dark: Boolean): Colors = platformDynamicColors(dark = dark).correctMonetRoles()

/**
 * 修正 Monet 映射里被填错角色的三个字段（库缺陷，miuix 升级后复核移除）。
 *
 * 库侧 `MonetMapping.kt` 把三个角色接到了语义相反的来源上，动态取色下会改变可见行为：
 * - `onBackgroundVariant` 取 `roles.primary`：次要文字变强调色，层级消失；
 * - `disabledOnSurface` 取 `roles.onSurface`：禁用态与可用态同色，不可辨；
 * - `tertiaryContainerVariant` 取 `roles.onTertiaryContainer`：容器角色被填成文字色，作底色即高饱和块。
 * 该映射在 `ThemeController` 的 Monet 分支里生成（`keyColor == null` 时走 `platformDynamicColors`），
 * 不消费应用传入的色板，所以只能在拿到颜色之后 copy 修正，再由 `Theme.kt` 用
 * `MiuixTheme(colors = ...)` 重载把修正值交给组件。
 */
internal fun Colors.correctMonetRoles(): Colors = copy(
    onBackgroundVariant = onSurfaceVariantSummary,
    disabledOnSurface = opaqueOver(onSurface.copy(alpha = DISABLED_ALPHA), surface),
    tertiaryContainerVariant = tertiaryContainer,
)

/**
 * 把带 alpha 的前景压到背景上，得到不透明色。
 *
 * 组件库要求色板里全部字段不透明（MonetMapping 的 `ensureOpaqueOver` 同一算法）；
 * 动态取色的 surface 本身不透明，前景按 0.38 压上去后即为不透明结果。
 */
private fun opaqueOver(foreground: Color, background: Color): Color {
    val alpha = foreground.alpha
    if (alpha >= 1f) return foreground
    return Color(
        red = foreground.red * alpha + background.red * (1f - alpha),
        green = foreground.green * alpha + background.green * (1f - alpha),
        blue = foreground.blue * alpha + background.blue * (1f - alpha),
        alpha = 1f,
    )
}

/**
 * 禁用态前景的透明度：与 MonetMapping 里 disabledPrimary / disabledOnSecondary 等
 * disabled 角色一致。禁用控件不受 WCAG AA 约束（1.4.3 豁免），只需与可用态可辨。
 */
private const val DISABLED_ALPHA = 0.38f

/**
 * 纯黑（OLED）模式：替换背景与表面层级，其余角色保持组件库原值。
 *
 * `surfaceVariant` 必须一起下移：库深色色板里它等于 `surfaceContainer`（#242424），
 * 只改容器却留着它，纯黑页面上就会出现 #242424 灰块（卡片底、搜索栏、回复栏等 6 处消费）。
 * `secondaryContainer`（深色 #434343）不在本轮范围，纯黑下仍是灰块。
 */
fun Colors.toPureBlackColors(): Colors = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF1B1B1B),
    surfaceContainerHighest = Color(0xFF242424),
    // 与 surfaceContainer 同阶：库深色色板里它等于 surfaceContainer（#242424），
    // 不一起下移会在纯黑页面上留下 #242424 灰块。
    surfaceVariant = Color(0xFF111111),
)
