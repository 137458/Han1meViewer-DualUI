package com.yenaly.han1meviewer.screenshot

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.MyListItems
import com.yenaly.han1meviewer.logic.model.Playlists
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureScreen
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureScreenSettled
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.ui.library.screen.VideoGridScreen
import com.yenaly.han1meviewer.ui.playlist.screen.PlaylistContent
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
 * P3H-1：空 / 错 / 载 三态的穷举基线。
 *
 * 加载态含无限循环的占位动画（SittingCatLoadingAnimation），两拍永远不会相同，
 * 因此统一用固定虚拟时刻单拍的 [captureScreenSettled]，保证 record 与 verify 帧一致。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class RouteStateScreenshotTest {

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

    /** 视频网格的加载态（MyFavVideoRoute / MyWatchLaterRoute 共用）。 */
    @Test
    fun capture_video_grid_loading() {
        composeRule.setContent {
            PreviewScaffold {
                VideoGridScreen(
                    state = PageState.Loading,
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
                    loadingMessage = DETERMINISTIC_LOADING_HINT,
                )
            }
        }
        composeRule.captureScreenSettled("46_state_loading")
    }

    /** 视频网格的失败态。 */
    @Test
    fun capture_video_grid_error() {
        composeRule.setContent {
            PreviewScaffold {
                VideoGridScreen(
                    state = PageState.Error(Throwable("网络连接超时")),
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
        composeRule.captureScreen("47_state_error")
    }

    /** 视频网格的空态。 */
    @Test
    fun capture_video_grid_empty() {
        composeRule.setContent {
            PreviewScaffold {
                VideoGridScreen(
                    state = PageState.Empty,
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
        composeRule.captureScreen("48_state_empty")
    }

    /** 播放清单的加载态。 */
    @Test
    fun capture_playlist_loading() {
        composeRule.setContent {
            PreviewScaffold {
                PlaylistContent(
                    state = PageState.Loading,
                    onEvent = {},
                    loadingMessage = DETERMINISTIC_LOADING_HINT,
                )
            }
        }
        composeRule.captureScreenSettled("49_playlist_state_loading")
    }

    /** 播放清单的失败态。 */
    @Test
    fun capture_playlist_error() {
        composeRule.setContent {
            PreviewScaffold {
                PlaylistContent(
                    state = PageState.Error(Throwable("服务器返回 403")),
                    onEvent = {},
                )
            }
        }
        composeRule.captureScreen("50_playlist_state_error")
    }

    /** 播放清单的空态。 */
    @Test
    fun capture_playlist_empty() {
        composeRule.setContent {
            PreviewScaffold {
                PlaylistContent(
                    state = PageState.Success(
                        PagedList(
                            Playlists(playlists = emptyList(), maxPage = 1),
                            page = 1,
                            hasMore = false,
                        ),
                    ),
                    onEvent = {},
                )
            }
        }
        composeRule.captureScreen("51_playlist_state_empty")
    }

    /** 视频网格的「有数据但已到末页」态（hasMore=false，不显示加载更多）。 */
    @Test
    fun capture_video_grid_no_more_data() {
        composeRule.setContent {
            PreviewScaffold {
                VideoGridScreen(
                    state = PageState.Success(
                        PagedList(
                            MyListItems(fakeHomePageVideos.take(4), maxPage = 1),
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
        composeRule.captureScreen("52_state_no_more_data")
    }

    private companion object {
        const val DETERMINISTIC_LOADING_HINT = "正在加载中..."
    }
}
