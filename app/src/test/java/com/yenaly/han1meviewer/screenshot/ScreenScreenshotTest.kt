package com.yenaly.han1meviewer.screenshot

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.junit4.createComposeRule
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeSearchResult
import com.yenaly.han1meviewer.logic.model.HomePage
import com.yenaly.han1meviewer.logic.prefs.HorizontalCardCountConfig
import com.yenaly.han1meviewer.logic.prefs.SearchGridColumnsConfig
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureScreen
import com.yenaly.han1meviewer.ui.component.preview.fakeAnnouncements
import com.yenaly.han1meviewer.ui.component.preview.fakeBanner
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.ui.component.preview.fakeVideoIntroduction
import com.yenaly.han1meviewer.ui.home.model.HomeData
import com.yenaly.han1meviewer.ui.home.model.defaultHomeCategoryOrder
import com.yenaly.han1meviewer.ui.home.model.defaultHomeCategoryPreferenceItems
import com.yenaly.han1meviewer.ui.home.screen.HomePageContent
import com.yenaly.han1meviewer.ui.library.screen.VideoGridScreen
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.search.screen.SearchAppBar
import com.yenaly.han1meviewer.ui.search.screen.SearchResultsGrid
import com.yenaly.han1meviewer.ui.settings.model.HomeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.HomeSettingsScreen
import com.yenaly.han1meviewer.ui.video.screen.VideoIntroductionScreen
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * P0 5 个代表屏的 Roborazzi 视觉基线测试。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class ScreenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
        composeRule.mainClock.autoAdvance = false
    }

    @After
    fun tearDown() {
        ScreenshotTestHelper.tearDownTestEnvironment()
    }

    @Test
    fun capture_home_screen() {
        val deterministicHomePage = HomePage(
            csrfToken = "preview-csrf-token",
            avatarUrl = "https://example.com/avatar.jpg",
            username = "Preview User",
            banner = fakeBanner.firstOrNull(),
            latestHanime = fakeHomePageVideos.toImmutableList(),
            latestRelease = (fakeHomePageVideos.drop(1) + fakeHomePageVideos.take(1)).toImmutableList(),
            ecchiAnime = fakeHomePageVideos.toImmutableList(),
            shortEpisodeAnime = fakeHomePageVideos.toImmutableList(),
            twoPointFiveDAnime = fakeHomePageVideos.toImmutableList(),
            threeDCG = fakeHomePageVideos.toImmutableList(),
            motionAnime = fakeHomePageVideos.toImmutableList(),
            twoDAnime = fakeHomePageVideos.toImmutableList(),
            aiGenerated = fakeHomePageVideos.toImmutableList(),
            mmd = fakeHomePageVideos.toImmutableList(),
            cosplay = fakeHomePageVideos.toImmutableList(),
            watchingNow = fakeHomePageVideos.toImmutableList(),
            newAnimeTrailer = fakeHomePageVideos.toImmutableList(),
            timestamp = 1_700_000_000L,
            userId = "preview-user-id",
        )
        composeRule.setContent {
            PreviewScaffold {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MiuixTheme.colorScheme.background,
                ) {
                    HomePageContent(
                        data = HomeData(
                            page = deterministicHomePage,
                            announcements = fakeAnnouncements,
                        ),
                        onEvent = {},
                        onCloseAnnouncement = {},
                    )
                }
            }
        }
        composeRule.captureScreen("01_home")
    }

    @Test
    fun capture_video_introduction_screen() {
        composeRule.setContent {
            PreviewScaffold {
                VideoIntroductionScreen(
                    video = fakeVideoIntroduction,
                    state = PageState.Success(fakeVideoIntroduction),
                    fromDownload = false,
                    hideRelatedInIntro = false,
                    shareText = "share text",
                    playlistInitialIndex = 1,
                    downloadPrompt = null,
                    onRetry = {},
                    onOpenVideo = {},
                    onOpenArtist = {},
                    onNavigateToSearch = {},
                    onToggleSubscribe = {},
                    onToggleFavorite = {},
                    onRateVideo = {},
                    onManageMyList = { _, _ -> },
                    onQuickCheckIn = {},
                    onPrepareDownload = {},
                    onDismissDownloadPrompt = {},
                    onConfirmDownloadPrompt = {},
                    onRequestOpenOfficialDownloadPage = {},
                    onRequestOpenDownloadPermissionSettings = {},
                    onShare = {},
                    onCopyShareText = {},
                    onOpenWebPage = {},
                    onOpenOriginalComic = {},
                    onCopyText = {},
                    onShowAllPlaylist = {},
                    onPlaylistScrollChange = {},
                    introFirstVisibleItemIndex = 0,
                    introFirstVisibleItemScrollOffset = 0,
                    onIntroductionScrollChange = { _, _ -> },
                    onIntroductionLinkClick = {},
                )
            }
        }
        composeRule.captureScreen("02_video_introduction")
    }

    @Test
    fun capture_search_screen() {
        composeRule.setContent {
            PreviewScaffold {
                Column(modifier = Modifier.fillMaxSize()) {
                    SearchAppBar(
                        query = "Hanime",
                        onQueryChange = {},
                        onSearch = {},
                        onBack = {},
                        onOpenAdvancedSearch = {},
                        onFocusChanged = {},
                        focusRequester = remember { FocusRequester() },
                    )
                    SearchResultsGrid(
                        videos = fakeHomePageVideos,
                        state = PageState.Success(
                            PagedList(
                                HanimeSearchResult(fakeHomePageVideos, totalPages = 1),
                                page = 1,
                                hasMore = false,
                            ),
                        ),
                        showPlayedIndicator = true,
                        onVideoClick = {},
                        onVideoLongClick = { _, _ -> },
                        onLoadMore = {},
                        onGoToPage = {},
                        gridState = rememberLazyGridState(),
                    )
                }
            }
        }
        composeRule.captureScreen("03_search")
    }

    @Test
    fun capture_settings_home_screen() {
        val sampleState = HomeSettingsUiState(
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
        composeRule.setContent {
            PreviewScaffold {
                HomeSettingsScreen(
                    category = SettingsCategory.Appearance,
                    state = sampleState,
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
        composeRule.captureScreen("04_settings_appearance")
    }

    @Test
    fun capture_library_video_grid_screen() {
        composeRule.setContent {
            PreviewScaffold {
                VideoGridScreen(
                    state = PageState.Success(
                        PagedList(
                            com.yenaly.han1meviewer.logic.model.MyListItems(
                                fakeHomePageVideos.take(6),
                                maxPage = 10,
                            ),
                            page = 2,
                            totalPages = 10,
                        ),
                    ),
                    deleteStateFlow = flowOf(PageState.Success(true)),
                    titleRes = R.string.fav_video,
                    helpMessageRes = R.string.long_press_to_cancel_fav,
                    deleteTitleRes = R.string.delete_fav,
                    onBack = {},
                    onOpenVideo = {},
                    onDeleteItem = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onGoToPage = {},
                )
            }
        }
        composeRule.captureScreen("05_library")
    }
}
