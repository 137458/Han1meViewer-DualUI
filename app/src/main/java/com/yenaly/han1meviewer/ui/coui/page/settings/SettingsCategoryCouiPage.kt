// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.prefs.HorizontalCardCountConfig
import com.yenaly.han1meviewer.logic.prefs.SearchGridColumnsConfig
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.navigateSettingsDestination
import com.yenaly.han1meviewer.ui.navigation.settings.AboutAppRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategoryRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SharedHKeyframesRoute
import com.yenaly.han1meviewer.ui.settings.SettingsCategoryRouteScreen
import com.yenaly.han1meviewer.ui.settings.model.HomeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.HomeSettingsScreen
import com.yenaly.han1meviewer.util.ext.findActivityOrNull

/**
 * 设置一级分类详情（ColorOS 版）。
 *
 * 走 B 路线：本分类页是 8 个分类共用的巨型复合屏（26KB 无状态内容 + 备份导入、
 * 清缓存、许可、假图标、重启确认等 6 个弹窗，以及备份文档选择器等系统集成），
 * 全量 A 重写必然丢功能。因此外壳换成 [CouiScaffold]，正文沿用 HyperOS 的状态装配
 * 与无状态内容；[CouiSettingsCategoryContent] 保留同 UiState 的无状态入口供
 * P4H-1 成对截图。
 */
@Composable
fun CouiSettingsCategoryScreen(key: SettingsCategoryRoute) {
    // 与 MainNavHost:297-298 一致：未知 key 回落到 Appearance，而不是空白页。
    val category = couiSettingsCategoryOf(key.categoryKey)
    if (category == SettingsCategory.Keyframes) {
        CouiHKeyframeSettingsScreen(HKeyframeSettingsRoute)
        return
    }
    val navigator = rememberCouiNavigator()
    val activity = LocalContext.current.findActivityOrNull<MainActivity>()

    CouiScaffold(
        title = stringResource(category.titleRes),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        // 正文复用 HyperOS 的分类设置页（8 个分类共用同一复合屏），滚动节点在它内部且
        // 不接受 contentPadding，这里只能整块让出页面壳的 padding：本页顶栏无正文采样对象属预期。
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (activity == null) {
                // 分类页需要 activity.appSession（版本检查/重启）与备份导出，缺宿主时明确降级。
                CouiErrorState(message = stringResource(R.string.settings_requires_host_activity))
            } else {
                SettingsCategoryRouteScreen(
                    category = category,
                    activity = activity,
                    onNavigateToPlayerSettings = {
                        navigator?.navigateSettingsDestination(PlayerSettingsRoute)
                    },
                    onNavigateToHKeyframes = {
                        navigator?.navigateSettingsDestination(HKeyframesRoute)
                    },
                    onNavigateToSharedHKeyframes = {
                        navigator?.navigateSettingsDestination(SharedHKeyframesRoute)
                    },
                    onNavigateToAboutPage = {
                        navigator?.navigateSettingsDestination(AboutAppRoute)
                    },
                )
            }
        }
    }
}

/** 路由参数 key → 分类枚举；未知 key 回落 [SettingsCategory.Appearance]（与 MainNavHost 同规则）。 */
internal fun couiSettingsCategoryOf(categoryKey: String?): SettingsCategory =
    SettingsCategory.fromKey(categoryKey) ?: SettingsCategory.Appearance

/**
 * 无状态分类页内容：只吃不可变 UiState + 回调，正文直接复用 HyperOS 的
 * [HomeSettingsScreen]（B 路线），保证 8 个分类的设置项、联动弹窗与文案零丢失。
 */
@Composable
fun CouiSettingsCategoryContent(
    category: SettingsCategory,
    state: HomeSettingsUiState,
    onVideoLanguageChange: (String) -> Unit,
    onVideoQualityChange: (String) -> Unit,
    onDarkModeChange: (String) -> Unit,
    onAllowPipModeChange: (Boolean) -> Unit,
    onAllowResumePlaybackChange: (Boolean) -> Unit,
    onShowPlayedIndicatorChange: (Boolean) -> Unit,
    onWatchedProgressThresholdChange: (Int) -> Unit,
    onSearchPaginationChange: (Boolean) -> Unit,
    onRelatedVideoAsTabChange: (Boolean) -> Unit,
    onSearchArtistIgnoreVideoTypeChange: (Boolean) -> Unit,
    onDisableMobileDataWarningChange: (Boolean) -> Unit,
    onDisablePredictiveBackChange: (Boolean) -> Unit,
    onShowExitConfirmChange: (Boolean) -> Unit,
    onDisableCommentsChange: (Boolean) -> Unit,
    onSearchGridColumnsConfigChange: (SearchGridColumnsConfig) -> Unit,
    onHorizontalCardCountConfigChange: (HorizontalCardCountConfig) -> Unit,
    onUseCIUpdateChannelChange: (Boolean) -> Unit,
    onUseAnalyticsChange: (Boolean) -> Unit,
    onUseLockScreenChange: (Boolean) -> Unit,
    onThemeColorChange: (String) -> Unit,
    onPureBlackDarkModeChange: (Boolean) -> Unit,
    onHomeCategoryPreferencesChange: (List<String>, Set<String>) -> Unit,
    onOpenPlayerSettings: () -> Unit,
    onOpenAppLanguageSettings: (String) -> Unit,
    onAppFontScaleChange: (String) -> Unit,
    onIgnoreSystemDisplaySizeChange: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    onUpdatePopupIntervalDaysChange: (Int) -> Unit,
    onOpenFakeLauncherIcon: () -> Unit,
    onOpenOpenSourceLicense: () -> Unit,
    onOpenAboutPage: () -> Unit,
    onClearCache: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSubmitBug: () -> Unit,
    onOpenForum: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        HomeSettingsScreen(
            category = category,
            state = state,
            onVideoLanguageChange = onVideoLanguageChange,
            onVideoQualityChange = onVideoQualityChange,
            onDarkModeChange = onDarkModeChange,
            onAllowPipModeChange = onAllowPipModeChange,
            onAllowResumePlaybackChange = onAllowResumePlaybackChange,
            onShowPlayedIndicatorChange = onShowPlayedIndicatorChange,
            onWatchedProgressThresholdChange = onWatchedProgressThresholdChange,
            onSearchPaginationChange = onSearchPaginationChange,
            onRelatedVideoAsTabChange = onRelatedVideoAsTabChange,
            onSearchArtistIgnoreVideoTypeChange = onSearchArtistIgnoreVideoTypeChange,
            onDisableMobileDataWarningChange = onDisableMobileDataWarningChange,
            onDisablePredictiveBackChange = onDisablePredictiveBackChange,
            onShowExitConfirmChange = onShowExitConfirmChange,
            onDisableCommentsChange = onDisableCommentsChange,
            onSearchGridColumnsConfigChange = onSearchGridColumnsConfigChange,
            onHorizontalCardCountConfigChange = onHorizontalCardCountConfigChange,
            onUseCIUpdateChannelChange = onUseCIUpdateChannelChange,
            onUseAnalyticsChange = onUseAnalyticsChange,
            onUseLockScreenChange = onUseLockScreenChange,
            onThemeColorChange = onThemeColorChange,
            onPureBlackDarkModeChange = onPureBlackDarkModeChange,
            onHomeCategoryPreferencesChange = onHomeCategoryPreferencesChange,
            onOpenPlayerSettings = onOpenPlayerSettings,
            onOpenAppLanguageSettings = onOpenAppLanguageSettings,
            onAppFontScaleChange = onAppFontScaleChange,
            onIgnoreSystemDisplaySizeChange = onIgnoreSystemDisplaySizeChange,
            onCheckUpdate = onCheckUpdate,
            onUpdatePopupIntervalDaysChange = onUpdatePopupIntervalDaysChange,
            onOpenFakeLauncherIcon = onOpenFakeLauncherIcon,
            onOpenOpenSourceLicense = onOpenOpenSourceLicense,
            onOpenAboutPage = onOpenAboutPage,
            onClearCache = onClearCache,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onSubmitBug = onSubmitBug,
            onOpenForum = onOpenForum,
        )
    }
}
