// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.CouiTypography
import top.yukonga.miuix.kmp.theme.Colors

/**
 * Miuix [Colors] → COUI [CouiColorScheme] 的唯一映射点。
 *
 * 语义对齐规则：
 * - surface 为页面底色，container / menuSurface 取 surfaceContainer 作为容器/菜单底色。
 * - card 在浅色取 surfaceContainer（与 background == surface 拉开阶差），深色取 surfaceContainerHigh。
 * - accentOnSurface / menuCheckboxAccent 在深浅色统一取 primary，确保深色与纯黑表面下保持高对比度可读
 *   （避免借用深色下偏暗的 onPrimaryVariant 导致前景对比度不足）。
 */
fun couiColorSchemeOf(skinColors: Colors, isDark: Boolean): CouiColorScheme = CouiColorScheme(
    accent = skinColors.primary,
    onAccent = skinColors.onPrimary,
    surface = skinColors.surface,
    container = skinColors.surfaceContainer,
    onSurface = skinColors.onSurface,
    onSurfaceVariant = skinColors.onBackgroundVariant,
    outlineVariant = skinColors.dividerLine,
    accentOnSurface = skinColors.primary,
    menuSurface = skinColors.surfaceContainer,
    checkboxAccent = skinColors.primary,
    menuCheckboxAccent = skinColors.primary,
    background = skinColors.background,
    card = if (isDark) skinColors.surfaceContainerHigh else skinColors.surfaceContainer,
)

/** COUI 主题壳：色板从当前皮肤令牌派生，不引入第二套色板。 */
@Composable
fun CouiSkinTheme(
    colors: Colors,
    isDark: Boolean,
    content: @Composable () -> Unit,
) {
    val scheme = remember(colors, isDark) { couiColorSchemeOf(colors, isDark) }
    CouiTheme(
        darkTheme = isDark,
        colorScheme = scheme,
        typography = CouiTypography(),
        materialTint = Color.Transparent,
        content = content,
    )
}
