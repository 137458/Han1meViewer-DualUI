package com.yenaly.han1meviewer.ui.theme

import android.app.Activity
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    val settings by AppDataStore.settings.state.collectAsStateWithLifecycle()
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
    // 保证 colorSchemeMode 与 resolvedDark 一致，不产生模式冲突。
    val effectiveDarkMode = when (darkTheme) {
        true -> AppThemeSettings.DARK_MODE_ALWAYS_ON
        false -> AppThemeSettings.DARK_MODE_ALWAYS_OFF
        null -> appearance.darkMode
    }
    val preset = ThemeColorPreset.fromKey(appearance.themeColor)

    // 色板按「决定它的输入」记忆：Colors 是 @Stable class、没有 equals，
    // 每次重组新建实例会让下游 remember(themeSpec) / SkinTokens 永久失效（重组即重建 ThemeController）。
    val paletteInput = ThemePaletteInput(
        preset = preset,
        isDark = isDark,
        pureBlack = appearance.pureBlack,
        systemDarkMode = systemDarkMode,
    )
    // 双皮肤共用一份组件库 Colors：动态取色只在当前命中的明暗分支按需调用，
    // 未命中的分支回落到组件库默认色板，避免每次重组双次调用 platformDynamicColors。
    // 深色下 pureBlack 同时作用于两套皮肤（SYSTEM 预设也一致）：纯黑叠加在动态色之上下发，
    // 不靠关闭动态模式标记来实现 —— 关标记会让 MiuixTheme.isDynamicColor 变 false，
    // 库内 Switch 的拇指弱化策略随之与同页其它控件不一致。
    val palette = rememberThemePalette(paletteInput)
    val skinColorsLight = palette.light
    val skinColorsDark = palette.dark
    val resolvedThemeSpec = remember(palette, effectiveDarkMode, appearance.pureBlack) {
        resolveAppThemeSpec(
            settings = AppThemeSettings(
                darkMode = effectiveDarkMode,
                useDynamicColor = preset == ThemeColorPreset.SYSTEM,
            ),
            systemInDarkTheme = systemDarkMode,
            lightColors = palette.light,
            darkColors = palette.dark,
        )
    }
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
            // 窗口宽度与 AppLocale.wrap / wrapForRuntime 共用 AppDisplayDensity.windowWidthPx：
            // 分屏 / 小窗 / 画中画下主内容与 Dialog/Popup/BottomSheet 的判定输入是同一个窗口宽度。
            val windowWidthPx = remember(LocalConfiguration.current) {
                AppDisplayDensity.windowWidthPx(baseContext)
            }
            val resolvedDensity = if (compatEnabled) {
                val displayWidthPx = remember(LocalConfiguration.current) {
                    displayRealWidthPx()
                }
                AppDisplayDensity.resolve(
                    currentDensity = systemMetrics.density,
                    windowWidthPx = windowWidthPx,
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

/** 决定主题色板的稳定输入；任何一项变化都要重算，其余重组复用上次结果。 */
internal data class ThemePaletteInput(
    val preset: ThemeColorPreset,
    val isDark: Boolean,
    val pureBlack: Boolean,
    val systemDarkMode: Boolean,
)

/** 双皮肤共用的明暗两份色板。 */
internal data class ThemePalette(val light: Colors, val dark: Colors)

/** 记忆槽：缓存上一次 [ThemePaletteInput] 及其色板。 */
private class ThemePaletteSlot {
    var input: ThemePaletteInput? = null
    var palette: ThemePalette? = null
}

/**
 * 按 [input] 记忆明暗两份色板。
 *
 * [dynamicColors] 是 @Composable（内部读 LocalContext 与系统色板设置），无法放进 remember 的计算块，
 * 这里用「输入相同的记忆槽」复用上次结果：输入未变时不再重跑 platformDynamicColors。
 * 系统更换色板会重建 Activity（主题覆盖不在 configChanges 里），记忆槽随组合一起销毁，不会读到过期色板。
 */
@Composable
internal fun rememberThemePalette(
    input: ThemePaletteInput,
    dynamicColorProvider: @Composable (Boolean) -> Colors = { dynamicColors(dark = it) },
): ThemePalette {
    val slot = remember { ThemePaletteSlot() }
    val cached = slot.palette
    if (cached != null && slot.input == input) return cached

    val usesMonet = input.preset == ThemeColorPreset.SYSTEM
    val light = if (usesMonet && !input.isDark) {
        dynamicColorProvider(false)
    } else {
        libraryColors(dark = false)
    }
    val dark = when {
        usesMonet && !input.isDark -> libraryColors(dark = true)
        usesMonet -> {
            val dynamic = dynamicColorProvider(true)
            if (input.pureBlack) dynamic.toPureBlackColors() else dynamic
        }
        input.pureBlack -> libraryColors(dark = true).toPureBlackColors()
        else -> libraryColors(dark = true)
    }
    return ThemePalette(light = light, dark = dark).also {
        slot.input = input
        slot.palette = it
    }
}

/**
 * 主题装配壳：Miuix（HyperOS）→ COUI（ColorOS 色板派生）→ 皮肤 CompositionLocal。
 *
 * 用覆盖后的 [density] 提供 `LocalDensity`；对已覆盖的输入再算一次结果不变，嵌套调用安全。
 * 三层壳只提供各自的 CompositionLocal，颜色全部来自 Miuix 色板，不再有第四层主题。
 */
@Composable
internal fun AppThemeHost(
    density: Density,
    themeSpec: AppThemeSpec,
    skin: UiSkin,
    skinColorsLight: Colors,
    skinColorsDark: Colors,
    content: @Composable () -> Unit,
) {
    // themeSpec / 色板实例已按 (preset, isDark, pureBlack, systemDarkMode) 记忆，
    // 这里的相等判定即等价于那组输入：无关重组不再新建 ThemeController 与 SkinTokens。
    val controller = remember(themeSpec) { themeSpec.toThemeController() }
    val skinTokens = remember(skin, skinColorsLight, skinColorsDark) {
        SkinTokens(id = skin, lightColors = skinColorsLight, darkColors = skinColorsDark)
    }
    val resolvedSemanticColors = remember(themeSpec.resolvedDark) { semanticColors(dark = themeSpec.resolvedDark) }
    CompositionLocalProvider(LocalDensity provides density) {
        // 外层 MiuixTheme(controller) 提供 LocalColorSchemeMode 等模式标记；
        // Monet 分支的颜色由 controller 自己取平台色板，不消费应用传入的色板，
        // 所以内层再用 MiuixTheme(colors = ...) 覆盖一次，把修正好角色的 Monet 色板
        // （ThemePresets.kt 的 correctMonetRoles）与纯黑叠加值交给组件。
        // 内层不提供 LocalColorSchemeMode，模式标记沿用外层，动态色判断保持真实。
        MiuixTheme(controller = controller) {
            MiuixTheme(colors = themeSpec.colors()) {
                CouiSkinTheme(colors = themeSpec.colors(), isDark = themeSpec.resolvedDark) {
                    CompositionLocalProvider(
                        LocalUiSkin provides skin,
                        LocalSkinTokens provides skinTokens,
                        LocalSemanticColors provides resolvedSemanticColors,
                        content = content,
                    )
                }
            }
        }
    }
}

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
