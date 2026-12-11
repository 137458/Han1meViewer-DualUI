// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui.c1

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper
import com.yenaly.han1meviewer.screenshot.SkinHarness
import com.yenaly.han1meviewer.logic.prefs.HorizontalCardCountConfig
import com.yenaly.han1meviewer.logic.prefs.SearchGridColumnsConfig
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiPlayerSettingsContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiSettingsCategoryContent
import com.yenaly.han1meviewer.ui.home.model.defaultHomeCategoryOrder
import com.yenaly.han1meviewer.ui.home.model.defaultHomeCategoryPreferenceItems
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.settings.model.HomeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.PlayerSettingsUiState
import com.yenaly.han1meviewer.ui.skin.UiSkin
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 回归测试：COUI 播放设置分类页与二级播放器设置页组合渲染不崩溃。
 *
 * 覆盖之前 `SettingsCategoryCouiPage` 向整数格式化资源 `%1$d%%` 传入字符串 `"%1$d"`
 * 引发 `IllegalFormatConversionException` 导致无法点开「播放」设置页的缺陷。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [31], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class CouiPlaybackSettingsCrashTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
    }

    @After
    fun tearDown() {
        ScreenshotTestHelper.tearDownTestEnvironment()
    }

    @Test
    fun `coui playback settings category renders without format exception`() {
        val state = sampleHomeSettingsState(watchedProgressThreshold = 80)
        val expectedSummary = context.getString(R.string.watched_progress_threshold_summary, 80)

        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CompositionLocalProvider(LocalCouiContourGlowEnabled provides false) {
                    CouiSettingsCategoryContent(
                        category = SettingsCategory.Playback,
                        state = state,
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
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.player_settings)).assertIsDisplayed()
        composeRule.onNodeWithText(expectedSummary).assertIsDisplayed()
    }

    @Test
    fun `coui player settings subpage renders all controls`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CompositionLocalProvider(LocalCouiContourGlowEnabled provides false) {
                    CouiPlayerSettingsContent(
                        state = PlayerSettingsUiState(
                            kernel = "ExoPlayer",
                            kernelDisplay = "ExoPlayer",
                            mpvSettingsEnabled = false,
                            mpvSettingsSummary = "当前内核不支持",
                            showBottomProgress = true,
                            playerSpeed = "1.0",
                            playerSpeedLabel = "1.0x",
                            longPressSpeedTimes = "2.5",
                            longPressSpeedTimesLabel = "2.5x",
                            slideSensitivity = 5,
                            slideSensitivitySummary = "适中",
                        ),
                        kernelOptions = listOf("ExoPlayer" to "ExoPlayer", "MpvPlayer" to "MpvPlayer"),
                        speedOptions = listOf("1.0x" to "1.0", "1.5x" to "1.5"),
                        longPressSpeedOptions = listOf("2.5x" to "2.5"),
                        onKernelChange = {},
                        onShowBottomProgressChange = {},
                        onPlayerSpeedChange = {},
                        onLongPressSpeedChange = {},
                        onSlideSensitivityChange = {},
                        onOpenMpvSettings = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.switch_player_kernel)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.slide_sensitivity)).assertIsDisplayed()
    }

    private fun sampleHomeSettingsState(watchedProgressThreshold: Int) = HomeSettingsUiState(
        videoLanguage = "zht",
        videoLanguageLabel = "繁體中文",
        defaultVideoQuality = "1080P",
        darkMode = "follow_system",
        darkModeLabel = "跟随系统",
        appLanguage = "zh-rCN",
        appLanguageLabel = "简体中文",
        appFontScaleKey = "standard",
        appFontScaleLabel = "1.0x",
        ignoreSystemDisplaySize = false,
        allowPipMode = true,
        allowResumePlayback = true,
        showPlayedIndicator = true,
        watchedProgressThreshold = watchedProgressThreshold,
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
