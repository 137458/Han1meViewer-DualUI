// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.registry

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiAboutAppScreen
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiDownloadSettingsScreen
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiHKeyframeSettingsScreen
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiHKeyframesScreen
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiHomeSettingsScreen
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiMpvPlayerSettingsScreen
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiNetworkSettingsScreen
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiPlayerSettingsScreen
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiSettingsCategoryScreen
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiSharedHKeyframesScreen
import com.yenaly.han1meviewer.ui.navigation.settings.AboutAppRoute
import com.yenaly.han1meviewer.ui.navigation.settings.DownloadSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HomeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.MpvPlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.NetworkSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategoryRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SharedHKeyframesRoute
import kotlin.reflect.KClass

/**
 * P4-C1 批次的 ColorOS 页面表：设置 10 条路由。
 *
 * 未命中的路由仍自动回落 HyperOS（见 [com.yenaly.han1meviewer.ui.navigation.SkinRoute]）。
 */
internal fun couiPagesC1(): Map<KClass<out NavKey>, @Composable (NavKey) -> Unit> = mapOf(
    AboutAppRoute::class to { key -> CouiAboutAppScreen(key as AboutAppRoute) },
    HomeSettingsRoute::class to { key -> CouiHomeSettingsScreen(key as HomeSettingsRoute) },
    SettingsCategoryRoute::class to { key ->
        CouiSettingsCategoryScreen(key as SettingsCategoryRoute)
    },
    PlayerSettingsRoute::class to { key -> CouiPlayerSettingsScreen(key as PlayerSettingsRoute) },
    NetworkSettingsRoute::class to { key -> CouiNetworkSettingsScreen(key as NetworkSettingsRoute) },
    DownloadSettingsRoute::class to { key ->
        CouiDownloadSettingsScreen(key as DownloadSettingsRoute)
    },
    MpvPlayerSettingsRoute::class to { key ->
        CouiMpvPlayerSettingsScreen(key as MpvPlayerSettingsRoute)
    },
    HKeyframesRoute::class to { key -> CouiHKeyframesScreen(key as HKeyframesRoute) },
    SharedHKeyframesRoute::class to { key ->
        CouiSharedHKeyframesScreen(key as SharedHKeyframesRoute)
    },
    HKeyframeSettingsRoute::class to { key ->
        CouiHKeyframeSettingsScreen(key as HKeyframeSettingsRoute)
    },
)
