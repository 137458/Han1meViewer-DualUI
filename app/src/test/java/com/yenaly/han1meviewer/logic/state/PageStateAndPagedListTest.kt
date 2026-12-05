package com.yenaly.han1meviewer.logic.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [PageState] 与 [PagedList] 扩展属性的边界状态机测试。
 */
class PageStateAndPagedListTest {

    @Test
    fun `dataOrNull returns info for Success and cachedInfo for Error`() {
        val success: PageState<String> = PageState.Success("payload")
        val errorWithCache: PageState<String> = PageState.Error(IllegalStateException("boom"), cachedInfo = "stale")
        val errorNoCache: PageState<String> = PageState.Error(IllegalStateException("boom"))

        assertEquals("payload", success.dataOrNull)
        assertEquals("stale", errorWithCache.dataOrNull)
        assertNull(errorNoCache.dataOrNull)
        assertNull(PageState.Loading.dataOrNull)
        assertNull(PageState.Empty.dataOrNull)
        assertNull(PageState.NoMoreData.dataOrNull)
    }

    @Test
    fun `paged list flags reflect idle, refreshing, loadingMore, and end states`() {
        val idleWithMore = PageState.Success(PagedList(items = listOf(1, 2), page = 1, totalPages = 3, hasMore = true))
        assertFalse(idleWithMore.isPullRefreshing)
        assertFalse(idleWithMore.isLoadingNextPage)
        assertFalse(idleWithMore.isBusy)
        assertTrue(idleWithMore.canLoadMore)

        val refreshing = idleWithMore.copy(isRefreshing = true)
        assertTrue(refreshing.isPullRefreshing)
        assertFalse(refreshing.isLoadingNextPage)
        assertTrue(refreshing.isBusy)
        assertFalse(refreshing.canLoadMore)

        val loadingNext = idleWithMore.copy(isNextPageLoading = true)
        assertFalse(loadingNext.isPullRefreshing)
        assertTrue(loadingNext.isLoadingNextPage)
        assertTrue(loadingNext.isBusy)
        assertFalse(loadingNext.canLoadMore)

        val endReached = PageState.Success(PagedList(items = listOf(1, 2), page = 3, totalPages = 3, hasMore = false))
        assertFalse(endReached.canLoadMore)
        assertFalse(endReached.isBusy)
    }

    @Test
    fun `non-success states are never busy, refreshing, or loadable`() {
        val nonSuccessStates = listOf<PageState<PagedList<List<Int>>>>(
            PageState.Loading,
            PageState.Empty,
            PageState.NoMoreData,
            PageState.Error(RuntimeException("net"), cachedInfo = PagedList(listOf(1), page = 1, hasMore = true)),
        )

        nonSuccessStates.forEach { state ->
            assertFalse(state.isPullRefreshing)
            assertFalse(state.isLoadingNextPage)
            assertFalse(state.isBusy)
            assertFalse(state.canLoadMore)
        }
    }
}
