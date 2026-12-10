// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.CouiTypography
import top.yukonga.miuix.kmp.theme.Colors

/**
 * Miuix [Colors] → COUI [CouiColorScheme] 的唯一映射点。
 *
 * 两套库的「页面底色」角色名相反，桥接层按角色语义对调，而不是按字段名对齐：
 * - Miuix 的页面底色是 `surface`（`basic/Scaffold.kt` 的 `containerColor` 默认值），
 *   `background` 只作底部弹层 / 弹窗的内容底色（`layout/BottomSheetContentLayout.kt`、
 *   `layout/DialogContentLayout.kt` 的 `backgroundColor()`）。
 * - COUI 的 `background` 才是页面底色（`layout/Scaffold.kt` 的 `containerColor` 默认值、
 *   `navigation3/PredictiveBackNavDisplay.kt` 的页面底色），`surface` 是菜单与弹窗按钮的表面材质底色。
 * 因此：COUI `background` ← Miuix `surface`，COUI `surface` ← Miuix `background`。
 *
 * 容器 / 菜单 / 卡片统一取 `surfaceContainer`：浅色页面（#F7F7F7）上是白色卡片，
 * 深色页面（纯黑）上是 #242424 容器，两套明暗都有阶差；`surfaceContainerHigh` 在深色下与
 * `surfaceContainer` 同为 #242424，不产生额外阶差，故不按明暗分档。
 *
 * onSurfaceVariant（COUI 的分组标题 / 页脚 / 说明 / 占位符）取 Miuix 的 `onSurfaceVariantSummary`，
 * 也就是 MD3 的 `onSurfaceVariant`：动态取色下它是不透明的次要文字色（浅 #49454F / 深 #CAC4D0），
 * 预设色板下是 0.6 alpha 的次要文字（压到白底 5.74:1、压到 #242424 4.99:1）。
 * 不能接 `onBackgroundVariant`：动态取色下该角色被库填成 `roles.primary`（次要文字变强调色），
 * 即使预设色板下修正过，压到 COUI 页面底色 #F7F7F7 也只有 4.35:1，低于 AA。
 *
 * accentOnSurface（菜单项主色文字）由 [readableAccent] 派生：主色直接当文字色时，
 * 浅色页面（#F7F7F7）只有 4.27:1、深色容器（#242424）只有 3.85:1，低于 AA；
 * 这里按页面明暗向黑 / 白逐档混合到 ≥ 4.5:1（与 COUI 自身「深色提亮强调色」的策略一致），
 * 不需要改动的配色原样返回。
 */
fun couiColorSchemeOf(skinColors: Colors): CouiColorScheme {
    val accentOnSurface = readableAccent(
        accent = skinColors.primary,
        backdrops = listOf(
            skinColors.surface,
            skinColors.background,
            skinColors.surfaceContainer,
        ),
    )
    return CouiColorScheme(
        accent = skinColors.primary,
        onAccent = skinColors.onPrimary,
        surface = skinColors.background,
        container = skinColors.surfaceContainer,
        onSurface = skinColors.onSurface,
        onSurfaceVariant = skinColors.onSurfaceVariantSummary,
        outlineVariant = skinColors.dividerLine,
        accentOnSurface = accentOnSurface,
        menuSurface = skinColors.surfaceContainer,
        checkboxAccent = skinColors.primary,
        menuCheckboxAccent = skinColors.primary,
        background = skinColors.surface,
        card = skinColors.surfaceContainer,
    )
}

/**
 * 强调前景色按页面明暗可读到 WCAG AA。
 *
 * 以所有承载底色（[backdrops]）的平均亮度决定混合方向：暗底向白提亮、亮底向黑压深，
 * 按 5% 步进取第一档让每一档底色都 ≥ [minRatio] 的颜色；已经达标的原色原样返回。
 */
internal fun readableAccent(
    accent: Color,
    backdrops: List<Color>,
    minRatio: Double = MIN_ACCENT_CONTRAST,
): Color {
    if (backdrops.all { contrastRatio(accent, it) >= minRatio }) return accent
    val towardsLight = backdrops.sumOf { it.luminance().toDouble() } / backdrops.size < 0.5
    val target = if (towardsLight) Color.White else Color.Black
    for (step in 1..ACCENT_MIX_STEPS) {
        val mixed = blend(accent, target, step * ACCENT_MIX_STEP)
        if (backdrops.all { contrastRatio(mixed, it) >= minRatio }) return mixed
    }
    return target
}

private fun contrastRatio(foreground: Color, background: Color): Double {
    val fg = foreground.luminance().toDouble()
    val bg = background.luminance().toDouble()
    return (maxOf(fg, bg) + 0.05) / (minOf(fg, bg) + 0.05)
}

private fun blend(from: Color, to: Color, fraction: Float): Color = Color(
    red = from.red + (to.red - from.red) * fraction,
    green = from.green + (to.green - from.green) * fraction,
    blue = from.blue + (to.blue - from.blue) * fraction,
    alpha = 1f,
)

/** WCAG AA 正文（< 18pt / < 14pt 粗体）对比度下限。 */
private const val MIN_ACCENT_CONTRAST = 4.5

private const val ACCENT_MIX_STEP = 0.05f
private const val ACCENT_MIX_STEPS = 20

/** COUI 主题壳：色板从当前皮肤令牌派生，不引入第二套色板。 */
@Composable
fun CouiSkinTheme(
    colors: Colors,
    isDark: Boolean,
    content: @Composable () -> Unit,
) {
    val scheme = remember(colors) { couiColorSchemeOf(colors) }
    CouiTheme(
        darkTheme = isDark,
        colorScheme = scheme,
        typography = CouiTypography(),
        materialTint = Color.Transparent,
        content = content,
    )
}
