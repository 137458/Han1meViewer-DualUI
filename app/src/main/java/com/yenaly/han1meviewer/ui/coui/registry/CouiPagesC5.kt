// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.registry

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.coui.page.account.CouiAccountScreen
import com.yenaly.han1meviewer.ui.coui.page.account.CouiAvatarCropScreen
import com.yenaly.han1meviewer.ui.coui.page.account.CouiProfileScreen
import com.yenaly.han1meviewer.ui.coui.page.checkin.CouiDailyCheckInScreen
import com.yenaly.han1meviewer.ui.coui.page.creator.CouiCreatorCenterScreen
import com.yenaly.han1meviewer.ui.coui.page.download.CouiDownloadScreen
import com.yenaly.han1meviewer.ui.navigation.AccountRoute
import com.yenaly.han1meviewer.ui.navigation.AvatarCropRoute
import com.yenaly.han1meviewer.ui.navigation.CreatorCenterRoute
import com.yenaly.han1meviewer.ui.navigation.DailyCheckInRoute
import com.yenaly.han1meviewer.ui.navigation.DownloadRoute
import com.yenaly.han1meviewer.ui.navigation.ProfileRoute
import kotlin.reflect.KClass

/**
 * P4-C5 批次的 ColorOS 页面表：打卡、下载、创作者中心与账号族页面。
 */
internal fun couiPagesC5(): Map<KClass<out NavKey>, @Composable (NavKey) -> Unit> = mapOf(
    ProfileRoute::class to { key -> CouiProfileScreen(key as ProfileRoute) },
    AccountRoute::class to { key -> CouiAccountScreen(key as AccountRoute) },
    AvatarCropRoute::class to { key -> CouiAvatarCropScreen(key as AvatarCropRoute) },
    DailyCheckInRoute::class to { key -> CouiDailyCheckInScreen(key as DailyCheckInRoute) },
    DownloadRoute::class to { key -> CouiDownloadScreen(key as DownloadRoute) },
    CreatorCenterRoute::class to { key -> CouiCreatorCenterScreen(key as CreatorCenterRoute) },
)
