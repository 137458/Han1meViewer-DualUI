package com.yenaly.han1meviewer.ui.subscription.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.logic.NetworkRepo
import com.yenaly.han1meviewer.logic.model.MySubscriptions
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.ui.subscription.model.mergeMySubscriptions
import com.yenaly.han1meviewer.ui.viewmodel.PagedListLoader
import com.yenaly.han1meviewer.ui.viewmodel.UiEffect
import com.yenaly.han1meviewer.ui.viewmodel.emitRefreshResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject

/**
 * 我的订阅。载荷同时带侧栏作者列表和视频列表，两者都按页累积，所以直接给 [com.yenaly.han1meviewer.ui.viewmodel.PagedListLoader] 提供 merge。
 */
@HiltViewModel
class MySubscriptionsViewModel @Inject constructor() : ViewModel() {

    private val _effects = MutableSharedFlow<UiEffect>(extraBufferCapacity = 8)
    val effects = _effects.asSharedFlow()

    private val loader = PagedListLoader(
        onUserRefreshFinished = { _effects.emitRefreshResult(it) },
        scope = viewModelScope,
        fetch = { page -> NetworkRepo.getMySubscriptions(page = page) },
        // 去重与拼接的规则在 mergeMySubscriptions 里，可脱离网络与 ViewModel 单测
        merge = { cached, incoming -> mergeMySubscriptions(cached, incoming) },
    )

    val subscriptionsState: StateFlow<PageState<PagedList<MySubscriptions>>> = loader.state

    fun reset() = loader.clear()

    fun refresh() = loader.refresh()

    fun loadMore() = loader.loadMore()

    fun goToPage(page: Int) = loader.goToPage(page)
}