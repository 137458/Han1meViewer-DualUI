// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.paging

import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.viewmodel.PagedListLoader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * [PagedListLoader] 单页与末页边界测试：
 * 验证 `hasMore == false` 时当前已加载页码不会被误减为 0。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PagedListLoaderEdgeCaseTest {

    private data class Item(val id: String)
    private data class Payload(val items: List<Item>, val totalPages: Int)

    @Test
    fun `single page result with hasMore false keeps page as 1`() = runTest {
        val loader = PagedListLoader.ofItems<Payload, Item>(
            scope = this,
            key = { it.id },
            fetch = {
                flowOf(
                    PageState.Success(
                        Payload(items = listOf(Item("only-1")), totalPages = 1),
                    ),
                )
            },
            items = { it.items },
            wrap = { accumulated, incoming -> incoming.copy(items = accumulated) },
            totalPages = { it.totalPages },
            hasMore = { incoming, added -> added && incoming.totalPages != 1 },
        )

        loader.refresh(keepCache = false)
        advanceUntilIdle()

        val state = loader.state.value as PageState.Success
        assertFalse(state.info.hasMore)
        assertEquals("单页结果 page 必须保持为 1，不得被减成 0", 1, state.info.page)
        assertEquals(1, state.info.totalPages)
    }

    @Test
    fun `goToPage last page with hasMore false keeps target page and NoMoreData preserves previous page`() = runTest {
        val loader = PagedListLoader.ofItems<Payload, Item>(
            scope = this,
            key = { it.id },
            fetch = { page ->
                when (page) {
                    1 -> flowOf(PageState.Success(Payload(listOf(Item("p1")), totalPages = 2)))
                    2 -> flowOf(PageState.Success(Payload(listOf(Item("p2")), totalPages = 2)))
                    else -> flowOf(PageState.NoMoreData)
                }
            },
            items = { it.items },
            wrap = { accumulated, incoming -> incoming.copy(items = accumulated) },
            totalPages = { it.totalPages },
            hasMore = { _, added -> added },
        )

        loader.goToPage(2)
        advanceUntilIdle()
        val p2 = (loader.state.value as PageState.Success).info
        assertEquals(2, p2.page)

        // 请求第 3 页返回 NoMoreData：hasMore 置为 false，但 page 仍保留最后成功页 2
        loader.loadMore()
        advanceUntilIdle()
        val p3 = (loader.state.value as PageState.Success).info
        assertFalse(p3.hasMore)
        assertEquals(2, p3.page)
    }
}
