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
 * accentOnSurface / menuCheckboxAccent 在深浅色统一取 primary，确保深色与纯黑表面下保持高对比度可读
 * （避免借用深色下偏暗的 onPrimaryVariant 导致前景对比度不足）。
 */
fun couiColorSchemeOf(skinColors: Colors): CouiColorScheme = CouiColorScheme(
    accent = skinColors.primary,
    onAccent = skinColors.onPrimary,
    surface = skinColors.background,
    container = skinColors.surfaceContainer,
    onSurface = skinColors.onSurface,
    onSurfaceVariant = skinColors.onBackgroundVariant,
    outlineVariant = skinColors.dividerLine,
    accentOnSurface = skinColors.primary,
    menuSurface = skinColors.surfaceContainer,
    checkboxAccent = skinColors.primary,
    menuCheckboxAccent = skinColors.primary,
    background = skinColors.surface,
    card = skinColors.surfaceContainer,
)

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
