package com.yenaly.han1meviewer.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import com.yenaly.han1meviewer.ui.coui.component.CouiPredictiveNavDisplay
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.checkin.DailyCheckInRouteScreen
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthExpandedLowerBound
import com.yenaly.han1meviewer.ui.component.layout.rememberIsWidthAtLeast
import com.yenaly.han1meviewer.ui.coui.registry.couiPages
import com.yenaly.han1meviewer.ui.comment.PreviewCommentRouteScreen
import com.yenaly.han1meviewer.ui.download.DownloadRouteScreen
import com.yenaly.han1meviewer.ui.getchu.GetchuPreviewDetailRouteScreen
import com.yenaly.han1meviewer.ui.getchu.GetchuPreviewRouteScreen
import com.yenaly.han1meviewer.ui.home.HomeRouteScreen
import com.yenaly.han1meviewer.ui.library.FavVideoRouteScreen
import com.yenaly.han1meviewer.ui.library.WatchHistoryRouteScreen
import com.yenaly.han1meviewer.ui.library.WatchLaterRouteScreen
import com.yenaly.han1meviewer.ui.navigation.settings.HomeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategoryRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsDestinationSpec
import com.yenaly.han1meviewer.ui.account.screen.AccountScreen
import com.yenaly.han1meviewer.ui.account.screen.AvatarCropScreen
import com.yenaly.han1meviewer.ui.creatorcenter.screen.CreatorCenterScreen
import com.yenaly.han1meviewer.ui.library.screen.ContentLibraryScreen
import com.yenaly.han1meviewer.ui.playlist.MyPlaylistRouteScreen
import com.yenaly.han1meviewer.ui.preview.PreviewRouteScreen
import com.yenaly.han1meviewer.ui.account.screen.ProfileScreen
import com.yenaly.han1meviewer.ui.search.SearchRouteScreen
import com.yenaly.han1meviewer.ui.subscription.SubscriptionRouteScreen
import com.yenaly.han1meviewer.ui.theme.HanimeMotion
import com.yenaly.han1meviewer.ui.video.VideoRouteScreen
import com.yenaly.han1meviewer.ui.creatorcenter.viewmodel.CreatorCenterViewModel
import com.yenaly.han1meviewer.ui.account.viewmodel.UserAccountViewModel
import com.yenaly.han1meviewer.util.analytics.HAnalytics
import kotlinx.serialization.json.Json

@Composable
fun MainNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    isLoggedIn: Boolean,
    avatarUrl: String?,
    username: String?,
    currentSite: String,
    onRequireLogin: () -> Unit,
    onSwitchSiteClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
) {
    val currentKey = navigationState.currentKey
    val destinationSpec = MainDestinationSpec.fromKey(currentKey)
    var pendingAvatarCropResult by remember { mutableStateOf<String?>(null) }

    val onBack: () -> Unit = { navigator.goBack() }
    val onNavigateToVideo: (String) -> Unit = { code -> navigator.navigateSafely(VideoRoute(code)) }
    val onNavigateToLocalVideo: (String, String?) -> Unit =
        { code, uri -> navigator.navigateSafely(VideoRoute(code, uri)) }

    LaunchedEffect(destinationSpec) {
        destinationSpec?.let(onDestinationChanged)
        // 主导航页面的 screen_view 埋点。设置页由 SettingsNavHost 按具体设置页记录
        // （粒度比目的地更细），这里跳过，避免同一次进入记两条。
        destinationSpec?.takeUnless { it.isSettingsDestination }?.let {
            HAnalytics.logScreenView(
                screenName = it.name,
                screenClassName = it.routeClass.simpleName ?: it.name,
            )
        }
    }

    val isExpandedWidth = rememberIsWidthAtLeast(WindowWidthExpandedLowerBound)

    val entryProvider = entryProvider<NavKey> {
        screen<HomeRoute> { key ->
            SkinRoute(key) {
                HomeRouteScreen(
                    activity = activity,
                    onNavigateToPreview = { navigator.navigateSafely(PreviewRoute) },
                    onNavigateToSearch = { query -> navigator.navigateSafely(SearchRoute(query = query)) },
                    onNavigateToSearchAdvanced = { params ->
                        navigator.navigateSafely(
                            SearchRoute(advancedSearchJson = Json.encodeToString(params))
                        )
                    },
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
        screen<ContentLibraryRoute>(
            extraMetadata = { topLevelTabTransitionMetadata() },
        ) { key ->
            SkinRoute(key) {
                ContentLibraryScreen(
                    isLoggedIn = isLoggedIn,
                    onRequireLogin = onRequireLogin,
                    onNavigateToVideo = onNavigateToVideo,
                    onNavigateToLocalVideo = onNavigateToLocalVideo,
                )
            }
        }
        screen<ProfileRoute>(
            extraMetadata = { topLevelTabTransitionMetadata() },
        ) { key ->
            SkinRoute(key) {
                ProfileScreen(
                    isLoggedIn = isLoggedIn,
                    avatarUrl = avatarUrl,
                    username = username,
                    currentSite = currentSite,
                    onAccountClick = {
                        if (isLoggedIn) {
                            navigator.navigateSafely(AccountRoute)
                        } else {
                            onRequireLogin()
                        }
                    },
                    onAvatarLongClick = onLogoutClick,
                    onDailyCheckInClick = { navigator.navigateSafely(DailyCheckInRoute) },
                    onCreatorCenterClick = {
                        if (isLoggedIn) {
                            navigator.navigateSafely(CreatorCenterRoute)
                        } else {
                            onRequireLogin()
                        }
                    },
                    onSettingsClick = { navigator.navigateSafely(HomeSettingsRoute) },
                    onSwitchSiteClick = onSwitchSiteClick,
                )
            }
        }
        screen<WatchHistoryRoute> { key ->
            SkinRoute(key) {
                WatchHistoryRouteScreen(
                    onBack = onBack,
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
        screen<MyFavVideoRoute> { key ->
            SkinRoute(key) {
                FavVideoRouteScreen(
                    onBack = onBack,
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
        screen<MyWatchLaterRoute> { key ->
            SkinRoute(key) {
                WatchLaterRouteScreen(
                    onBack = onBack,
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
        screen<MyPlaylistRoute> { key ->
            SkinRoute(key) {
                MyPlaylistRouteScreen(
                    onBack = onBack,
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
        screen<SubscriptionRoute>(
            extraMetadata = { topLevelTabTransitionMetadata() },
        ) { key ->
            SkinRoute(key) {
                SubscriptionRouteScreen(
                    onBack = onBack,
                    onNavigateToSearch = { query -> navigator.navigateSafely(SearchRoute(query = query)) },
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
        screen<DailyCheckInRoute> { key ->
            SkinRoute(key) {
                DailyCheckInRouteScreen(
                    activity = activity,
                    onBack = onBack,
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
        screen<DownloadRoute> { key ->
            SkinRoute(key) {
                DownloadRouteScreen(
                    onBack = onBack,
                    onNavigateToVideo = onNavigateToVideo,
                    onNavigateToLocalVideo = onNavigateToLocalVideo,
                )
            }
        }
        screen<CreatorCenterRoute> { key ->
            SkinRoute(key) {
                val creatorViewModel: CreatorCenterViewModel = hiltViewModel()
                CreatorCenterScreen(
                    viewModel = creatorViewModel,
                    onBack = onBack,
                    onOpenUploadedVideo = { item -> onNavigateToVideo(item.videoCode) },
                    onOpenUploadingVideo = { item -> onNavigateToLocalVideo("-1", item.remoteVideoUrl) },
                )
            }
        }
        screen<AccountRoute> { key ->
            SkinRoute(key) {
                val accountViewModel: UserAccountViewModel = hiltViewModel()
                AccountScreen(
                    viewModel = accountViewModel,
                    onBack = onBack,
                    onOpenAvatarCrop = { sourceUri ->
                        navigator.navigateSafely(AvatarCropRoute(sourceUri))
                    },
                    pendingAvatarCropResult = pendingAvatarCropResult,
                    onAvatarCropResultConsumed = { pendingAvatarCropResult = null },
                    onRefreshHome = { activity.viewModel.getHomePage() },
                    onLogout = { activity.requestLogout(closeCurrentPageOnConfirm = true) },
                )
            }
        }
        screen<AvatarCropRoute> { key ->
            SkinRoute(key) {
                AvatarCropScreen(
                    sourceUri = key.sourceUri,
                    onBack = onBack,
                    onConfirm = { file ->
                        pendingAvatarCropResult = file.absolutePath
                        onBack()
                    },
                )
            }
        }
        registerSettingsDestinations(activity, navigator, onNavigateToVideo)
        screen<SearchRoute> { key ->
            SkinRoute(key) {
                SearchRouteScreen(
                    route = key,
                    onBack = onBack,
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
        screen<PreviewRoute> { key ->
            SkinRoute(key) {
                PreviewRouteScreen(
                    activity = activity,
                    onBack = onBack,
                    onNavigateToGetchuPreview = {
                        navigator.navigateSafely(GetchuPreviewRoute)
                    },
                    onNavigateToPreviewComment = { date, dateCode ->
                        navigator.navigateSafely(PreviewCommentRoute(date, dateCode))
                    },
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
        screen<GetchuPreviewRoute> { key ->
            SkinRoute(key) {
                GetchuPreviewRouteScreen(
                    onBack = onBack,
                    onNavigateToDetail = { id -> navigator.navigateSafely(GetchuPreviewDetailRoute(id)) },
                )
            }
        }
        screen<GetchuPreviewDetailRoute> { key ->
            SkinRoute(key) {
                GetchuPreviewDetailRouteScreen(
                    route = key,
                    onBack = onBack,
                    onNavigateToDetail = { id -> navigator.navigateSafely(GetchuPreviewDetailRoute(id)) },
                    onNavigateToVideoUrl = { url -> navigator.navigateSafely(VideoRoute("-1", url)) },
                )
            }
        }
        screen<PreviewCommentRoute> { key ->
            SkinRoute(key) {
                PreviewCommentRouteScreen(
                    activity = activity,
                    route = key,
                    onBack = onBack,
                )
            }
        }
        screen<VideoRoute>(
            extraMetadata = { key ->
                if (key.autoPlay) {
                    NavDisplay.transitionSpec { EnterTransition.None togetherWith ExitTransition.None }
                } else {
                    emptyMap()
                }
            },
        ) { key ->
            SkinRoute(key) {
                VideoRouteScreen(
                    activity = activity,
                    route = key,
                )
            }
        }
    }

    // 装饰器与 entries 提升到皮肤分支之外，保证热切皮肤时保留返回栈内全部 ViewModel 与状态。
    val entryDecorators = listOf(
        rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
        rememberViewModelStoreNavEntryDecorator<NavKey>(),
    )
    val entries = rememberDecoratedNavEntries(
        backStack = navigationState.entriesInUse,
        entryDecorators = entryDecorators,
        entryProvider = entryProvider,
    )
    val isColorOs = LocalUiSkin.current == UiSkin.COLOROS
    val miuixTracker = remember { MiuixTransitionTracker() }
    val miuixSceneDecoratorStrategy = rememberMiuixNavSceneDecoratorStrategy(miuixTracker)

    // 清洗系统返回手势 progress（部分 OEM ROM 会下发 NaN，导致 NavDisplay 内部
    // seekTo 抛 IllegalArgumentException 崩溃），再交给 NavDisplay 使用；
    // 对返回行为本身完全透明。
    SanitizedPredictiveBackOwner {
        // ColorOS 页面覆盖表：SkinRoute 从这里取页面，缺项回落 HyperOS。
        CompositionLocalProvider(LocalCouiPages provides couiPages) {
            if (isColorOs) {
                CouiPredictiveNavDisplay(
                    entries = entries,
                    onBack = { navigator.goBack() },
                    usePredictiveTransition = { from, to ->
                        val fromKey = from.topKey()
                        val toKey = to.topKey()
                        val isTabSwitch =
                            fromKey in navigator.topLevelRoutes && toKey in navigator.topLevelRoutes
                        val isTwoPaneSettings =
                            isExpandedWidth && fromKey.isSettingsKey() && toKey.isSettingsKey()
                        !isTabSwitch && !isTwoPaneSettings
                    },
                )
            } else {
                NavDisplay(
                    entries = entries,
                    onBack = { navigator.goBack() },
                    sceneDecoratorStrategies = listOf(miuixSceneDecoratorStrategy),
                    transitionSpec = {
                        val suppressed = targetState.topKey().isAutoPlayVideo() ||
                            suppressSettingsPaneTransition(isExpandedWidth) ||
                            isTopLevelTabSwitch(navigator.topLevelRoutes)
                        miuixTracker.isPop = false
                        miuixTracker.isPredictivePop = false
                        miuixTracker.isSuppressed = suppressed
                        if (suppressed) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            miuixPushTransform(this)
                        }
                    },
                    popTransitionSpec = {
                        val suppressed = suppressSettingsPaneTransition(isExpandedWidth) ||
                            isTopLevelTabSwitch(navigator.topLevelRoutes)
                        miuixTracker.isPop = true
                        miuixTracker.isPredictivePop = false
                        miuixTracker.isSuppressed = suppressed
                        miuixPopTransform(this, suppressed = suppressed, predictive = false)
                    },
                    predictivePopTransitionSpec = { _ ->
                        val suppressed = suppressSettingsPaneTransition(isExpandedWidth) ||
                            isTopLevelTabSwitch(navigator.topLevelRoutes)
                        miuixTracker.isPop = true
                        miuixTracker.isPredictivePop = true
                        miuixTracker.isSuppressed = suppressed
                        miuixPopTransform(this, suppressed = suppressed, predictive = true)
                    },
                )
            }
        }
    }
}

/** Scene 的栈顶 key（SinglePaneScene 下即当前展示的页面路由）。 */
private fun Scene<*>.topKey(): Any? =
    entries.lastOrNull()?.metadata?.get(NAV_KEY_METADATA)

/**
 * [entry] 的封装：在 metadata 中携带原始 key。
 * NavEntry.key 在 Navigation 3 中是私有的（对外只暴露 contentKey 字符串），
 * 转场方向判断（如自动连播、双栏设置切换）需要原始类型化 key，故经由此通道传递。
 */
internal inline fun <reified K : NavKey> EntryProviderScope<NavKey>.screen(
    noinline extraMetadata: (K) -> Map<String, Any> = { emptyMap() },
    noinline content: @Composable (K) -> Unit,
) {
    entry<K>(
        metadata = { key ->
            buildMap {
                put(NAV_KEY_METADATA, key)
                putAll(extraMetadata(key))
            }
        },
        content = content,
    )
}

internal const val NAV_KEY_METADATA = "com.yenaly.han1meviewer.NAV_KEY"

private fun Any?.isAutoPlayVideo(): Boolean = (this as? VideoRoute)?.autoPlay == true

private fun Any?.isSettingsKey(): Boolean =
    SettingsDestinationSpec.fromKey(this) != null || this is SettingsCategoryRoute

private fun AnimatedContentTransitionScope<Scene<NavKey>>.suppressSettingsPaneTransition(
    isExpandedWidth: Boolean,
): Boolean =
    isExpandedWidth && initialState.topKey().isSettingsKey() && targetState.topKey().isSettingsKey()

private fun AnimatedContentTransitionScope<Scene<NavKey>>.isTopLevelTabSwitch(
    topLevelRoutes: Set<NavKey>,
): Boolean {
    val from = initialState.topKey()
    val to = targetState.topKey()
    return from in topLevelRoutes && to in topLevelRoutes && from != to
}

private fun topLevelTabTransitionMetadata(): Map<String, Any> = buildMap {
    putAll(NavDisplay.transitionSpec { EnterTransition.None togetherWith ExitTransition.None })
    putAll(NavDisplay.popTransitionSpec { EnterTransition.None togetherWith ExitTransition.None })
}
