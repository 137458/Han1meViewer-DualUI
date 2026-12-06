// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.search.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeSearchResult

/** 一页搜索结果并入既有列表后的结果：累积列表与本次真正新增的条数。 */
data class SearchPageMerge(val items: List<HanimeInfo>, val addedCount: Int)

/**
 * 搜索结果分页的纯逻辑：按影片代号去重累积、结束态判定、已观看标记注入。
 *
 * 站点分页结果偶尔跨页重复（同一部影片出现在相邻两页），不去重会让 LazyVerticalGrid 的 key 冲撞，
 * 所以累积必须走 [mergeByKey]；结束态除了「本页有新增」，还要尊重服务端给的总页数。
 */
object SearchPagingModel {

    /** 通用去重累积：保留既有顺序，[key] 为 null 的条目始终保留。 */
    fun <T> mergeByKey(
        existing: List<T>,
        incoming: List<T>,
        key: (T) -> Any?,
    ): Pair<List<T>, Int> {
        val seen = existing.mapNotNull(key).toHashSet()
        val added = incoming.filter { item -> key(item)?.let { seen.add(it) } != false }
        return (existing + added) to added.size
    }

    /** 按影片代号去重累积一页搜索结果。 */
    fun mergePages(
        existing: List<HanimeInfo>,
        incoming: List<HanimeInfo>,
        key: (HanimeInfo) -> Any? = { it.videoCode },
    ): SearchPageMerge {
        val (items, addedCount) = mergeByKey(existing, incoming, key)
        return SearchPageMerge(items, addedCount)
    }

    /** 用累积后的列表重建载荷，保留服务端给的总页数。 */
    fun wrapPayload(
        accumulated: List<HanimeInfo>,
        incoming: HanimeSearchResult,
    ): HanimeSearchResult = HanimeSearchResult(accumulated, incoming.totalPages)

    /**
     * 是否还有下一页。
     *
     * 总页数为 1 时服务端已经说明只有一页，即使本页有新增也不必再报「载入更多」，
     * 否则滚到底部会多打一次必然为空的请求；总页数为 0（服务端未给）时退回按新增判断。
     */
    fun hasNextPage(totalPages: Int, addedAny: Boolean): Boolean =
        addedAny && totalPages != 1

    /** 给一页结果打上「已观看」标记；[watchedCodes] 里没有的影片标记为未观看。 */
    fun withWatchedFlags(
        items: List<HanimeInfo>,
        watchedCodes: Set<String>,
    ): List<HanimeInfo> = items.map { item -> item.copy(watched = item.videoCode in watchedCodes) }
}
