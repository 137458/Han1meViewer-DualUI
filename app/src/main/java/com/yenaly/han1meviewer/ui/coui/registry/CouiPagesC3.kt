// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.registry

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.coui.page.getchu.CouiGetchuDetailScreen
import com.yenaly.han1meviewer.ui.coui.page.getchu.CouiGetchuPreviewScreen
import com.yenaly.han1meviewer.ui.coui.page.playlist.CouiPlaylistScreen
import com.yenaly.han1meviewer.ui.coui.page.search.CouiSearchScreen
import com.yenaly.han1meviewer.ui.coui.page.subscription.CouiSubscriptionScreen
import com.yenaly.han1meviewer.ui.navigation.GetchuPreviewDetailRoute
import com.yenaly.han1meviewer.ui.navigation.GetchuPreviewRoute
import com.yenaly.han1meviewer.ui.navigation.MyPlaylistRoute
import com.yenaly.han1meviewer.ui.navigation.SearchRoute
import com.yenaly.han1meviewer.ui.navigation.SubscriptionRoute
import kotlin.reflect.KClass

/**
 * P4-C3 批次的 ColorOS 页面表：搜索、我的清单、我的订阅、Getchu 预告列表与详情。
 *
 * 表里没有的路由仍自动回落 HyperOS 实现（见 [couiPages]）。
 */
internal fun couiPagesC3(): Map<KClass<out NavKey>, @Composable (NavKey) -> Unit> = mapOf(
    SearchRoute::class to { key -> CouiSearchScreen(key as SearchRoute) },
    MyPlaylistRoute::class to { key -> CouiPlaylistScreen(key as MyPlaylistRoute) },
    SubscriptionRoute::class to { key -> CouiSubscriptionScreen(key as SubscriptionRoute) },
    GetchuPreviewRoute::class to { key -> CouiGetchuPreviewScreen(key as GetchuPreviewRoute) },
    GetchuPreviewDetailRoute::class to { key ->
        CouiGetchuDetailScreen(key as GetchuPreviewDetailRoute)
    },
)
