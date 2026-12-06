// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.screenshot

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.logic.entity.HKeyframeHeader
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.logic.model.HanimePreview
import com.yenaly.han1meviewer.logic.model.HanimeSearchResult
import com.yenaly.han1meviewer.logic.model.HomePage
import com.yenaly.han1meviewer.logic.model.MyListItems
import com.yenaly.han1meviewer.logic.model.MySubscriptions
import com.yenaly.han1meviewer.logic.model.OnlineWatchHistorySort
import com.yenaly.han1meviewer.logic.model.Playlists
import com.yenaly.han1meviewer.logic.model.ReportReason
import com.yenaly.han1meviewer.logic.model.UserAccount
import com.yenaly.han1meviewer.logic.model.UserAccountSubmittingState
import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.logic.prefs.HorizontalCardCountConfig
import com.yenaly.han1meviewer.logic.prefs.SearchGridColumnsConfig
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.ui.checkin.model.DailyCheckInUiState
import com.yenaly.han1meviewer.ui.comment.screen.CommentSortType
import com.yenaly.han1meviewer.ui.component.preview.fakeAnnouncements
import com.yenaly.han1meviewer.ui.component.preview.fakeArtists
import com.yenaly.han1meviewer.ui.component.preview.fakeBanner
import com.yenaly.han1meviewer.ui.component.preview.fakeCommentList
import com.yenaly.han1meviewer.ui.component.preview.fakeDownloadedGroups
import com.yenaly.han1meviewer.ui.component.preview.fakeDownloadedVideos
import com.yenaly.han1meviewer.ui.component.preview.fakeGetchuPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeGetchuPreviewDetail
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.ui.component.preview.fakeNewHanimeInfo
import com.yenaly.han1meviewer.ui.component.preview.fakeVideos
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.page.account.CouiAccountContent
import com.yenaly.han1meviewer.ui.coui.page.account.CouiProfileContent
import com.yenaly.han1meviewer.ui.coui.page.checkin.CouiDailyCheckInContent
import com.yenaly.han1meviewer.ui.coui.page.comment.CouiPreviewCommentContent
import com.yenaly.han1meviewer.ui.coui.page.creator.CouiCreatorCenterContent
import com.yenaly.han1meviewer.ui.coui.page.download.CouiDownloadContent
import com.yenaly.han1meviewer.ui.coui.page.download.couiDownloadNodes
import com.yenaly.han1meviewer.ui.coui.page.download.couiDownloadPageState
import com.yenaly.han1meviewer.ui.coui.page.getchu.CouiGetchuDetailContent
import com.yenaly.han1meviewer.ui.coui.page.getchu.CouiGetchuPreviewContent
import com.yenaly.han1meviewer.ui.coui.page.getchu.couiMonthOptions
import com.yenaly.han1meviewer.ui.coui.page.getchu.couiSelectedMonthIndex
import com.yenaly.han1meviewer.ui.coui.page.home.CouiHomeContent
import com.yenaly.han1meviewer.ui.coui.page.library.CouiContentLibraryContent
import com.yenaly.han1meviewer.ui.coui.page.library.CouiMyFavVideoContent
import com.yenaly.han1meviewer.ui.coui.page.library.CouiMyWatchLaterContent
import com.yenaly.han1meviewer.ui.coui.page.library.CouiTopBarAction
import com.yenaly.han1meviewer.ui.coui.page.library.CouiWatchHistoryContent
import com.yenaly.han1meviewer.ui.coui.page.playlist.CouiPlaylistContent
import com.yenaly.han1meviewer.ui.coui.page.preview.CouiPreviewContent
import com.yenaly.han1meviewer.ui.coui.page.search.CouiSearchContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiAboutAppContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiDownloadSettingsContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiHKeyframeSettingsContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiHKeyframesContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiHomeSettingsContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiMpvPlayerSettingsContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiNetworkSettingsContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiPlayerSettingsContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiSettingsCategoryContent
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiSharedHKeyframesContent
import com.yenaly.han1meviewer.ui.coui.page.settings.component.CouiTopBarTextAction
import com.yenaly.han1meviewer.ui.coui.page.subscription.CouiSubscriptionContent
import com.yenaly.han1meviewer.ui.creatorcenter.model.CreatorCenterUiState
import com.yenaly.han1meviewer.ui.download.model.DownloadSort
import com.yenaly.han1meviewer.ui.download.model.DownloadUiState
import com.yenaly.han1meviewer.ui.getchu.screen.getchuDateLabel
import com.yenaly.han1meviewer.ui.home.model.HomeData
import com.yenaly.han1meviewer.ui.home.model.defaultHomeCategoryOrder
import com.yenaly.han1meviewer.ui.home.model.defaultHomeCategoryPreferenceItems
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.preview.model.PreviewMonthHeaderState
import com.yenaly.han1meviewer.ui.preview.model.PreviewRouteUiState
import com.yenaly.han1meviewer.ui.preview.model.PreviewUiState
import com.yenaly.han1meviewer.ui.settings.model.HomeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.DownloadSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.HKeyframeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.MpvPlayerSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.NetworkSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.PlayerSettingsUiState
import com.yenaly.han1meviewer.ui.skin.UiSkin
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * P4H-1：同一 UiState 下同路由的 HyperOS / COUI 双渲染成对归档（COUI 侧）。
 *
 * HyperOS 基线已存在：screen_01 / screen_04 由 [ScreenScreenshotTest] 产出，
 * screen_20~45 由 [RouteScreenshotTest] 产出。本类只补 COUI 侧，
 * 文件名统一 coui_screen_NN_<route_snake>.png，NN 与 HyperOS 对位，便于逐行比对。
 *
 * 装配约束（截图与生产 Screen 的全部差异集中在这里）：
 * 1. 页面必须经 [SkinHarness]（UiSkin.COLOROS）挂 CouiSkinTheme，否则 COUI 令牌取不到；
 * 2. 必须关掉 [LocalCouiContourGlowEnabled]：轮廓光走 AGSL RuntimeShader，
 *    Robolectric 的 Skia 不支持（与 PreviewScaffold 关 Miuix squircle 同因），
 *    不关会在绘制阶段抛 IllegalArgumentException；
 * 3. 只渲染各路由 CouiXxxContent 无状态入口；Content 自带 CouiScaffold 的直接渲染，
 *    不自带的按生产 CouiXxxScreen 的同一外壳（标题 + 返回 + 消费 padding）在测试内补齐。
 * 4. sdk 固定 31：COUI 顶栏在 API >= 33 走 drawComposeGradientBackdrop 的 TintOutputShader，
 *    其 AGSL 用了 `layout(color)` 限定符，Robolectric 4.18 的 SkSL 布局限定符表里没有 color，
 *    构造期即抛 "'color' is not a valid layout qualifier"（与 squircle 失败同源）。
 *    sdk 31 走主源码里真实存在的 Build.VERSION.SDK_INT < 34 降级分支（CouiFlatBackButton /
 *    CouiFlatTopBarAction 等），这些是真机路径而不是测试专用分支。
 * 5. 只拍静态三态里的 Success / Empty：CouiLoadingState 用 rememberInfiniteTransition，
 *    逐字节比对永远收敛不了。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [31], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class CouiParityScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
        composeRule.mainClock.autoAdvance = false
    }

    // ---------------------------------------------------------------- 装配与落盘

    /** COUI 侧统一组合根：COLOROS 皮肤壳 + 关闭轮廓光 AGSL。 */
    private fun setCouiContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CompositionLocalProvider(LocalCouiContourGlowEnabled provides false) {
                    content()
                }
            }
        }
    }

    /**
     * 与生产 CouiXxxScreen 相同的外壳：标题 + 返回按钮，正文消费 padding。
     *
     * Content 是纯正文，标题与返回在 Screen 里；截图要对位 HyperOS 的整页，
     * 因此这里按 Screen 的同一形状补外壳，不新增生产入口。
     */
    @Composable
    private fun CouiPageShell(
        title: String,
        actions: @Composable RowScope.() -> Unit = {},
        content: @Composable (PaddingValues) -> Unit,
    ) {
        CouiScaffold(title = title, onBack = {}, actions = actions, content = content)
    }

    /**
     * 顶栏图标动作：各 Screen 内的 CouiTopBarIcon / CouiTextAction 都是文件私有的，
     * 跨文件不可复用；这里直接用它们内部实现的公开原语 [CouiTopBarAction]，几何与反馈一致。
     */
    @Composable
    private fun CouiShellAction(iconRes: Int, label: String, enabled: Boolean = true) {
        CouiTopBarAction(
            iconRes = iconRes,
            contentDescription = label,
            onClick = {},
            enabled = enabled,
        )
    }

    /**
     * 落盘到 coui_screen_<name>.png。
     *
     * 稳定化流程与 ScreenshotTestHelper.captureScreen 一致（排空主线程 + 逐帧推进 +
     * 连拍两拍逐字节相同才停），只把输出文件名换成 COUI 前缀：COUI 与 HyperOS 必须能
     * 按 NN 对位检索，共用 screen_ 前缀会和 HyperOS 基线混淆。
     */
    private fun captureCoui(name: String) {
        val node = composeRule.onRoot()
        val probeDir = File("build/roborazzi-probe").apply { mkdirs() }
        val probe = File(probeDir, "coui-settle-probe.png")
        var previousDigest: String? = null
        var stable = false
        composeRule.settleCouiAnimations()
        var attempt = 0
        while (!stable && attempt < MAX_SETTLE_ROUNDS) {
            attempt++
            node.captureRoboImage(file = probe, roborazziOptions = probeOptions)
            val digest = sha256(probe.readBytes())
            if (digest == previousDigest) {
                stable = true
            } else {
                previousDigest = digest
                composeRule.settleCouiAnimations()
            }
        }
        check(stable) {
            "COUI 截图在 " + MAX_SETTLE_ROUNDS + " 轮推进后仍未稳定：" + name
        }
        node.captureRoboImage(
            filePath = "src/test/snapshots/images/coui_screen_" + name + ".png",
            roborazziOptions = parityOptions,
        )
    }

    private fun ComposeContentTestRule.settleCouiAnimations() {
        repeat(20) {
            shadowOf(Looper.getMainLooper()).idle()
            mainClock.advanceTimeByFrame()
            waitForIdle()
            Thread.sleep(15)
        }
        mainClock.advanceTimeBy(300)
        waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    // ---------------------------------------------------------------- 共享夹具

    /** 首页假数据：与 screen_01_home 同一份（时间戳写死，不随运行时钟漂移）。 */
    private fun homePageFixture(): HomePage = HomePage(
        csrfToken = "preview-csrf-token",
        avatarUrl = "https://example.com/avatar.jpg",
        username = "Preview User",
        banner = fakeBanner.firstOrNull(),
        latestHanime = fakeHomePageVideos.toMutableList(),
        latestRelease = (fakeHomePageVideos.drop(1) + fakeHomePageVideos.take(1)).toMutableList(),
        ecchiAnime = fakeHomePageVideos.toMutableList(),
        shortEpisodeAnime = fakeHomePageVideos.toMutableList(),
        twoPointFiveDAnime = fakeHomePageVideos.toMutableList(),
        threeDCG = fakeHomePageVideos.toMutableList(),
        motionAnime = fakeHomePageVideos.toMutableList(),
        twoDAnime = fakeHomePageVideos.toMutableList(),
        aiGenerated = fakeHomePageVideos.toMutableList(),
        mmd = fakeHomePageVideos.toMutableList(),
        cosplay = fakeHomePageVideos.toMutableList(),
        watchingNow = fakeHomePageVideos.toMutableList(),
        newAnimeTrailer = fakeHomePageVideos.toMutableList(),
        timestamp = 1_700_000_000L,
        userId = "preview-user-id",
    )

    /** 观看历史假数据：releaseDate / watchDate 全部写死。 */
    private fun watchHistoryFixture(): List<WatchHistoryEntity> = listOf(
        WatchHistoryEntity(
            coverUrl = fakeHomePageVideos[0].coverUrl,
            title = fakeHomePageVideos[0].title,
            releaseDate = 1_700_000_000_000L,
            watchDate = 1_700_000_500_000L,
            videoCode = "123456",
            id = 1,
        ),
        WatchHistoryEntity(
            coverUrl = fakeHomePageVideos[1].coverUrl,
            title = fakeHomePageVideos[1].title,
            releaseDate = 1_690_000_000_000L,
            watchDate = 1_690_000_500_000L,
            videoCode = "123457",
            id = 2,
        ),
    )

    /**
     * 已下载假数据：共享夹具的 addDate 取 System.currentTimeMillis()，
     * 直接拍图会因日期文案变化在 record/verify 之间抖动，这里换成递增固定时间戳。
     */
    private fun downloadedVideosFixture() = fakeDownloadedVideos.mapIndexed { index, item ->
        item.copy(video = item.video.copy(addDate = 1_700_000_000_000L + index))
    }

    /** 设置页假状态：与 screen_04_settings_appearance 同一份。 */
    private fun homeSettingsFixture(): HomeSettingsUiState = HomeSettingsUiState(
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

    /** 新番预告假数据：与 screen_41_route_preview 同一份预览载荷。 */
    private fun previewFixture(): HanimePreview = HanimePreview(
        headerPicUrl = fakeHomePageVideos.first().coverUrl,
        hasPrevious = true,
        hasNext = true,
        latestHanime = fakeHomePageVideos.take(5),
        previewInfo = fakeNewHanimeInfo,
    )

    // ---------------------------------------------------------------- 序号 01 / 04（HyperOS 已有序号对位）

    /** HomeRoute ↔ screen_01_home。 */
    @Test
    fun capture_coui_01_route_home() {
        setCouiContent {
            CouiHomeContent(
                state = PageState.Success(
                    HomeData(page = homePageFixture(), announcements = fakeAnnouncements),
                ),
                isRefreshing = false,
                onEvent = {},
                onCloseAnnouncement = {},
                onRefresh = {},
                onRetry = {},
            )
        }
        captureCoui("01_route_home")
    }

    /** SettingsCategoryRoute(Appearance) ↔ screen_04_settings_appearance。 */
    @Test
    fun capture_coui_04_route_settings_appearance() {
        val category = SettingsCategory.Appearance
        setCouiContent {
            CouiPageShell(title = stringResource(category.titleRes)) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    CouiSettingsCategoryContent(
                        category = category,
                        state = homeSettingsFixture(),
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
        captureCoui("04_route_settings_appearance")
    }

    // ---------------------------------------------------------------- 序号 20~45：逐路由对位

    /** ContentLibraryRoute ↔ screen_20_route_content_library。 */
    @Test
    fun capture_coui_20_route_content_library() {
        setCouiContent {
            CouiContentLibraryContent(isLoggedIn = true, onEntryClick = {})
        }
        captureCoui("20_route_content_library")
    }

    /** ProfileRoute ↔ screen_21_route_profile。 */
    @Test
    fun capture_coui_21_route_profile() {
        setCouiContent {
            CouiProfileContent(
                isLoggedIn = true,
                avatarUrl = "https://example.com/avatar.jpg",
                username = "Preview User",
                currentSite = "hanime1.me",
                onAccountClick = {},
                onAvatarLongClick = {},
                onDailyCheckInClick = {},
                onCreatorCenterClick = {},
                onSettingsClick = {},
                onSwitchSiteClick = {},
            )
        }
        captureCoui("21_route_profile")
    }

    /**
     * AccountRoute 的对位：HyperOS 侧 screen_22 拍的是「同屏未登录分支」(ProfileScreen)，
     * 因为 AccountRoute 的展示层 private 且依赖 ViewModel。这里同样拍 COUI 未登录分支，
     * 保证两端是同一画面语义。带资料的 COUI 账号页另行归档为 56。
     */
    @Test
    fun capture_coui_22_route_account_logged_out() {
        setCouiContent {
            CouiProfileContent(
                isLoggedIn = false,
                avatarUrl = null,
                username = null,
                currentSite = "hanime1.me",
                onAccountClick = {},
                onAvatarLongClick = {},
                onDailyCheckInClick = {},
                onCreatorCenterClick = {},
                onSettingsClick = {},
                onSwitchSiteClick = {},
            )
        }
        captureCoui("22_route_account_logged_out")
    }

    /** WatchHistoryRoute ↔ screen_23_route_watch_history（本地历史 Tab）。 */
    @Test
    fun capture_coui_23_route_watch_history() {
        setCouiContent {
            CouiWatchHistoryContent(
                localHistories = watchHistoryFixture(),
                onlineState = PageState.Success(
                    PagedList(
                        MyListItems(fakeHomePageVideos.take(4), maxPage = 1),
                        page = 1,
                        hasMore = false,
                    ),
                ),
                onlineSort = OnlineWatchHistorySort.Latest,
                // 0 = 本地选项卡（页内的 CouiHistoryTabLocal 为私有常量）
                selectedTab = 0,
                onTabSelected = {},
                onBack = {},
                onOpenLocalVideo = {},
                onDeleteLocalHistory = {},
                onDeleteAllLocalHistories = {},
                onOpenOnlineVideo = {},
                onDeleteOnlineVideo = {},
                onRefreshOnline = {},
                onLoadMoreOnline = {},
                onGoToPageOnline = {},
            )
        }
        captureCoui("23_route_watch_history")
    }

    /** MyFavVideoRoute ↔ screen_24_route_fav_video。 */
    @Test
    fun capture_coui_24_route_fav_video() {
        setCouiContent {
            CouiMyFavVideoContent(
                state = PageState.Success(
                    PagedList(
                        MyListItems(fakeHomePageVideos.take(6), maxPage = 1),
                        page = 1,
                        hasMore = false,
                    ),
                ),
                onBack = {},
                onOpenVideo = {},
                onDeleteVideo = {},
                onRefresh = {},
                onLoadMore = {},
                onGoToPage = {},
            )
        }
        captureCoui("24_route_fav_video")
    }

    /** MyWatchLaterRoute ↔ screen_25_route_watch_later。 */
    @Test
    fun capture_coui_25_route_watch_later() {
        setCouiContent {
            CouiMyWatchLaterContent(
                state = PageState.Success(
                    PagedList(
                        MyListItems(fakeHomePageVideos.drop(2).take(5), maxPage = 1),
                        page = 1,
                        hasMore = false,
                    ),
                ),
                onBack = {},
                onOpenVideo = {},
                onDeleteVideo = {},
                onRefresh = {},
                onLoadMore = {},
                onGoToPage = {},
            )
        }
        captureCoui("25_route_watch_later")
    }

    /** MyPlaylistRoute ↔ screen_26_route_playlist。 */
    @Test
    fun capture_coui_26_route_playlist() {
        val playlists = Playlists(
            playlists = listOf(
                Playlists.Playlist(listCode = "code1", title = "示例清单 1", total = 12),
                Playlists.Playlist(listCode = "code2", title = "示例清单 2", total = 8),
            ),
            maxPage = 1,
        )
        setCouiContent {
            CouiPlaylistContent(
                state = PageState.Success(PagedList(playlists, page = 1, hasMore = false)),
                onEvent = {},
                onCreatePlaylist = {},
            )
        }
        captureCoui("26_route_playlist")
    }

    /** SubscriptionRoute ↔ screen_27_route_subscription。 */
    @Test
    fun capture_coui_27_route_subscription() {
        val subscriptions = MySubscriptions(
            subscriptions = fakeArtists,
            subscriptionsVideos = fakeVideos,
            maxPage = 1,
        )
        setCouiContent {
            CouiSubscriptionContent(
                state = PageState.Success(PagedList(subscriptions, page = 1, hasMore = false)),
                onEvent = {},
            )
        }
        captureCoui("27_route_subscription")
    }

    /** DailyCheckInRoute ↔ screen_28_route_daily_checkin（月份与今日都写死）。 */
    @Test
    fun capture_coui_28_route_daily_checkin() {
        val month = YearMonth.of(2024, 1)
        setCouiContent {
            CouiPageShell(
                title = stringResource(R.string.has_cum),
                actions = {
                    CouiTopBarAction(
                        icon = Icons.Filled.DateRange,
                        contentDescription = stringResource(R.string.checkin_report),
                        onClick = {},
                    )
                    CouiTopBarAction(
                        icon = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.add_widget),
                        onClick = {},
                    )
                },
            ) { padding ->
                CouiDailyCheckInContent(
                    uiState = DailyCheckInUiState(
                        currentMonth = month,
                        today = LocalDate.of(2024, 1, 15),
                    ),
                    onEvent = {},
                    pagerState = rememberPagerState { 1 },
                    anchorMonth = month,
                    initialPage = 0,
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("28_route_daily_checkin")
    }

    /** DownloadRoute ↔ screen_29_route_download（已下载 Tab，含分组头）。 */
    @Test
    fun capture_coui_29_route_download() {
        val downloaded = downloadedVideosFixture()
        val groupNames = fakeDownloadedGroups.associate { it.id to it.name }
        setCouiContent {
            CouiPageShell(
                title = stringResource(R.string.download),
                actions = {
                    CouiShellAction(R.drawable.ic_baseline_search_24, "搜尋")
                    CouiShellAction(R.drawable.baseline_format_list_bulleted_24, "編輯")
                    CouiShellAction(R.drawable.baseline_add_24, "新建分組")
                },
            ) { padding ->
                CouiDownloadContent(
                    uiState = DownloadUiState(
                        downloadedNodes = couiDownloadNodes(
                            items = downloaded,
                            groupNames = groupNames,
                            collapseDownloadedGroup = false,
                            expandedOverrides = emptyMap(),
                            query = "",
                            sort = DownloadSort.DATE_DESC,
                        ),
                        currentPage = 1,
                    ),
                    pageState = couiDownloadPageState(itemsReady = true, currentPageEmpty = false),
                    listState = rememberLazyListState(),
                    query = "",
                    sort = DownloadSort.DATE_DESC,
                    searchVisible = false,
                    onQueryChange = {},
                    onSortChange = {},
                    onEvent = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("29_route_download")
    }

    /** DownloadRoute 空态 ↔ screen_30_route_download_empty（下载中 Tab 无任务）。 */
    @Test
    fun capture_coui_30_route_download_empty() {
        setCouiContent {
            CouiPageShell(
                title = stringResource(R.string.download),
                actions = {
                    // 空态下没有可继续/暂停的任务，生产分支同样把两个动作置灰
                    CouiShellAction(R.drawable.ic_baseline_play_arrow_24, "全部開始", enabled = false)
                    CouiShellAction(R.drawable.ic_baseline_pause_24, "全部暫停", enabled = false)
                },
            ) { padding ->
                CouiDownloadContent(
                    uiState = DownloadUiState(currentPage = 0),
                    pageState = couiDownloadPageState(itemsReady = true, currentPageEmpty = true),
                    listState = rememberLazyListState(),
                    query = "",
                    sort = DownloadSort.DATE_DESC,
                    searchVisible = false,
                    onQueryChange = {},
                    onSortChange = {},
                    onEvent = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("30_route_download_empty")
    }

    /** CreatorCenterRoute ↔ screen_31_route_creator_center。 */
    @Test
    fun capture_coui_31_route_creator_center() {
        setCouiContent {
            CouiPageShell(
                title = stringResource(R.string.creator_center),
                actions = { CouiShellAction(R.drawable.ic_baseline_help_24, "說明") },
            ) { padding ->
                CouiCreatorCenterContent(
                    uiState = CreatorCenterUiState(
                        uploadedState = PageState.Success(
                            PagedList(
                                MyListItems(fakeHomePageVideos.take(4), maxPage = 1),
                                page = 1,
                                hasMore = false,
                            ),
                        ),
                    ),
                    onEvent = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("31_route_creator_center")
    }

    /** AboutAppRoute ↔ screen_32_route_about_app（B 路线：正文沿用 HyperOS 关于页）。 */
    @Test
    fun capture_coui_32_route_about_app() {
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.about)) { padding ->
                CouiAboutAppContent(modifier = Modifier.padding(padding))
            }
        }
        captureCoui("32_route_about_app")
    }

    /** HomeSettingsRoute ↔ screen_33_route_settings_home。 */
    @Test
    fun capture_coui_33_route_settings_home() {
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.settings)) { padding ->
                CouiHomeSettingsContent(
                    onOpenCategory = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("33_route_settings_home")
    }

    /** PlayerSettingsRoute ↔ screen_34_route_player_settings。 */
    @Test
    fun capture_coui_34_route_player_settings() {
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.player_settings)) { padding ->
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
                        longPressSpeedTimesLabel = "2.5倍",
                        slideSensitivity = 5,
                        slideSensitivitySummary = "当前滑动灵敏度：适中",
                    ),
                    kernelOptions = listOf(
                        "MediaPlayer" to "MediaPlayer",
                        "ExoPlayer" to "ExoPlayer",
                        "MpvPlayer" to "MpvPlayer",
                    ),
                    speedOptions = listOf(
                        "1.0x" to "1.0",
                        "1.25x" to "1.25",
                        "1.5x" to "1.5",
                    ),
                    longPressSpeedOptions = listOf(
                        "2.0倍" to "2",
                        "2.5倍" to "2.5",
                        "3.0倍" to "3",
                    ),
                    onKernelChange = {},
                    onShowBottomProgressChange = {},
                    onPlayerSpeedChange = {},
                    onLongPressSpeedChange = {},
                    onSlideSensitivityChange = {},
                    onOpenMpvSettings = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("34_route_player_settings")
    }

    /** NetworkSettingsRoute ↔ screen_35_route_network_settings（B 路线外壳 + HyperOS 正文）。 */
    @Test
    fun capture_coui_35_route_network_settings() {
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.network_settings)) { padding ->
                CouiNetworkSettingsContent(
                    state = NetworkSettingsUiState(
                        domainName = "https://hanime1.me/",
                        domainDisplay = "hanime1.me (默认)",
                        proxySummary = "系统代理",
                        useBuiltInHosts = false,
                        useBackupMediaCdn = false,
                        useCustomMirrorSite = false,
                        customMirrorSite = "",
                        appendCustomMirrorPath = true,
                        useDoH = false,
                        dohSummary = "关闭",
                        delaySummary = "启用内建 Hosts 后可侦测延迟状况",
                    ),
                    domainOptions = listOf(
                        "hanime1.me (默认)" to "https://hanime1.me/",
                        "hanime1.com (备用)" to "https://hanime1.com/",
                    ),
                    currentHost = "https://hanime1.me/",
                    delayResults = emptyList(),
                    isDelayTesting = false,
                    proxyType = 0,
                    proxyIp = "",
                    proxyPort = -1,
                    dohEnabled = false,
                    dohPreset = "Cloudflare",
                    dohCustomUrl = "",
                    dohBootstrapIps = "1.1.1.1",
                    dohTimeoutSeconds = 10,
                    dohTestResults = emptyList(),
                    isDohTesting = false,
                    useCustomMirrorSite = false,
                    customMirrorSite = "",
                    appendCustomMirrorPath = true,
                    customMirrorTestResult = null,
                    isCustomMirrorTesting = false,
                    onDomainChange = {},
                    onSaveCustomMirrorSite = { _, _, _ -> },
                    onTestCustomMirrorSite = { _, _ -> },
                    useBackupMediaCdn = false,
                    onUseBackupMediaCdnChange = {},
                    onUseBuiltInHostsChange = {},
                    onSaveCustomHosts = {},
                    customHostsData = "",
                    onSaveDohSettings = { _, _, _, _, _ -> },
                    onOpenDelayTest = {},
                    onOpenDohTest = {},
                    onDismissDelayTest = {},
                    onDismissDohTest = {},
                    onApplyProxy = { _, _, _ -> },
                    onOpenApplyDeepLinks = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("35_route_network_settings")
    }

    /** DownloadSettingsRoute ↔ screen_36_route_download_settings（B 路线外壳 + HyperOS 正文）。 */
    @Test
    fun capture_coui_36_route_download_settings() {
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.download_settings)) { padding ->
                CouiDownloadSettingsContent(
                    state = DownloadSettingsUiState(
                        downloadPathSummary = "/storage/emulated/0/Download/Han1me",
                        downloadCountLimit = 2,
                        downloadCountLimitSummary = "2",
                        downloadSpeedLimitIndex = 0,
                        downloadSpeedLimitSummary = "无限制",
                        downloadAutoGroup = true,
                        collapseDownloadedGroup = false,
                    ),
                    maxDownloadCountLimit = 10,
                    maxDownloadSpeedLimitIndex = 5,
                    onOpenDownloadPath = {},
                    onRestoreDefaultPath = {},
                    onImportDownloadedFiles = {},
                    onDownloadCountLimitChange = {},
                    onDownloadSpeedLimitChange = {},
                    onDownloadAutoGroupChange = {},
                    onCollapseDownloadedGroupChange = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("36_route_download_settings")
    }

    /** MpvPlayerSettingsRoute ↔ screen_37_route_mpv_settings。 */
    @Test
    fun capture_coui_37_route_mpv_settings() {
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.mpv_advanced_settings)) { padding ->
                CouiMpvPlayerSettingsContent(
                    state = MpvPlayerSettingsUiState(
                        profile = "fast",
                        profileDisplay = "效能優先 (fast)",
                        enableGpuNextRenderer = false,
                        interpolation = false,
                        deband = true,
                        framedrop = true,
                        hwdec = "Auto",
                        hwdecDisplay = "自動選擇 (auto)",
                        cacheSecs = 60,
                        cacheSecsSummary = "60 S",
                        tlsVerify = true,
                        networkTimeout = 10,
                        networkTimeoutSummary = "10 S",
                        customParams = "",
                    ),
                    profileOptions = listOf(
                        "效能優先 (fast)" to "fast",
                        "畫質優先 (gpu-hq)" to "gpu-hq",
                    ),
                    hwdecOptions = listOf(
                        "自動選擇 (auto)" to "Auto",
                        "硬體解碼 (HW)" to "HW",
                    ),
                    onProfileChange = {},
                    onEnableGpuNextRendererChange = {},
                    onInterpolationChange = {},
                    onDebandChange = {},
                    onFramedropChange = {},
                    onHwdecChange = {},
                    onCacheSecsChange = {},
                    onTlsVerifyChange = {},
                    onNetworkTimeoutChange = {},
                    onCustomParamsChange = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("37_route_mpv_settings")
    }

    /** HKeyframesRoute ↔ screen_38_route_h_keyframes。 */
    @Test
    fun capture_coui_38_route_h_keyframes() {
        val items = listOf(
            HKeyframeEntity(
                videoCode = "123456",
                title = "図書室ノ彼女 THE ANIMATION",
                keyframes = mutableListOf(
                    HKeyframeEntity.Keyframe(12_000L, "进入正题"),
                    HKeyframeEntity.Keyframe(36_000L, "高能部分"),
                ),
                createdTime = 1_700_000_000_000L,
            ),
        )
        setCouiContent {
            CouiPageShell(
                title = stringResource(R.string.h_keyframe_manage),
                actions = {
                    CouiTopBarTextAction(
                        text = stringResource(R.string.h_keyframes_import_shared),
                        onClick = {},
                    )
                },
            ) { padding ->
                CouiHKeyframesContent(
                    items = items,
                    onOpenVideo = {},
                    onDeleteEntity = {},
                    onUpdateEntityTitle = { _, _ -> },
                    onDeleteKeyframe = { _, _ -> },
                    onUpdateKeyframe = { _, _, _ -> },
                    onCopyShareContent = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("38_route_h_keyframes")
    }

    /** SharedHKeyframesRoute ↔ screen_39_route_shared_h_keyframes。 */
    @Test
    fun capture_coui_39_route_shared_h_keyframes() {
        val items = listOf(
            HKeyframeHeader(title = "示例系列", attached = emptyList()),
            HKeyframeEntity(
                videoCode = "123456",
                title = "图书室の彼女",
                keyframes = mutableListOf(
                    HKeyframeEntity.Keyframe(12_000L, "进入正题"),
                    HKeyframeEntity.Keyframe(36_000L, "高能部分"),
                ),
                createdTime = 1_700_000_000_000L,
                author = "tester",
            ),
        )
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.shared_h_keyframe_manage)) { padding ->
                CouiSharedHKeyframesContent(
                    items = items,
                    onOpenVideo = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("39_route_shared_h_keyframes")
    }

    /** HKeyframeSettingsRoute ↔ screen_40_route_h_keyframe_settings。 */
    @Test
    fun capture_coui_40_route_h_keyframe_settings() {
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.h_keyframe_settings)) { padding ->
                CouiHKeyframeSettingsContent(
                    state = HKeyframeSettingsUiState(
                        hKeyframesEnable = true,
                        hKeyframesSummary = "开启后，播放器顶部会显示关键帧入口",
                        sharedHKeyframesEnable = true,
                        sharedHKeyframesUseFirst = false,
                        showCommentWhenCountdown = false,
                        whenCountdownRemind = 10,
                        whenCountdownRemindSummary = "将会在 10 秒前倒数计时提醒",
                    ),
                    onHKeyframesEnableChange = {},
                    onOpenHKeyframeManage = {},
                    onSharedHKeyframesEnableChange = {},
                    onSharedHKeyframesUseFirstChange = {},
                    onOpenSharedHKeyframeManage = {},
                    onShowCommentWhenCountdownChange = {},
                    onWhenCountdownRemindChange = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("40_route_h_keyframe_settings")
    }

    /** PreviewRoute ↔ screen_41_route_preview。 */
    @Test
    fun capture_coui_41_route_preview() {
        val preview = previewFixture()
        setCouiContent {
            CouiPreviewContent(
                uiState = PreviewUiState(
                    routeState = PreviewRouteUiState(
                        currentDateCode = "202401",
                        selectedIndex = 0,
                    ),
                    currentDateLabel = "2024/1",
                    prevDateLabel = "2023/12",
                    nextDateLabel = "2024/2",
                    displayState = PageState.Success(preview),
                    commentCount = 12,
                    canPrev = true,
                    canNext = true,
                    monthHeaderState = PreviewMonthHeaderState(
                        dateCode = "202401",
                        headerImageUrl = preview.headerPicUrl,
                        prevLabel = "2023/12",
                        nextLabel = "2024/2",
                        canPrev = true,
                        canNext = true,
                    ),
                ),
                previewInfoList = preview.previewInfo,
                onEvent = {},
                onPageChanged = {},
            )
        }
        captureCoui("41_route_preview")
    }

    /**
     * GetchuPreviewRoute ↔ screen_42_route_getchu_preview。
     *
     * [CouiGetchuPreviewContent] 只是正文；生产 Screen 还在正文上方放月份分类栏，
     * 这里按同一形状补齐（月份代码固定 202401，避免跟随当前时钟漂移）。
     */
    @Test
    fun capture_coui_42_route_getchu_preview() {
        val dateCode = "202401"
        val monthOptions = couiMonthOptions(dateCode)
        setCouiContent {
            CouiPageShell(
                title = stringResource(R.string.getchu_preview_title, getchuDateLabel(dateCode)),
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                    CouiChipRow(
                        items = monthOptions.map { it.label },
                        selectedIndex = couiSelectedMonthIndex(monthOptions, dateCode),
                        onSelect = {},
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    CouiGetchuPreviewContent(
                        preview = fakeGetchuPreview,
                        onOpenDetail = {},
                        imageLoader = SingletonImageLoader.get(LocalContext.current),
                    )
                }
            }
        }
        captureCoui("42_route_getchu_preview")
    }

    /** GetchuPreviewDetailRoute ↔ screen_43_route_getchu_detail。 */
    @Test
    fun capture_coui_43_route_getchu_detail() {
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.getchu_preview_detail)) { padding ->
                CouiGetchuDetailContent(
                    detail = fakeGetchuPreviewDetail,
                    onOpenImage = { _, _ -> },
                    onNavigateToDetail = {},
                    onNavigateToVideoUrl = {},
                    imageLoader = SingletonImageLoader.get(LocalContext.current),
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("43_route_getchu_detail")
    }

    /** PreviewCommentRoute ↔ screen_44_route_preview_comment。 */
    @Test
    fun capture_coui_44_route_preview_comment() {
        setCouiContent {
            CouiPageShell(
                title = stringResource(R.string.latest_hanime_comment, "2024/1"),
                actions = {
                    CouiTopBarAction(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.previous_month),
                        onClick = {},
                    )
                    CouiTopBarAction(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.next_month),
                        onClick = {},
                    )
                },
            ) { padding ->
                CouiPreviewCommentContent(
                    state = PageState.Success(
                        PagedList(
                            VideoComments(
                                videoComment = fakeCommentList.toMutableList(),
                                hasMoreComments = false,
                            ),
                            page = 1,
                            hasMore = false,
                        ),
                    ),
                    sortType = CommentSortType.LATEST,
                    isAlreadyLogin = true,
                    reportReasons = listOf(
                        ReportReason(
                            lang = ReportReason.Language(
                                zhrTW = "垃圾訊息",
                                zhrCN = "垃圾信息",
                                en = "Spam",
                            ),
                            reasonKey = "spam",
                        ),
                    ),
                    onRefresh = {},
                    onReply = { _, _ -> },
                    onReport = { _, _ -> },
                    onThumbUp = {},
                    onThumbDown = {},
                    onViewMoreReplies = {},
                    onSortChange = {},
                    onComposeComment = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("44_route_preview_comment")
    }

    /** SearchRoute ↔ screen_45_route_search。 */
    @Test
    fun capture_coui_45_route_search() {
        setCouiContent {
            CouiSearchContent(
                query = "Hanime",
                onQueryChange = {},
                onSearch = {},
                onBack = {},
                onOpenAdvancedSearch = {},
                criteria = emptyList(),
                onClearCriterion = {},
                onClearAllCriteria = {},
                hideWatched = false,
                onToggleHideWatched = {},
                submitted = true,
                histories = emptyList(),
                onHistoryClick = {},
                onDeleteHistory = {},
                state = PageState.Success(
                    PagedList(
                        HanimeSearchResult(fakeHomePageVideos, totalPages = 1),
                        page = 1,
                        hasMore = false,
                    ),
                ),
                showPlayedIndicator = true,
                paginationMode = false,
                gridState = rememberLazyGridState(),
                onRetry = {},
                onLoadMore = {},
                onGoToPage = {},
                onVideoClick = {},
                onVideoLongClick = { _, _ -> },
            )
        }
        captureCoui("45_route_search")
    }

    // ---------------------------------------------------------------- 补充图（HyperOS 无对位）

    /**
     * AccountRoute 的 COUI 账号页正文（补充图，编号 56）。
     *
     * HyperOS 侧没有 AccountContent 基线（展示层 private 且依赖 ViewModel），
     * 这张图只用于 COUI 自身回归，不参与跨皮肤逐像素比对。
     */
    @Test
    fun capture_coui_56_route_account_content() {
        setCouiContent {
            CouiPageShell(title = stringResource(R.string.my_account)) { padding ->
                CouiAccountContent(
                    account = UserAccount(
                        csrfToken = "preview-csrf-token",
                        avatarUrl = "https://example.com/avatar.jpg",
                        username = "Preview User",
                        email = "preview@example.com",
                        userId = "preview-user-id",
                        joinedLabel = "2024/1",
                        subscriberCount = 12,
                        videoCount = 3,
                    ),
                    submittingState = UserAccountSubmittingState.Idle,
                    onUpdateProfile = {},
                    onUpdatePassword = { _, _, _ -> },
                    onPickAvatar = {},
                    onLogout = {},
                    modifier = Modifier.padding(padding),
                )
            }
        }
        captureCoui("56_route_account_content")
    }

    private companion object {
        /** 与 ScreenshotTestHelper 相同的收敛重试上限。 */
        const val MAX_SETTLE_ROUNDS = 6

        /** 基线比对用默认选项（沿用 ScreenshotTestHelper 的默认阈值）。 */
        val parityOptions = RoborazziOptions()

        /** 稳定性探测截图：不比对、不记录基线，只写探针文件。 */
        val probeOptions = RoborazziOptions(taskType = RoborazziTaskType.Record)
    }
}
