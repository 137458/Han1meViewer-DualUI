package com.yenaly.han1meviewer.ui.video.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.component.content.LoadingContent
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.dialog.PermissionSettingsDialog
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.list.lazy.occurrenceKeys
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeVideoIntroduction
import com.yenaly.han1meviewer.ui.component.video.LocalVideoGridAvailableWidth
import com.yenaly.han1meviewer.ui.component.video.VideoCardItem
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import com.yenaly.han1meviewer.ui.theme.VideoNormalCardMinWidth
import com.yenaly.han1meviewer.ui.theme.VideoSimplifiedCardMinWidth
import kotlinx.coroutines.flow.distinctUntilChanged

data class DownloadPromptState(
    val newQuality: String,
    val oldQuality: String? = null,
)

/** 简介区的弹层互斥，用一个 sealed 状态代替一组布尔 */
private sealed interface IntroDialog {
    data object PlaylistSheet : IntroDialog
    data object QuickCheckIn : IntroDialog
    data object MyList : IntroDialog
    data object DownloadQuality : IntroDialog
    data object PermissionSettings : IntroDialog
}

@Composable
fun VideoIntroductionScreen(
    video: HanimeVideo?,
    state: PageState<HanimeVideo>,
    fromDownload: Boolean,
    hideRelatedInIntro: Boolean,
    shareText: String,
    playlistInitialIndex: Int?,
    introFirstVisibleItemIndex: Int,
    introFirstVisibleItemScrollOffset: Int,
    downloadPrompt: DownloadPromptState?,
    onRetry: () -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
    onOpenArtist: (HanimeVideo.Artist) -> Unit,
    onNavigateToSearch: (String) -> Unit,
    onToggleSubscribe: (HanimeVideo.Artist) -> Unit,
    onToggleFavorite: () -> Unit,
    onRateVideo: (Boolean) -> Unit,
    onManageMyList: (List<String>, List<Boolean>) -> Unit,
    onQuickCheckIn: (CheckInRecordEntity) -> Unit,
    onPrepareDownload: (String) -> Unit,
    onDismissDownloadPrompt: () -> Unit,
    /**
     * @param autoGroupName 自动分组的目标分组名，null 表示不自动分组
     */
    onConfirmDownloadPrompt: (autoGroupName: String?) -> Unit,
    onRequestOpenOfficialDownloadPage: () -> Unit,
    onRequestOpenDownloadPermissionSettings: () -> Unit,
    onShare: () -> Unit,
    onCopyShareText: () -> Unit,
    onOpenWebPage: () -> Unit,
    onOpenOriginalComic: (() -> Unit)?,
    onCopyText: (String) -> Unit,
    onShowAllPlaylist: (() -> Unit)?,
    onPlaylistScrollChange: (Int) -> Unit,
    onIntroductionScrollChange: (Int, Int) -> Unit,
    onIntroductionLinkClick: (String) -> Unit,
    downloadGroups: List<DownloadGroupEntity> = emptyList(),
    /**
     * 同系列已使用的分组 id，作为自动分组的推荐项
     */
    recommendedGroupId: Int? = null,
) {
    val maxScreenWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = maxScreenWidth)
    ) {
        val currentVideo = video ?: (state as? PageState.Success)?.info
        val loadingHint = rememberRandomLoadingHint()
        when {
            currentVideo != null -> VideoIntroductionContent(
                video = currentVideo,
                fromDownload = fromDownload,
                hideRelatedInIntro = hideRelatedInIntro,
                shareText = shareText,
                playlistInitialIndex = playlistInitialIndex,
                introFirstVisibleItemIndex = introFirstVisibleItemIndex,
                introFirstVisibleItemScrollOffset = introFirstVisibleItemScrollOffset,
                downloadPrompt = downloadPrompt,
                onOpenVideo = onOpenVideo,
                onOpenArtist = onOpenArtist,
                onNavigateToSearch = onNavigateToSearch,
                onToggleSubscribe = onToggleSubscribe,
                onToggleFavorite = onToggleFavorite,
                onRateVideo = onRateVideo,
                onManageMyList = onManageMyList,
                onQuickCheckIn = onQuickCheckIn,
                onPrepareDownload = onPrepareDownload,
                onDismissDownloadPrompt = onDismissDownloadPrompt,
                onConfirmDownloadPrompt = onConfirmDownloadPrompt,
                onRequestOpenOfficialDownloadPage = onRequestOpenOfficialDownloadPage,
                onRequestOpenDownloadPermissionSettings = onRequestOpenDownloadPermissionSettings,
                onShare = onShare,
                onCopyShareText = onCopyShareText,
                onOpenWebPage = onOpenWebPage,
                onOpenOriginalComic = onOpenOriginalComic,
                onCopyText = onCopyText,
                onShowAllPlaylist = onShowAllPlaylist,
                onPlaylistScrollChange = onPlaylistScrollChange,
                onIntroductionScrollChange = onIntroductionScrollChange,
                onIntroductionLinkClick = onIntroductionLinkClick,
                downloadGroups = downloadGroups,
                recommendedGroupId = recommendedGroupId,
            )

            state is PageState.Error -> ErrorContent(
                title = stringResource(R.string.load_failed_retry),
                message = state.throwable.message,
                onRetry = onRetry,
                modifier = Modifier.align(Alignment.Center),
            )

            state is PageState.Empty -> EmptyContent(
                hint = stringResource(R.string.video_might_not_exist),
            )

            else -> LoadingContent(
                modifier = Modifier.align(Alignment.Center),
                message = loadingHint,
            )
        }
    }
}

@Composable
private fun VideoIntroductionContent(
    video: HanimeVideo,
    fromDownload: Boolean,
    hideRelatedInIntro: Boolean,
    shareText: String,
    playlistInitialIndex: Int?,
    introFirstVisibleItemIndex: Int,
    introFirstVisibleItemScrollOffset: Int,
    downloadPrompt: DownloadPromptState?,
    onOpenVideo: (HanimeInfo) -> Unit,
    onOpenArtist: (HanimeVideo.Artist) -> Unit,
    onNavigateToSearch: (String) -> Unit,
    onToggleSubscribe: (HanimeVideo.Artist) -> Unit,
    onToggleFavorite: () -> Unit,
    onRateVideo: (Boolean) -> Unit,
    onManageMyList: (List<String>, List<Boolean>) -> Unit,
    onQuickCheckIn: (CheckInRecordEntity) -> Unit,
    onPrepareDownload: (String) -> Unit,
    onDismissDownloadPrompt: () -> Unit,
    onConfirmDownloadPrompt: (autoGroupName: String?) -> Unit,
    onRequestOpenOfficialDownloadPage: () -> Unit,
    onRequestOpenDownloadPermissionSettings: () -> Unit,
    onShare: () -> Unit,
    onCopyShareText: () -> Unit,
    onOpenWebPage: () -> Unit,
    onOpenOriginalComic: (() -> Unit)?,
    onCopyText: (String) -> Unit,
    onShowAllPlaylist: (() -> Unit)?,
    onPlaylistScrollChange: (Int) -> Unit,
    onIntroductionScrollChange: (Int, Int) -> Unit,
    onIntroductionLinkClick: (String) -> Unit,
    downloadGroups: List<DownloadGroupEntity>,
    recommendedGroupId: Int?,
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = introFirstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = introFirstVisibleItemScrollOffset,
    )
    // 简介区的弹层互斥，用一个 sealed 状态代替一组布尔
    var dialog by remember { mutableStateOf<IntroDialog?>(null) }

    if (dialog == IntroDialog.DownloadQuality) {
        DownloadQualityDialog(
            videoUrls = video.videoUrls,
            onDismiss = { dialog = null },
            onOpenOfficial = {
                dialog = null
                onRequestOpenOfficialDownloadPage()
            },
            onSelectQuality = { quality ->
                dialog = null
                onPrepareDownload(quality)
            },
        )
    }

    if (downloadPrompt != null) {
        DownloadConfirmDialog(
            video = video,
            prompt = downloadPrompt,
            groups = downloadGroups,
            recommendedGroupId = recommendedGroupId,
            onDismiss = onDismissDownloadPrompt,
            onConfirm = onConfirmDownloadPrompt,
            onOpenOfficial = {
                onDismissDownloadPrompt()
                onRequestOpenOfficialDownloadPage()
            },
        )
    }

    PermissionSettingsDialog(
        visible = dialog == IntroDialog.PermissionSettings,
        onDismiss = { dialog = null },
        onConfirm = {
            dialog = null
            onRequestOpenDownloadPermissionSettings()
        },
    )

    if (dialog == IntroDialog.PlaylistSheet && video.playlist != null) {
        PlaylistBottomSheet(
            playlist = video.playlist,
            onDismiss = { dialog = null },
            onOpenVideo = {
                dialog = null
                onOpenVideo(it)
            },
        )
    }

    if (dialog == IntroDialog.QuickCheckIn) {
        QuickCheckInDialog(
            video = video,
            onDismiss = { dialog = null },
            onConfirm = {
                onQuickCheckIn(it)
                dialog = null
            },
        )
    }

    if (dialog == IntroDialog.MyList && video.myList != null) {
        MyListDialog(
            myList = video.myList,
            onDismiss = { dialog = null },
            onConfirm = { selectedStates ->
                onManageMyList(video.myList.titleArray.toList(), selectedStates)
                dialog = null
            },
        )
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            onIntroductionScrollChange(index, offset)
        }
    }

    val showRelatedInIntro = !fromDownload && !hideRelatedInIntro && video.relatedHanimes.isNotEmpty()
    val relatedColumns = if (showRelatedInIntro) {
        val availableWidthDp = LocalVideoGridAvailableWidth.current
            ?: with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
        val isNormal = video.relatedHanimes.firstOrNull()?.itemType == HanimeInfo.NORMAL
        val minCardWidth =
            if (isNormal) VideoNormalCardMinWidth else VideoSimplifiedCardMinWidth
        maxOf(
            2,
            ((availableWidthDp - SpacingMedium * 2 + SpacingNormal) / (minCardWidth + SpacingNormal)).toInt(),
        )
    } else {
        2
    }
    val relatedRows = remember(showRelatedInIntro, video.relatedHanimes, relatedColumns) {
        if (showRelatedInIntro) video.relatedHanimes.chunked(relatedColumns) else emptyList()
    }
    val relatedRowKeys = remember(relatedRows) {
        relatedRows.occurrenceKeys { row ->
            "related-row-${row.joinToString(",") { it.videoCode }}"
        }
    }

    LazyColumn(
        state = listState,
        enableItemAnimation = false,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = SpacingMedium,
            top = SpacingMedium,
            end = SpacingMedium,
            // 系统导航栏留白由主壳 Scaffold 统一提供，这里不再叠加。
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(SpacingMedium),
    ) {
        video.artist?.let { artist ->
            item(key = "artist") {
                ArtistSection(
                    artist = artist,
                    onOpenArtist = { onOpenArtist(artist) },
                    onToggleSubscribe = { onToggleSubscribe(artist) },
                )
            }
        }

        item(key = "title") {
            TitleSection(video = video, onCopyText = onCopyText)
        }

        item(key = "meta") {
            MetaSection(
                video = video,
                fromDownload = fromDownload,
                onRateVideo = onRateVideo,
            )
        }

        item(key = "intro") {
            ExpandableIntroductionSection(
                introduction = video.introduction.orEmpty(),
                onIntroductionLinkClick = onIntroductionLinkClick,
            )
        }

        if (!fromDownload) {
            item(key = "actions") {
                ActionSection(
                    isFav = video.isFav,
                    hasOriginalComic = !video.originalComic.isNullOrBlank(),
                    onQuickCheckIn = { dialog = IntroDialog.QuickCheckIn },
                    onOpenOriginalComic = onOpenOriginalComic,
                    onToggleFavorite = onToggleFavorite,
                    onManageMyList = { dialog = IntroDialog.MyList },
                    onDownload = { dialog = IntroDialog.DownloadQuality },
                    onShare = onShare,
                    onCopyShareText = onCopyShareText,
                    onOpenWebPage = onOpenWebPage,
                )
            }
        }

        if (video.tags.isNotEmpty()) {
            item(key = "tags") {
                TagsSection(
                    tags = video.tags,
                    onTagClick = onNavigateToSearch,
                )
            }
        }

        if (!fromDownload && video.playlist != null && video.playlist.video.isNotEmpty()) {
            item(key = "playlist") {
                PlaylistSection(
                    playlist = video.playlist,
                    initialIndex = playlistInitialIndex,
                    onOpenVideo = onOpenVideo,
                    onShowAllPlaylist = if (onShowAllPlaylist != null) {
                        { dialog = IntroDialog.PlaylistSheet }
                    } else {
                        null
                    },
                    onPlaylistScrollChange = onPlaylistScrollChange,
                )
            }
        }

        if (relatedRows.isNotEmpty()) {
            item(key = "related_header") {
                SectionHeader(title = stringResource(R.string.related_video))
            }
            itemsIndexed(
                items = relatedRows,
                key = { index, _ -> relatedRowKeys[index] },
            ) { _, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SpacingNormal),
                ) {
                    row.forEach { item ->
                        Box(modifier = Modifier.weight(1f)) {
                            VideoCardItem(
                                videoItem = item,
                                isHorizontalCard = item.itemType == HanimeInfo.NORMAL,
                                onClickVideosItem = { onOpenVideo(item) },
                                onLongClickVideosItem = { _, _ -> },
                            )
                        }
                    }
                    repeat(relatedColumns - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900, device = "id:pixel_tablet")
@Composable
private fun VideoIntroductionScreenPreview() {
    ComponentPreview {
        VideoIntroductionScreen(
            video = fakeVideoIntroduction,
            state = PageState.Success(fakeVideoIntroduction),
            fromDownload = false,
            hideRelatedInIntro = false,
            shareText = "share text",
            playlistInitialIndex = 1,
            downloadPrompt = null,
            onRetry = {},
            onOpenVideo = {},
            onOpenArtist = {},
            onNavigateToSearch = {},
            onToggleSubscribe = {},
            onToggleFavorite = {},
            onRateVideo = {},
            onManageMyList = { _, _ -> },
            onQuickCheckIn = {},
            onPrepareDownload = {},
            onDismissDownloadPrompt = {},
            onConfirmDownloadPrompt = {},
            onRequestOpenOfficialDownloadPage = {},
            onRequestOpenDownloadPermissionSettings = {},
            onShare = {},
            onCopyShareText = {},
            onOpenWebPage = {},
            onOpenOriginalComic = {},
            onCopyText = {},
            onShowAllPlaylist = {},
            onPlaylistScrollChange = {},
            introFirstVisibleItemIndex = 0,
            introFirstVisibleItemScrollOffset = 0,
            onIntroductionScrollChange = { _, _ -> },
            onIntroductionLinkClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun VideoIntroductionScreenLoadingPreview() {
    ComponentPreview {
        VideoIntroductionScreen(
            video = null,
            state = PageState.Loading,
            fromDownload = false,
            hideRelatedInIntro = false,
            shareText = "",
            playlistInitialIndex = 0,
            downloadPrompt = null,
            onRetry = {},
            onOpenVideo = {},
            onOpenArtist = {},
            onNavigateToSearch = {},
            onToggleSubscribe = {},
            onToggleFavorite = {},
            onRateVideo = {},
            onManageMyList = { _, _ -> },
            onQuickCheckIn = {},
            onPrepareDownload = {},
            onDismissDownloadPrompt = {},
            onConfirmDownloadPrompt = {},
            onRequestOpenOfficialDownloadPage = {},
            onRequestOpenDownloadPermissionSettings = {},
            onShare = {},
            onCopyShareText = {},
            onOpenWebPage = {},
            onOpenOriginalComic = null,
            onCopyText = {},
            onShowAllPlaylist = null,
            onPlaylistScrollChange = {},
            introFirstVisibleItemIndex = 0,
            introFirstVisibleItemScrollOffset = 0,
            onIntroductionScrollChange = { _, _ -> },
            onIntroductionLinkClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun VideoIntroductionScreenErrorPreview() {
    ComponentPreview {
        VideoIntroductionScreen(
            video = null,
            state = PageState.Error(Throwable("network error")),
            fromDownload = false,
            hideRelatedInIntro = false,
            shareText = "",
            playlistInitialIndex = 0,
            downloadPrompt = null,
            onRetry = {},
            onOpenVideo = {},
            onOpenArtist = {},
            onNavigateToSearch = {},
            onToggleSubscribe = {},
            onToggleFavorite = {},
            onRateVideo = {},
            onManageMyList = { _, _ -> },
            onQuickCheckIn = {},
            onPrepareDownload = {},
            onDismissDownloadPrompt = {},
            onConfirmDownloadPrompt = {},
            onRequestOpenOfficialDownloadPage = {},
            onRequestOpenDownloadPermissionSettings = {},
            onShare = {},
            onCopyShareText = {},
            onOpenWebPage = {},
            onOpenOriginalComic = null,
            onCopyText = {},
            onShowAllPlaylist = null,
            onPlaylistScrollChange = {},
            introFirstVisibleItemIndex = 0,
            introFirstVisibleItemScrollOffset = 0,
            onIntroductionScrollChange = { _, _ -> },
            onIntroductionLinkClick = {},
        )
    }
}
