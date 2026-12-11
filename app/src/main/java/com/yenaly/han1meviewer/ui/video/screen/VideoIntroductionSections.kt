package com.yenaly.han1meviewer.ui.video.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeVideo
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyRow
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.occurrenceKeys
import com.yenaly.han1meviewer.ui.component.text.ExpandableRichText
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import com.yenaly.han1meviewer.ui.component.video.TagChipGroup
import com.yenaly.han1meviewer.ui.component.video.VideoCardItem
import com.yenaly.han1meviewer.ui.component.video.rememberCardResponsiveWidth
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import com.yenaly.han1meviewer.ui.theme.VideoNormalCardMinWidth
import com.yenaly.han1meviewer.ui.theme.VideoSimplifiedCardMinWidth
import com.yenaly.han1meviewer.util.text.DisplayTextLocalizer
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val previewSafeDateFormat = LocalDate.Formats.ISO

@Composable
internal fun ArtistSection(
    artist: HanimeVideo.Artist,
    onOpenArtist: () -> Unit,
    onToggleSubscribe: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onOpenArtist, onLongClick = null)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RetryableImage(
                model = artist.avatarUrl,
                contentDescription = artist.name,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape),
                placeholder = painterResource(R.drawable.h_chan_loading_small),
                error = painterResource(R.drawable.h_chan_load_failed_small),
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artist.name,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = artist.genre,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            artist.post?.let {
                if (artist.isSubscribed) {
                    Button(
                        onClick = onToggleSubscribe,
                        colors = ButtonDefaults.buttonColors(
                            color = MiuixTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        ),
                    ) {
                        Text(text = stringResource(R.string.subscribed))
                    }
                } else {
                    Button(
                        onClick = onToggleSubscribe,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text(text = stringResource(R.string.subscribe))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TitleSection(video: HanimeVideo, onCopyText: (String) -> Unit) {
    val primaryTitle = video.chineseTitle?.takeIf { it.isNotBlank() } ?: video.title
    val secondaryTitle = video.title.takeIf { it != primaryTitle }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SelectionContainer {
            Text(
                text = primaryTitle,
                style = MiuixTheme.textStyles.title1,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = { },
                )
            )
        }

        secondaryTitle?.let {
            SelectionContainer {
                Text(
                    text = it,
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = { },
                    )
                )
            }
        }
    }
}

@Composable
internal fun MetaSection(
    video: HanimeVideo,
    fromDownload: Boolean,
    onRateVideo: (Boolean) -> Unit,
) {
    // 下载页没有真实观看数（原先写死 "0721次" 假数据），整项跳过；
    // 上传时间缺失时连图标一起隐藏，避免只剩一个孤立时钟
    val viewsText = if (fromDownload) {
        null
    } else {
        DisplayTextLocalizer.localizeViews(video.views.toString())
    }
    val uploadTime = video.uploadTime?.format(previewSafeDateFormat).orEmpty()

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!fromDownload && video.ratingCount != null) {
            VideoRatingButtons(
                video = video,
                onRateVideo = onRateVideo,
            )
        }
        if (viewsText != null) {
            MetaInfoItem(
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.8f)
                    )
                },
                text = viewsText,
            )
        }

        if (uploadTime.isNotBlank()) {
            MetaInfoItem(
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.8f)
                    )
                },
                text = uploadTime,
            )
        }
    }
}

@Composable
private fun MetaInfoItem(
    icon: @Composable () -> Unit,
    text: String,
) {
    Row(
        // 精确 32dp 会在 fontScale ≥ 1.3 时把 body2 文字裁掉，改下限后随字号撑开
        modifier = Modifier.heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icon()
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun VideoRatingButtons(
    video: HanimeVideo,
    onRateVideo: (Boolean) -> Unit,
) {
    val likeContentColor by animateColorAsState(
        targetValue = if (video.isFav) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
        label = "LikeColor"
    )
    val likeContainerColor by animateColorAsState(
        targetValue = if (video.isFav) {
            MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
        },
        label = "LikeContainer"
    )

    val dislikeContentColor by animateColorAsState(
        targetValue = if (video.isUnlike) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceVariantSummary,
        label = "DislikeColor"
    )
    val dislikeContainerColor by animateColorAsState(
        targetValue = if (video.isUnlike) {
            MiuixTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        } else {
            MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
        },
        label = "DislikeContainer"
    )

    val dislikeLabel = stringResource(R.string.dislike)
    // 点赞/点踩整体抬到 48dp：点踩原先只有 34×32dp，低于无障碍触达下限。
    // 用 heightIn 下限而不是精确高度：fontScale ≥ 1.3 时精确约束会裁字
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp))
                .background(likeContainerColor)
                .combinedClickable(onClick = { onRateVideo(true) })
                .padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector =
                    if (video.isFav) Icons.Filled.ThumbUp
                    else Icons.Outlined.ThumbUp,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = likeContentColor,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "${video.likeRatio ?: 0}% (${video.ratingCount ?: 0})",
                style = MiuixTheme.textStyles.footnote1,
                color = likeContentColor,
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(48.dp)
                .background(MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.5f))
        )

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp))
                .background(dislikeContainerColor)
                .combinedClickable(onClick = { onRateVideo(false) })
                // 图标本身没有文案，整棵子树合并成一个按钮节点并播报「点踩」与当前是否已点踩
                .semantics(mergeDescendants = true) {
                    contentDescription = dislikeLabel
                    selected = video.isUnlike
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector =
                    if (video.isUnlike) Icons.Filled.ThumbDown
                    else Icons.Outlined.ThumbDown,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = dislikeContentColor
            )
        }
    }
}

@Composable
internal fun ExpandableIntroductionSection(
    introduction: String,
    onIntroductionLinkClick: (String) -> Unit,
) {
    if (introduction.isBlank()) return
    ExpandableRichText(
        text = introduction,
        onLinkClick = onIntroductionLinkClick,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ActionSection(
    isFav: Boolean,
    hasOriginalComic: Boolean,
    onQuickCheckIn: () -> Unit,
    onOpenOriginalComic: (() -> Unit)?,
    onToggleFavorite: () -> Unit,
    onManageMyList: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onCopyShareText: () -> Unit,
    onOpenWebPage: () -> Unit,
) {
    val longPressShareHint = stringResource(R.string.long_press_share_to_copy)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VideoActionButton(
                iconRes = R.drawable.ic_baseline_check_circle_24,
                label = stringResource(R.string.quick_checkin),
                onClick = onQuickCheckIn,
            )
            if (hasOriginalComic && onOpenOriginalComic != null) {
                VideoActionButton(
                    iconRes = R.drawable.ic_baseline_book,
                    label = stringResource(R.string.original_comic),
                    onClick = onOpenOriginalComic,
                )
            }
            VideoActionButton(
                iconRes = if (isFav) R.drawable.ic_baseline_favorite_24 else R.drawable.ic_baseline_favorite_border_24,
                label = if (isFav) stringResource(R.string.liked) else stringResource(R.string.add_to_fav),
                onClick = onToggleFavorite,
            )
            VideoActionButton(
                iconRes = R.drawable.baseline_format_list_bulleted_24,
                label = stringResource(R.string.add_to_playlist),
                onClick = onManageMyList,
            )
            VideoActionButton(
                iconRes = R.drawable.ic_baseline_download_24,
                label = stringResource(R.string.download),
                onClick = onDownload,
            )
            VideoActionButton(
                iconRes = R.drawable.ic_baseline_share_24,
                label = stringResource(R.string.share),
                onClick = onShare,
                onLongClickLabel = longPressShareHint,
                onLongClick = onCopyShareText,
            )
            VideoActionButton(
                iconRes = R.drawable.ic_baseline_language_24,
                label = stringResource(R.string.jump_to_webpage),
                onClick = onOpenWebPage,
            )
        }
        // 整排按钮里只有「分享」带长按动作；给 7 个都塞副标题会改高度、破坏对齐，
        // 因此只保留 1 个长按并用一行可见文案说明
        Text(
            text = longPressShareHint,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoActionButton(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .widthIn(min = 76.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun TagsSection(
    tags: List<String>,
    onTagClick: (String) -> Unit,
) {
    TagChipGroup(
        tags = tags,
        collapsible = true,
        collapsedMaxLines = 2,
        modifier = Modifier.fillMaxWidth(),
        onTagClick = onTagClick,
    )
}

@Composable
internal fun PlaylistSection(
    playlist: HanimeVideo.Playlist,
    initialIndex: Int?,
    onOpenVideo: (HanimeInfo) -> Unit,
    onShowAllPlaylist: (() -> Unit)?,
    onPlaylistScrollChange: (Int) -> Unit,
) {
    val (_, itemsToShow) = rememberCardResponsiveWidth()
    val videos = remember(playlist.video) { playlist.video.distinctBy(HanimeInfo::videoCode) }
    val playingIndex = videos.indexOfFirst { it.isPlaying }
    val visibleItemCount = itemsToShow.toInt().coerceAtLeast(1)
    val centeredInitialIndex = if (playingIndex >= 0) {
        val centerOffset = (itemsToShow / 2f).toInt()
        val maxStartIndex = (videos.size - visibleItemCount).coerceAtLeast(0)
        (playingIndex - centerOffset).coerceIn(0, maxStartIndex)
    } else {
        0
    }
    val resolvedInitialIndex = (initialIndex ?: centeredInitialIndex)
        .coerceIn(0, videos.lastIndex.coerceAtLeast(0))
    val listState = remember(videos, resolvedInitialIndex) {
        LazyListState(firstVisibleItemIndex = resolvedInitialIndex)
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect(onPlaylistScrollChange)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = stringResource(R.string.series_video),
            subtitle = playlist.playlistName,
            actionText = if (onShowAllPlaylist != null) stringResource(R.string.more) else null,
            onActionClick = onShowAllPlaylist,
        )
        val (cardWidth, _) = rememberCardResponsiveWidth()
        val playlistKeys = remember(videos) { videos.occurrenceKeys { it.videoCode } }
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(SpacingNormal),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            itemsIndexed(videos, key = { index, _ -> playlistKeys[index] }) { _, item ->
                VideoCardItem(
                    modifier = Modifier.width(cardWidth),
                    videoItem = item,
                    isHorizontalCard = item.itemType == HanimeInfo.NORMAL,
                    isPlaying = item.isPlaying,
                    onClickVideosItem = { onOpenVideo(item) },
                    onLongClickVideosItem = { _, _ -> },
                )
            }
        }
    }
}

@Composable
internal fun RelatedVideosSection(
    videos: List<HanimeInfo>,
    onOpenVideo: (HanimeInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isNormal = videos.firstOrNull()?.itemType == HanimeInfo.NORMAL
        val minCardWidth =
            if (isNormal) VideoNormalCardMinWidth else VideoSimplifiedCardMinWidth
        val spacing = SpacingNormal
        val columns = maxOf(2, ((maxWidth + spacing) / (minCardWidth + spacing)).toInt())
        val relatedVideoKeys = remember(videos) { videos.occurrenceKeys { "related-${it.videoCode}" } }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            enableItemAnimation = false,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            item(
                key = "related_header",
                span = { GridItemSpan(columns) },
            ) {
                SectionHeader(title = stringResource(R.string.related_video))
            }
            itemsIndexed(
                items = videos,
                key = { index, _ -> relatedVideoKeys[index] },
            ) { _, item ->
                VideoCardItem(
                    videoItem = item,
                    isHorizontalCard = item.itemType == HanimeInfo.NORMAL,
                    onClickVideosItem = { onOpenVideo(item) },
                    onLongClickVideosItem = { _, _ -> },
                )
            }
        }
    }
}

@Composable
internal fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.padding(start = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.title2,
                    color = MiuixTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                subtitle?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            if (!actionText.isNullOrBlank() && onActionClick != null) {
                TextButton(
                    text = actionText,
                    onClick = onActionClick,
                )
            }
        }
        HorizontalDivider()
    }
}
