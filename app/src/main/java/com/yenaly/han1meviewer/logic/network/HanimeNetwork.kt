package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.constant.GETCHU_BASE_URL
import com.yenaly.han1meviewer.constant.HANIME_BASE_URL
import com.yenaly.han1meviewer.logic.network.service.GetchuService
import com.yenaly.han1meviewer.logic.network.service.HGitHubService
import com.yenaly.han1meviewer.logic.network.service.HanimeBaseService
import com.yenaly.han1meviewer.logic.network.service.HanimeCommentService
import com.yenaly.han1meviewer.logic.network.service.HanimeMyListService
import com.yenaly.han1meviewer.logic.network.service.HanimeSubscriptionService
import com.yenaly.han1meviewer.util.analytics.HAnalytics

/**
 * @project Hanime1
 * @author Yenaly Liew
 * @time 2022/06/08 008 22:35
 */
object HanimeNetwork {
    @Volatile
    private var _hanimeServiceCache: HanimeBaseService? = null

    @Volatile
    private var _getchuServiceCache: GetchuService? = null

    @Volatile
    private var _commentServiceCache: HanimeCommentService? = null

    @Volatile
    private var _myListServiceCache: HanimeMyListService? = null

    @Volatile
    private var _subscriptionServiceCache: HanimeSubscriptionService? = null

    val hanimeService: HanimeBaseService
        get() = _hanimeServiceCache ?: synchronized(this) {
            _hanimeServiceCache ?: _hanimeService.also { _hanimeServiceCache = it }
        }

    val githubService: HGitHubService by lazy { _githubService }

    val getchuService: GetchuService
        get() = _getchuServiceCache ?: synchronized(this) {
            _getchuServiceCache ?: _getchuService.also { _getchuServiceCache = it }
        }

    val commentService: HanimeCommentService
        get() = _commentServiceCache ?: synchronized(this) {
            _commentServiceCache ?: _commentService.also { _commentServiceCache = it }
        }

    val myListService: HanimeMyListService
        get() = _myListServiceCache ?: synchronized(this) {
            _myListServiceCache ?: _myListService.also { _myListServiceCache = it }
        }

    val subscriptionService: HanimeSubscriptionService
        get() = _subscriptionServiceCache ?: synchronized(this) {
            _subscriptionServiceCache ?: _subscriptionService.also { _subscriptionServiceCache = it }
        }

    private val _hanimeService
        get() = ServiceCreator.create<HanimeBaseService>(HANIME_BASE_URL)

    private val _githubService
        get() = ServiceCreator.createGitHubApi<HGitHubService>()

    private val _getchuService
        get() = ServiceCreator.createGetchu<GetchuService>(GETCHU_BASE_URL)

    private val _commentService
        get() = ServiceCreator.create<HanimeCommentService>(HANIME_BASE_URL)

    private val _myListService
        get() = ServiceCreator.create<HanimeMyListService>(HANIME_BASE_URL)

    private val _subscriptionService
        get() = ServiceCreator.create<HanimeSubscriptionService>(HANIME_BASE_URL)

    fun rebuildNetwork() {
        ServiceCreator.rebuildOkHttpClient()
        synchronized(this) {
            _hanimeServiceCache = null
            _getchuServiceCache = null
            _commentServiceCache = null
            _myListServiceCache = null
            _subscriptionServiceCache = null
        }
        // 网络设置变化后同步 Crashlytics 上下文键
        HAnalytics.updateNetworkContextKeys()
    }
}