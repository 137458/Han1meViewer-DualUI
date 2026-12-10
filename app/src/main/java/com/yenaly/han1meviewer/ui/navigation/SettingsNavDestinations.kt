package com.yenaly.han1meviewer.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.settings.AboutAppRoute
import com.yenaly.han1meviewer.ui.navigation.settings.DownloadSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HomeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.MpvPlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.NetworkSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategoryRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsHomeRouteScreen
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsScaffold
import com.yenaly.han1meviewer.ui.navigation.settings.SharedHKeyframesRoute
import com.yenaly.han1meviewer.ui.settings.DownloadSettingsRouteScreen
import com.yenaly.han1meviewer.ui.settings.HKeyframeSettingsRouteScreen
import com.yenaly.han1meviewer.ui.settings.HKeyframesRouteScreen
import com.yenaly.han1meviewer.ui.settings.HKeyframesTopBarActions
import com.yenaly.han1meviewer.ui.settings.MpvPlayerSettingsRouteScreen
import com.yenaly.han1meviewer.ui.settings.NetworkSettingsRouteScreen
import com.yenaly.han1meviewer.ui.settings.PlayerSettingsRouteScreen
import com.yenaly.han1meviewer.ui.settings.SettingsCategoryRouteScreen
import com.yenaly.han1meviewer.ui.settings.SharedHKeyframesRouteScreen
import com.yenaly.han1meviewer.ui.settings.screen.AboutAppScreen

/** 设置相关页面的导航图定义。 */
internal fun EntryProviderScope<NavKey>.registerSettingsDestinations(
    activity: MainActivity,
    navigator: Navigator,
    onNavigateToVideo: (String) -> Unit,
) {
    screen<AboutAppRoute> { key ->
        SkinRoute(key) {
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = HomeSettingsRoute,
            ) {
                AboutAppScreen()
            }
        }
    }
    screen<HomeSettingsRoute> { key ->
        SkinRoute(key) {
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = HomeRoute,
            ) {
                SettingsHomeRouteScreen(
                    onOpenCategory = { category ->
                        navigator.navigateSettingsCategoryDestination(category)
                    },
                )
            }
        }
    }
    screen<SettingsCategoryRoute> { key ->
        SkinRoute(key) {
            val category = SettingsCategory.fromKey(key.categoryKey)
                ?: SettingsCategory.Appearance
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = HomeSettingsRoute,
            ) {
                SettingsCategoryRouteScreen(
                    category = category,
                    activity = activity,
                    onNavigateToPlayerSettings = {
                        navigator.navigateSettingsDestination(PlayerSettingsRoute)
                    },
                    onNavigateToHKeyframes = {
                        navigator.navigateSettingsDestination(HKeyframesRoute)
                    },
                    onNavigateToSharedHKeyframes = {
                        navigator.navigateSettingsDestination(SharedHKeyframesRoute)
                    },
                    onNavigateToAboutPage = {
                        navigator.navigateSettingsDestination(AboutAppRoute)
                    },
                )
            }
        }
    }
    screen<PlayerSettingsRoute> { key ->
        SkinRoute(key) {
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = HomeSettingsRoute,
            ) {
                PlayerSettingsRouteScreen(
                    onNavigateToMpvSettings = {
                        navigator.navigateSettingsDestination(MpvPlayerSettingsRoute)
                    },
                )
            }
        }
    }
    screen<NetworkSettingsRoute> { key ->
        SkinRoute(key) {
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = HomeSettingsRoute,
            ) {
                NetworkSettingsRouteScreen()
            }
        }
    }
    screen<DownloadSettingsRoute> { key ->
        SkinRoute(key) {
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = HomeSettingsRoute,
            ) {
                DownloadSettingsRouteScreen(activity = activity)
            }
        }
    }
    screen<MpvPlayerSettingsRoute> { key ->
        SkinRoute(key) {
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = PlayerSettingsRoute,
            ) {
                MpvPlayerSettingsRouteScreen()
            }
        }
    }
    screen<HKeyframesRoute> { key ->
        SkinRoute(key) {
            var importDialogVisible by remember { mutableStateOf(false) }
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = HKeyframeSettingsRoute,
                actions = {
                    HKeyframesTopBarActions(onImportClick = { importDialogVisible = true })
                },
            ) {
                HKeyframesRouteScreen(
                    onOpenVideo = onNavigateToVideo,
                    importDialogVisible = importDialogVisible,
                    onImportDialogDismiss = { importDialogVisible = false },
                )
            }
        }
    }
    screen<SharedHKeyframesRoute> { key ->
        SkinRoute(key) {
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = HKeyframeSettingsRoute,
            ) {
                SharedHKeyframesRouteScreen(
                    onOpenVideo = onNavigateToVideo,
                )
            }
        }
    }
    screen<HKeyframeSettingsRoute> { key ->
        SkinRoute(key) {
            SettingsScaffold(
                navigator = navigator,
                entryKey = key,
                fallbackDestination = HomeSettingsRoute,
            ) {
                HKeyframeSettingsRouteScreen(
                    onNavigateToHKeyframes = {
                        navigator.navigateSettingsDestination(HKeyframesRoute)
                    },
                    onNavigateToSharedHKeyframes = {
                        navigator.navigateSettingsDestination(SharedHKeyframesRoute)
                    },
                )
            }
        }
    }
}
