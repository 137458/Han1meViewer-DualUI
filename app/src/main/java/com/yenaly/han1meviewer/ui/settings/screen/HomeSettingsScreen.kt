package com.yenaly.han1meviewer.ui.settings.screen

import android.os.Parcelable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.logic.prefs.HorizontalCardCountConfig
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.prefs.SearchGridColumnsConfig
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.ui.component.dialog.ChoiceDialog
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.navigation.settings.rememberSettingsListContentPadding
import com.yenaly.han1meviewer.ui.settings.model.HomeSettingsUiState
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import kotlinx.parcelize.Parcelize

internal enum class HomeSettingsChoiceDialog {
    VideoLanguage,
    VideoQuality,
    DarkMode,
    AppLanguage,
    AppFontScale,
    ThemeColor,
}

/**
 * 单个设置分类的详情内容。
 *
 * 手机和双栏模式的右侧面板共用该页面，仅根据 [category] 展示对应设置项。
 */
/** 首页外观设置的编辑对话框互斥，可随配置变更保存 */
@Parcelize
internal sealed interface HomeEditDialog : Parcelable {
    @Parcelize data object SearchGridColumns : HomeEditDialog
    @Parcelize data object HorizontalCardCount : HomeEditDialog
    @Parcelize data object HomeCategory : HomeEditDialog
}

@Composable
fun HomeSettingsScreen(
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
    onUiSkinColorOsChange: (Boolean) -> Unit = {},
) {
    var activeDialog by rememberSaveable { mutableStateOf<HomeSettingsChoiceDialog?>(null) }
    // 首页外观设置的编辑对话框互斥，可随配置变更保存
    var dialog by rememberSaveable { mutableStateOf<HomeEditDialog?>(null) }

    ChoiceDialog(
        visible = activeDialog == HomeSettingsChoiceDialog.VideoLanguage,
        title = stringResource(R.string.video_language),
        options = listOf(
            stringResource(R.string.traditional_chinese) to "zht",
            stringResource(R.string.simplified_chinese) to "zhs",
        ),
        selectedValue = state.videoLanguage,
        onDismiss = { activeDialog = null },
        onSelect = {
            activeDialog = null
            onVideoLanguageChange(it)
        },
    )

    ChoiceDialog(
        visible = activeDialog == HomeSettingsChoiceDialog.VideoQuality,
        title = stringResource(R.string.default_video_quilty),
        options = listOf("480P" to "480P", "720P" to "720P", "1080P" to "1080P"),
        selectedValue = state.defaultVideoQuality,
        onDismiss = { activeDialog = null },
        onSelect = {
            activeDialog = null
            onVideoQualityChange(it)
        },
    )

    ChoiceDialog(
        visible = activeDialog == HomeSettingsChoiceDialog.DarkMode,
        title = stringResource(R.string.dark_theme),
        options = listOf(
            stringResource(R.string.follow_system) to "follow_system",
            stringResource(R.string.always_off) to "always_off",
            stringResource(R.string.always_on) to "always_on",
        ),
        selectedValue = state.darkMode,
        onDismiss = { activeDialog = null },
        onSelect = {
            activeDialog = null
            onDarkModeChange(it)
        },
    )

    ChoiceDialog(
        visible = activeDialog == HomeSettingsChoiceDialog.AppLanguage,
        title = stringResource(R.string.app_lang),
        options = listOf(
            stringResource(R.string.follow_system) to "system",
            stringResource(R.string.simplified_chinese) to "zh-rCN",
            stringResource(R.string.traditional_chinese) to "zh",
            stringResource(R.string.japanese_lang) to "ja",
            stringResource(R.string.english_lang) to "en",
        ),
        selectedValue = state.appLanguage,
        onDismiss = { activeDialog = null },
        onSelect = {
            activeDialog = null
            onOpenAppLanguageSettings(it)
        },
    )

    ChoiceDialog(
        visible = activeDialog == HomeSettingsChoiceDialog.AppFontScale,
        title = stringResource(R.string.app_font_scale),
        options = AppFontScale.entries.map { scale ->
            stringResource(scale.displayNameRes) to scale.key
        },
        selectedValue = state.appFontScaleKey,
        onDismiss = { activeDialog = null },
        onSelect = {
            activeDialog = null
            onAppFontScaleChange(it)
        },
    )

    ThemeColorPresetDialog(
        visible = activeDialog == HomeSettingsChoiceDialog.ThemeColor,
        presets = ThemeColorPreset.entries,
        selectedKey = state.themeColorKey,
        onDismiss = { activeDialog = null },
        onSelect = {
            activeDialog = null
            onThemeColorChange(it)
        },
    )

    if (dialog == HomeEditDialog.SearchGridColumns) {
        SearchGridColumnsDialog(
            initialConfig = state.searchGridColumnsConfig,
            onDismiss = { dialog = null },
            onConfirm = {
                dialog = null
                onSearchGridColumnsConfigChange(it)
            },
        )
    }

    if (dialog == HomeEditDialog.HorizontalCardCount) {
        HorizontalCardCountDialog(
            initialConfig = state.horizontalCardCountConfig,
            onDismiss = { dialog = null },
            onConfirm = {
                dialog = null
                onHorizontalCardCountConfigChange(it)
            },
        )
    }

    if (dialog == HomeEditDialog.HomeCategory) {
        HomeCategoryLayoutDialog(
            state = state,
            onDismiss = { dialog = null },
            onConfirm = { order, hiddenKeys ->
                dialog = null
                onHomeCategoryPreferencesChange(order, hiddenKeys)
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = rememberSettingsListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        when (category) {
            SettingsCategory.Appearance -> appearanceSettingsSection(
                state = state,
                onOpenChoiceDialog = { activeDialog = it },
                onOpenEditDialog = { dialog = it },
                onPureBlackDarkModeChange = onPureBlackDarkModeChange,
                onUiSkinColorOsChange = onUiSkinColorOsChange,
                onIgnoreSystemDisplaySizeChange = onIgnoreSystemDisplaySizeChange,
                onSearchPaginationChange = onSearchPaginationChange,
                onSearchArtistIgnoreVideoTypeChange = onSearchArtistIgnoreVideoTypeChange,
                onShowExitConfirmChange = onShowExitConfirmChange,
                onDisablePredictiveBackChange = onDisablePredictiveBackChange,
            )

            SettingsCategory.Playback -> playbackSettingsSection(
                state = state,
                onOpenChoiceDialog = { activeDialog = it },
                onOpenPlayerSettings = onOpenPlayerSettings,
                onAllowPipModeChange = onAllowPipModeChange,
                onAllowResumePlaybackChange = onAllowResumePlaybackChange,
                onShowPlayedIndicatorChange = onShowPlayedIndicatorChange,
                onWatchedProgressThresholdChange = onWatchedProgressThresholdChange,
                onRelatedVideoAsTabChange = onRelatedVideoAsTabChange,
                onDisableMobileDataWarningChange = onDisableMobileDataWarningChange,
                onDisableCommentsChange = onDisableCommentsChange,
            )

            // 网络、下载和关键帧直接展示对应设置页，不再经过重复的聚合页。
            SettingsCategory.Network,
            SettingsCategory.Download,
            SettingsCategory.Keyframes -> Unit

            SettingsCategory.Privacy -> privacySettingsSection(
                state = state,
                onUseAnalyticsChange = onUseAnalyticsChange,
                onUseLockScreenChange = onUseLockScreenChange,
                onOpenFakeLauncherIcon = onOpenFakeLauncherIcon,
            )

            SettingsCategory.Data -> dataSettingsSection(
                state = state,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onClearCache = onClearCache,
            )

            SettingsCategory.About -> aboutSettingsSection(
                state = state,
                onCheckUpdate = onCheckUpdate,
                onUseCIUpdateChannelChange = onUseCIUpdateChannelChange,
                onUpdatePopupIntervalDaysChange = onUpdatePopupIntervalDaysChange,
                onSubmitBug = onSubmitBug,
                onOpenForum = onOpenForum,
                onOpenOpenSourceLicense = onOpenOpenSourceLicense,
                onOpenAboutPage = onOpenAboutPage,
            )
        }
    }
}
