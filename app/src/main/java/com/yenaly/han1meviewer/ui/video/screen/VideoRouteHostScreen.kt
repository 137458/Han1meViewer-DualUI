package com.yenaly.han1meviewer.ui.video.screen

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.PowerManager
import android.util.Rational
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import com.yenaly.han1meviewer.constant.FirebaseConstants
import com.yenaly.han1meviewer.base.PermissionRequester
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.HanimeConstants
import com.yenaly.han1meviewer.util.getHanimeVideoLink
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.logic.exception.ParseException
import com.yenaly.han1meviewer.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.model.SearchOption
import com.yenaly.han1meviewer.logic.player.PlaybackLifecycleAction
import com.yenaly.han1meviewer.logic.player.PlaybackLifecyclePolicy
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.player.VideoPageHost
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.dialog.PermissionSettingsDialog
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.player.HanimePlayerController
import com.yenaly.han1meviewer.ui.player.PlayerState
import com.yenaly.han1meviewer.ui.player.kernel.KernelType
import com.yenaly.han1meviewer.ui.player.surface.rememberMovablePlayerSurface
import com.yenaly.han1meviewer.ui.player.video.HanimeVideoPlayer
import com.yenaly.han1meviewer.ui.player.video.PlayerTopBarModel
import com.yenaly.han1meviewer.ui.comment.viewmodel.CommentViewModel
import com.yenaly.han1meviewer.ui.video.viewmodel.VideoViewModel
import com.yenaly.han1meviewer.util.analytics.FirebaseGuard
import com.yenaly.han1meviewer.util.ui.OrientationManager
import com.yenaly.han1meviewer.util.ui.OrientationManager.ScreenOrientation
import com.yenaly.han1meviewer.util.ext.appScreenHeight
import com.yenaly.han1meviewer.util.ext.appScreenWidth
import com.yenaly.han1meviewer.util.ext.browse
import com.yenaly.han1meviewer.util.ext.checkBadGuy
import com.yenaly.han1meviewer.util.file.loadAssetAs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import com.yenaly.han1meviewer.util.ext.dp as dpToPx

/** 播放页宿主的对话框状态；同一时刻只会出现一个。 */
private sealed interface HostDialog {
    data class AddKeyframe(val positionMs: Long, val title: String) : HostDialog
    data class EditKeyframe(val keyframe: HKeyframeEntity.Keyframe) : HostDialog
    data class DeleteKeyframe(val keyframe: HKeyframeEntity.Keyframe) : HostDialog
    data object DownloadPermission : HostDialog
}


/**
 * 播放页宿主（纯 Compose）。
 *
 * 取代旧版基于 View 体系的 `VideoRouteShell`（CoordinatorLayout + AppBarLayout +
 * CollapsingToolbarLayout）与 `HJzvdStd` 播放器：
 * - 播放器经 [rememberMovablePlayerSurface] 在「折叠头部小窗 / 平板分栏 / 全屏覆盖层」间移动；
 * - 全屏为 Compose 树内覆盖层（视频页无底部导航，页面级覆盖即可全屏），
 *   配合 [WindowInsetsControllerCompat] 隐藏系统栏与方向锁定；
 * - PiP、观看历史、自动连播、重力自动全屏等页面级逻辑自旧版等价迁移。
 *
 * 外观槽位（均为可选，为 null 时走 HyperOS 默认实现）：[collapsedBar] 折叠栏、
 * [tabRow] 标签行、[commentPage] 评论区、[playerTopBar] 播放器顶栏。
 * 槽位只换渲染，不承接任何播放 / 手势 / 全屏 / 分栏 / 下载业务逻辑。
 */
@OptIn(ExperimentalTime::class)
@Composable
fun VideoRouteHostScreen(
    activity: MainActivity,
    route: VideoRoute,
    collapsedBarHeightPx: Int = 0,
    collapsedBar: (@Composable (title: String?, onBack: () -> Unit) -> Unit)? = null,
    tabRow: (@Composable (tabs: List<VideoTabItem>, selectedIndex: Int, onSelected: (Int) -> Unit) -> Unit)? = null,
    commentPage: (@Composable (commentViewModel: CommentViewModel, videoCode: String) -> Unit)? = null,
    playerTopBar: (@Composable (PlayerTopBarModel) -> Unit)? = null,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val viewModel: VideoViewModel = hiltViewModel()
    val commentViewModel: CommentViewModel = hiltViewModel()
    // 宿主只消费 PiP 标志；Tab 选中 / 折叠头状态 / 播放器高度由各自的消费点收集，
    // 避免任一字段变化都重组整页（含播放器子树与全部对话框）
    val isInPipMode by viewModel.isInPipMode.collectAsStateWithLifecycle()
    // 视频页网络状态只在此收集一次，逐层下传给 tabs 与各 Tab 页，
    // 避免同一 StateFlow 在页面内被多处重复订阅
    val videoState = viewModel.hanimeVideoStateFlow.collectAsStateWithLifecycle().value
    val relatedItems =
        viewModel.hanimeVideoFlow.collectAsStateWithLifecycle().value?.relatedHanimes.orEmpty()

    val genres by produceState(
        initialValue = emptyList(),
        key1 = Preferences.baseUrl,
    ) {
        // 资产 JSON 读取 + 解析移到 IO：避免在组合期间占用主线程
        value = withContext(Dispatchers.IO) {
            loadAssetAs<List<SearchOption>>(
                if (Preferences.baseUrl == HanimeConstants.HANIME_URL[3]) {
                    "search_options/genre_av.json"
                } else {
                    "search_options/genre.json"
                }
            ).orEmpty()
        }
    }
    val stringLongPressShare = remember(activity) {
        activity.getString(R.string.long_press_share_to_copy)
    }
    val adaptiveDensity = LocalDensity.current
    val useLargeVideoLayout = with(adaptiveDensity) {
        LocalConfiguration.current.screenWidthDp.dp
    } >= 600.dp

    val fromDownload = route.videoCode == "-1" || route.localUri != null

    var checkedQuality by remember(route.videoCode, route.localUri) {
        mutableStateOf<String?>(null)
    }
    var pendingDownloadPrompt by remember(route.videoCode, route.localUri) {
        mutableStateOf<DownloadPromptState?>(null)
    }
    var videoTitle by remember(route.videoCode, route.localUri) { mutableStateOf<String?>(null) }
    var unsubscribeArtist by remember { mutableStateOf<HanimeVideo.Artist?>(null) }
    // 页面级对话框互斥，用一个 sealed 状态代替一组布尔
    var dialog by remember { mutableStateOf<HostDialog?>(null) }

    // ---------------- 播放器核心 ----------------

    val kernelType = remember { KernelType.fromString(Preferences.switchPlayerKernel) }
    val controller = remember(route.videoCode, route.localUri) {
        HanimePlayerController(activity, kernelType)
    }
    val playerUiState by controller.uiState.collectAsStateWithLifecycle()

    // Nav3 转场期间新旧视频页同时组合且旧页生命周期不降级（不会自动暂停），
    // 双播放器并存会引发声音重叠与内核竞态：本页一旦不是返回栈顶立即暂停
    val navigatorState = runCatching { activity.navigator.state }.getOrNull()
    val isBackStackTop = navigatorState?.let { st ->
        st.backStacks[st.topLevelRoute]?.lastOrNull() == route
    } ?: true
    LaunchedEffect(isBackStackTop, playerUiState.state) {
        if (!isBackStackTop && playerUiState.state == PlayerState.PLAYING) {
            controller.pause()
        }
    }

    DisposableEffect(controller) {
        onDispose { controller.release() }
    }

    /** 关键帧实体（倒计时与列表弹窗数据源）。 */
    var keyframeEntity by remember(route.videoCode) { mutableStateOf<HKeyframeEntity?>(null) }

    /** 可移动的视频 Surface。 */
    val playerSurface = rememberMovablePlayerSurface(controller)

    /** 是否全屏。 */
    var isFullscreen by remember { mutableStateOf(false) }
    /** 播放器在窗口中的位置（PiP sourceRectHint 用；全屏时为覆盖层矩形）。 */
    var playerWindowBounds by remember {
        mutableStateOf(Rect(Offset.Zero, Offset.Zero))
    }

    /**
     * 小窗（非全屏）矩形：全屏过渡的起点/终点。
     *
     * 必须与 [playerWindowBounds] 分开：全屏覆盖层里的 PlayerSlot 也会回报位置，
     * 写进同一个状态会把「小窗矩形」改写成全屏矩形，退出全屏的反向收缩就失去起点。
     */
    var smallWindowBounds by remember {
        mutableStateOf(Rect(Offset.Zero, Offset.Zero))
    }

    /** 进入全屏前的窗口亮度（退出时恢复）。 */
    var brightnessBackup by remember { mutableFloatStateOf(-1f) }

    /** 重力自动全屏防抖时间戳。 */
    var lastAutoFullscreenTime by remember { mutableLongStateOf(0L) }

    // ---------------- 全屏切换过渡 ----------------
    //
    // 覆盖层从小窗矩形（smallWindowBounds，只由非全屏槽位写入）
    // 扩展/收缩到全屏；动画期间小窗槽位保持黑色占位，surface 由 movableContent
    // 留在覆盖层，动画结束后才归还小窗，避免画面闪跳。进度只在 graphicsLayer
    //（draw 阶段）读取，不引发逐帧重组。

    /** 全屏过渡进度：0 = 小窗矩形，1 = 全屏。 */
    val fullscreenAnim = remember { Animatable(0f) }

    /** 覆盖层是否在组合中（含退出动画期间；结束后才移除）。 */
    var fullscreenOverlayVisible by remember { mutableStateOf(false) }

    LaunchedEffect(isFullscreen, isInPipMode) {
        when {
            isInPipMode -> {
                fullscreenOverlayVisible = false
                fullscreenAnim.snapTo(0f)
            }

            isFullscreen -> {
                fullscreenOverlayVisible = true
                fullscreenAnim.snapTo(0f)
                fullscreenAnim.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
            }

            else -> {
                // 只有覆盖层真展示过才播放退出动画
                if (fullscreenOverlayVisible) {
                    fullscreenAnim.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
                }
                fullscreenOverlayVisible = false
            }
        }
    }

    /**
     * 全屏覆盖层是否应顶替小窗槽位：进入/退出动画全程为 true——
     * 小窗槽位在覆盖层彻底消失前保持黑色占位。
     */
    val showFullscreenOverlay = fullscreenOverlayVisible && !isInPipMode

    fun enterFullscreen() {
        if (isFullscreen) return
        isFullscreen = true
        val window = activity.window
        brightnessBackup = window.attributes.screenBrightness
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
        // 竖屏视频全屏时保持竖屏（对齐旧版 lockOrientation(PORTRAIT) 行为）
        activity.requestedOrientation = if (controller.isPortraitVideo) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    fun exitFullscreen() {
        if (!isFullscreen) return
        isFullscreen = false
        val window = activity.window
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(WindowInsetsCompat.Type.systemBars())
        // 进入全屏时改成了 transient-swipe，退出必须复位：否则退回普通页面后系统栏仍按全屏口径
        // 上滑唤出，与其它页面的手感不一致。
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        // 恢复进入全屏前的亮度（手势调节可能改动过）
        window.attributes = window.attributes.apply {
            screenBrightness = brightnessBackup.coerceAtLeast(-1f)
        }
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    BackHandler(enabled = isFullscreen) {
        exitFullscreen()
    }

    // ---------------- 重力自动全屏 ----------------

    val orientationManager = remember(activity) {
        OrientationManager(activity) { orientation ->
            val state = playerUiState.state
            if (!useLargeVideoLayout &&
                (state == PlayerState.PLAYING || state == PlayerState.PAUSED) &&
                !controller.isPortraitVideo
            ) {
                if (orientation.isLandscape && !isFullscreen &&
                    System.currentTimeMillis() - lastAutoFullscreenTime > 2_000
                ) {
                    lastAutoFullscreenTime = System.currentTimeMillis()
                    enterFullscreen()
                } else if (orientation == ScreenOrientation.PORTRAIT && isFullscreen) {
                    exitFullscreen()
                }
            }
        }
    }

    // ---------------- PiP ----------------

    /** PiP 是否允许（与 MainActivity.onUserLeaveHint 读取同一偏好）。
     *  每次重组直接读取（SharedPreferences 首次加载后在内存），设置页改动后不会残留旧值。 */
    val pipAllowed = Preferences.allowPipMode

    /** PiP 是否满足进入条件（仅播放中；暂停/停止/播完等非播放状态一律不进 PiP，issue #684）。 */
    val pipEligible = playerUiState.state == PlayerState.PLAYING

    /**
     * PiP 窗口宽高比：按视频实际比例（PiP 支持范围外时收敛到边界），
     * 未知时回落 16:9——窗口形状与视频一致，配合 sourceRectHint 才能无缝。
     */
    fun pipAspectRatio(): Rational {
        val w = playerUiState.videoWidth
        val h = playerUiState.videoHeight
        val ratio = if (w > 0 && h > 0) {
            (w.toFloat() / h).coerceIn(0.41841f, 2.39f)
        } else {
            16f / 9f
        }
        return Rational((ratio * 10_000).roundToInt(), 10_000)
    }

    /**
     * 统一构建 PiP 参数（进入/更新/autoEnter 共用）：
     * - 宽高比按视频实际比例，避免窗口形状跳变；
     * - [includeSourceHint] 携带 sourceRectHint（进入动画从小窗矩形起）；
     * - S+ 上按 [eligible] 设置 autoEnterEnabled——手势上滑回主页时
     *   系统直接把播放器动画进 PiP，全程无缝。
     */
    fun buildPipParams(includeSourceHint: Boolean, eligible: Boolean): PictureInPictureParams {
        val intent = PendingIntent.getBroadcast(
            activity,
            0,
            Intent(MainActivity.ACTION_TOGGLE_PLAY).setPackage(activity.packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val icon = if (controller.isPlaying) {
            Icon.createWithResource(activity, R.drawable.ic_pip_pause_24)
        } else {
            Icon.createWithResource(activity, R.drawable.ic_pip_play_arrow_24)
        }
        val action = RemoteAction(
            icon,
            activity.getString(R.string.play_pause),
            activity.getString(R.string.play_pause),
            intent,
        )
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(pipAspectRatio())
            .setActions(listOf(action))
        if (includeSourceHint && playerWindowBounds.width > 0) {
            builder.setSourceRectHint(
                android.graphics.Rect(
                    playerWindowBounds.left.roundToInt(),
                    playerWindowBounds.top.roundToInt(),
                    playerWindowBounds.right.roundToInt(),
                    playerWindowBounds.bottom.roundToInt(),
                ),
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(eligible && pipAllowed)
        }
        return builder.build()
    }

    // 播放状态/视频尺寸/全屏态/PiP 模式变化时刷新 PiP 参数——autoEnter 依赖
    // 最近一次 setPictureInPictureParams。关键：isInPipMode 也作为键——
    // 从 PiP 展开回来时必须重设（PiP 期间 updatePipAction 刷新过按钮，
    // 否则 autoEnter=false 的旧参数会留驻系统，导致第二次回桌面不再进 PiP）
    LaunchedEffect(
        pipEligible,
        playerUiState.videoWidth,
        playerUiState.videoHeight,
        isFullscreen,
        pipAllowed,
        isInPipMode,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isInPipMode) {
            runCatching { activity.setPictureInPictureParams(buildPipParams(true, pipEligible)) }
        }
    }

    // 离开播放页时必须显式关闭 autoEnter（issue #684）：
    // setPictureInPictureParams 登记在 Activity 级、留驻系统，不会随本页销毁而失效。
    // 若不清除，只要本页播放/暂停过一次，之后从 App 任意页面回桌面，
    // 系统都会把已 release 的播放器塞进 PiP 小窗（黑屏死窗口）。
    DisposableEffect(activity) {
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    activity.setPictureInPictureParams(
                        PictureInPictureParams.Builder()
                            .setAutoEnterEnabled(false)
                            .build()
                    )
                }
            }
        }
    }

    fun updatePipAction() {
        if (!activity.isInPictureInPictureMode) return
        // 刷新播放/暂停按钮；保留 sourceRectHint 与 autoEnter（展开回 app 后
        // 系统仍用这套参数，重置 autoEnter 会让下一次回桌面进不了 PiP）
        runCatching { activity.setPictureInPictureParams(buildPipParams(true, pipEligible)) }
    }

    // PiP 小窗按钮图标随播放状态同步——播完/出错/音频焦点丢失等
    // 非按钮路径的状态变化也要刷新 RemoteAction 图标
    LaunchedEffect(isInPipMode, playerUiState.state) {
        if (isInPipMode) updatePipAction()
    }

    val pageHost = remember(activity, controller, viewModel) {
        object : VideoPageHost {
            override fun showCommentBadge(count: Int) {
                viewModel.setCommentBadgeCount(count)
            }

            override fun shouldEnterPip(): Boolean {
                return controller.isActiveForPip
            }

            override fun enterPipMode() {
                activity.enterPictureInPictureMode(buildPipParams(includeSourceHint = true, eligible = true))
            }

            override fun onPipModeChanged(isInPip: Boolean) {
                viewModel.setPipMode(isInPip, route.videoCode)
                if (isInPip) {
                    updatePipAction()
                }
            }

            override fun togglePlayPause() {
                controller.togglePlayPause()
                updatePipAction()
            }
        }
    }

    DisposableEffect(activity, pageHost) {
        activity.registerCurrentVideoHost(pageHost)
        onDispose {
            // 条件注销：旧页销毁不能覆盖新页的注册（否则 PiP 事件无人接收）
            activity.unregisterVideoHost(pageHost)
            viewModel.setPipMode(false, route.videoCode)
        }
    }

    // ---------------- 媒体加载与进度恢复 ----------------

    val currentOnNoVideoUrl by rememberUpdatedState {
        GlobalToasts.show(
            activity.getString(R.string.fail_to_get_video_link),
            level = GlobalToasts.ToastLevel.ERROR,
        )
        activity.browse(getHanimeVideoLink(route.videoCode))
    }

    // 被覆盖的页面不预加载（避免其内核抢占全局 mpv、毒化可见页）
    val currentIsBackStackTop by rememberUpdatedState(isBackStackTop)

    LaunchedEffect(route.videoCode, route.localUri, fromDownload) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.CREATED) {
            viewModel.hanimeVideoStateFlow.collect { state ->
                dispatchVideoPageState(
                    state = state,
                    onError = { error ->
                        error.throwable.localizedMessage?.let {
                            GlobalToasts.show(it, level = GlobalToasts.ToastLevel.ERROR)
                        }
                        if (error.throwable is ParseException) {
                            activity.browse(getHanimeVideoLink(route.videoCode))
                        }
                    },
                    onSuccess = { success ->
                        videoTitle = success.info.title
                        val history = DatabaseRepo.WatchHistory.findBy(route.videoCode)
                        controller.setMedia(
                            title = success.info.title,
                            videoUrls = success.info.videoUrls,
                            savedProgressMs = history?.progress ?: 0L,
                            posterUrl = success.info.coverUrl,
                        )
                        if (!fromDownload) {
                            viewModel.insertWatchHistory(
                                WatchHistoryEntity(
                                    success.info.coverUrl,
                                    success.info.title,
                                    success.info.uploadTimeMillis,
                                    Clock.System.now().toEpochMilliseconds(),
                                    route.videoCode,
                                )
                            )
                        }
                        if (route.autoPlay) {
                            controller.startVideo()
                        } else if (currentIsBackStackTop) {
                            // URL 就绪即预加载：预缓冲 + 回填时长，点播放秒开
                            controller.preload()
                        }
                    },
                    onEmpty = {
                        GlobalToasts.show(
                            activity.getString(R.string.video_might_not_exist),
                            level = GlobalToasts.ToastLevel.ERROR,
                        )
                    },
                )
            }
        }
    }

    LaunchedEffect(route.videoCode, controller) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.CREATED) {
            viewModel.observeKeyframe(route.videoCode).collect {
                keyframeEntity = it
            }
        }
    }

    // ---------------- 播放状态联动（滚动锁定 / 已看 / 自动连播） ----------------

    fun markWatchedIfReachedThreshold() {
        if (fromDownload) return
        val duration = controller.durationMs
        val position = controller.currentPositionMs
        if (duration > 0 && position * 100 >= duration * Preferences.watchedProgressThreshold) {
            scope.launch {
                DatabaseRepo.WatchHistory.markWatched(route.videoCode)
            }
        }
    }

    fun autoPlayNextIfEnabled() {
        if (fromDownload || !Preferences.autoPlayNext) return
        val videos = viewModel.hanimeVideoFlow.value?.playlist?.video.orEmpty()
        if (videos.isEmpty()) return
        val currentIndex = videos.indexOfFirst { it.videoCode == route.videoCode }
        if (currentIndex < 0) return
        val next = videos.getOrNull(currentIndex + 1) ?: return
        if (isFullscreen) {
            exitFullscreen()
        }
        // 替换栈顶视频页（对应 Navigation 2 时代的 popUpTo(current){inclusive=true}）
        activity.navigator.replaceTop(VideoRoute(next.videoCode, autoPlay = true))
    }

    LaunchedEffect(controller) {
        controller.uiState.collect { state ->
            if (state.state == PlayerState.COMPLETED) {
                markWatchedIfReachedThreshold()
                autoPlayNextIfEnabled()
            }
        }
    }

    // ---------------- 生命周期（进度保存 / 后台暂停与回前台恢复） ----------------

    val lifecyclePolicy = remember(controller, route.videoCode) {
        PlaybackLifecyclePolicy()
    }

    DisposableEffect(lifecycleOwner, activity, controller, route.videoCode, lifecyclePolicy) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    val progress = controller.currentPositionMs
                    scope.launch {
                        DatabaseRepo.WatchHistory.updateProgress(route.videoCode, progress)
                    }
                    markWatchedIfReachedThreshold()
                }

                Lifecycle.Event.ON_STOP -> {
                    // 息屏/切后台：按 PlaybackLifecyclePolicy 决策停播并保留全屏状态，
                    // PiP 小窗期间不停播。
                    val powerManager =
                        activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    val screenOff = powerManager?.isInteractive == false
                    val isPlaying = controller.uiState.value.state == PlayerState.PLAYING ||
                        controller.uiState.value.state == PlayerState.BUFFERING
                    when (
                        lifecyclePolicy.onLeaveForeground(
                            playing = isPlaying,
                            positionMs = controller.currentPositionMs,
                            inPip = activity.isInPictureInPictureMode,
                            screenOff = screenOff,
                        )
                    ) {
                        is PlaybackLifecycleAction.Pause -> controller.pause()
                        else -> Unit
                    }
                }

                Lifecycle.Event.ON_START -> {
                    val isPlaying = controller.uiState.value.state == PlayerState.PLAYING ||
                        controller.uiState.value.state == PlayerState.BUFFERING
                    when (
                        val action = lifecyclePolicy.onEnterForeground(
                            kernelPositionMs = controller.currentPositionMs,
                            playing = isPlaying,
                        )
                    ) {
                        is PlaybackLifecycleAction.RestorePosition ->
                            controller.seekTo(action.positionMs)

                        is PlaybackLifecycleAction.Resume -> {
                            if (action.seekRequired) {
                                controller.seekTo(action.positionMs)
                            }
                            controller.play()
                        }

                        is PlaybackLifecycleAction.Pause,
                        PlaybackLifecycleAction.None -> Unit
                    }
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(orientationManager)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecyclePolicy.reset()
            lifecycleOwner.lifecycle.removeObserver(orientationManager)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // ---------------- 其它数据流 ----------------

    LaunchedEffect(route.videoCode, route.localUri) {
        checkedQuality = null
        pendingDownloadPrompt = null
        videoTitle = null
        // 签名校验涉及 PackageManager binder 调用与证书摘要计算，移出主线程
        withContext(Dispatchers.Default) {
            checkBadGuy(activity, R.raw.akarin)
        }
        viewModel.getHanimeVideo(route.videoCode, route.localUri)
    }

    // 写操作结果统一以 Effect 发出，页面只负责展示
    UiEffectHost(effects = viewModel.effects)
    // 评论的点赞 / 回复刷新反馈由 CommentViewModel 发出，这里一并收集
    UiEffectHost(effects = commentViewModel.effects)

    val actions = remember(activity, scope, viewModel, genres) {
        VideoRouteActions(
            context = activity,
            scope = scope,
            viewModel = viewModel,
            videoCode = route.videoCode,
            genres = genres,
            requestStoragePermission = { onGranted, onDenied, onPermanentlyDenied ->
                (activity as PermissionRequester).requestStoragePermission(
                    onGranted = onGranted,
                    onDenied = onDenied,
                    onPermanentlyDenied = onPermanentlyDenied,
                )
            },
            onPendingDownloadPromptChange = { pendingDownloadPrompt = it },
            getCheckedQuality = { checkedQuality },
            setCheckedQuality = { checkedQuality = it },
            onStoragePermissionDenied = { activity.navigator.goBack() },
            onRequestUnsubscribeConfirm = { artist -> unsubscribeArtist = artist },
            onRequestDownloadPermissionSettings = { dialog = HostDialog.DownloadPermission },
        )
    }

    // ---------------- 播放器层 ----------------

    /** 页面视频信息是否仍在加载（加载期间中键显示 loading，不触发跳浏览器兜底）。 */
    val videoInfoLoading = videoState is PageState.Loading

    /** 播放器槽位：surface + 控件整体，可被放置在折叠头部 / 分栏左栏 / 全屏覆盖层。 */
    @Composable
    fun PlayerSlot(modifier: Modifier, fullscreen: Boolean) {
        HanimeVideoPlayer(
            controller = controller,
            playerSurface = playerSurface,
            isFullscreen = fullscreen,
            keyframeEntity = keyframeEntity,
            modifier = modifier
                .onGloballyPositioned {
                    val bounds = it.boundsInRoot()
                    playerWindowBounds = bounds
                    // 全屏覆盖层里的 PlayerSlot 不写小窗矩形，否则过渡起点被覆盖
                    if (!fullscreen) smallWindowBounds = bounds
                },
            videoInfoLoading = videoInfoLoading,
            topBar = playerTopBar,
            onBack = {
                if (fullscreen) exitFullscreen()
                else activity.onBackPressedDispatcher.onBackPressed()
            },
            onGoHome = {
                // 清空返回栈、让主页回到栈顶。MainActivity 是 singleTask，
                // 直接 startActivity 只会触发 onNewIntent 而不会清栈，按钮会显得无响应。
                // Navigation 3：切到 Home 栈并修剪到栈底；其他 Tab 状态保留。
                activity.navigator.goHome()
            },
            onToggleFullscreen = {
                if (fullscreen) exitFullscreen() else enterFullscreen()
            },
            onNoVideoUrl = { currentOnNoVideoUrl() },
            onAddHKeyframeAt = { positionMs ->
                if (!controller.isPlaying) {
                    // 标题在 PageState.Success 之前为 null，写死英文 'Untitled' 会被
                    // appendHKeyframe 持久化成关键帧标题；改成本地化兜底文案
                    dialog = HostDialog.AddKeyframe(
                        positionMs,
                        videoTitle ?: activity.getString(R.string.player_audit_untitled_video),
                    )
                } else {
                    GlobalToasts.show(
                        activity.getString(R.string.pause_then_long_press),
                        level = GlobalToasts.ToastLevel.WARNING,
                    )
                }
            },
            onEditKeyframe = { keyframe -> dialog = HostDialog.EditKeyframe(keyframe) },
            onDeleteKeyframe = { keyframe -> dialog = HostDialog.DeleteKeyframe(keyframe) },
        )
    }

    // ---------------- 布局 ----------------

    val configuration = LocalConfiguration.current
    val isTabletLandscape =
        useLargeVideoLayout && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val showSplitLayout = isTabletLandscape && !isInPipMode
    val relatedAsTab = !fromDownload && Preferences.relatedVideoAsTab

    var isSidePaneCollapsed by rememberSaveable { mutableStateOf(false) }

    // 简介底部是否内嵌相关影片
    LaunchedEffect(relatedAsTab, showSplitLayout) {
        viewModel.setHideRelatedInIntro(relatedAsTab || showSplitLayout)
    }

    // 播放器高度（px，沿用 VideoViewModel.playerHeightDp 的像素语义）
    //
    // 窗口尺寸必须来自快照状态才会随旋转/分屏重组：appScreenWidth/appScreenHeight
    // 是普通取值，不进效应键，旋转后旧高度会一直留着。
    // LocalWindowInfo.containerSize 在首帧可能仍是 0，回退到 displayMetrics 视口。
    val windowSize = LocalWindowInfo.current.containerSize
    val screenWidthPx = windowSize.width.takeIf { it > 0 } ?: appScreenWidth
    val screenHeightPx = windowSize.height.takeIf { it > 0 } ?: appScreenHeight
    // 竖屏小窗高度上限：屏高的 60%——竖屏/方形视频按宽换算的高度会超过
    // 屏高（如 1080x1920 → 宽×1.78），点播放瞬间会撑满整个页面
    val maxSmallWindowHeightPx = (screenHeightPx * 0.6f).toInt()
    LaunchedEffect(
        isInPipMode,
        isSidePaneCollapsed,
        showSplitLayout,
        screenWidthPx,
        screenHeightPx,
    ) {
        if (isInPipMode) return@LaunchedEffect
        val height = if (showSplitLayout) {
            if (isSidePaneCollapsed) 500.dpToPx else 400.dpToPx
        } else {
            // 竖屏（折叠布局）的基础高度按屏宽 16:9、下限 250dp：
            // 平板竖屏不再显矮，手机维持原值；起播后由视频真实比例覆盖
            minOf(maxOf(250.dpToPx, screenWidthPx * 9 / 16), maxSmallWindowHeightPx)
        }
        if (viewModel.playerHeightDp.value != height) {
            viewModel.setPlayerHeightDp(height)
        }
    }

    /** 视频宽高比（已加载后用于分栏播放器尺寸约束）。 */
    val videoRatio = if (playerUiState.videoWidth > 0 && playerUiState.videoHeight > 0) {
        playerUiState.videoWidth.toFloat() / playerUiState.videoHeight
    } else {
        0f
    }

    // 手机折叠布局：视频加载后按「宽满屏」的比例调整小窗高度（对齐旧版 JZVD resize 行为），
    // 同样受 60% 屏高上限约束
    // 键里带窗口尺寸与 isFullscreen：全屏中旋转时本效应被 isFullscreen 挡住，
    // 只有退出全屏（isFullscreen 变化）才会按新窗口重算小窗高度
    LaunchedEffect(
        playerUiState.videoWidth,
        playerUiState.videoHeight,
        showSplitLayout,
        isInPipMode,
        isFullscreen,
        screenWidthPx,
        screenHeightPx,
    ) {
        val w = playerUiState.videoWidth
        val h = playerUiState.videoHeight
        if (w > 0 && h > 0 && !showSplitLayout && !isFullscreen && !isInPipMode) {
            viewModel.setPlayerHeightDp(
                minOf(screenWidthPx * h / w, maxSmallWindowHeightPx)
            )
        }
    }

    /** 折叠展开状态持久化（跨越阈值时才上报）。 */
    var lastReportedExpanded by remember { mutableStateOf(true) }

    /**
     * 折叠栏插槽：标题取播放器上报的标题，返回走与播放器非全屏返回同一条路径。
     * 未提供时折叠头部下方不插入任何内容，布局与 HyperOS 皮肤一致。
     */
    val collapsedBarSlot: (@Composable () -> Unit)? = collapsedBar?.let { bar ->
        val slot: @Composable () -> Unit = {
            bar(videoTitle) { activity.onBackPressedDispatcher.onBackPressed() }
        }
        slot
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            // PiP：仅保留视频画面，无控件
            isInPipMode -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                ) {
                    playerSurface(Modifier.fillMaxSize())
                }
            }

            // 手机/竖屏：折叠头部 + tabs。本页不在 HanimeScaffold 内，状态栏与导航栏留白
            // 由下方 modifier 自己让出（外层 MainActivityScaffold 不施加 innerPadding）
            !showSplitLayout -> {
                // 播放器高度只在消费点内读取：视频尺寸 / 旋转 / 折叠阈值变化只失效本子树，
                // 不重组整页宿主（播放器控件与全屏覆盖层）
                PlayerHeightScope(viewModel.playerHeightDp) { playerHeightPx ->
                    VideoCollapsingHeader(
                        headerHeightPx = playerHeightPx,
                        scrollEnabled = playerUiState.state !in setOf(
                            PlayerState.PREPARING, PlayerState.BUFFERING, PlayerState.PLAYING,
                        ),
                        initialCollapsed = !viewModel.isAppBarExpanded,
                        onCollapseRatioChange = { ratio ->
                            val expanded = ratio < 0.5f
                            if (expanded != lastReportedExpanded) {
                                lastReportedExpanded = expanded
                                viewModel.setAppBarExpanded(expanded)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            // 页面级避让：顶栏由播放器自己承担，底部 tabs 直接贴窗口底边。
                            // 这两处同时消费 inset，子内容再写系统栏 padding 只会恒为 0。
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        collapsedBarHeightPx = collapsedBarHeightPx,
                        collapsedBar = collapsedBarSlot,
                        headerContent = {
                            if (showFullscreenOverlay) {
                                // 播放器已移至全屏覆盖层（含切换动画期间），占位避免高度塌陷
                                Box(modifier = Modifier.fillMaxSize().background(Color.Black))
                            } else {
                                PlayerSlot(modifier = Modifier.fillMaxSize(), fullscreen = false)
                            }
                        },
                        content = {
                            VideoTabsHost(
                                activity = activity,
                                videoCode = route.videoCode,
                                localUri = route.localUri,
                                videoState = videoState,
                                viewModel = viewModel,
                                commentViewModel = commentViewModel,
                                fromDownload = fromDownload,
                                pendingDownloadPrompt = pendingDownloadPrompt,
                                actions = actions,
                                stringLongPressShare = stringLongPressShare,
                                pageHost = pageHost,
                                onCheckedQualityChange = { checkedQuality = it },
                                onPendingDownloadPromptChange = { pendingDownloadPrompt = it },
                                onDownloadPermissionDialogRequest = { dialog = HostDialog.DownloadPermission },
                                tabRow = tabRow,
                                commentPage = commentPage,
                            )
                        },
                    )
                }
            }

            // 平板横屏分栏
            else -> {
                val indicatorWidth = 28.dp
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        // 分栏布局同理：本页自己让出状态栏高度，外层外壳不再代劳。
                        .statusBarsPadding(),
                ) {
                    // 折叠动画走 Animatable + layout：宽度只在测量阶段读取，
                    // 300ms 动画的每一帧只触发测量布局，不重组分栏子树
                    // （播放器控件与右侧 Tab 内容不随动画每帧失效）
                    val sideWidthTarget = if (isSidePaneCollapsed) {
                        indicatorWidth
                    } else {
                        maxWidth * 0.38f
                    }
                    val sideWidth = remember { Animatable(sideWidthTarget.value) }
                    LaunchedEffect(sideWidthTarget) {
                        sideWidth.animateTo(
                            targetValue = sideWidthTarget.value,
                            animationSpec = tween(durationMillis = 300),
                        )
                    }
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (relatedAsTab) {
                            // 左栏仅播放器，垂直居中
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (showFullscreenOverlay) {
                                    Box(modifier = Modifier.fillMaxWidth())
                                } else {
                                    PlayerSlot(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (videoRatio > 0f) {
                                                    Modifier.aspectRatio(
                                                        videoRatio,
                                                        matchHeightConstraintsFirst = videoRatio < 1f,
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        fullscreen = false,
                                    )
                                }
                            }
                        } else {
                            // 左栏：播放器（可折叠头部）+ 相关影片列表——暂停时与手机
                            // 折叠布局行为一致：上滑先折叠播放器，播放中锁定展开
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            ) {
                                // 展开态高度：宽按比例、不超过面板高的 65%；
                                // 比例未知时用 16:9 占位——否则未起播或竖屏视频
                                // 会把播放器撑满面板，相关影片被挤出屏幕无法滚动
                                val playerRatio = videoRatio.takeIf { it > 0f } ?: (16f / 9f)
                                val expandedPlayerHeightPx = with(LocalDensity.current) {
                                    minOf(maxWidth / playerRatio, maxHeight * 0.65f).roundToPx()
                                }
                                VideoCollapsingHeader(
                                    headerHeightPx = expandedPlayerHeightPx,
                                    scrollEnabled = playerUiState.state !in setOf(
                                        PlayerState.PREPARING,
                                        PlayerState.BUFFERING,
                                        PlayerState.PLAYING,
                                    ),
                                    initialCollapsed = !viewModel.isAppBarExpanded,
                                    onCollapseRatioChange = { ratio ->
                                        val expanded = ratio < 0.5f
                                        if (expanded != lastReportedExpanded) {
                                            lastReportedExpanded = expanded
                                            viewModel.setAppBarExpanded(expanded)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    collapsedBarHeightPx = collapsedBarHeightPx,
                                    collapsedBar = collapsedBarSlot,
                                    headerContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black),
                                        ) {
                                            if (showFullscreenOverlay) {
                                                // 播放器已移至全屏覆盖层（含切换动画期间），占位避免高度塌陷
                                                Box(modifier = Modifier.fillMaxSize())
                                            } else {
                                                PlayerSlot(
                                                    modifier = Modifier.fillMaxSize(),
                                                    fullscreen = false,
                                                )
                                            }
                                        }
                                    },
                                    content = {
                                        if (relatedItems.isNotEmpty()) {
                                            RelatedVideosSection(
                                                videos = relatedItems,
                                                onOpenVideo = { item ->
                                                    activity.navigateToVideoDetail(item.videoCode)
                                                },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .layout { measurable, constraints ->
                                    val width = minOf(
                                        sideWidth.value.dp.roundToPx(),
                                        constraints.maxWidth,
                                    )
                                    val placeable = measurable.measure(
                                        constraints.copy(minWidth = width, maxWidth = width),
                                    )
                                    layout(placeable.width, placeable.height) {
                                        placeable.place(0, 0)
                                    }
                                },
                        ) {
                            RelatedCollapseIndicator(
                                collapsed = isSidePaneCollapsed,
                                onClick = { isSidePaneCollapsed = !isSidePaneCollapsed },
                                modifier = Modifier
                                    .width(indicatorWidth)
                                    .fillMaxHeight(),
                            )
                            if (!isSidePaneCollapsed) {
                                VideoTabsHost(
                                    activity = activity,
                                    videoCode = route.videoCode,
                                    localUri = route.localUri,
                                    videoState = videoState,
                                    viewModel = viewModel,
                                    commentViewModel = commentViewModel,
                                    fromDownload = fromDownload,
                                    pendingDownloadPrompt = pendingDownloadPrompt,
                                    actions = actions,
                                    stringLongPressShare = stringLongPressShare,
                                    pageHost = pageHost,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    onCheckedQualityChange = { checkedQuality = it },
                                    onPendingDownloadPromptChange = { pendingDownloadPrompt = it },
                                    onDownloadPermissionDialogRequest = { dialog = HostDialog.DownloadPermission },
                                    tabRow = tabRow,
                                    commentPage = commentPage,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 全屏覆盖层（后声明，天然覆盖其它内容）。
        // 过渡：从小窗矩形扩展到全屏（退出反向收缩），进度仅在 draw 阶段读取；
        // 小窗矩形来自 smallWindowBounds（只由非全屏槽位写入），若其不在当前屏内
        // （如全屏同时发生了旋转）则退化为纯淡入淡出。
        if (showFullscreenOverlay) {
            VideoFullscreenOverlay(
                animation = fullscreenAnim,
                windowBounds = smallWindowBounds,
            ) {
                PlayerSlot(modifier = Modifier.fillMaxSize(), fullscreen = true)
            }
        }
    }

    // ---------------- 对话框 ----------------

    unsubscribeArtist?.let { artist ->
        UnsubscribeArtistConfirmDialog(
            activity = activity,
            onConfirm = {
                unsubscribeArtist = null
                actions.confirmUnsubscribe(artist)
            },
            onDismiss = { unsubscribeArtist = null },
        )
    }

    (dialog as? HostDialog.EditKeyframe)?.let { state ->
        EditHKeyframeDialog(
            activity = activity,
            keyframe = state.keyframe,
            onConfirm = { pos, prompt ->
                viewModel.modifyHKeyframe(
                    route.videoCode,
                    state.keyframe,
                    HKeyframeEntity.Keyframe(position = pos, prompt = prompt),
                )
                dialog = null
            },
            onDismiss = { dialog = null },
        )
    }

    (dialog as? HostDialog.DeleteKeyframe)?.let { state ->
        DeleteHKeyframeDialog(
            activity = activity,
            keyframe = state.keyframe,
            onConfirm = {
                viewModel.removeHKeyframe(route.videoCode, state.keyframe)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
    }

    PermissionSettingsDialog(
        visible = dialog == HostDialog.DownloadPermission,
        onDismiss = {
            dialog = null
            activity.navigator.goBack()
        },
        onConfirm = {
            dialog = null
            actions.goToDownloadPermissionSettings()
        },
    )

    (dialog as? HostDialog.AddKeyframe)?.let { (currentPosition, title) ->
        AddHKeyframeDialog(
            activity = activity,
            positionMs = currentPosition,
            onConfirm = {
                viewModel.appendHKeyframe(
                    keyframeEntity,
                    route.videoCode,
                    title,
                    HKeyframeEntity.Keyframe(position = currentPosition, prompt = null),
                )
                FirebaseGuard.runIfAvailable("select_content_h_keyframes") {
                    Firebase.analytics.logEvent(FirebaseAnalytics.Event.SELECT_CONTENT) {
                        param(FirebaseAnalytics.Param.ITEM_ID, FirebaseConstants.H_KEYFRAMES)
                        param(FirebaseAnalytics.Param.CONTENT_TYPE, FirebaseConstants.H_KEYFRAMES)
                    }
                }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
    }
}

/**
 * 只在自身组合作用域内收集播放器高度。
 *
 * 高度随视频尺寸、旋转与分栏折叠变化，若在宿主顶层读取，每次变化都会重组整页
 * （播放器控件、全屏覆盖层与全部对话框）；这里把失效范围收窄到折叠头部子树。
 */
@Composable
private fun PlayerHeightScope(
    playerHeightDp: StateFlow<Int>,
    content: @Composable (heightPx: Int) -> Unit,
) {
    val heightPx by playerHeightDp.collectAsStateWithLifecycle()
    content(heightPx)
}

/**
 * 播放页主状态分发：确保 [PageState.Empty]（如本地下载缓存 info.json 丢失）不会被静默吞掉，
 * 而是走到错误提示分支告知用户。
 */
internal inline fun <T> dispatchVideoPageState(
    state: PageState<T>,
    onError: (PageState.Error<T>) -> Unit,
    onSuccess: (PageState.Success<T>) -> Unit,
    onEmpty: () -> Unit,
) {
    when (state) {
        PageState.NoMoreData, PageState.Loading -> Unit
        is PageState.Error -> onError(state)
        is PageState.Success -> onSuccess(state)
        PageState.Empty -> onEmpty()
    }
}
