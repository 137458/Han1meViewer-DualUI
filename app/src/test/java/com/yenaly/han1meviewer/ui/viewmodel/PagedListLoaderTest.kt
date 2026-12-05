package com.yenaly.han1meviewer.ui.viewmodel

import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [PagedListLoader] 分页合并、去重、越界与错误回退行为测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PagedListLoaderTest {

    private data class Item(val id: String?, val label: String)
    private data class Payload(val items: List<Item>, val totalPages: Int)

    @Test
    fun `refresh and loadMore deduplicate keyed items while retaining null keys`() = runTest {
        val refreshCallbacks = mutableListOf<Boolean>()
        val loader = PagedListLoader.ofItems<Payload, Item>(
            scope = this,
            key = { it.id },
            fetch = { page ->
                when (page) {
                    1 -> flowOf(
                        PageState.Loading,
                        PageState.Success(
                            Payload(
                                items = listOf(Item("1", "a"), Item(null, "ad-1")),
                                totalPages = 3,
                            ),
                        ),
                    )

                    2 -> flowOf(
                        PageState.Success(
                            Payload(
                                items = listOf(Item("1", "a-dup"), Item("2", "b"), Item(null, "ad-2")),
                                totalPages = 3,
                            ),
                        ),
                    )

                    else -> flowOf(PageState.NoMoreData)
                }
            },
            items = { it.items },
            wrap = { accumulated, incoming -> incoming.copy(items = accumulated) },
            totalPages = { it.totalPages },
            onUserRefreshFinished = { refreshCallbacks += it },
        )

        // 首次刷新（无缓存）不触发 onUserRefreshFinished
        loader.refresh(keepCache = false)
        advanceUntilIdle()
        val p1 = (loader.state.value as PageState.Success).info
        assertEquals(1, p1.page)
        assertTrue(p1.hasMore)
        assertEquals(listOf("a", "ad-1"), p1.items.items.map { it.label })
        assertTrue(refreshCallbacks.isEmpty())

        // 加载下一页：重复 key=1 被去重，null key 全部保留
        loader.loadMore()
        advanceUntilIdle()
        val p2 = (loader.state.value as PageState.Success).info
        assertEquals(2, p2.page)
        assertTrue(p2.hasMore)
        assertEquals(listOf("a", "ad-1", "b", "ad-2"), p2.items.items.map { it.label })

        // 加载第 3 页返回 NoMoreData：保留已累积列表且 hasMore 置为 false
        loader.loadMore()
        advanceUntilIdle()
        val p3 = (loader.state.value as PageState.Success).info
        assertFalse(p3.hasMore)
        assertEquals(2, p3.page)
        assertEquals(4, p3.items.items.size)

        // 已有数据时用户主动下拉刷新触发 onUserRefreshFinished(true)
        loader.refresh(keepCache = true)
        advanceUntilIdle()
        assertEquals(listOf(true), refreshCallbacks)
        val refreshed = (loader.state.value as PageState.Success).info
        assertEquals(1, refreshed.page)
        assertEquals(listOf("a", "ad-1"), refreshed.items.items.map { it.label })
    }

    @Test
    fun `error preserves cached payload and notifies failed user refresh`() = runTest {
        var shouldFail = false
        val refreshCallbacks = mutableListOf<Boolean>()
        val loader = PagedListLoader.ofItems<Payload, Item>(
            scope = this,
            key = { it.id },
            fetch = {
                if (shouldFail) flowOf(PageState.Error(IllegalStateException("network down")))
                else flowOf(PageState.Success(Payload(listOf(Item("1", "cached")), totalPages = 2)))
            },
            items = { it.items },
            wrap = { accumulated, incoming -> incoming.copy(items = accumulated) },
            totalPages = { it.totalPages },
            onUserRefreshFinished = { refreshCallbacks += it },
        )

        loader.refresh(keepCache = false)
        advanceUntilIdle()

        shouldFail = true
        loader.refresh(keepCache = true)
        advanceUntilIdle()

        val err = loader.state.value as PageState.Error<PagedList<Payload>>
        assertEquals("cached", err.cachedInfo?.items?.items?.single()?.label)
        assertEquals(listOf(false), refreshCallbacks)
    }

    @Test
    fun `update, set, goToPage, and clear mutate state predictably`() = runTest {
        val loader = PagedListLoader.ofItems<Payload, Item>(
            scope = this,
            key = { it.id },
            fetch = { page ->
                flowOf(PageState.Success(Payload(listOf(Item("p$page", "item-$page")), totalPages = 5)))
            },
            items = { it.items },
            wrap = { accumulated, incoming -> incoming.copy(items = accumulated) },
            totalPages = { it.totalPages },
        )

        loader.set(Payload(listOf(Item("x", "init")), totalPages = 1))
        val afterSet = (loader.state.value as PageState.Success).info
        assertFalse(afterSet.hasMore)
        assertEquals("init", afterSet.items.items.single().label)

        loader.update { it.copy(items = it.items + Item("y", "updated")) }
        val afterUpdate = (loader.state.value as PageState.Success).info
        assertEquals(listOf("init", "updated"), afterUpdate.items.items.map { it.label })

        loader.goToPage(3, keepVisible = true)
        advanceUntilIdle()
        val afterJump = (loader.state.value as PageState.Success).info
        assertEquals(3, afterJump.page)
        assertEquals(listOf("item-3"), afterJump.items.items.map { it.label })

        loader.clear()
        assertEquals(PageState.Loading, loader.state.value)
    }
}
