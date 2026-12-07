package com.yenaly.han1meviewer.ui.theme

import android.app.Activity
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.yenaly.han1meviewer.base.AppDisplayDensity
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.base.displayRealWidthPx
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.AppearanceSettings
import com.yenaly.han1meviewer.ui.skin.AppThemeSettings
import com.yenaly.han1meviewer.ui.skin.AppThemeSpec
import com.yenaly.han1meviewer.ui.skin.CouiSkinTheme
import com.yenaly.han1meviewer.ui.skin.LocalSkinTokens
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.SkinTokens
import com.yenaly.han1meviewer.ui.skin.UiSkin
import com.yenaly.han1meviewer.ui.skin.resolveAppThemeSpec
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

/** 外观的解析视图：原始值来自 AppSettings.appearance，字体缩放在这里转成枚举。 */
data class AppearanceState(
    val darkMode: String,
    val themeColor: String?,
    val pureBlack: Boolean,
    val language: String,
    val fontScale: AppFontScale,
    val ignoreSystemDisplaySize: Boolean,
    val uiSkin: String,
)

fun AppearanceSettings.toAppearanceState() = AppearanceState(
    darkMode = darkMode,
    themeColor = themeColor,
    pureBlack = pureBlack,
    language = language,
    fontScale = AppFontScale.fromKey(fontScale),
    ignoreSystemDisplaySize = ignoreSystemDisplaySize,
    uiSkin = uiSkin,
)

@Composable
fun HanimeTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val settings by AppDataStore.settings.state.collectAsState()
    val appearance = settings.appearance.toAppearanceState()
    val configuration = LocalConfiguration.current
    // 取系统模式，而不是 Activity 当前被 AppCompat 覆盖过的 uiMode：
    // 从 always_on/off 切到 follow_system 时能立即拿到系统真实状态，
    // 不用等下一次 applyDarkModeFromPreferences 更新配置。
    val systemDarkMode = (Resources.getSystem().configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val isDark = darkTheme ?: when (appearance.darkMode) {
        "always_on" -> true
        "always_off" -> false
        else -> systemDarkMode
    }
    // 外部显式覆写 darkTheme 时，同步构造有效的 darkMode 传给 resolveAppThemeSpec，
    // 保证 colorSchemeMode / pureBlack 与 resolvedDark 一致，不产生模式冲突。
    val effectiveDarkMode = when (darkTheme) {
        true -> AppThemeSettings.DARK_MODE_ALWAYS_ON
        false -> AppThemeSettings.DARK_MODE_ALWAYS_OFF
        null -> appearance.darkMode
    }
    val preset = ThemeColorPreset.fromKey(appearance.themeColor)

    // 双皮肤：预设色板换算成 Miuix Colors，再交给 AppThemeSpec 统一装配。
    // SYSTEM 仅在当前命中的明暗分支按需取色，避免每次重组双次调用 platformDynamicColors；
    // 深色下 pureBlack 同时作用于两套皮肤，并在 SYSTEM + pureBlack + isDark 时关闭动态模式标记，
    // 让 Miuix ThemeController 走 ColorSchemeMode.Dark 消费已叠加纯黑处理的 skinColorsDark。
    val skinColorsLight = if (preset == ThemeColorPreset.SYSTEM && isDark) {
        miuixLightColorScheme()
    } else {
        resolvePresetPalette(preset, darkTheme = false).toMiuixColors(dark = false)
    }
    val skinColorsDark = if (preset == ThemeColorPreset.SYSTEM && !isDark) {
        miuixDarkColorScheme()
    } else {
        val darkPalette = resolvePresetPalette(preset, darkTheme = true)
        (if (appearance.pureBlack) darkPalette.toPureBlackPalette() else darkPalette)
            .toMiuixColors(dark = true)
    }
    val usePureBlackDynamicFallback =
        preset == ThemeColorPreset.SYSTEM && appearance.pureBlack && isDark
    val resolvedThemeSpec = resolveAppThemeSpec(
        settings = AppThemeSettings(
            darkMode = effectiveDarkMode,
            pureBlack = appearance.pureBlack,
            useDynamicColor = preset == ThemeColorPreset.SYSTEM && !usePureBlackDynamicFallback,
        ),
        systemInDarkTheme = systemDarkMode,
        lightColors = skinColorsLight,
        darkColors = skinColorsDark,
    )
    val skin = UiSkin.fromKey(appearance.uiSkin)

    // 取系统原始值，而不是 Activity 的 Configuration：AppLocale.wrap 会把旧的
    // 字体/密度覆盖写进 Activity，切换设置后不重建时那份值已经过期。
    val systemMetrics = Resources.getSystem().displayMetrics
    val fontScale = remember(configuration, appearance.fontScale) {
        AppFontScale.resolve(
            Resources.getSystem().configuration.fontScale,
            appearance.fontScale
        )
    }
    val compatEnabled = appearance.ignoreSystemDisplaySize && !LocalInspectionMode.current

    SyncSystemBars(
        backgroundColor = if (isDark) skinColorsDark.background else skinColorsLight.background,
    )

    // 运行时覆盖分两路：LocalContext/LocalConfiguration 让主内容立刻读到新配置；
    // applyRuntimeConfiguration 写回 Activity Resources，覆盖不走 LocalContext 的 Dialog/Popup/BottomSheet。
    val inspection = LocalInspectionMode.current
    val baseContext = LocalContext.current
    val runtimeConfigContext = remember(
        baseContext,
        configuration,
        appearance.language,
        appearance.fontScale,
        appearance.ignoreSystemDisplaySize,
        inspection,
    ) {
        if (inspection) baseContext else AppLocale.wrapForRuntime(baseContext)
    }
    val localContext = remember(baseContext, runtimeConfigContext, inspection) {
        if (inspection) {
            baseContext
        } else {
            AppLocale.configurationContext(baseContext, runtimeConfigContext)
        }
    }
    // 深拷贝：Resources.getConfiguration() 是会被原地修改的活对象，不能直接当 LocalConfiguration。
    val runtimeConfiguration = remember(runtimeConfigContext, inspection, configuration) {
        if (inspection) configuration
        else Configuration(runtimeConfigContext.resources.configuration)
    }

    // 设置变化时写回；系统配置变更由 BaseFragmentActivity.onConfigurationChanged 负责。
    LaunchedEffect(runtimeConfigContext) {
        if (!inspection) {
            AppLocale.applyRuntimeConfiguration(baseContext)
        }
    }

    CompositionLocalProvider(
        LocalContext provides localContext,
        LocalConfiguration provides runtimeConfiguration,
    ) {
        // 密度同时兼容「显示大小」：以系统 density 为输入，而不是当前窗口已经
        // 被 AppLocale.wrap 调整过的 density，这样开/关设置时不会叠加。
        // 折叠 / 分屏等不重建 Activity 的窗口尺寸变化也在这里刷新。
        BoxWithConstraints {
            val resolvedDensity = if (compatEnabled) {
                val displayWidthPx = remember(LocalConfiguration.current) {
                    displayRealWidthPx()
                }
                AppDisplayDensity.resolve(
                    currentDensity = systemMetrics.density,
                    windowWidthPx = constraints.maxWidth,
                    displayWidthPx = displayWidthPx,
                    enabled = true,
                )
            } else {
                systemMetrics.density
            }
            val appDensity = remember(resolvedDensity, fontScale) {
                Density(resolvedDensity, fontScale)
            }
            AppThemeHost(
                density = appDensity,
                themeSpec = resolvedThemeSpec,
                skin = skin,
                skinColorsLight = skinColorsLight,
                skinColorsDark = skinColorsDark,
                content = content,
            )
        }
    }
}

/**
 * 按预设解析出色板；SYSTEM 预设走动态取色（低版本由 Miuix 内部回落），其余取手写色板。
 */
@Composable
private fun resolvePresetPalette(preset: ThemeColorPreset, darkTheme: Boolean): ThemePalette =
    when (preset) {
        ThemeColorPreset.SYSTEM -> dynamicColorScheme(darkTheme)
        else -> preset.colorScheme(darkTheme)
    }

/**
 * 主题装配壳：Miuix（HyperOS）→ COUI（ColorOS 色板派生）→ 皮肤 CompositionLocal。
 *
 * 用覆盖后的 [density] 提供 `LocalDensity`；对已覆盖的输入再算一次结果不变，嵌套调用安全。
 * 三层壳只提供各自的 CompositionLocal，颜色全部来自 Miuix 色板，不再有第四层主题。
 */
@Composable
private fun AppThemeHost(
    density: Density,
    themeSpec: AppThemeSpec,
    skin: UiSkin,
    skinColorsLight: Colors,
    skinColorsDark: Colors,
    content: @Composable () -> Unit,
) {
    val controller = remember(themeSpec) { themeSpec.toThemeController() }
    val skinTokens = remember(skin, skinColorsLight, skinColorsDark) {
        SkinTokens(id = skin, lightColors = skinColorsLight, darkColors = skinColorsDark)
    }
    CompositionLocalProvider(LocalDensity provides density) {
        MiuixTheme(controller = controller) {
            CouiSkinTheme(colors = themeSpec.colors(), isDark = themeSpec.resolvedDark) {
                CompositionLocalProvider(
                    LocalUiSkin provides skin,
                    LocalSkinTokens provides skinTokens,
                    content = content,
                )
            }
        }
    }
}

/**
 * 纯黑（OLED）模式：保留主题色的同时，将背景与表面色替换为纯黑，
 * 以在 OLED 屏幕上实现熄屏省电效果。
 */
internal fun ThemePalette.toPureBlackPalette(): ThemePalette = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF1B1B1B),
    surfaceContainerHighest = Color(0xFF242424),
)

/**
 * 主题切换不再重建 Activity，`enableEdgeToEdge` 初始化时算好的系统栏图标颜色
 * 不会自动更新。这里按当前背景亮度决定图标明暗，切换主题时随组合一起刷新。
 */
@Composable
private fun SyncSystemBars(backgroundColor: Color) {
    val lightIcons = backgroundColor.luminance() > 0.5f
    val view = LocalView.current
    if (view.isInEditMode) return
    val activity = view.context.findActivityOrNull<Activity>() ?: return
    LaunchedEffect(lightIcons) {
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = lightIcons
            isAppearanceLightNavigationBars = lightIcons
        }
    }
}
