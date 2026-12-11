// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.library

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.MyListItems
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.screenshot.PreviewScaffold
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper
import com.yenaly.han1meviewer.ui.library.screen.WatchHistoryTabScreen
import com.yenaly.han1meviewer.logic.model.OnlineWatchHistorySort
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 排序标签重复点击当前已选排序时，不得触发全量刷新；切换不同排序时正常触发。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class SortSelectionGuardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
    }

    @Test
    fun `clicking already selected online history sort does not trigger refresh`() {
        val onlineState = MutableStateFlow<PageState<PagedList<MyListItems<HanimeInfo>>>>(
            PageState.Success(
                PagedList(
                    items = MyListItems(hanimeInfo = emptyList(), maxPage = 1),
                    page = 1,
                    totalPages = 1,
                ),
            ),
        )
        val onlineSort = MutableStateFlow(OnlineWatchHistorySort.Latest)
        val deleteFlow = MutableSharedFlow<PageState<Boolean>>()
        val refreshed = mutableListOf<OnlineWatchHistorySort>()

        composeRule.setContent {
            PreviewScaffold {
                WatchHistoryTabScreen(
                    localHistoriesFlow = flowOf(emptyList()),
                    onlineState = onlineState,
                    onlineSort = onlineSort,
                    onlineDeleteStateFlow = deleteFlow,
                    onBack = null,
                    onOpenLocalVideo = {},
                    onDeleteLocalHistory = {},
                    onDeleteAllLocalHistories = {},
                    onOpenOnlineVideo = {},
                    onDeleteOnlineVideo = {},
                    onRefreshOnline = {
                        refreshed += it
                        onlineSort.value = it
                    },
                    onLoadMoreOnline = {},
                    onGoToPageOnline = {},
                )
            }
        }
        composeRule.waitForIdle()

        // 切到在线观看历史 Tab
        composeRule.onNodeWithText(context.getString(R.string.online)).performClick()
        composeRule.waitForIdle()
        refreshed.clear()

        // 重复点击当前已选中的「最新」不应触发刷新
        composeRule.onNodeWithText(context.getString(R.string.sort_by_newest)).performClick()
        composeRule.waitForIdle()
        assertEquals(emptyList<OnlineWatchHistorySort>(), refreshed)

        // 切换到「热门」应触发一次刷新
        composeRule.onNodeWithText(context.getString(R.string.popular)).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(OnlineWatchHistorySort.Popular), refreshed)
    }
}
