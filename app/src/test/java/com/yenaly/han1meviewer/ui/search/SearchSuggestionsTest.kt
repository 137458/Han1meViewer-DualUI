// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.search

import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.SearchHistoryEntity
import com.yenaly.han1meviewer.ui.search.model.SearchIdleState
import com.yenaly.han1meviewer.ui.search.model.pickSearchSuggestions
import com.yenaly.han1meviewer.ui.search.model.resolveSearchIdleState
import com.yenaly.han1meviewer.ui.search.model.searchSuggestions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 搜索联想（T-d-02 ③）的状态逻辑测试。
 *
 * 断言覆盖三件事：关键词连续变化只在防抖窗口结束后查一次库、联想结果去重并剔除与当前输入相同的条目、
 * 未搜索态的正文在「引导空态 / 最近搜索 / 联想列表」之间正确选择。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchSuggestionsTest {

    @Test
    fun `keyword edits within the debounce window trigger one history query`() = runTest {
        val queries = MutableStateFlow("")
        val loadedKeywords = mutableListOf<String?>()
        val suggestions = queries.searchSuggestions(debounceMillis = 300L) { keyword ->
            loadedKeywords += keyword
            flowOf(emptyList())
        }

        val collector = launch { suggestions.collect { } }
        runCurrent()
        // 丢掉初始空关键词那次「最近搜索」查询，只看输入过程中的查询
        loadedKeywords.clear()

        queries.value = "b"
        advanceTimeBy(100L)
        queries.value = "bl"
        advanceTimeBy(100L)
        queries.value = "blu"
        advanceTimeBy(299L)

        assertEquals("防抖窗口未结束前不应查库", emptyList<String?>(), loadedKeywords)

        advanceUntilIdle()
        assertEquals(listOf<String?>("blu"), loadedKeywords)
        collector.cancel()
    }

    @Test
    fun `suggestions dedupe, drop the typed text and respect the limit`() {
        val typedMatches = listOf(
            SearchHistoryEntity("Blue Archive", id = 5),
            SearchHistoryEntity("blue archive", id = 4),
            SearchHistoryEntity("BLUE", id = 3),
            SearchHistoryEntity("Blue Lock", id = 2),
        )

        assertEquals(
            listOf("Blue Archive", "Blue Lock"),
            pickSearchSuggestions("blue", typedMatches).map { it.query },
        )

        // 边界：空关键词走「最近搜索」，不去剔除任何条目，但同样去重并受条数上限约束
        val recentMatches = (1..12).map { SearchHistoryEntity("word" + it, id = it) } +
                SearchHistoryEntity("word12", id = 13)

        val picked = pickSearchSuggestions("  ", recentMatches)
        assertEquals(10, picked.size)
        assertEquals("word1", picked.first().query)
        assertEquals("word10", picked.last().query)
        assertEquals(picked.size, picked.map { it.query }.distinct().size)
    }

    @Test
    fun `idle body picks guide empty state, recent searches or suggestions`() {
        val entries = listOf(SearchHistoryEntity("abc", id = 1))

        // 历史还没查回来时不能先给空态：否则每次进搜索页都会闪一下猫图
        assertEquals(SearchIdleState.Loading, resolveSearchIdleState("abc", null))
        assertEquals(SearchIdleState.Loading, resolveSearchIdleState("", null))
        assertEquals(SearchIdleState.Empty, resolveSearchIdleState("abc", emptyList()))
        assertEquals(SearchIdleState.Empty, resolveSearchIdleState("", emptyList()))
        assertEquals(
            SearchIdleState.Entries(R.string.recent_searches, entries),
            resolveSearchIdleState("   ", entries),
        )
        assertEquals(
            SearchIdleState.Entries(null, entries),
            resolveSearchIdleState("ab", entries),
        )
    }
}
