package com.yenaly.han1meviewer.ui.main

import android.content.Intent
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.yenaly.han1meviewer.constant.FirebaseConstants
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.exception.CloudFlareBlockedException
import com.yenaly.han1meviewer.logic.model.github.Latest
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.feedback.ActionPromptHost
import com.yenaly.han1meviewer.ui.component.dialog.ChoiceDialog
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.GlobalDialogHost
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToastHost
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.dialog.UpdateDialog
import com.yenaly.han1meviewer.ui.component.dialog.UsageNoticeDialog
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.navigation.ContentLibraryRoute
import com.yenaly.han1meviewer.ui.navigation.LocalTabReselectTick
import com.yenaly.han1meviewer.ui.navigation.HomeRoute
import com.yenaly.han1meviewer.ui.navigation.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.MainNavHost
import com.yenaly.han1meviewer.ui.navigation.ProfileRoute
import com.yenaly.han1meviewer.ui.navigation.SubscriptionRoute
import com.yenaly.han1meviewer.ui.navigation.handleMainIntent
import com.yenaly.han1meviewer.ui.navigation.navigateTopLevelDestination
import com.yenaly.han1meviewer.ui.navigation.rememberNavigationState
import com.yenaly.han1meviewer.ui.navigation.settings.buildDomainOptions
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import com.yenaly.han1meviewer.ui.home.viewmodel.HomePageViewModel
import com.yenaly.han1meviewer.util.analytics.HAnalytics
import com.yenaly.han1meviewer.logic.network.getUpdateIfExists
import com.yenaly.han1meviewer.logic.network.installApkPackage
import com.yenaly.han1meviewer.util.net.requestPostNotificationPermission
import com.yenaly.han1meviewer.worker.HUpdateWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalTime::class)
@Composable
fun MainActivityContent(
    activity: MainActivity,
    viewModel: HomePageViewModel,
    pendingNavigationRequests: Flow<Intent>,
    showAuthGuard: Boolean,
    onLogoutClick: () -> Unit,
    onRequireLogin: () -> Unit,
    onSwitchSiteClick: () -> Unit,
    onNavigateControllerReady: (Navigator) -> Unit,
) {
    HanimeTheme {
        // 窗口底色取页面底色的同一角色（surface）：两套皮肤共用同一份色板，
        // 取 background 会让窗口与页面不同色，状态栏区域与页面切换过渡露出两种底色。
        val windowBackground = MiuixTheme.colorScheme.surface
        LaunchedEffect(windowBackground) {
            activity.window.setBackgroundDrawable(windowBackground.toArgb().toDrawable())
        }
        val activityLifecycleOwner = LocalLifecycleOwner.current
        val navigationState = rememberNavigationState(
            topLevelRoutes = setOf(
                HomeRoute,
                SubscriptionRoute,
                ContentLibraryRoute,
                ProfileRoute,
            )
        )
        val appNavigator = remember { Navigator(navigationState) }
        LaunchedEffect(appNavigator) {
            onNavigateControllerReady(appNavigator)
        }
        val scope = rememberCoroutineScope()
        var currentMainDestination by remember { mutableStateOf(MainDestinationSpec.Home) }
        var pendingUpdate by remember { mutableStateOf<Latest?>(null) }
        var usageNoticeVisible by remember { mutableStateOf(!Preferences.usageNoticeAccepted) }
        // 底栏当前占位高度（不含导航栏留白）：由壳层实测并回调，供 Scaffold 之外的提示条定位。
        var bottomBarOccupiedHeight by remember { mutableStateOf(0.dp) }
        val updateDownloadBackground = stringResource(R.string.update_download_background)

        val homeState by viewModel.homePageFlow.collectAsStateWithLifecycle()
        val isLoggedIn by AppDataStore.session.isLoggedIn.collectAsStateWithLifecycle()
        val headerAvatarUrl = if (isLoggedIn) {
            (homeState as? PageState.Success)?.info?.page?.avatarUrl
        } else {
            null
        }
        val headerUsername = if (isLoggedIn) {
            (homeState as? PageState.Success)?.info?.page?.username
        } else {
            null
        }
        val selectedTopLevelDestination = currentMainDestination.topLevelDestination

        LaunchedEffect(Unit) {
            pendingNavigationRequests.collect { intent ->
                appNavigator.handleMainIntent(intent)
            }
        }
        // 待展示的更新弹窗：只在 STARTED 以上消费，STOPPED 时不写 lastPopupTime、
        // 不创建弹窗窗口；重建窗口期内到达的更新留在 AppSession 的状态里，回前台再取。
        LaunchedEffect(activity, activityLifecycleOwner) {
            activityLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                activity.appSession.pendingUpdateDialog
                    .filterNotNull()
                    .collect { latest ->
                        AppDataStore.settings.update {
                            it.copy(update = it.update.copy(lastPopupTime = Clock.System.now().epochSeconds))
                        }
                        pendingUpdate = latest
                        activity.appSession.consumePendingUpdateDialog()
                    }
            }
        }
        LaunchedEffect(viewModel) {
            viewModel.sessionExpiredMessage.collect { event ->
                if (event.message != null) {
                    GlobalToasts.show(event.message, level = GlobalToasts.ToastLevel.WARNING)
                } else {
                    GlobalToasts.show(activity.getString(event.fallbackResId), level = GlobalToasts.ToastLevel.WARNING)
                }
            }
        }
        LaunchedEffect(homeState) {
            if (homeState is PageState.Error) {
                val throwable = (homeState as PageState.Error).throwable
                if (throwable is CloudFlareBlockedException) {
                    Log.e("error", "被屏蔽时的处理")
                    // 首页内容被 Cloudflare 屏蔽埋点
                    HAnalytics.logEvent(FirebaseConstants.EVENT_CLOUDFLARE_BLOCKED)
                }
            }
        }
        CompositionLocalProvider(
            LocalTabReselectTick provides navigationState.tabReselectTick,
        ) {
            MainActivityScaffold(
                selectedDestination = selectedTopLevelDestination,
                showNavigationSuite = currentMainDestination.showNavigationSuite,
                onDestinationSelected = { destination ->
                    appNavigator.navigateTopLevelDestination(
                        destination = destination,
                        isLoggedIn = isLoggedIn,
                        onRequireLogin = onRequireLogin,
                    )
                },
                onBottomBarOccupiedHeightChange = { bottomBarOccupiedHeight = it },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MainNavHost(
                        activity = activity,
                        navigator = appNavigator,
                        navigationState = navigationState,
                        isLoggedIn = isLoggedIn,
                        avatarUrl = headerAvatarUrl,
                        username = headerUsername,
                        currentSite = Preferences.baseUrl,
                        onRequireLogin = onRequireLogin,
                        onSwitchSiteClick = onSwitchSiteClick,
                        onLogoutClick = onLogoutClick,
                        onDestinationChanged = { destination ->
                            currentMainDestination = destination
                        },
                    )
                    if (showAuthGuard) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                        )
                    }

                    pendingUpdate?.let { latest ->
                        UpdateDialog(
                            latest = latest,
                            onDismiss = { pendingUpdate = null },
                            onConfirm = {
                                pendingUpdate = null
                                // 用户确认更新埋点（记录目标版本）
                                HAnalytics.logEvent(
                                    FirebaseConstants.EVENT_UPDATE_CONFIRM,
                                    FirebaseConstants.PARAM_METHOD to latest.version,
                                )
                                scope.launch {
                                    val file = activity.getUpdateIfExists(latest)
                                    if (file != null) {
                                        activity.installApkPackage(file)
                                    } else {
                                        if (activity.requestPostNotificationPermission()) {
                                            HUpdateWorker.enqueue(activity.applicationContext, latest)
                                            GlobalToasts.show(updateDownloadBackground, level = GlobalToasts.ToastLevel.INFO)
                                        }
                                    }
                                }
                            },
                        )
                    }
                    UsageNoticeDialog(
                        visible = usageNoticeVisible,
                        onAccepted = {
                            AppDataStore.settings.set { it.copy(misc = it.misc.copy(usageNoticeAccepted = true)) }
                            usageNoticeVisible = false
                        },
                        onDeclined = { activity.finish() },
                    )
                }
            }
        }

        if (activity.showSiteSwitchConfirm) {
            ChoiceDialog(
                title = stringResource(R.string.confirm_switch_site),
                options = buildDomainOptions(activity),
                selectedValue = Preferences.baseUrl,
                onDismiss = { activity.dismissSiteSwitch() },
                onSelect = { targetUrl -> activity.switchSite(targetUrl) },
            )
        }

        if (activity.showLogoutConfirm) {
            ConfirmDialog(
                visible = true,
                title = stringResource(R.string.sure_to_logout),
                message = null,
                confirmText = stringResource(R.string.sure),
                dismissText = stringResource(R.string.no),
                onConfirm = { activity.confirmLogout() },
                onDismiss = { activity.dismissLogoutConfirm() },
            )
        }

        GlobalDialogHost()
        GlobalToastHost()
        ActionPromptHost(bottomBarOccupiedHeight = bottomBarOccupiedHeight)
    }
}
