// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Firebase
import com.google.firebase.analytics.analytics
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.slider.Slider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.app.HanimeApplication
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.constant.HA1_GITHUB_FORUM_URL
import com.yenaly.han1meviewer.constant.HA1_GITHUB_ISSUE_URL
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.HorizontalCardCountConfig
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.prefs.SearchGridColumnsConfig
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.dialog.ChoiceDialog
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.DialogAction
import com.yenaly.han1meviewer.ui.component.dialog.SkinDialogFrame
import com.yenaly.han1meviewer.ui.component.dialog.LicenseDialog
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.list.lazy.AnimatedLazyListScope
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingDisabledAlpha
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingDivider
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingGroup
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingNavigationRow
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingSwitchRow
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.page.settings.component.snapToStep
import com.yenaly.han1meviewer.ui.home.model.saveHomeCategoryPreferences
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.navigateSettingsDestination
import com.yenaly.han1meviewer.ui.navigation.settings.AboutAppRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.LocalSettingsContentPadding
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategoryRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SharedHKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.isDeviceSecureCompat
import com.yenaly.han1meviewer.ui.navigation.settings.isPipPermissionGranted
import com.yenaly.han1meviewer.ui.navigation.settings.openPipPermissionSettings
import com.yenaly.han1meviewer.ui.settings.HomeSettingsDialog
import com.yenaly.han1meviewer.ui.settings.LauncherItem
import com.yenaly.han1meviewer.ui.settings.SettingsCategoryRouteScreen
import com.yenaly.han1meviewer.ui.settings.applyUiSkinPreference
import com.yenaly.han1meviewer.ui.settings.buildHomeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.model.HomeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.HomeCategoryLayoutDialog
import com.yenaly.han1meviewer.ui.settings.screen.HomeEditDialog
import com.yenaly.han1meviewer.ui.settings.screen.HomeSettingsChoiceDialog
import com.yenaly.han1meviewer.ui.settings.screen.HorizontalCardCountDialog
import com.yenaly.han1meviewer.ui.settings.screen.SearchGridColumnsDialog
import com.yenaly.han1meviewer.ui.settings.screen.ThemeColorPresetDialog
import com.yenaly.han1meviewer.ui.settings.viewmodel.HomeSettingsViewModel
import com.yenaly.han1meviewer.ui.skin.AppThemeSettings
import com.yenaly.han1meviewer.ui.skin.UiSkin
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import com.yenaly.han1meviewer.util.analytics.FirebaseGuard
import com.yenaly.han1meviewer.util.ext.ActivityManager
import com.yenaly.han1meviewer.util.ext.browse
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import com.yenaly.han1meviewer.util.ext.runAfterUiSettles
import com.yenaly.han1meviewer.util.ui.ThemeUtils
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置一级分类详情（ColorOS 版）。
 *
 * 分类分两种落法：
 * - [SettingsCategory.Keyframes]：直接转交 COUI 关键帧页；
 * - 其余 6 个分类（含 Network / Download）：正文一律 COUI 行。Network / Download 的正文在
 *   ui/settings 的两个 Route 里按皮肤分派，ColorOS 落 CouiNetworkSettingsBody /
 *   CouiDownloadSettingsBody，HyperOS 保留原 Miuix 正文；这里只是把路由转交给它们，
 *   页面壳仍是本页的 [CouiScaffold]。[SettingsCategory.Appearance] 等 5 个分类由
 *   [CouiCategorySettingsRoute] 用 [CouiSettingGroup] 与
 *   [com.yenaly.han1meviewer.ui.coui.component.CouiSettingRow] 组合重写。
 */
@Composable
fun CouiSettingsCategoryScreen(key: SettingsCategoryRoute) {
    // 与 MainNavHost:297-298 一致：未知 key 回落到 Appearance，而不是空白页。
    val category = couiSettingsCategoryOf(key.categoryKey)
    when (category) {
        SettingsCategory.Keyframes -> CouiHKeyframeSettingsScreen(HKeyframeSettingsRoute)
        SettingsCategory.Network, SettingsCategory.Download -> CouiRouteBodyCategoryScreen(category)
        else -> CouiCategorySettingsRoute(category)
    }
}

/** 路由参数 key → 分类枚举；未知 key 回落 [SettingsCategory.Appearance]（与 MainNavHost 同规则）。 */
internal fun couiSettingsCategoryOf(categoryKey: String?): SettingsCategory =
    SettingsCategory.fromKey(categoryKey) ?: SettingsCategory.Appearance

/**
 * 路由转交型分类页：COUI 外壳 + 由 Route 分派的正文（Network / Download）。
 *
 * 正文自带滚动节点且不接受 contentPadding，这里只能整块让出页面壳的 padding：
 * 这两页的顶栏拿不到正文采样对象属预期。
 */
@Composable
private fun CouiRouteBodyCategoryScreen(category: SettingsCategory) {
    val navigator = rememberCouiNavigator()
    val activity = LocalContext.current.findActivityOrNull<MainActivity>()
    CouiScaffold(
        title = stringResource(category.titleRes),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CompositionLocalProvider(LocalSettingsContentPadding provides padding) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (activity == null) {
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
}

/**
 * A 路线分类页：状态装配与宿主集成（版本检查、缓存统计、备份 SAF 导出导入、假图标、重启）
 * 与 HyperOS 的 SettingsCategoryRouteScreen 同源，区别只在正文换成 COUI 行。
 */
@Composable
private fun CouiCategorySettingsRoute(category: SettingsCategory) {
    val navigator = rememberCouiNavigator()
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val activity = context.findActivityOrNull<MainActivity>()
    if (activity == null) {
        // 分类页需要 activity.appSession（版本检查/重启）与备份导出，缺宿主时明确降级。
        CouiScaffold(
            title = stringResource(category.titleRes),
            onBack = { navigator.couiGoBack() },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                CouiErrorState(message = stringResource(R.string.settings_requires_host_activity))
            }
        }
        return
    }

    val versionState by activity.appSession.versionFlow.collectAsStateWithLifecycle()
    val settings by AppDataStore.settings.state.collectAsStateWithLifecycle()
    val viewModel: HomeSettingsViewModel = hiltViewModel()
    // 本页对话框互斥，用一个 sealed 状态代替一组布尔
    var dialog by remember { mutableStateOf<HomeSettingsDialog?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val requestPipAlert = stringResource(R.string.request_pip_alert)
    val notSetSysLock = stringResource(R.string.not_set_sys_lock)
    val cacheEmpty = stringResource(R.string.cache_empty)
    val fakeIconHint = stringResource(R.string.fake_icon_hint)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        viewModel.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        pendingImportUri = uri
    }

    val hanimeAppName = stringResource(R.string.hanime_app_name)
    val fakeNameCalc = stringResource(R.string.app_name_fake_calc)
    val fakeNameCornhub = stringResource(R.string.app_name_fake_cornhub)
    val fakeNameXXT = stringResource(R.string.app_name_fake_xxt)

    val launcherItems = remember(context) {
        listOf(
            LauncherItem(
                name = hanimeAppName,
                iconRes = R.drawable.ic_launcher_new,
                alias = "com.yenaly.han1meviewer.LauncherAliasDefault",
            ),
            LauncherItem(
                name = fakeNameCalc,
                iconRes = R.drawable.ic_launcher_calc,
                alias = "com.yenaly.han1meviewer.LauncherFakeCalc",
            ),
            LauncherItem(
                name = fakeNameCornhub,
                iconRes = R.drawable.ic_launcher_cornhub,
                alias = "com.yenaly.han1meviewer.LauncherFakeCornhub",
            ),
            LauncherItem(
                name = fakeNameXXT,
                iconRes = R.drawable.ic_launcher_xxt,
                alias = "com.yenaly.han1meviewer.LauncherFakeXxt",
            ),
        )
    }

    val cacheSummary by viewModel.cacheSummary.collectAsStateWithLifecycle()

    UiEffectHost(effects = viewModel.effects) { effect ->
        if (effect is HomeSettingsViewModel.Effect.BackupImported) activity.recreate()
    }

    val checkUpdateFailedText = stringResource(R.string.check_update_failed)
    val checkingUpdateText = stringResource(R.string.checking_update)
    val alreadyLatestUpdateText = stringResource(R.string.already_latest_update)
    val checkUpdateSuccessText = (versionState as? PageState.Success)?.info?.let { info ->
        stringResource(R.string.check_update_success, info.version)
    }
    val updateSummary = remember(
        versionState,
        checkUpdateFailedText,
        checkingUpdateText,
        alreadyLatestUpdateText,
        checkUpdateSuccessText,
    ) {
        // versionState 是委托属性，只能在这里取一次快照，无法智能转换
        when (val state = versionState) {
            is PageState.Error -> {
                state.throwable.message?.takeIf { it.isNotBlank() } ?: checkUpdateFailedText
            }

            is PageState.Loading -> checkingUpdateText

            is PageState.Success -> checkUpdateSuccessText ?: alreadyLatestUpdateText

            else -> checkUpdateFailedText
        }
    }
    val uiState = remember(settings, updateSummary, cacheSummary, launcherItems, context) {
        buildHomeSettingsUiState(
            context = context,
            launcherItems = launcherItems,
            updateSummary = updateSummary,
            cacheSummary = cacheSummary,
            uiSkinColorOs = UiSkin.fromKey(settings.appearance.uiSkin) == UiSkin.COLOROS,
        )
    }

    CouiScaffold(
        title = stringResource(category.titleRes),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CouiSettingsCategoryContent(
            category = category,
            state = uiState,
            onVideoLanguageChange = { value ->
                if (value != Preferences.videoLanguage) {
                    AppDataStore.settings.set { it.copy(player = it.player.copy(videoLanguage = value)) }
                    dialog = HomeSettingsDialog.RestartConfirm
                }
            },
            onVideoQualityChange = { value ->
                AppDataStore.settings.set { it.copy(player = it.player.copy(videoQuality = value)) }
                GlobalToasts.show(
                    resources.getString(R.string.success_value, value),
                    level = GlobalToasts.ToastLevel.SUCCESS,
                )
            },
            onDarkModeChange = { value ->
                if (value != Preferences.useDarkMode) {
                    AppDataStore.settings.set { it.copy(appearance = it.appearance.copy(darkMode = value)) }
                    // MainActivity 已声明 uiMode，AppCompat 会原地更新资源而不是重建；
                    // 先等待弹窗关闭再切换，避免切换瞬间压在弹窗动画上
                    coroutineScope.runAfterUiSettles {
                        ThemeUtils.applyDarkModeFromPreferences(context)
                    }
                }
            },
            onAllowPipModeChange = { enabled ->
                if (enabled && !isPipPermissionGranted(context)) {
                    GlobalToasts.show(requestPipAlert, level = GlobalToasts.ToastLevel.WARNING)
                    openPipPermissionSettings(context)
                    AppDataStore.settings.set { it.copy(player = it.player.copy(allowPipMode = false)) }
                    return@CouiSettingsCategoryContent
                }
                AppDataStore.settings.set { it.copy(player = it.player.copy(allowPipMode = enabled)) }
            },
            onAllowResumePlaybackChange = { enabled ->
                AppDataStore.settings.set { it.copy(player = it.player.copy(allowResumePlayback = enabled)) }
            },
            onShowPlayedIndicatorChange = { enabled ->
                AppDataStore.settings.set { it.copy(player = it.player.copy(showPlayedIndicator = enabled)) }
            },
            onWatchedProgressThresholdChange = { threshold ->
                AppDataStore.settings.set { it.copy(player = it.player.copy(watchedProgressThreshold = threshold)) }
            },
            onSearchPaginationChange = { enabled ->
                AppDataStore.settings.set { it.copy(home = it.home.copy(searchPagination = enabled)) }
            },
            onRelatedVideoAsTabChange = { enabled ->
                AppDataStore.settings.set { it.copy(player = it.player.copy(relatedVideoAsTab = enabled)) }
            },
            onSearchArtistIgnoreVideoTypeChange = { enabled ->
                AppDataStore.settings.set { it.copy(home = it.home.copy(searchArtistIgnoreVideoType = enabled)) }
            },
            onDisableMobileDataWarningChange = { enabled ->
                AppDataStore.settings.set { it.copy(player = it.player.copy(disableMobileDataWarning = enabled)) }
            },
            onDisablePredictiveBackChange = { enabled ->
                AppDataStore.settings.set { it.copy(misc = it.misc.copy(disablePredictiveBack = enabled)) }
            },
            onShowExitConfirmChange = { enabled ->
                AppDataStore.settings.set { it.copy(misc = it.misc.copy(exitConfirm = enabled)) }
            },
            onDisableCommentsChange = { enabled ->
                AppDataStore.settings.set { it.copy(home = it.home.copy(disableComments = enabled)) }
            },
            onSearchGridColumnsConfigChange = { config ->
                AppDataStore.settings.set { it.copy(home = it.home.copy(searchGridColumns = config)) }
            },
            onHorizontalCardCountConfigChange = { config ->
                AppDataStore.settings.set { it.copy(home = it.home.copy(horizontalCardCount = config)) }
            },
            onUseCIUpdateChannelChange = { value ->
                AppDataStore.settings.set { it.copy(update = it.update.copy(useCiUpdateChannel = value)) }
                activity.appSession.getLatestVersion()
            },
            onUseAnalyticsChange = { value ->
                if (!value) {
                    dialog = HomeSettingsDialog.Analytics
                    return@CouiSettingsCategoryContent
                }
                AppDataStore.settings.set { it.copy(misc = it.misc.copy(analyticsEnabled = true)) }
                FirebaseGuard.runIfAvailable("analytics_collection_enable") {
                    Firebase.analytics.setAnalyticsCollectionEnabled(true)
                }
            },
            onUseLockScreenChange = { value ->
                if (value && !isDeviceSecureCompat(context)) {
                    GlobalToasts.show(notSetSysLock, level = GlobalToasts.ToastLevel.WARNING)
                    return@CouiSettingsCategoryContent
                }
                AppDataStore.settings.set { it.copy(home = it.home.copy(useLockScreen = value)) }
            },
            onThemeColorChange = { key ->
                AppDataStore.settings.set { it.copy(appearance = it.appearance.copy(themeColor = key)) }
            },
            onPureBlackDarkModeChange = { enabled ->
                if (enabled != Preferences.pureBlackDarkMode) {
                    AppDataStore.settings.set { it.copy(appearance = it.appearance.copy(pureBlack = enabled)) }
                }
            },
            onHomeCategoryPreferencesChange = { order, hiddenKeys ->
                saveHomeCategoryPreferences(order, hiddenKeys)
            },
            onOpenPlayerSettings = {
                navigator?.navigateSettingsDestination(PlayerSettingsRoute)
            },
            onOpenAppLanguageSettings = { value ->
                if (Preferences.appLanguage != value) {
                    AppDataStore.settings.set { it.copy(appearance = it.appearance.copy(language = value)) }
                    AppLocale.applyAppLanguage(value)
                }
            },
            onAppFontScaleChange = { key ->
                val pref = AppFontScale.fromKey(key)
                if (pref != Preferences.appFontScale) {
                    AppDataStore.settings.set { it.copy(appearance = it.appearance.copy(fontScale = pref.key)) }
                }
            },
            onIgnoreSystemDisplaySizeChange = { enabled ->
                if (enabled != Preferences.ignoreSystemDisplaySize) {
                    AppDataStore.settings.set {
                        it.copy(appearance = it.appearance.copy(ignoreSystemDisplaySize = enabled))
                    }
                }
            },
            onCheckUpdate = {
                val currentVersion = versionState
                if (currentVersion is PageState.Success && currentVersion.info != null) {
                    activity.appSession.showUpdateDialogIfAvailable()
                } else {
                    activity.appSession.getLatestVersion(forceShow = true)
                }
            },
            onUpdatePopupIntervalDaysChange = { days ->
                AppDataStore.settings.set { it.copy(update = it.update.copy(popupIntervalDays = days)) }
            },
            onOpenFakeLauncherIcon = { dialog = HomeSettingsDialog.LauncherPicker },
            onOpenOpenSourceLicense = { dialog = HomeSettingsDialog.LicenseScreen },
            onOpenAboutPage = {
                navigator?.navigateSettingsDestination(AboutAppRoute)
            },
            onClearCache = {
                if (viewModel.cacheSize.value == 0L) {
                    GlobalToasts.show(cacheEmpty, level = GlobalToasts.ToastLevel.INFO)
                    return@CouiSettingsCategoryContent
                }
                dialog = HomeSettingsDialog.ClearCacheConfirm
            },
            onExportBackup = {
                exportLauncher.launch("Han1meViewer-backup-${System.currentTimeMillis()}.json")
            },
            onImportBackup = {
                importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
            },
            onSubmitBug = { context.browse(HA1_GITHUB_ISSUE_URL) },
            onOpenForum = { context.browse(HA1_GITHUB_FORUM_URL) },
            onUiSkinColorOsChange = ::applyUiSkinPreference,
            // 页面壳的 padding 折进列表 contentPadding，正文才能滚到顶栏下方被顶栏采样。
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + CouiPageDefaults.categoryTopSpacing,
                bottom = padding.calculateBottomPadding() +
                    LocalNavigationSuiteBottomInset.current +
                    CouiDimens.PageBottomPadding,
            ),
        )
    }

    ConfirmDialog(
        visible = pendingImportUri != null,
        title = stringResource(R.string.backup_import_title),
        message = stringResource(R.string.backup_import_confirm_message),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            val uri = pendingImportUri ?: return@ConfirmDialog
            pendingImportUri = null
            viewModel.importBackup(uri)
        },
        onDismiss = { pendingImportUri = null },
    )

    ConfirmDialog(
        visible = dialog == HomeSettingsDialog.ClearCacheConfirm,
        title = stringResource(R.string.sure_to_clear),
        message = stringResource(R.string.sure_to_clear_cache),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            dialog = null
            viewModel.clearCache()
        },
        onDismiss = { dialog = null },
    )

    if (dialog == HomeSettingsDialog.LicenseScreen) {
        LicenseDialog(
            onDismiss = { dialog = null }
        )
    }

    if (dialog == HomeSettingsDialog.Analytics) {
        val analyticsHtml = stringResource(R.string.about_analytics_summary)
        val analyticsMessage = remember(analyticsHtml) {
            AnnotatedString.fromHtml(analyticsHtml)
        }
        // 点外部不能算"拒绝"
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.about_analytics),
            message = null,
            confirmText = stringResource(R.string.ok),
            dismissText = stringResource(R.string.deny),
            cancelable = false,
            content = { MiuixText(text = analyticsMessage) },
            onConfirm = { dialog = null },
            onDismiss = {
                AppDataStore.settings.set { it.copy(misc = it.misc.copy(analyticsEnabled = false)) }
                FirebaseGuard.runIfAvailable("analytics_collection_disable") {
                    Firebase.analytics.setAnalyticsCollectionEnabled(false)
                }
                dialog = null
            },
        )
    }

    ConfirmDialog(
        visible = dialog == HomeSettingsDialog.RestartConfirm,
        title = stringResource(R.string.attention),
        message = stringResource(R.string.restart_needed),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        cancelable = false,
        onConfirm = {
            dialog = null
            coroutineScope.runAfterUiSettles {
                ActivityManager.restart(killProcess = true)
            }
        },
        onDismiss = { dialog = null },
    )

    if (dialog == HomeSettingsDialog.LauncherPicker) {
        // 假图标预览需要保留原始配色，因此用可点击 Card 行而不是会统一染色的设置行组件；
        // 窗口与底部按钮按皮肤分派，见 SkinDialogFrame。
        SkinDialogFrame(
            visible = true,
            title = stringResource(R.string.fake_app_icon),
            onDismissRequest = { dialog = null },
            actions = listOf(
                DialogAction(text = stringResource(R.string.cancel), onClick = { dialog = null }),
            ),
            windowHeightPx = LocalWindowInfo.current.containerSize.height,
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
                ) {
                    launcherItems.forEach { item ->
                        Card(
                            onClick = {
                                AppDataStore.settings.set {
                                    it.copy(misc = it.misc.copy(fakeLauncherIcon = item.alias))
                                }
                                (context.applicationContext as? HanimeApplication)?.switchLauncher(item.alias)
                                GlobalToasts.show(fakeIconHint, level = GlobalToasts.ToastLevel.INFO)
                                dialog = null
                            },
                            insideMargin = PaddingValues(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space12),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                            ) {
                                Icon(
                                    painter = painterResource(item.iconRes),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(30.dp),
                                )
                                MiuixText(
                                    text = item.name,
                                    style = MiuixTheme.textStyles.body1,
                                )
                            }
                        }
                    }
                }
            },
        )
    }
}

/**
 * 无状态分类页正文：只吃不可变 UiState + 回调，正文为 COUI 行。
 *
 * 与 HyperOS 的 [com.yenaly.han1meviewer.ui.settings.screen.HomeSettingsScreen] 共用同一
 * [HomeSettingsUiState] 与回调签名，供 P4H-1 用同一份状态做两皮肤成对截图。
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
    contentPadding: PaddingValues = PaddingValues(),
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
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        enableItemAnimation = false,
        overscrollEffect = rememberCouiOverscrollEffect(),
    ) {
        when (category) {
            SettingsCategory.Appearance -> couiAppearanceSection(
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

            SettingsCategory.Playback -> couiPlaybackSection(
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

            SettingsCategory.Privacy -> couiPrivacySection(
                state = state,
                onUseAnalyticsChange = onUseAnalyticsChange,
                onUseLockScreenChange = onUseLockScreenChange,
                onOpenFakeLauncherIcon = onOpenFakeLauncherIcon,
            )

            SettingsCategory.Data -> couiDataSection(
                state = state,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onClearCache = onClearCache,
            )

            SettingsCategory.About -> couiAboutSection(
                state = state,
                onCheckUpdate = onCheckUpdate,
                onUseCIUpdateChannelChange = onUseCIUpdateChannelChange,
                onUpdatePopupIntervalDaysChange = onUpdatePopupIntervalDaysChange,
                onSubmitBug = onSubmitBug,
                onOpenForum = onOpenForum,
                onOpenOpenSourceLicense = onOpenOpenSourceLicense,
                onOpenAboutPage = onOpenAboutPage,
            )

            // 网络、下载与关键帧是独立页面（前两个是 B 路线例外），分类正文不渲染设置项。
            SettingsCategory.Network,
            SettingsCategory.Download,
            SettingsCategory.Keyframes -> Unit
        }
    }
}

internal fun AnimatedLazyListScope.couiAppearanceSection(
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
    item {
        CouiSettingGroup(title = stringResource(R.string.theme)) {
            CouiSettingNavigationRow(
                title = stringResource(R.string.dark_theme),
                valueText = state.darkModeLabel,
                onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.DarkMode) },
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.theme_color),
                valueText = state.themeColorName,
                onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.ThemeColor) },
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.pure_black_dark_mode),
                summary = stringResource(R.string.pure_black_dark_mode_summary),
                checked = state.pureBlackDarkMode,
                onCheckedChange = onPureBlackDarkModeChange,
                // 一律浅色时纯黑配色无效，置灰并禁止操作（T-e-29）
                enabled = state.darkMode != AppThemeSettings.DARK_MODE_ALWAYS_OFF,
            )
            CouiSettingDivider()
            // P1-06：界面风格开关。由 Route 层注入写入回调，保持 Screen 无状态。
            CouiSettingSwitchRow(
                title = stringResource(R.string.ui_skin_coloros),
                summary = stringResource(R.string.ui_skin_coloros_summary),
                checked = state.uiSkinColorOs,
                onCheckedChange = onUiSkinColorOsChange,
            )
        }
    }
    item {
        CouiSettingGroup(title = stringResource(R.string.settings_group_interface)) {
            CouiSettingNavigationRow(
                title = stringResource(R.string.app_font_scale),
                summary = stringResource(R.string.app_font_scale_summary),
                valueText = state.appFontScaleLabel,
                onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.AppFontScale) },
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.ignore_system_display_size),
                summary = stringResource(R.string.ignore_system_display_size_summary),
                checked = state.ignoreSystemDisplaySize,
                onCheckedChange = onIgnoreSystemDisplaySizeChange,
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.home_category_layout),
                summary = stringResource(
                    R.string.home_category_layout_summary,
                    state.homeCategoryItems.size - state.hiddenHomeCategoryKeys.size,
                    state.homeCategoryItems.size,
                ),
                onClick = { onOpenEditDialog(HomeEditDialog.HomeCategory) },
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.search_grid_columns_title),
                summary = stringResource(R.string.search_grid_columns_summary),
                valueText = state.searchGridColumnsSummary,
                onClick = { onOpenEditDialog(HomeEditDialog.SearchGridColumns) },
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.horizontal_card_count_title),
                summary = stringResource(R.string.horizontal_card_count_summary),
                valueText = state.horizontalCardCountSummary,
                onClick = { onOpenEditDialog(HomeEditDialog.HorizontalCardCount) },
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.search_pagination),
                summary = stringResource(R.string.search_pagination_summary),
                checked = state.searchPagination,
                onCheckedChange = onSearchPaginationChange,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.search_artist_ignore_video_type),
                summary = stringResource(R.string.search_artist_ignore_video_type_summary),
                checked = state.searchArtistIgnoreVideoType,
                onCheckedChange = onSearchArtistIgnoreVideoTypeChange,
            )
        }
    }
    item {
        CouiSettingGroup(title = stringResource(R.string.settings_group_app)) {
            CouiSettingNavigationRow(
                title = stringResource(R.string.app_lang),
                summary = stringResource(R.string.app_lang_sum),
                valueText = state.appLanguageLabel,
                onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.AppLanguage) },
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.show_exit_confirm),
                summary = stringResource(R.string.show_exit_confirm_summary),
                checked = state.showExitConfirm,
                onCheckedChange = onShowExitConfirmChange,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.disable_predictive_back_title),
                summary = stringResource(R.string.disable_predictive_back_summary),
                checked = state.disablePredictiveBack,
                onCheckedChange = onDisablePredictiveBackChange,
            )
        }
    }
}

internal fun AnimatedLazyListScope.couiPlaybackSection(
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
    item {
        CouiSettingGroup(title = stringResource(R.string.video)) {
            CouiSettingNavigationRow(
                title = stringResource(R.string.video_language),
                valueText = state.videoLanguageLabel,
                onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.VideoLanguage) },
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.default_video_quilty),
                valueText = state.defaultVideoQuality,
                onClick = { onOpenChoiceDialog(HomeSettingsChoiceDialog.VideoQuality) },
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.player_settings),
                onClick = onOpenPlayerSettings,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.related_video_as_tab),
                summary = stringResource(R.string.related_video_as_tab_summary),
                checked = state.relatedVideoAsTab,
                onCheckedChange = onRelatedVideoAsTabChange,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.allow_pip_title),
                summary = stringResource(R.string.allow_pip_disc),
                checked = state.allowPipMode,
                onCheckedChange = onAllowPipModeChange,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.resume_playback_title),
                summary = stringResource(R.string.resume_playback_summary),
                checked = state.allowResumePlayback,
                onCheckedChange = onAllowResumePlaybackChange,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.show_played_indicator),
                summary = stringResource(R.string.show_played_indicator_summary),
                checked = state.showPlayedIndicator,
                onCheckedChange = onShowPlayedIndicatorChange,
            )
            CouiSettingDivider()
            val resources = LocalResources.current
            CouiCategorySliderRow(
                title = stringResource(R.string.watched_progress_threshold),
                summary = stringResource(
                    R.string.watched_progress_threshold_summary,
                    state.watchedProgressThreshold,
                ),
                summaryForValue = { draft ->
                    resources.getString(R.string.watched_progress_threshold_summary, draft)
                },
                value = state.watchedProgressThreshold,
                valueRange = 0..100,
                step = 10,
                // 关闭「显示已观看标记」后阈值不再参与任何判断，置灰避免空调整（T-e-29）
                enabled = state.showPlayedIndicator,
                onValueChange = onWatchedProgressThresholdChange,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.disable_mobile_data_warning),
                summary = stringResource(R.string.disable_mobile_data_warning_summary),
                checked = state.disableMobileDataWarning,
                onCheckedChange = onDisableMobileDataWarningChange,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.disable_comments_title),
                summary = stringResource(R.string.disable_comments_sum),
                checked = state.disableComments,
                onCheckedChange = onDisableCommentsChange,
            )
        }
    }
}

internal fun AnimatedLazyListScope.couiPrivacySection(
    state: HomeSettingsUiState,
    onUseAnalyticsChange: (Boolean) -> Unit,
    onUseLockScreenChange: (Boolean) -> Unit,
    onOpenFakeLauncherIcon: () -> Unit,
) {
    item {
        CouiSettingGroup(title = stringResource(R.string.privacy)) {
            CouiSettingSwitchRow(
                title = stringResource(R.string.analytics_title),
                summary = stringResource(R.string.analytics_summary),
                checked = state.useAnalytics,
                onCheckedChange = onUseAnalyticsChange,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.use_lock_screen),
                summary = stringResource(R.string.use_lock_screen_sum),
                checked = state.useLockScreen,
                onCheckedChange = onUseLockScreenChange,
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.fake_app_icon),
                summary = stringResource(R.string.select_fake_icon),
                valueText = state.fakeLauncherIconName,
                onClick = onOpenFakeLauncherIcon,
            )
        }
    }
}

internal fun AnimatedLazyListScope.couiDataSection(
    state: HomeSettingsUiState,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearCache: () -> Unit,
) {
    item {
        CouiSettingGroup(title = stringResource(R.string.settings_group_backup)) {
            CouiSettingNavigationRow(
                title = stringResource(R.string.backup_export_title),
                summary = stringResource(R.string.backup_export_summary),
                onClick = onExportBackup,
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.backup_import_title),
                summary = stringResource(R.string.backup_import_summary),
                onClick = onImportBackup,
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.clear_cache),
                summary = state.cacheSummary,
                onClick = onClearCache,
            )
        }
    }
}

internal fun AnimatedLazyListScope.couiAboutSection(
    state: HomeSettingsUiState,
    onCheckUpdate: () -> Unit,
    onUseCIUpdateChannelChange: (Boolean) -> Unit,
    onUpdatePopupIntervalDaysChange: (Int) -> Unit,
    onSubmitBug: () -> Unit,
    onOpenForum: () -> Unit,
    onOpenOpenSourceLicense: () -> Unit,
    onOpenAboutPage: () -> Unit,
) {
    item {
        CouiSettingGroup(title = stringResource(R.string.update)) {
            CouiSettingNavigationRow(
                title = stringResource(R.string.check_update),
                summary = state.updateSummary,
                onClick = onCheckUpdate,
            )
            CouiSettingDivider()
            CouiSettingSwitchRow(
                title = stringResource(R.string.use_ci_update_channel),
                checked = state.useCIUpdateChannel,
                onCheckedChange = onUseCIUpdateChannelChange,
            )
            CouiSettingDivider()
            CouiCategorySliderRow(
                title = stringResource(R.string.update_popup_interval_days),
                summary = state.updatePopupIntervalSummary,
                value = state.updatePopupIntervalDays,
                valueRange = 0..30,
                onValueChange = onUpdatePopupIntervalDaysChange,
            )
        }
    }
    item {
        CouiSettingGroup(title = stringResource(R.string.settings_group_feedback)) {
            CouiSettingNavigationRow(
                title = stringResource(R.string.submit_bug),
                summary = stringResource(R.string.submit_bug_summary),
                onClick = onSubmitBug,
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.forum),
                summary = stringResource(R.string.forum_summary),
                onClick = onOpenForum,
            )
            CouiSettingDivider()
            CouiSettingNavigationRow(
                title = stringResource(R.string.open_source_license),
                onClick = onOpenOpenSourceLicense,
            )
        }
    }
    item {
        CouiSettingGroup(title = stringResource(R.string.settings_group_version)) {
            CouiSettingNavigationRow(
                title = stringResource(R.string.about),
                summary = state.versionSummary,
                onClick = onOpenAboutPage,
            )
        }
    }
}

/**
 * 带整数滑块的设置行。
 *
 * COUI [com.itos.coui.layout.Item] 的末端槽位放不下滑块，这里按同一组行内留白
 * （横向 [CouiPageDefaults.rowPadding]、纵向 [CouiPageDefaults.contentPadding]）自绘标题 +
 * 说明 + 全宽滑块，几何与 Item 对齐；[enabled] 为 false 时整行调淡并锁住取值。
 */
@Composable
private fun CouiCategorySliderRow(
    title: String,
    summary: String,
    value: Int,
    valueRange: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
    enabled: Boolean = true,
    summaryForValue: ((Int) -> String)? = null,
) {
    val clampedValue = value.coerceIn(valueRange.first, valueRange.last)
    var draftRaw by remember(clampedValue) { mutableFloatStateOf(clampedValue.toFloat()) }
    var hasPendingCommit by remember(clampedValue) { mutableStateOf(false) }
    val draftSnapped = snapToStep(draftRaw, valueRange, step)
    val resolvedSummary = summaryForValue?.invoke(draftSnapped) ?: summary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else CouiSettingDisabledAlpha)
            .padding(
                horizontal = CouiPageDefaults.rowPadding,
                vertical = CouiPageDefaults.contentPadding,
            ),
    ) {
        Text(text = title, kind = CouiTextKind.ItemTitle)
        Text(
            text = resolvedSummary,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            modifier = Modifier.fillMaxWidth().padding(top = CouiDimens.Space4),
            value = draftRaw,
            valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
            enabled = enabled,
            onValueChange = { raw ->
                if (enabled) {
                    draftRaw = raw
                    hasPendingCommit = true
                }
            },
            onValueChangeFinished = {
                if (enabled && hasPendingCommit) {
                    hasPendingCommit = false
                    val committed = snapToStep(draftRaw, valueRange, step)
                    draftRaw = committed.toFloat()
                    if (committed != clampedValue) {
                        onValueChange(committed)
                    }
                }
            },
        )
    }
}
