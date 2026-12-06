package com.yenaly.han1meviewer.screenshot

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import com.yenaly.han1meviewer.logic.prefs.HorizontalCardCountConfig
import com.yenaly.han1meviewer.logic.prefs.SearchGridColumnsConfig
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureScreen
import com.yenaly.han1meviewer.ui.home.model.defaultHomeCategoryOrder
import com.yenaly.han1meviewer.ui.home.model.defaultHomeCategoryPreferenceItems
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.settings.model.HomeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.HomeSettingsScreen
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * P1H-2 残色与极端布局基线：皮肤热切换、800dp 窄屏、200% 字号。
 *
 * 皮肤壳在测试内自行装配（Miuix → COUI → 皮肤 CompositionLocal），
 * 不经过 HanimeTheme 的 Activity/DataStore 依赖，保证截图确定性。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class SkinScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
        composeRule.mainClock.autoAdvance = false
    }

    @Test
    fun capture_skin_hot_switch() {
        var skin by mutableStateOf(UiSkin.HYPEROS)
        composeRule.setContent {
            SkinHarness(skin = skin, dark = true) { SettingsContent() }
        }
        composeRule.captureScreen("10_skin_hyperos_dark")

        // 热切换：只换皮肤令牌，不重建内容树，检查是否有残色。
        skin = UiSkin.COLOROS
        composeRule.captureScreen("11_skin_coloros_dark")
    }

    @Test
    @Config(qualifiers = "w800dp-h915dp-420dpi")
    fun capture_narrow_800dp() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) { SettingsContent() }
        }
        composeRule.captureScreen("12_narrow800_settings")
    }

    @Test
    fun capture_font_scale_200() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.HYPEROS, fontScale = 2f) { SettingsContent() }
        }
        composeRule.captureScreen("13_font200_settings")
    }

    @Composable
    private fun SkinHarness(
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

    @Composable
    private fun SettingsContent() {
        HomeSettingsScreen(
            category = SettingsCategory.Appearance,
            state = sampleSettingsState,
            onVideoLanguageChange = {},
            onVideoQualityChange = {},
            onDarkModeChange = {},
            onAllowPipModeChange = {},
            onAllowResumePlaybackChange = {},
            onShowPlayedIndicatorChange = {},
            onWatchedProgressThresholdChange = {},
            onSearchPaginationChange = {},
            onRelatedVideoAsTabChange = {},
            onSearchArtistIgnoreVideoTypeChange = {},
            onDisableMobileDataWarningChange = {},
            onDisablePredictiveBackChange = {},
            onShowExitConfirmChange = {},
            onDisableCommentsChange = {},
            onSearchGridColumnsConfigChange = {},
            onHorizontalCardCountConfigChange = {},
            onUseCIUpdateChannelChange = {},
            onUseAnalyticsChange = {},
            onUseLockScreenChange = {},
            onThemeColorChange = {},
            onPureBlackDarkModeChange = {},
            onHomeCategoryPreferencesChange = { _, _ -> },
            onOpenPlayerSettings = {},
            onOpenAppLanguageSettings = {},
            onAppFontScaleChange = {},
            onIgnoreSystemDisplaySizeChange = {},
            onCheckUpdate = {},
            onUpdatePopupIntervalDaysChange = {},
            onOpenFakeLauncherIcon = {},
            onOpenOpenSourceLicense = {},
            onOpenAboutPage = {},
            onClearCache = {},
            onExportBackup = {},
            onImportBackup = {},
            onSubmitBug = {},
            onOpenForum = {},
        )
    }

    private companion object {
        val sampleSettingsState = HomeSettingsUiState(
            videoLanguage = "zht",
            videoLanguageLabel = "繁體中文",
            defaultVideoQuality = "1080P",
            darkMode = "follow_system",
            darkModeLabel = "Follow system",
            appLanguage = "zh-rCN",
            appLanguageLabel = "简体中文",
            appFontScaleKey = "standard",
            appFontScaleLabel = "1.0x",
            ignoreSystemDisplaySize = false,
            allowPipMode = true,
            allowResumePlayback = true,
            showPlayedIndicator = true,
            watchedProgressThreshold = 80,
            searchPagination = false,
            relatedVideoAsTab = false,
            searchArtistIgnoreVideoType = false,
            disableMobileDataWarning = false,
            disablePredictiveBack = false,
            showExitConfirm = true,
            disableComments = false,
            collapseDownloadedGroup = false,
            useCIUpdateChannel = false,
            useAnalytics = false,
            useLockScreen = false,
            fakeLauncherIconName = "Default",
            updateSummary = "Latest",
            cacheSummary = "12.0 MB",
            versionSummary = "v1.5.7",
            updatePopupIntervalSummary = "7 days",
            updatePopupIntervalDays = 7,
            dynamicColorEnabled = false,
            themeColorKey = "default",
            themeColorName = "Default",
            pureBlackDarkMode = false,
            searchGridColumnsSummary = "2 / 3 / 4",
            searchGridColumnsConfig = SearchGridColumnsConfig(),
            horizontalCardCountSummary = "2.1",
            horizontalCardCountConfig = HorizontalCardCountConfig(),
            homeCategoryItems = defaultHomeCategoryPreferenceItems,
            homeCategoryOrder = defaultHomeCategoryOrder,
            hiddenHomeCategoryKeys = emptySet(),
            useAvHomeCategoryTitles = false,
        )
    }
}
