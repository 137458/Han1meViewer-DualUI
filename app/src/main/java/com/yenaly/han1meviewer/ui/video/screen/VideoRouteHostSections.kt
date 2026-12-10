package com.yenaly.han1meviewer.ui.video.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.core.app.ShareCompat
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.comment.viewmodel.CommentViewModel
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.player.VideoPageHost
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.video.viewmodel.VideoViewModel
import com.yenaly.han1meviewer.util.clip.copyToClipboard
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * tabs 内容宿主：封装 [VideoRouteContent] 在分栏与折叠布局间的公共调用。
 */
@Composable
internal fun VideoTabsHost(
    activity: MainActivity,
    videoCode: String,
    localUri: String?,
    videoState: PageState<HanimeVideo>,
    viewModel: VideoViewModel,
    commentViewModel: CommentViewModel,
    fromDownload: Boolean,
    pendingDownloadPrompt: DownloadPromptState?,
    actions: VideoRouteActions,
    stringLongPressShare: String,
    pageHost: VideoPageHost,
    modifier: Modifier = Modifier,
    onCheckedQualityChange: (String?) -> Unit,
    onPendingDownloadPromptChange: (DownloadPromptState?) -> Unit,
    onDownloadPermissionDialogRequest: () -> Unit,
    tabRow: (@Composable (tabs: List<VideoTabItem>, selectedIndex: Int, onSelected: (Int) -> Unit) -> Unit)? = null,
    commentPage: (@Composable (commentViewModel: CommentViewModel, videoCode: String) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    Box(modifier = modifier) {
        VideoRouteContent(
        videoCode = videoCode,
        videoState = videoState,
        videoViewModel = viewModel,
        commentViewModel = commentViewModel,
        fromDownload = fromDownload,
        pendingDownloadPrompt = pendingDownloadPrompt,
        onPendingDownloadPromptChange = onPendingDownloadPromptChange,
        onRetry = { viewModel.getHanimeVideo(videoCode, localUri) },
        onOpenVideo = { item -> activity.navigateToVideoDetail(item.videoCode) },
        onOpenArtist = actions::openArtistSearch,
        onNavigateToSearch = actions::openTagSearch,
        onToggleSubscribe = actions::toggleArtistSubscription,
        onToggleFavorite = actions::toggleFavorite,
        onRateVideo = actions::rateVideo,
        onManageMyList = actions::updateMyListSelection,
        onQuickCheckIn = { record -> viewModel.quickCheckIn(videoCode, record) },
        onPrepareDownload = { quality, video ->
            onCheckedQualityChange(quality)
            video?.let(actions::startDownloadFlow)
        },
        onConfirmDownloadPrompt = { video, autoGroupName ->
            video?.let {
                actions.confirmPendingDownload(it, pendingDownloadPrompt, autoGroupName)
            }
        },
        onRequestOpenOfficialDownloadPage = actions::openOfficialDownloadPage,
        onRequestOpenDownloadPermissionSettings = onDownloadPermissionDialogRequest,
        onOpenWebPage = actions::openVideoWebPage,
        onOpenOriginalComic = actions::openOriginalComic,
        onOpenShare = { content, title ->
            ShareCompat.IntentBuilder(activity)
                .setType("text/plain")
                .setText(content)
                .setChooserTitle(title)
                .startChooser()
        },
        onCopyText = {
            it.copyToClipboard()
            GlobalToasts.show(
                activity.getString(R.string.copy_to_clipboard),
                level = GlobalToasts.ToastLevel.INFO,
            )
        },
        onIntroductionLinkClick = actions::openIntroductionLink,
        stringLongPressShare = stringLongPressShare,
        pageHost = pageHost,
        tabRow = tabRow,
        commentPage = commentPage,
        )
    }
}

/**
 * 全屏覆盖层：后声明，天然覆盖其它内容。
 *
 * 过渡：从小窗矩形扩展到全屏（退出反向收缩），进度仅在 draw 阶段读取；
 * 小窗矩形来自宿主只在非全屏时写入的 `smallWindowBounds`，若其不在当前屏内
 * （如全屏同时发生了旋转）则退化为纯淡入淡出。
 */
@Composable
internal fun VideoFullscreenOverlay(
    animation: Animatable<Float, AnimationVector1D>,
    windowBounds: Rect,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = animation.value
                val b = windowBounds
                val rectValid = b.width > 0 && b.height > 0 &&
                        b.right <= size.width && b.bottom <= size.height
                val sx0 = if (rectValid) b.width / size.width else 1f
                val sy0 = if (rectValid) b.height / size.height else 1f
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = lerp(sx0, 1f, p)
                scaleY = lerp(sy0, 1f, p)
                translationX = if (rectValid) lerp(b.left, 0f, p) else 0f
                translationY = if (rectValid) lerp(b.top, 0f, p) else 0f
                // 快速淡入（前 1/4 达到不透明），退出时接近收完才淡出，
                // 与黑色占位衔接避免闪烁
                alpha = (p * 4f).coerceIn(0f, 1f)
            }
            .background(Color.Black),
    ) {
        content()
    }
}

/**
 * 分栏右栏折叠指示条。
 */
@Composable
internal fun RelatedCollapseIndicator(
    collapsed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiuixIcon(
            imageVector = if (collapsed) {
                Icons.AutoMirrored.Filled.KeyboardArrowLeft
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowRight
            },
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(currentSkinShapes().capsuleCorner))
                .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.72f)),
        )
    }
}
