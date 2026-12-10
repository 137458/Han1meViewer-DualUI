package com.yenaly.han1meviewer.ui.settings.screen

import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.list.lazy.AnimatedLazyListScope
import com.yenaly.han1meviewer.ui.component.settings.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.settings.SettingSliderItem
import com.yenaly.han1meviewer.ui.component.settings.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.settings.SettingsGroupTitle
import com.yenaly.han1meviewer.ui.settings.model.HomeSettingsUiState
import com.yenaly.han1meviewer.ui.skin.AppThemeSettings

internal fun AnimatedLazyListScope.appearanceSettingsSection(
    state: HomeSettingsUiState,
    onOpenChoiceDialog: (HomeSettingsChoiceDialog) -> Unit,
    onOpenEditDialog: (HomeEditDialog) -> Unit,
    onPureBlackDarkModeChange: (Boolean) -> Unit,
    onUiSkinColorOsChange: (Boolean) -> Unit,
    onIgnoreSystemDisplaySizeChange: (Boolean) -> Unit,
    onSearchPaginationChange: (Boolean) -> Unit,
    onSearchArtistIgnoreVideoTypeChange: (Boolean) -> Unit,
    onShowExitConfirmChange: (Boolean) -> Unit,
    onDisablePredictiveBackChange: (Boolean) -> Unit,
) {
    item { SettingsGroupTitle(stringResource(R.string.theme)) }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.dark_theme),
            valueText = state.darkModeLabel,
            iconRes = R.drawable.ic_baseline_moon_24,
            onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.DarkMode) },
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.theme_color),
            valueText = state.themeColorName,
            iconRes = R.drawable.ic_baseline_theme_24,
            onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.ThemeColor) },
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.pure_black_dark_mode),
            summary = stringResource(R.string.pure_black_dark_mode_summary),
            checked = state.pureBlackDarkMode,
            iconRes = R.drawable.ic_baseline_contrast_24,
            onCheckedChange = onPureBlackDarkModeChange,
            // 一律浅色时纯黑配色无效，置灰并禁止操作（T-e-29）
            enabled = state.darkMode != AppThemeSettings.DARK_MODE_ALWAYS_OFF,
        )
    }
    // P1-06：界面风格开关。由 Route 层注入写入回调，保持 Screen 无状态。
    item {
        SettingSwitchItem(
            title = stringResource(R.string.ui_skin_coloros),
            summary = stringResource(R.string.ui_skin_coloros_summary),
            checked = state.uiSkinColorOs,
            iconRes = R.drawable.ic_baseline_theme_24,
            onCheckedChange = onUiSkinColorOsChange,
        )
    }

    item { SettingsGroupTitle(stringResource(R.string.settings_group_interface)) }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.app_font_scale),
            summary = stringResource(R.string.app_font_scale_summary),
            valueText = state.appFontScaleLabel,
            iconRes = R.drawable.baseline_format_size_24,
            onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.AppFontScale) },
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.ignore_system_display_size),
            summary = stringResource(R.string.ignore_system_display_size_summary),
            checked = state.ignoreSystemDisplaySize,
            iconRes = R.drawable.baseline_aspect_ratio_24,
            onCheckedChange = onIgnoreSystemDisplaySizeChange,
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.home_category_layout),
            summary = stringResource(
                R.string.home_category_layout_summary,
                state.homeCategoryItems.size - state.hiddenHomeCategoryKeys.size,
                state.homeCategoryItems.size,
            ),
            iconRes = R.drawable.baseline_sort_24,
            onClick = { onOpenEditDialog(HomeEditDialog.HomeCategory) },
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.search_grid_columns_title),
            summary = stringResource(R.string.search_grid_columns_summary),
            valueText = state.searchGridColumnsSummary,
            iconRes = R.drawable.baseline_grid_24,
            onClick = { onOpenEditDialog(HomeEditDialog.SearchGridColumns) },
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.horizontal_card_count_title),
            summary = stringResource(R.string.horizontal_card_count_summary),
            valueText = state.horizontalCardCountSummary,
            iconRes = R.drawable.baseline_row_24,
            onClick = { onOpenEditDialog(HomeEditDialog.HorizontalCardCount) },
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.search_pagination),
            summary = stringResource(R.string.search_pagination_summary),
            checked = state.searchPagination,
            iconRes = R.drawable.baseline_paging_24,
            onCheckedChange = onSearchPaginationChange,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.search_artist_ignore_video_type),
            summary = stringResource(R.string.search_artist_ignore_video_type_summary),
            checked = state.searchArtistIgnoreVideoType,
            iconRes = R.drawable.baseline_prohibit_24,
            onCheckedChange = onSearchArtistIgnoreVideoTypeChange,
        )
    }

    item { SettingsGroupTitle(stringResource(R.string.settings_group_app)) }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.app_lang),
            summary = stringResource(R.string.app_lang_sum),
            valueText = state.appLanguageLabel,
            iconRes = R.drawable.ic_setting_lang,
            onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.AppLanguage) },
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.show_exit_confirm),
            summary = stringResource(R.string.show_exit_confirm_summary),
            checked = state.showExitConfirm,
            iconRes = R.drawable.ic_baseline_close_24,
            onCheckedChange = onShowExitConfirmChange,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.disable_predictive_back_title),
            summary = stringResource(R.string.disable_predictive_back_summary),
            checked = state.disablePredictiveBack,
            iconRes = R.drawable.ic_baseline_arrow_back_24,
            onCheckedChange = onDisablePredictiveBackChange,
        )
    }
}

internal fun AnimatedLazyListScope.playbackSettingsSection(
    state: HomeSettingsUiState,
    onOpenChoiceDialog: (HomeSettingsChoiceDialog) -> Unit,
    onOpenPlayerSettings: () -> Unit,
    onAllowPipModeChange: (Boolean) -> Unit,
    onAllowResumePlaybackChange: (Boolean) -> Unit,
    onShowPlayedIndicatorChange: (Boolean) -> Unit,
    onWatchedProgressThresholdChange: (Int) -> Unit,
    onRelatedVideoAsTabChange: (Boolean) -> Unit,
    onDisableMobileDataWarningChange: (Boolean) -> Unit,
    onDisableCommentsChange: (Boolean) -> Unit,
) {
    item { SettingsGroupTitle(stringResource(R.string.video)) }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.video_language),
            valueText = state.videoLanguageLabel,
            iconRes = R.drawable.baseline_simp_to_trad_24,
            onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.VideoLanguage) },
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.default_video_quilty),
            valueText = state.defaultVideoQuality,
            iconRes = R.drawable.ic_video_quilty,
            onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.VideoQuality) },
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.player_settings),
            iconRes = R.drawable.ic_baseline_play_circle_outline_24,
            onClick = onOpenPlayerSettings,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.related_video_as_tab),
            summary = stringResource(R.string.related_video_as_tab_summary),
            checked = state.relatedVideoAsTab,
            iconRes = R.drawable.ic_baseline_list_24,
            onCheckedChange = onRelatedVideoAsTabChange,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.allow_pip_title),
            summary = stringResource(R.string.allow_pip_disc),
            checked = state.allowPipMode,
            iconRes = R.drawable.ic_pip_mode,
            onCheckedChange = onAllowPipModeChange,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.resume_playback_title),
            summary = stringResource(R.string.resume_playback_summary),
            checked = state.allowResumePlayback,
            iconRes = R.drawable.ic_baseline_skip_24,
            onCheckedChange = onAllowResumePlaybackChange,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.show_played_indicator),
            summary = stringResource(R.string.show_played_indicator_summary),
            checked = state.showPlayedIndicator,
            iconRes = R.drawable.ic_baseline_history_24,
            onCheckedChange = onShowPlayedIndicatorChange,
        )
    }
    item {
        SettingSliderItem(
            title = stringResource(R.string.watched_progress_threshold),
            summary = stringResource(
                R.string.watched_progress_threshold_summary,
                state.watchedProgressThreshold,
            ),
            value = state.watchedProgressThreshold,
            valueRange = 0..100,
            step = 10,
            iconRes = R.drawable.baseline_flag_24,
            // 关闭「显示已观看标记」后阈值不再参与任何判断，置灰避免空调整（T-e-29）
            enabled = state.showPlayedIndicator,
            onValueChange = onWatchedProgressThresholdChange,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.disable_mobile_data_warning),
            summary = stringResource(R.string.disable_mobile_data_warning_summary),
            checked = state.disableMobileDataWarning,
            iconRes = R.drawable.baseline_mobile_data_24,
            onCheckedChange = onDisableMobileDataWarningChange,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.disable_comments_title),
            summary = stringResource(R.string.disable_comments_sum),
            checked = state.disableComments,
            iconRes = R.drawable.ic_comments,
            onCheckedChange = onDisableCommentsChange,
        )
    }
}

internal fun AnimatedLazyListScope.privacySettingsSection(
    state: HomeSettingsUiState,
    onUseAnalyticsChange: (Boolean) -> Unit,
    onUseLockScreenChange: (Boolean) -> Unit,
    onOpenFakeLauncherIcon: () -> Unit,
) {
    item { SettingsGroupTitle(stringResource(R.string.privacy)) }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.analytics_title),
            summary = stringResource(R.string.analytics_summary),
            checked = state.useAnalytics,
            iconRes = R.drawable.baseline_data_usage_24,
            onCheckedChange = onUseAnalyticsChange,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.use_lock_screen),
            summary = stringResource(R.string.use_lock_screen_sum),
            checked = state.useLockScreen,
            iconRes = R.drawable.ic_setting_applock,
            onCheckedChange = onUseLockScreenChange,
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.fake_app_icon),
            summary = stringResource(R.string.select_fake_icon),
            valueText = state.fakeLauncherIconName,
            iconRes = R.drawable.ic_baseline_mask,
            onClick = onOpenFakeLauncherIcon,
        )
    }
}

internal fun AnimatedLazyListScope.dataSettingsSection(
    state: HomeSettingsUiState,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearCache: () -> Unit,
) {
    item { SettingsGroupTitle(stringResource(R.string.settings_group_backup)) }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.backup_export_title),
            summary = stringResource(R.string.backup_export_summary),
            iconRes = R.drawable.baseline_backup_24,
            onClick = onExportBackup,
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.backup_import_title),
            summary = stringResource(R.string.backup_import_summary),
            iconRes = R.drawable.baseline_restore_24,
            onClick = onImportBackup,
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.clear_cache),
            summary = state.cacheSummary,
            iconRes = R.drawable.ic_baseline_clear_all_24,
            onClick = onClearCache,
        )
    }
}

internal fun AnimatedLazyListScope.aboutSettingsSection(
    state: HomeSettingsUiState,
    onCheckUpdate: () -> Unit,
    onUseCIUpdateChannelChange: (Boolean) -> Unit,
    onUpdatePopupIntervalDaysChange: (Int) -> Unit,
    onSubmitBug: () -> Unit,
    onOpenForum: () -> Unit,
    onOpenOpenSourceLicense: () -> Unit,
    onOpenAboutPage: () -> Unit,
) {
    item { SettingsGroupTitle(stringResource(R.string.update)) }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.check_update),
            summary = state.updateSummary,
            iconRes = R.drawable.ic_baseline_update_24,
            onClick = onCheckUpdate,
        )
    }
    item {
        SettingSwitchItem(
            title = stringResource(R.string.use_ci_update_channel),
            checked = state.useCIUpdateChannel,
            iconRes = R.drawable.ic_setting_ci,
            onCheckedChange = onUseCIUpdateChannelChange,
        )
    }
    item {
        SettingSliderItem(
            title = stringResource(R.string.update_popup_interval_days),
            summary = state.updatePopupIntervalSummary,
            value = state.updatePopupIntervalDays,
            valueRange = 0..30,
            iconRes = R.drawable.ic_clock,
            onValueChange = onUpdatePopupIntervalDaysChange,
        )
    }

    item { SettingsGroupTitle(stringResource(R.string.settings_group_feedback)) }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.submit_bug),
            summary = stringResource(R.string.submit_bug_summary),
            iconRes = R.drawable.baseline_bug_report_24,
            onClick = onSubmitBug,
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.forum),
            summary = stringResource(R.string.forum_summary),
            iconRes = R.drawable.baseline_forum_24,
            onClick = onOpenForum,
        )
    }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.open_source_license),
            iconRes = R.drawable.ic_oss,
            onClick = onOpenOpenSourceLicense,
        )
    }

    item { SettingsGroupTitle(stringResource(R.string.settings_group_version)) }
    item {
        SettingNavigationItem(
            title = stringResource(R.string.about),
            summary = state.versionSummary,
            iconRes = R.drawable.ic_baseline_info_24,
            onClick = onOpenAboutPage,
        )
    }
}
