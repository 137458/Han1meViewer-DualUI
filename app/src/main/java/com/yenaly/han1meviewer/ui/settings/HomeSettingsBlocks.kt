package com.yenaly.han1meviewer.ui.settings

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.HanimeConstants
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.ui.home.model.defaultHomeCategoryPreferenceItems
import com.yenaly.han1meviewer.ui.home.model.hiddenHomeCategoryKeys
import com.yenaly.han1meviewer.ui.home.model.homeCategoryOrder
import com.yenaly.han1meviewer.ui.navigation.settings.toIntervalDaysPrettyString
import com.yenaly.han1meviewer.ui.settings.model.HomeSettingsUiState
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset

@SuppressLint("LocalContextGetResourceValueCall")
/** 本页对话框互斥，用一个 sealed 状态代替一组布尔 */
internal sealed interface HomeSettingsDialog {
    data object ClearCacheConfirm : HomeSettingsDialog
    data object LicenseScreen : HomeSettingsDialog
    data object RestartConfirm : HomeSettingsDialog
    data object Analytics : HomeSettingsDialog
    data object LauncherPicker : HomeSettingsDialog
}

internal data class LauncherItem(
    val name: String,
    @param:DrawableRes val iconRes: Int,
    val alias: String,
)

internal fun buildHomeSettingsUiState(
    context: Context,
    launcherItems: List<LauncherItem>,
    updateSummary: String,
    cacheSummary: String,
    uiSkinColorOs: Boolean,
): HomeSettingsUiState {
    val currentAlias = Preferences.fakeLauncherIcon
    val currentItem = launcherItems.find { it.alias == currentAlias } ?: launcherItems.first()
    val videoLanguageLabel = when (Preferences.videoLanguage) {
        "zht" -> context.getString(R.string.traditional_chinese)
        "zhs" -> context.getString(R.string.simplified_chinese)
        else -> Preferences.videoLanguage
    }
    val darkModeLabel = when (Preferences.useDarkMode) {
        "follow_system" -> context.getString(R.string.follow_system)
        "always_off" -> context.getString(R.string.always_off)
        "always_on" -> context.getString(R.string.always_on)
        else -> Preferences.useDarkMode
    }
    val appLanguageValue = Preferences.appLanguage
    val appLanguageLabel = when (appLanguageValue) {
        "system" -> context.getString(R.string.follow_system)
        "zh-rCN" -> context.getString(R.string.simplified_chinese)
        "zh" -> context.getString(R.string.traditional_chinese)
        "ja" -> context.getString(R.string.japanese_lang)
        "en" -> context.getString(R.string.english_lang)
        else -> appLanguageValue
    }
    val searchGridColumnsConfig = Preferences.searchGridColumnsConfig
    val horizontalCardCountConfig = Preferences.horizontalCardCountConfig
    return HomeSettingsUiState(
        videoLanguage = Preferences.videoLanguage,
        videoLanguageLabel = videoLanguageLabel,
        defaultVideoQuality = Preferences.videoQuality,
        darkMode = Preferences.useDarkMode,
        darkModeLabel = darkModeLabel,
        appLanguage = appLanguageValue,
        appLanguageLabel = appLanguageLabel,
        appFontScaleKey = Preferences.appFontScale.key,
        appFontScaleLabel = context.getString(Preferences.appFontScale.displayNameRes),
        ignoreSystemDisplaySize = Preferences.ignoreSystemDisplaySize,
        allowPipMode = Preferences.allowPipMode,
        allowResumePlayback = Preferences.allowResumePlayback,
        showPlayedIndicator = Preferences.showPlayedIndicator,
        watchedProgressThreshold = Preferences.watchedProgressThreshold,
        searchPagination = Preferences.searchPagination,
        relatedVideoAsTab = Preferences.relatedVideoAsTab,
        searchArtistIgnoreVideoType = Preferences.searchArtistIgnoreVideoType,
        disableMobileDataWarning = Preferences.disableMobileDataWarning,
        disablePredictiveBack = Preferences.disablePredictiveBack,
        showExitConfirm = Preferences.showExitConfirm,
        disableComments = Preferences.disableComments,
        collapseDownloadedGroup = Preferences.collapseDownloadedGroup,
        useCIUpdateChannel = Preferences.useCIUpdateChannel,
        useAnalytics = Preferences.isAnalyticsEnabled,
        useLockScreen = Preferences.useLockScreen,
        fakeLauncherIconName = currentItem.name,
        updateSummary = updateSummary,
        cacheSummary = cacheSummary,
        versionSummary = context.getString(
            R.string.current_version,
            "v${BuildConfig.VERSION_NAME}"
        ),
        updatePopupIntervalSummary = toIntervalDaysPrettyString(
            context,
            Preferences.updatePopupIntervalDays
        ),
        updatePopupIntervalDays = Preferences.updatePopupIntervalDays,
        dynamicColorEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        themeColorKey = Preferences.themeColor ?: ThemeColorPreset.DEFAULT.key,
        themeColorName = context.getString(ThemeColorPreset.fromKey(Preferences.themeColor).displayNameRes),
        pureBlackDarkMode = Preferences.pureBlackDarkMode,
        searchGridColumnsSummary = listOf(
            searchGridColumnsConfig.compactColumns,
            searchGridColumnsConfig.mediumColumns,
            searchGridColumnsConfig.expandedColumns,
            searchGridColumnsConfig.largeColumns,
        ).joinToString(" / "),
        searchGridColumnsConfig = searchGridColumnsConfig,
        horizontalCardCountSummary = listOf(
            horizontalCardCountConfig.narrowCount,
            horizontalCardCountConfig.compactCount,
            horizontalCardCountConfig.mediumCount,
            horizontalCardCountConfig.expandedCount,
        ).joinToString(" / "),
        horizontalCardCountConfig = horizontalCardCountConfig,
        homeCategoryItems = defaultHomeCategoryPreferenceItems,
        homeCategoryOrder = homeCategoryOrder,
        hiddenHomeCategoryKeys = hiddenHomeCategoryKeys,
        useAvHomeCategoryTitles = Preferences.baseUrl == HanimeConstants.HANIME_URL[3],
        uiSkinColorOs = uiSkinColorOs,
    )
}
