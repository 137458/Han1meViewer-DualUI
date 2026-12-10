package com.yenaly.han1meviewer.ui.component.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.VideoItemType
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeVideosItem
import com.yenaly.han1meviewer.ui.skin.HanimeImageOverlay
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.HanimeCardMetrics
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import com.yenaly.han1meviewer.util.text.DisplayTextLocalizer
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * 标准视频卡片项组件。
 *
 * 展示视频封面、标题等信息，支持水平和垂直两种布局，支持点击和长按交互。
 * 自适应宽度，由外部布局控制。
 *
 * 载体为 Miuix [Card]（HyperOS 卡片形态与按压反馈）；卡片内的排版沿用 Material 3
 * Typography（行高与字号参与布局，换文本载体就会改变时长标签等元素的位置语义），
 * 取色统一走 [MiuixTheme] 色板以跟随新载体。
 *
 * @param videoItem 视频数据
 * @param isHorizontalCard 是否为水平卡片布局，默认为 true
 * @param onClickVideosItem 点击回调，参数为视频 ID
 * @param onLongClickVideosItem 长按回调，参数为视频 ID 和视频标题
 */
@Composable
fun VideoCardItem(
    modifier: Modifier = Modifier,
    videoItem: VideoItemType,
    isHorizontalCard: Boolean = true,
    isWatched: Boolean = false,
    isPlaying: Boolean = false,
    onClickVideosItem: (String) -> Unit,
    onLongClickVideosItem: (String, String) -> Unit,
) {
    val textFontSize = dimensionResource(id = R.dimen.video_view_and_time_and_duration).value.sp
    val iconSize = dimensionResource(id = R.dimen.view_view_and_time_icon_size)
    val shapes = currentSkinShapes()
    val imageAspectRatio = if (isHorizontalCard) 16f / 9f else 3f / 4f
    // 列表滚动时卡片会反复进出组合，文案本地化与渐变画刷只随数据/配色变化，避免每次重组重建。
    val viewsText = remember(videoItem.views) {
        videoItem.views?.let { DisplayTextLocalizer.localizeViews(it) }
    }
    val relativeTime = remember(videoItem.uploadTime) {
        videoItem.uploadTime
            ?.takeIf { it.isNotEmpty() }
            ?.let { DisplayTextLocalizer.localizeRelativeTime(it) }
    }
    val surfaceVariant = MiuixTheme.colorScheme.surfaceVariant
    val scrimBrush = remember(surfaceVariant) {
        Brush.verticalGradient(colors = listOf(Color.Transparent, surfaceVariant))
    }
    // Miuix Card 没有 enabled 参数：不可点击态由「不传 onClick/onLongPress」表达，
    // 与原 combinedClickable(enabled = !isPlaying) 的语义一致。
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = shapes.controlCorner,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = if (isPlaying) null else ({ onClickVideosItem(videoItem.videoCode) }),
        onLongPress = if (isPlaying) null else ({
            onLongClickVideosItem(videoItem.videoCode, videoItem.title)
        }),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(imageAspectRatio),
            ) {
                RetryableImage(
                    model = videoItem.coverUrl,
                    // 封面纯装饰：标题在卡片下方已渲染为文本，卡片合并语义后同一标题会被读两遍
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    placeholder = painterResource(R.drawable.h_chan_loading),
                    error = painterResource(R.drawable.h_chan_load_failed),
                    contentScale = ContentScale.Crop,
                )

                if (isWatched) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .background(
                                color = HanimeImageOverlay.CardScrim,
                                shape = RoundedCornerShape(shapes.extraSmallCorner)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.played),
                            color = HanimeImageOverlay.Content,
                            fontSize = HanimeCardMetrics.OverlayLabel.fontSize,
                            lineHeight = HanimeCardMetrics.OverlayLabel.lineHeight,
                            letterSpacing = HanimeCardMetrics.OverlayLabel.letterSpacing,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // 底部半透明遮罩（播放量和时长）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            scrimBrush,
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    viewsText?.let {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_baseline_play_circle_outline_24),
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(iconSize),
                        )
                        Text(
                            modifier = Modifier.padding(horizontal = 2.dp),
                            text = it,
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = textFontSize,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))
                    videoItem.duration?.let {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_baseline_access_time_24),
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(iconSize),
                        )
                        Text(
                            modifier = Modifier.padding(horizontal = 2.dp),
                            text = it,
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = textFontSize,
                        )
                    }
                }
                if (isPlaying) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(HanimeImageOverlay.PlayingScrim),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .background(
                                    color = MiuixTheme.colorScheme.primary.copy(alpha = PLAYING_PILL_ALPHA),
                                    shape = RoundedCornerShape(shapes.pillCorner)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_baseline_play_circle_outline_24),
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.now_playing),
                                color = MiuixTheme.colorScheme.onPrimary,
                                fontSize = HanimeTypeScale.LabelMedium.fontSize,
                                lineHeight = HanimeTypeScale.LabelMedium.lineHeight,
                                letterSpacing = HanimeTypeScale.LabelMedium.letterSpacing,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Text(
                text = videoItem.title,
                maxLines = 2,
                minLines = 2,
                fontSize = HanimeTypeScale.LabelLarge.fontSize,
                lineHeight = HanimeTypeScale.LabelLarge.lineHeight,
                letterSpacing = HanimeTypeScale.LabelLarge.letterSpacing,
                fontWeight = FontWeight.Medium,
                overflow = TextOverflow.Ellipsis,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )
            Text(
                text = videoItem.currentArtist ?: stringResource(R.string.unknown_artist),
                maxLines = 1,
                fontSize = HanimeTypeScale.LabelSmall.fontSize,
                lineHeight = HanimeTypeScale.LabelSmall.lineHeight,
                letterSpacing = HanimeTypeScale.LabelSmall.letterSpacing,
                fontWeight = FontWeight.Medium,
                overflow = TextOverflow.Ellipsis,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .fillMaxWidth(),
            ) {
                videoItem.reviews?.takeIf { it.isNotEmpty() }?.let { reviewsText ->
                    Icon(
                        painter = painterResource(id = R.drawable.ic_baseline_thumb_up_alt_24),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(iconSize),
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = reviewsText,
                        fontSize = HanimeCardMetrics.MetaRow.fontSize,
                        lineHeight = HanimeCardMetrics.MetaRow.lineHeight,
                        letterSpacing = HanimeCardMetrics.MetaRow.letterSpacing,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (relativeTime != null) {
                    Text(
                        text = relativeTime,
                        fontSize = HanimeCardMetrics.MetaRow.fontSize,
                        lineHeight = HanimeCardMetrics.MetaRow.lineHeight,
                        letterSpacing = HanimeCardMetrics.MetaRow.letterSpacing,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** 正在播放药丸的强调色透明度：压住封面又保证白字对比度。 */
private const val PLAYING_PILL_ALPHA = 0.85f

@Preview(showBackground = true)
@Composable
private fun VideoCardItemPreview() {
    ComponentPreview {
        VideoCardItem(
            videoItem = fakeVideosItem,
            onClickVideosItem = {},
            onLongClickVideosItem = { _, _ -> },
            isWatched = true,
            isPlaying = true
        )
    }
}
