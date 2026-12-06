// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui

import com.yenaly.han1meviewer.ui.navigation.HomeRoute
import com.yenaly.han1meviewer.ui.navigation.ContentLibraryRoute
import com.yenaly.han1meviewer.ui.navigation.ProfileRoute
import com.yenaly.han1meviewer.ui.navigation.WatchHistoryRoute
import com.yenaly.han1meviewer.ui.navigation.MyFavVideoRoute
import com.yenaly.han1meviewer.ui.navigation.MyWatchLaterRoute
import com.yenaly.han1meviewer.ui.navigation.MyPlaylistRoute
import com.yenaly.han1meviewer.ui.navigation.SubscriptionRoute
import com.yenaly.han1meviewer.ui.navigation.DailyCheckInRoute
import com.yenaly.han1meviewer.ui.navigation.DownloadRoute
import com.yenaly.han1meviewer.ui.navigation.CreatorCenterRoute
import com.yenaly.han1meviewer.ui.navigation.AccountRoute
import com.yenaly.han1meviewer.ui.navigation.AvatarCropRoute
import com.yenaly.han1meviewer.ui.navigation.SearchRoute
import com.yenaly.han1meviewer.ui.navigation.PreviewRoute
import com.yenaly.han1meviewer.ui.navigation.GetchuPreviewRoute
import com.yenaly.han1meviewer.ui.navigation.GetchuPreviewDetailRoute
import com.yenaly.han1meviewer.ui.navigation.PreviewCommentRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.navigation.settings.AboutAppRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HomeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategoryRoute
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.NetworkSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.DownloadSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.MpvPlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SharedHKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframeSettingsRoute
import com.yenaly.han1meviewer.ui.coui.registry.couiPages
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * P4 门禁：ColorOS 注册表必须覆盖 MainNavHost 的 29 条路由。
 *
 * 只做静态表检查（不进入组合、不启动 Android 环境）：注册表键集与路由清单逐一对应；
 * 少一条该路由就会在 ColorOS 下静默回落 HyperOS，而 P4 门禁要求 29/29。
 */
class CouiRegistryCoverageTest {

    private val expectedRoutes = listOf(
        HomeRoute::class,
        ContentLibraryRoute::class,
        ProfileRoute::class,
        WatchHistoryRoute::class,
        MyFavVideoRoute::class,
        MyWatchLaterRoute::class,
        MyPlaylistRoute::class,
        SubscriptionRoute::class,
        DailyCheckInRoute::class,
        DownloadRoute::class,
        CreatorCenterRoute::class,
        AccountRoute::class,
        AvatarCropRoute::class,
        SearchRoute::class,
        PreviewRoute::class,
        GetchuPreviewRoute::class,
        GetchuPreviewDetailRoute::class,
        PreviewCommentRoute::class,
        VideoRoute::class,
        AboutAppRoute::class,
        HomeSettingsRoute::class,
        SettingsCategoryRoute::class,
        PlayerSettingsRoute::class,
        NetworkSettingsRoute::class,
        DownloadSettingsRoute::class,
        MpvPlayerSettingsRoute::class,
        HKeyframesRoute::class,
        SharedHKeyframesRoute::class,
        HKeyframeSettingsRoute::class,
    )

    @Test
    fun registryCoversAllTwentyNineRoutes() {
        assertEquals(29, expectedRoutes.size)
        assertEquals("ColorOS 注册项必须是 29 条", 29, couiPages.size)
    }

    @Test
    fun registryKeysMatchRouteInventory() {
        val registered = couiPages.keys.mapNotNull { it.simpleName }.sorted()
        val expected = expectedRoutes.mapNotNull { it.simpleName }.sorted()
        assertEquals(expected, registered)
    }
}
