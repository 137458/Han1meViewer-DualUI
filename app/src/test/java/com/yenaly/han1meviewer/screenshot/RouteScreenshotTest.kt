package com.yenaly.han1meviewer.screenshot

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.logic.entity.HKeyframeHeader
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.logic.model.HanimePreview
import com.yenaly.han1meviewer.logic.model.HanimeSearchResult
import com.yenaly.han1meviewer.logic.model.MyListItems
import com.yenaly.han1meviewer.logic.model.MySubscriptions
import com.yenaly.han1meviewer.logic.model.Playlists
import com.yenaly.han1meviewer.logic.model.ReportReason
import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureScreen
import com.yenaly.han1meviewer.ui.account.screen.ProfileScreen
import com.yenaly.han1meviewer.ui.checkin.model.DailyCheckInUiState
import com.yenaly.han1meviewer.ui.checkin.screen.DailyCheckInContent
import com.yenaly.han1meviewer.ui.comment.screen.CommentMessage
import com.yenaly.han1meviewer.ui.comment.screen.CommentScreen
import com.yenaly.han1meviewer.ui.comment.screen.CommentSortType
import com.yenaly.han1meviewer.ui.component.preview.fakeArtists
import com.yenaly.han1meviewer.ui.component.preview.fakeCommentList
import com.yenaly.han1meviewer.ui.component.preview.fakeDownloadedGroups
import com.yenaly.han1meviewer.ui.component.preview.fakeDownloadedVideos
import com.yenaly.han1meviewer.ui.component.preview.fakeGetchuPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeGetchuPreviewDetail
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.ui.component.preview.fakeNewHanimeInfo
import com.yenaly.han1meviewer.ui.component.preview.fakeVideos
import com.yenaly.han1meviewer.ui.creatorcenter.model.CreatorCenterUiState
import com.yenaly.han1meviewer.ui.creatorcenter.screen.CreatorUploadedPage
import com.yenaly.han1meviewer.ui.download.screen.DownloadScreen
import com.yenaly.han1meviewer.ui.getchu.screen.GetchuPreviewContent
import com.yenaly.han1meviewer.ui.getchu.screen.GetchuPreviewDetailContent
import com.yenaly.han1meviewer.ui.library.screen.ContentLibraryScreen
import com.yenaly.han1meviewer.ui.library.screen.VideoGridScreen
import com.yenaly.han1meviewer.ui.library.screen.WatchHistoryScreen
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsHomeRouteScreen
import com.yenaly.han1meviewer.ui.playlist.screen.PlaylistContent
import com.yenaly.han1meviewer.ui.preview.model.PreviewMonthHeaderState
import com.yenaly.han1meviewer.ui.preview.model.PreviewRouteUiState
import com.yenaly.han1meviewer.ui.preview.model.PreviewUiState
import com.yenaly.han1meviewer.ui.preview.screen.PreviewContent
import com.yenaly.han1meviewer.ui.search.screen.SearchAppBar
import com.yenaly.han1meviewer.ui.search.screen.SearchResultsGrid
import com.yenaly.han1meviewer.ui.settings.screen.AboutAppScreen
import com.yenaly.han1meviewer.ui.settings.screen.DownloadSettingsScreen
import com.yenaly.han1meviewer.ui.settings.screen.DownloadSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.HKeyframeSettingsScreen
import com.yenaly.han1meviewer.ui.settings.screen.HKeyframeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.HKeyframesScreen
import com.yenaly.han1meviewer.ui.settings.screen.MpvPlayerSettingsScreen
import com.yenaly.han1meviewer.ui.settings.screen.MpvPlayerSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.NetworkSettingsScreen
import com.yenaly.han1meviewer.ui.settings.screen.NetworkSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.PlayerSettingsScreen
import com.yenaly.han1meviewer.ui.settings.screen.PlayerSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.SharedHKeyframesScreen
import com.yenaly.han1meviewer.ui.subscription.screen.SubscriptionContent
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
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
 * P3H-1：29 条路由逐条的 Roborazzi 视觉基线。
 *
 * 路由层组合可组合函数内部走 Hilt ViewModel 与真实网络，Robolectric 下无法直接挂载；
 * 因此与既有 screen_01~05 一致，按「无状态 Screen 可组合 + 夹具 UiState」渲染每个路由的
 * 真实展示层。无法在 Robolectric 下渲染的两个路由（AccountRoute / AvatarCropRoute）
 * 不伪造截图，缺口记录在交付报告里，此处用同路由族的最近邻无状态入口补位。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class RouteScreenshotTest {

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

    /** ContentLibraryRoute：库外层容器（手机宽度为单栏入口列表）。 */
    @Test
    fun capture_content_library_route() {
        composeRule.setContent {
            PreviewScaffold {
                ContentLibraryScreen(
                    isLoggedIn = true,
                    onRequireLogin = {},
                    onNavigateToVideo = {},
                    onNavigateToLocalVideo = { _, _ -> },
                )
            }
        }
        composeRule.captureScreen("20_route_content_library")
    }

    /** ProfileRoute：已登录态的账号页。 */
    @Test
    fun capture_profile_route() {
        composeRule.setContent {
            PreviewScaffold {
                ProfileScreen(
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
        }
        composeRule.captureScreen("21_route_profile")
    }

    /**
     * AccountRoute 的最近邻补位：账号页未登录态。
     *
     * AccountRoute 的展示层 AccountContent 为 private 且依赖 UserAccountViewModel 的真实网络请求，
     * Robolectric 下无法渲染，故以同屏未登录分支作为该路由族的回归基线。
     */
    @Test
    fun capture_account_route_logged_out_entry() {
        composeRule.setContent {
            PreviewScaffold {
                ProfileScreen(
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
        }
        composeRule.captureScreen("22_route_account_logged_out")
    }

    /** WatchHistoryRoute：线上观看历史列表。 */
    @Test
    fun capture_watch_history_route() {
        val histories = listOf(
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
        composeRule.setContent {
            PreviewScaffold {
                WatchHistoryScreen(
                    historiesFlow = flowOf(histories),
                    onBack = {},
                    onOpenVideo = {},
                    onDeleteHistory = {},
                    onDeleteAllHistories = {},
                )
            }
        }
        composeRule.captureScreen("23_route_watch_history")
    }

    /** MyFavVideoRoute：收藏列表（与 MyWatchLaterRoute 共用 VideoGridScreen，仅文案不同）。 */
    @Test
    fun capture_fav_video_route() {
        composeRule.setContent {
            PreviewScaffold {
                VideoGridScreen(
                    state = PageState.Success(
                        PagedList(
                            MyListItems(fakeHomePageVideos.take(6), maxPage = 1),
                            page = 1,
                            hasMore = false,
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
        composeRule.captureScreen("24_route_fav_video")
    }

    /** MyWatchLaterRoute：稍后再看列表。 */
    @Test
    fun capture_watch_later_route() {
        composeRule.setContent {
            PreviewScaffold {
                VideoGridScreen(
                    state = PageState.Success(
                        PagedList(
                            MyListItems(fakeHomePageVideos.drop(2).take(5), maxPage = 1),
                            page = 1,
                            hasMore = false,
                        ),
                    ),
                    deleteStateFlow = flowOf(PageState.Success(true)),
                    titleRes = R.string.watch_later,
                    helpMessageRes = R.string.long_press_to_cancel_watch_later,
                    deleteTitleRes = R.string.delete_watch_later,
                    onBack = {},
                    onOpenVideo = {},
                    onDeleteItem = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onGoToPage = {},
                )
            }
        }
        composeRule.captureScreen("25_route_watch_later")
    }

    /** MyPlaylistRoute：我的播放清单。 */
    @Test
    fun capture_playlist_route() {
        val playlists = Playlists(
            playlists = listOf(
                Playlists.Playlist(listCode = "code1", title = "示例清单 1", total = 12),
                Playlists.Playlist(listCode = "code2", title = "示例清单 2", total = 8),
            ),
            maxPage = 1,
        )
        composeRule.setContent {
            PreviewScaffold {
                PlaylistContent(
                    state = PageState.Success(PagedList(playlists, page = 1, hasMore = false)),
                    onEvent = {},
                )
            }
        }
        composeRule.captureScreen("26_route_playlist")
    }

    /** SubscriptionRoute：我的订阅（作者 + 视频两栏）。 */
    @Test
    fun capture_subscription_route() {
        val subscriptions = MySubscriptions(
            subscriptions = fakeArtists,
            subscriptionsVideos = fakeVideos,
            maxPage = 1,
        )
        composeRule.setContent {
            PreviewScaffold {
                SubscriptionContent(
                    state = PageState.Success(PagedList(subscriptions, page = 1, hasMore = false)),
                    onEvent = {},
                    gridState = rememberLazyGridState(),
                )
            }
        }
        composeRule.captureScreen("27_route_subscription")
    }

    /** DailyCheckInRoute：每日签到日历。 */
    @Test
    fun capture_daily_check_in_route() {
        composeRule.setContent {
            PreviewScaffold {
                DailyCheckInContent(
                    paddingValues = PaddingValues(0.dp),
                    uiState = DailyCheckInUiState(
                        currentMonth = YearMonth.of(2024, 1),
                        today = java.time.LocalDate.of(2024, 1, 15),
                    ),
                    onEvent = {},
                    pagerState = rememberPagerState { 1 },
                    anchorMonth = YearMonth.of(2024, 1),
                    initialPage = 0,
                )
            }
        }
        composeRule.captureScreen("28_route_daily_checkin")
    }

    /** DownloadRoute：下载页（下载中 + 已下载两组）。 */
    @Test
    fun capture_download_route() {
        // 共享夹具 fakeDownloadedVideos 的 addDate 取 System.currentTimeMillis()，
        // 直接拿来拍图会因分钟数变化而在 record/verify 之间抖动，这里换成固定时间戳。
        val downloaded = fakeDownloadedVideos.map {
            it.copy(video = it.video.copy(addDate = 1_700_000_000_000L))
        }
        composeRule.setContent {
            PreviewScaffold {
                DownloadScreen(
                    downloadingFlow = flowOf(emptyList()),
                    downloadedFlow = MutableStateFlow(downloaded),
                    downloadedGroupsFlow = MutableStateFlow(fakeDownloadedGroups),
                    collapseDownloadedGroup = false,
                    onBack = {},
                    onLoadDownloaded = {},
                    onEvent = {},
                )
            }
        }
        composeRule.captureScreen("29_route_download")
    }

    /** DownloadRoute 的空态（尚未收到任何下载记录）。 */
    @Test
    fun capture_download_route_empty() {
        composeRule.setContent {
            PreviewScaffold {
                DownloadScreen(
                    downloadingFlow = flowOf(emptyList()),
                    downloadedFlow = MutableStateFlow(emptyList()),
                    downloadedGroupsFlow = MutableStateFlow(emptyList()),
                    collapseDownloadedGroup = false,
                    onBack = {},
                    onLoadDownloaded = {},
                    onEvent = {},
                )
            }
        }
        composeRule.captureScreen("30_route_download_empty")
    }

    /** CreatorCenterRoute：创作者中心（已上传分页）。 */
    @Test
    fun capture_creator_center_route() {
        val uploaded = MyListItems(fakeHomePageVideos.take(4), maxPage = 1)
        composeRule.setContent {
            PreviewScaffold {
                CreatorUploadedPage(
                    uiState = CreatorCenterUiState(
                        uploadedState = PageState.Success(
                            PagedList(uploaded, page = 1, hasMore = false),
                        ),
                    ),
                    onEvent = {},
                )
            }
        }
        composeRule.captureScreen("31_route_creator_center")
    }

    /** AboutAppRoute：关于页。 */
    @Test
    fun capture_about_app_route() {
        composeRule.setContent {
            PreviewScaffold {
                AboutAppScreen()
            }
        }
        composeRule.captureScreen("32_route_about_app")
    }

    /** HomeSettingsRoute：设置首页（手机宽度为单栏分类列表）。 */
    @Test
    fun capture_settings_home_route() {
        composeRule.setContent {
            PreviewScaffold {
                SettingsHomeRouteScreen(onOpenCategory = {})
            }
        }
        composeRule.captureScreen("33_route_settings_home")
    }

    /** PlayerSettingsRoute：播放器设置。 */
    @Test
    fun capture_player_settings_route() {
        composeRule.setContent {
            PreviewScaffold {
                PlayerSettingsScreen(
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
                )
            }
        }
        composeRule.captureScreen("34_route_player_settings")
    }

    /** NetworkSettingsRoute：网络设置。 */
    @Test
    fun capture_network_settings_route() {
        composeRule.setContent {
            PreviewScaffold {
                NetworkSettingsScreen(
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
                )
            }
        }
        composeRule.captureScreen("35_route_network_settings")
    }

    /** DownloadSettingsRoute：下载设置。 */
    @Test
    fun capture_download_settings_route() {
        composeRule.setContent {
            PreviewScaffold {
                DownloadSettingsScreen(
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
                )
            }
        }
        composeRule.captureScreen("36_route_download_settings")
    }

    /** MpvPlayerSettingsRoute：MPV 播放器设置。 */
    @Test
    fun capture_mpv_settings_route() {
        composeRule.setContent {
            PreviewScaffold {
                MpvPlayerSettingsScreen(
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
                    activeDialog = null,
                    onOpenProfileDialog = {},
                    onOpenHwdecDialog = {},
                    onOpenCustomParamsDialog = {},
                    onDismissDialog = {},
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
                )
            }
        }
        composeRule.captureScreen("37_route_mpv_settings")
    }

    /** HKeyframesRoute：H 关键帧管理列表。 */
    @Test
    fun capture_h_keyframes_route() {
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
        composeRule.setContent {
            PreviewScaffold {
                HKeyframesScreen(
                    items = items,
                    onOpenVideo = {},
                    onDeleteEntity = {},
                    onUpdateEntityTitle = { _, _ -> },
                    onDeleteKeyframe = { _, _ -> },
                    onUpdateKeyframe = { _, _, _ -> },
                    onCopyShareContent = {},
                )
            }
        }
        composeRule.captureScreen("38_route_h_keyframes")
    }

    /** SharedHKeyframesRoute：共享关键帧列表（含系列分组头）。 */
    @Test
    fun capture_shared_h_keyframes_route() {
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
        composeRule.setContent {
            PreviewScaffold {
                SharedHKeyframesScreen(items = items, onOpenVideo = {})
            }
        }
        composeRule.captureScreen("39_route_shared_h_keyframes")
    }

    /** HKeyframeSettingsRoute：关键帧相关设置。 */
    @Test
    fun capture_h_keyframe_settings_route() {
        composeRule.setContent {
            PreviewScaffold {
                HKeyframeSettingsScreen(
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
                )
            }
        }
        composeRule.captureScreen("40_route_h_keyframe_settings")
    }

    /** PreviewRoute：新番预览（月份分页）。 */
    @Test
    fun capture_preview_route() {
        val preview = HanimePreview(
            headerPicUrl = fakeHomePageVideos.first().coverUrl,
            hasPrevious = true,
            hasNext = true,
            latestHanime = fakeHomePageVideos.take(5),
            previewInfo = fakeNewHanimeInfo,
        )
        composeRule.setContent {
            PreviewScaffold {
                PreviewContent(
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
                    onEvent = {},
                    previewPagerState = rememberPagerState { 1 },
                    previewInfoList = preview.previewInfo,
                )
            }
        }
        composeRule.captureScreen("41_route_preview")
    }

    /** GetchuPreviewRoute：Getchu 新番预告列表。 */
    @Test
    fun capture_getchu_preview_route() {
        composeRule.setContent {
            PreviewScaffold {
                GetchuPreviewContent(
                    preview = fakeGetchuPreview,
                    onOpenDetail = {},
                    imageLoader = SingletonImageLoader.get(LocalContext.current),
                )
            }
        }
        composeRule.captureScreen("42_route_getchu_preview")
    }

    /** GetchuPreviewDetailRoute：Getchu 新番预告详情。 */
    @Test
    fun capture_getchu_detail_route() {
        composeRule.setContent {
            PreviewScaffold {
                GetchuPreviewDetailContent(
                    detail = fakeGetchuPreviewDetail,
                    onOpenImage = { _, _ -> },
                    onNavigateToDetail = {},
                    onNavigateToVideoUrl = {},
                    imageLoader = SingletonImageLoader.get(LocalContext.current),
                )
            }
        }
        composeRule.captureScreen("43_route_getchu_detail")
    }

    /** PreviewCommentRoute：预览页评论区。 */
    @Test
    fun capture_preview_comment_route() {
        composeRule.setContent {
            PreviewScaffold {
                CommentScreen(
                    commentStateFlow = MutableStateFlow(
                        PageState.Success(
                            PagedList(
                                VideoComments(
                                    videoComment = fakeCommentList.toMutableList(),
                                    hasMoreComments = false,
                                ),
                                page = 1,
                                hasMore = false,
                            ),
                        ),
                    ),
                    reportMessageFlow = flowOf(CommentMessage("")),
                    currentSortType = MutableStateFlow(CommentSortType.LATEST),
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
                    isPreviewCommentPrefetched = false,
                    isAlreadyLogin = true,
                    onRefresh = {},
                    onReply = { _, _ -> },
                    onReport = { _, _ -> },
                    onThumbUp = {},
                    onThumbDown = {},
                    onViewMoreReplies = {},
                    onSortChange = {},
                    onComposeComment = {},
                )
            }
        }
        composeRule.captureScreen("44_route_preview_comment")
    }

    /** SearchRoute：搜索页（分类/关键词搜索共用的顶栏 + 结果网格）。 */
    @Test
    fun capture_search_route() {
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
        composeRule.captureScreen("45_route_search")
    }
}
