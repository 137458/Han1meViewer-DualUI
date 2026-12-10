// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.search

import com.yenaly.han1meviewer.logic.DatabaseRepo.HanimeAdvancedSearchRepo.toSearchOptionSet
import com.yenaly.han1meviewer.logic.model.SearchOption
import com.yenaly.han1meviewer.ui.search.viewmodel.SearchViewModel
import kotlinx.serialization.json.Json

/**
 * 深链高级搜索参数（SearchRoute.advancedSearchJson）的解析结果。
 *
 * 键名大小写不敏感：生产端写小写（genre / sort / tags），历史深链可能写大写，解析时统一转大写匹配。
 * 所有字段可空，表示该参数在深链里未出现；tags 为空集合同理。
 */
internal data class AdvancedSearchParams(
    val query: String? = null,
    val genre: String? = null,
    val sort: String? = null,
    val year: Int? = null,
    val month: Int? = null,
    val duration: String? = null,
    val tags: Set<SearchOption> = emptySet(),
    val brands: Set<SearchOption> = emptySet(),
)

/**
 * 解析深链高级搜索参数。JSON 非法或为空时返回 null，调用方据此跳过应用。
 *
 * HyperOS 搜索入口与 COUI 搜索入口共用这一份解析：此前两处各写一份 when 列表，
 * 都漏了 tags，导致首页分类「更多」带过来的标签被静默丢弃。
 */
internal fun parseAdvancedSearchParams(json: String?): AdvancedSearchParams? {
    if (json.isNullOrBlank()) return null
    val raw = runCatching { Json.decodeFromString<Map<String, String>>(json) }.getOrNull() ?: return null
    var result = AdvancedSearchParams()
    raw.forEach { (key, value) ->
        result = when (key.uppercase()) {
            "QUERY" -> result.copy(query = value)
            "GENRE" -> result.copy(genre = value)
            "SORT" -> result.copy(sort = value)
            "YEAR" -> result.copy(year = value.toIntOrNull())
            "MONTH" -> result.copy(month = value.toIntOrNull())
            "DURATION" -> result.copy(duration = value)
            "TAGS" -> result.copy(tags = value.toSearchOptionSet())
            "BRANDS" -> result.copy(brands = value.toSearchOptionSet())
            else -> result
        }
    }
    return result
}

/**
 * 把解析结果写进 [SearchViewModel]：深链参数是整套搜索条件，标签按既有约定挂在 0 号分组。
 *
 * 两个搜索入口（HyperOS 与 COUI）都走这里，条件字段的新增只在这一处发生。
 */
internal fun AdvancedSearchParams.applyTo(viewModel: SearchViewModel) {
    query?.let { viewModel.query = it }
    genre?.let { viewModel.genre = it }
    sort?.let { viewModel.sort = it }
    year?.let { viewModel.year = it }
    month?.let { viewModel.month = it }
    duration?.let { viewModel.duration = it }
    if (tags.isNotEmpty()) {
        viewModel.tagMap.clear()
        viewModel.tagMap.put(0, tags)
    }
    if (brands.isNotEmpty()) {
        viewModel.brandMap.clear()
        viewModel.brandMap.put(0, brands)
    }
}
