// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.registry

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.coui.page.home.CouiHomeScreen
import com.yenaly.han1meviewer.ui.coui.page.library.CouiContentLibraryScreen
import com.yenaly.han1meviewer.ui.coui.page.library.CouiMyFavVideoScreen
import com.yenaly.han1meviewer.ui.coui.page.library.CouiMyWatchLaterScreen
import com.yenaly.han1meviewer.ui.coui.page.library.CouiWatchHistoryScreen
import com.yenaly.han1meviewer.ui.coui.page.preview.CouiPreviewScreen
import com.yenaly.han1meviewer.ui.navigation.ContentLibraryRoute
import com.yenaly.han1meviewer.ui.navigation.HomeRoute
import com.yenaly.han1meviewer.ui.navigation.MyFavVideoRoute
import com.yenaly.han1meviewer.ui.navigation.MyWatchLaterRoute
import com.yenaly.han1meviewer.ui.navigation.PreviewRoute
import com.yenaly.han1meviewer.ui.navigation.WatchHistoryRoute
import kotlin.reflect.KClass

/**
 * P4-C2 批次的 ColorOS 页面表：首页、内容库、观看历史、收藏、稍后观看与新番预告。
 *
 * 未登记的页面继续回落 HyperOS（见 [com.yenaly.han1meviewer.ui.navigation.SkinRoute]）。
 */
internal fun couiPagesC2(): Map<KClass<out NavKey>, @Composable (NavKey) -> Unit> = mapOf(
    HomeRoute::class to { key -> CouiHomeScreen(key as HomeRoute) },
    ContentLibraryRoute::class to { key -> CouiContentLibraryScreen(key as ContentLibraryRoute) },
    WatchHistoryRoute::class to { key -> CouiWatchHistoryScreen(key as WatchHistoryRoute) },
    MyFavVideoRoute::class to { key -> CouiMyFavVideoScreen(key as MyFavVideoRoute) },
    MyWatchLaterRoute::class to { key -> CouiMyWatchLaterScreen(key as MyWatchLaterRoute) },
    PreviewRoute::class to { key -> CouiPreviewScreen(key as PreviewRoute) },
)
