package com.yenaly.han1meviewer.ui.theme

import android.app.Activity
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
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
    val preset = ThemeColorPreset.fromKey(appearance.themeColor)
    val lightPresetColorScheme = resolvePresetColorScheme(preset, darkTheme = false)
    val darkPresetColorScheme = resolvePresetColorScheme(preset, darkTheme = true)
    val targetColorScheme = if (isDark) {
        if (appearance.pureBlack) darkPresetColorScheme.toPureBlackColorScheme()
        else darkPresetColorScheme
    } else {
        lightPresetColorScheme
    }
    val colorScheme = animateColorScheme(targetColorScheme)

    // 双主题：M3 色板换算成 Miuix Colors，再交给 AppThemeSpec 统一装配。
    // 深色下 pureBlack 同时作用于两套皮肤，避免 M3 纯黑而 Miuix 仍是灰黑。
    val skinColorsLight = lightPresetColorScheme.toMiuixColors(dark = false)
    val skinColorsDark =
        (if (appearance.pureBlack) darkPresetColorScheme.toPureBlackColorScheme()
        else darkPresetColorScheme).toMiuixColors(dark = true)
    val themeSpec = resolveAppThemeSpec(
        settings = AppThemeSettings(
            darkMode = appearance.darkMode,
            pureBlack = appearance.pureBlack,
            useDynamicColor = preset == ThemeColorPreset.SYSTEM,
        ),
        systemInDarkTheme = systemDarkMode,
        lightColors = skinColorsLight,
        darkColors = skinColorsDark,
    )
    // darkTheme 参数强制明暗时，以 isDark 为准（AppThemeSpec 只看设置项）。
    val resolvedThemeSpec =
        if (themeSpec.resolvedDark == isDark) themeSpec else themeSpec.copy(resolvedDark = isDark)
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

    SyncSystemBars(backgroundColor = colorScheme.background)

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
                colorScheme = colorScheme,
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
 * 按预设解析出 M3 色板；SYSTEM 预设走动态取色，低版本回落 DEFAULT。
 */
@Composable
private fun resolvePresetColorScheme(preset: ThemeColorPreset, darkTheme: Boolean): ColorScheme =
    when (preset) {
        ThemeColorPreset.SYSTEM -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicColorScheme(darkTheme)
            } else {
                ThemeColorPreset.DEFAULT.colorScheme(darkTheme)
            }
        }

        else -> preset.colorScheme(darkTheme)
    }

/**
 * 主题装配壳：Miuix（HyperOS）→ COUI（ColorOS 色板派生）→ Material 3（过渡期）。
 *
 * 用覆盖后的 [density] 提供 `LocalDensity`；对已覆盖的输入再算一次结果不变，嵌套调用安全。
 * 三层壳只提供各自的 CompositionLocal，不改变任何 Material 3 渲染路径。
 */
@Composable
private fun AppThemeHost(
    colorScheme: ColorScheme,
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
                ) {
                    MaterialTheme(
                        colorScheme = colorScheme,
                        typography = Typography(),
                        shapes = Shapes(),
                        content = content,
                    )
                }
            }
        }
    }
}

private val ThemeColorAnimationSpec: AnimationSpec<Color> =
    tween(durationMillis = 320, easing = FastOutSlowInEasing)

/**
 * 把整套 Material ColorScheme 从当前值补间到目标值，避免主题色/夜间模式突变。
 * 初始组合时 [animateColorAsState] 直接以目标值为起点，不会启动动画。
 */
@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = animateSchemeColor(target.primary, "primary"),
    onPrimary = animateSchemeColor(target.onPrimary, "onPrimary"),
    primaryContainer = animateSchemeColor(target.primaryContainer, "primaryContainer"),
    onPrimaryContainer = animateSchemeColor(target.onPrimaryContainer, "onPrimaryContainer"),
    inversePrimary = animateSchemeColor(target.inversePrimary, "inversePrimary"),
    secondary = animateSchemeColor(target.secondary, "secondary"),
    onSecondary = animateSchemeColor(target.onSecondary, "onSecondary"),
    secondaryContainer = animateSchemeColor(target.secondaryContainer, "secondaryContainer"),
    onSecondaryContainer = animateSchemeColor(
        target.onSecondaryContainer,
        "onSecondaryContainer"
    ),
    tertiary = animateSchemeColor(target.tertiary, "tertiary"),
    onTertiary = animateSchemeColor(target.onTertiary, "onTertiary"),
    tertiaryContainer = animateSchemeColor(target.tertiaryContainer, "tertiaryContainer"),
    onTertiaryContainer = animateSchemeColor(
        target.onTertiaryContainer,
        "onTertiaryContainer"
    ),
    background = animateSchemeColor(target.background, "background"),
    onBackground = animateSchemeColor(target.onBackground, "onBackground"),
    surface = animateSchemeColor(target.surface, "surface"),
    onSurface = animateSchemeColor(target.onSurface, "onSurface"),
    surfaceVariant = animateSchemeColor(target.surfaceVariant, "surfaceVariant"),
    onSurfaceVariant = animateSchemeColor(target.onSurfaceVariant, "onSurfaceVariant"),
    surfaceTint = animateSchemeColor(target.surfaceTint, "surfaceTint"),
    inverseSurface = animateSchemeColor(target.inverseSurface, "inverseSurface"),
    inverseOnSurface = animateSchemeColor(target.inverseOnSurface, "inverseOnSurface"),
    error = animateSchemeColor(target.error, "error"),
    onError = animateSchemeColor(target.onError, "onError"),
    errorContainer = animateSchemeColor(target.errorContainer, "errorContainer"),
    onErrorContainer = animateSchemeColor(target.onErrorContainer, "onErrorContainer"),
    outline = animateSchemeColor(target.outline, "outline"),
    outlineVariant = animateSchemeColor(target.outlineVariant, "outlineVariant"),
    scrim = animateSchemeColor(target.scrim, "scrim"),
    surfaceBright = animateSchemeColor(target.surfaceBright, "surfaceBright"),
    surfaceDim = animateSchemeColor(target.surfaceDim, "surfaceDim"),
    surfaceContainer = animateSchemeColor(target.surfaceContainer, "surfaceContainer"),
    surfaceContainerHigh = animateSchemeColor(
        target.surfaceContainerHigh,
        "surfaceContainerHigh"
    ),
    surfaceContainerHighest = animateSchemeColor(
        target.surfaceContainerHighest,
        "surfaceContainerHighest"
    ),
    surfaceContainerLow = animateSchemeColor(target.surfaceContainerLow, "surfaceContainerLow"),
    surfaceContainerLowest = animateSchemeColor(
        target.surfaceContainerLowest,
        "surfaceContainerLowest"
    ),
    primaryFixed = animateSchemeColor(target.primaryFixed, "primaryFixed"),
    primaryFixedDim = animateSchemeColor(target.primaryFixedDim, "primaryFixedDim"),
    onPrimaryFixed = animateSchemeColor(target.onPrimaryFixed, "onPrimaryFixed"),
    onPrimaryFixedVariant = animateSchemeColor(
        target.onPrimaryFixedVariant,
        "onPrimaryFixedVariant"
    ),
    secondaryFixed = animateSchemeColor(target.secondaryFixed, "secondaryFixed"),
    secondaryFixedDim = animateSchemeColor(target.secondaryFixedDim, "secondaryFixedDim"),
    onSecondaryFixed = animateSchemeColor(target.onSecondaryFixed, "onSecondaryFixed"),
    onSecondaryFixedVariant = animateSchemeColor(
        target.onSecondaryFixedVariant,
        "onSecondaryFixedVariant"
    ),
    tertiaryFixed = animateSchemeColor(target.tertiaryFixed, "tertiaryFixed"),
    tertiaryFixedDim = animateSchemeColor(target.tertiaryFixedDim, "tertiaryFixedDim"),
    onTertiaryFixed = animateSchemeColor(target.onTertiaryFixed, "onTertiaryFixed"),
    onTertiaryFixedVariant = animateSchemeColor(
        target.onTertiaryFixedVariant,
        "onTertiaryFixedVariant"
    ),
)

@Composable
private fun animateSchemeColor(target: Color, label: String): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = ThemeColorAnimationSpec,
        label = label,
    ).value

/**
 * 主题切换不再重建 Activity，`enableEdgeToEdge` 初始化时算好的系统栏图标颜色
 * 不会自动更新。这里跟随动画中的背景亮度，在跨过中间灰时切换一次，避免
 * 颜色还在过渡时图标就突然反色。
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

/**
 * 纯黑（OLED）模式：保留主题色的同时，将背景与表面色替换为纯黑，
 * 以在 OLED 屏幕上实现熄屏省电效果。
 */
private fun ColorScheme.toPureBlackColorScheme(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF232323),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF1B1B1B),
    surfaceContainerHighest = Color(0xFF242424),
)
