package com.yenaly.han1meviewer.screenshot

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.yenaly.han1meviewer.ui.skin.AppThemeSettings
import com.yenaly.han1meviewer.ui.skin.CouiSkinTheme
import com.yenaly.han1meviewer.ui.skin.LocalSkinTokens
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.SkinTokens
import com.yenaly.han1meviewer.ui.skin.UiSkin
import com.yenaly.han1meviewer.ui.skin.resolveAppThemeSpec
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import com.yenaly.han1meviewer.ui.theme.colorScheme
import com.yenaly.han1meviewer.ui.theme.toMiuixColors
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 截图用的皮肤壳：Miuix → COUI → 皮肤 CompositionLocal → M3。
 *
 * 装配顺序与生产环境 AppThemeHost 一致，但不经过 Activity / DataStore，保证截图确定性。
 * [SkinScreenshotTest] 与 [ComponentDualSkinScreenshotTest] 共用同一份装配，避免两条截图
 * 链路的皮肤令牌漂移。
 *
 * @param skin 当前皮肤，组件通过 [LocalUiSkin] 读取并选择渲染分支
 * @param dark 强制暗色（不跟随系统）
 * @param fontScale 非空时按该字号比例覆盖 [LocalDensity]
 */
@Composable
internal fun SkinHarness(
    skin: UiSkin,
    dark: Boolean = false,
    fontScale: Float? = null,
    content: @Composable () -> Unit,
) {
    val lightColors: Colors = ThemeColorPreset.DEFAULT.colorScheme(darkTheme = false)
        .toMiuixColors(dark = false)
    val darkColors: Colors = ThemeColorPreset.DEFAULT.colorScheme(darkTheme = true)
        .toMiuixColors(dark = true)
    val spec = resolveAppThemeSpec(
        settings = AppThemeSettings(
            darkMode = if (dark) {
                AppThemeSettings.DARK_MODE_ALWAYS_ON
            } else {
                AppThemeSettings.DARK_MODE_ALWAYS_OFF
            },
        ),
        systemInDarkTheme = dark,
        lightColors = lightColors,
        darkColors = darkColors,
    )
    val currentDensity = LocalDensity.current
    val density = if (fontScale == null) {
        currentDensity
    } else {
        Density(density = currentDensity.density, fontScale = fontScale)
    }
    // Robolectric 的 Skia 不支持 squircle 的 AGSL RuntimeShader，截图环境统一回落圆角渲染
    CompositionLocalProvider(LocalDensity provides density, LocalSquircleEnabled provides false) {
        MiuixTheme(controller = spec.toThemeController()) {
            CouiSkinTheme(colors = spec.colors(), isDark = spec.resolvedDark) {
                CompositionLocalProvider(
                    LocalUiSkin provides skin,
                    LocalSkinTokens provides SkinTokens(
                        id = skin,
                        lightColors = lightColors,
                        darkColors = darkColors,
                    ),
                ) {
                    MaterialTheme(
                        colorScheme = if (dark) darkColorScheme() else lightColorScheme(),
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            content()
                        }
                    }
                }
            }
        }
    }
}
