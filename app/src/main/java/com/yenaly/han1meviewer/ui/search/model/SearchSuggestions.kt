// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.search.model

import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.SearchHistoryEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

internal const val SearchSuggestionLimit = 10

internal sealed interface SearchIdleState {
    data object Loading : SearchIdleState
    data object Empty : SearchIdleState
    data class Entries(val titleRes: Int?, val entries: List<SearchHistoryEntity>) : SearchIdleState
}

/**
 * 关键词输入流 → 联想条目。
 *
 * 每键都查一次库的代价太大，且连续输入时前面的查询结果一律作废：只在输入停顿
 * [debounceMillis] 之后查一次。空关键词（清空输入、首次进入）不等待，直接查「最近搜索」，
 * 否则搜索页会先白一帧再出历史。
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
internal fun Flow<String>.searchSuggestions(
    debounceMillis: Long,
    limit: Int = SearchSuggestionLimit,
    load: (keyword: String?) -> Flow<List<SearchHistoryEntity>>,
): Flow<List<SearchHistoryEntity>> = map(String::trim)
    .distinctUntilChanged()
    .debounce { keyword -> if (keyword.isEmpty()) 0L else debounceMillis }
    .flatMapLatest { keyword ->
        val normalized = keyword.takeIf(String::isNotEmpty)
        load(normalized).map { histories -> pickSearchSuggestions(keyword, histories, limit) }
    }

/**
 * 联想列表：剔除与当前输入完全相同的条目（再展示一遍「你刚输入的词」没有意义），
 * 按忽略大小写的文案去重，并受条数与 [keyword] 无关的既有顺序约束。
 *
 * @param keyword 当前输入；为空时不剔除任何条目，用于「最近搜索」。
 */
internal fun pickSearchSuggestions(
    keyword: String,
    histories: List<SearchHistoryEntity>,
    limit: Int = SearchSuggestionLimit,
): List<SearchHistoryEntity> {
    val typed = keyword.trim()
    val seen = HashSet<String>()
    return histories.asSequence()
        .filter { typed.isEmpty() || !it.query.trim().equals(typed, ignoreCase = true) }
        .filter { seen.add(it.query.trim().lowercase()) }
        .take(limit)
        .toList()
}

/**
 * 未搜索态的正文选择。
 *
 * 历史还没查回来（[entries] 为 null）时保持加载态：直接给空态会让每次进入搜索页都闪一下猫图。
 */
internal fun resolveSearchIdleState(
    query: String,
    entries: List<SearchHistoryEntity>?,
): SearchIdleState = when {
    entries == null -> SearchIdleState.Loading
    entries.isEmpty() -> SearchIdleState.Empty
    query.isBlank() -> SearchIdleState.Entries(R.string.recent_searches, entries)
    else -> SearchIdleState.Entries(null, entries)
}
