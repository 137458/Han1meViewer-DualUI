package com.yenaly.han1meviewer.logic.state

import androidx.compose.runtime.Immutable

/**
 * 页面加载状态的唯一类型（原先的 WebsiteState / PageLoadingState / VideoLoadingState 已合并到此）。
 *
 * - [Loading]：首次加载中，手里没有数据
 * - [Success]：有数据；分页场景下 [Success.isNextPageLoading] / [Success.isRefreshing] 描述后续动作
 * - [NoMoreData]：分页已到底，数据在页面/ViewModel 自己累积的列表里
 * - [Empty]：加载成功但没有内容
 * - [Error]：加载失败；[Error.cachedInfo] 非空表示仍可展示旧数据
 *
 * 每个状态都是按值比较的不可变快照：载荷在构造后不再被就地修改（分页累积由
 * [com.yenaly.han1meviewer.ui.viewmodel.PagedListLoader] 生成新列表），
 * 因此标 [Immutable] 让消费方可按值相等跳过重组。
 *
 * UI 统一经 [com.yenaly.han1meviewer.ui.component.list.PageContent] 消费。
 */
@Immutable
sealed class PageState<out T> {
    data class Success<out T>(
        val info: T,
        val isNextPageLoading: Boolean = false,
        val isRefreshing: Boolean = false
    ) : PageState<T>()

    data object Loading : PageState<Nothing>()

    data object NoMoreData : PageState<Nothing>()

    data object Empty : PageState<Nothing>()

    data class Error<out T>(
        val throwable: Throwable,
        val cachedInfo: T? = null
    ) : PageState<T>()
}

/** 手里有可展示的数据时非空：[Success] 的 info，或 [Error] 保留的缓存。 */
val <T> PageState<T>.dataOrNull: T?
    get() = when (this) {
        is PageState.Success -> info
        is PageState.Error -> cachedInfo
        else -> null
    }
