package com.yenaly.han1meviewer.screenshot

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.yenaly.han1meviewer.logic.model.HomePage
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureScreen
import com.yenaly.han1meviewer.ui.component.preview.fakeAnnouncements
import com.yenaly.han1meviewer.ui.component.preview.fakeBanner
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.ui.home.model.HomeData
import com.yenaly.han1meviewer.ui.home.screen.HomePageContent
import com.yenaly.han1meviewer.ui.main.MainActivityScaffold
import com.yenaly.han1meviewer.ui.navigation.MainTopLevelDestination
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsHomeRouteScreen
import kotlinx.collections.immutable.toImmutableList
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * P3H-3：平板（展开宽度 1000dp）布局回归基线。
 *
 * 覆盖两条 Miuix 壳层在展开宽度下的分支：
 * - [MainActivityScaffold]：宽度 >= 840dp 时从悬浮底栏切换到导航侧轨；
 * - [SettingsHomeRouteScreen]：宽度 >= 840dp 时走双栏，左栏分类、右栏空详情占位。
 *
 * 说明：ContentLibraryScreen 的展开宽度双栏分支（ContentLibraryScreen.kt:88-103）会固定
 * 组合 ContentLibraryDetailPaneHost → 5 个 detail 的 RouteScreen 全部 hiltViewModel()，
 * 在无 Hilt 组件树的 Robolectric 环境下必然抛出，无法产出真实双栏基线，
 * 已作为缺口记录在交付报告，不做伪造。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1000dp-h800dp-420dpi", application = Application::class)
class TabletLayoutScreenshotTest {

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

    /** 平板壳层：导航侧轨 + 首页内容。 */
    @Test
    fun capture_tablet_shell_home() {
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
                MainActivityScaffold(
                    selectedDestination = MainTopLevelDestination.Home,
                    showNavigationSuite = true,
                    onDestinationSelected = { true },
                ) {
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
        }
        composeRule.captureScreen("53_tablet_shell_home")
    }

    /**
     * 展开宽度下设置双栏的「右栏空详情」分支。
     *
     * SettingsHomeRoute.kt:40 在宽度 >= 840dp 时直接返回 SettingsEmptyDetailPane()，
     * 左栏分类列表由 SettingsScaffold（ui/navigation/settings/SettingsNavHost.kt:123
     * SettingsTwoPaneScaffold → M3 ListDetailPaneScaffold）提供，而 SettingsScaffold 需要
     * MainActivity 与 Navigator（SettingsNavHost.kt:42 内部 findActivityOrNull<MainActivity>()
     * ?: error("No MainActivity found")），Robolectric 无 Hilt 组件树时无法构造。
     * 因此这里只覆盖右栏空态，不冒充完整双栏截图。
     */
    @Test
    fun capture_tablet_settings_empty_detail_pane() {
        composeRule.setContent {
            PreviewScaffold {
                SettingsHomeRouteScreen(onOpenCategory = {})
            }
        }
        composeRule.captureScreen("55_tablet_settings_empty_detail_pane")
    }
}
