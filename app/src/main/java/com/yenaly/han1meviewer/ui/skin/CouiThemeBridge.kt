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
 * 语义与参考实现（jm3 CouiTheme.kt）逐项对齐：COUI 的 surface 是"页面底色"、
 * container 是"卡片/控件底色"，因此 container 取 surfaceContainer；深色下
 * accentOnSurface / menuCheckboxAccent 用 onPrimaryVariant，保证在深底上仍可读。
 */
fun couiColorSchemeOf(skinColors: Colors, isDark: Boolean): CouiColorScheme = CouiColorScheme(
    accent = skinColors.primary,
    onAccent = skinColors.onPrimary,
    surface = skinColors.surface,
    container = skinColors.surfaceContainer,
    onSurface = skinColors.onSurface,
    onSurfaceVariant = skinColors.onBackgroundVariant,
    outlineVariant = skinColors.dividerLine,
    accentOnSurface = if (isDark) skinColors.onPrimaryVariant else skinColors.primary,
    menuSurface = skinColors.surfaceContainer,
    checkboxAccent = skinColors.primary,
    menuCheckboxAccent = if (isDark) skinColors.onPrimaryVariant else skinColors.primary,
    background = skinColors.background,
    card = if (isDark) skinColors.surfaceContainerHigh else skinColors.surface,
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
