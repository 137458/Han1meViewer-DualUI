package com.yenaly.han1meviewer.ui.home.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.ui.component.video.VideoCardItem
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyRow
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.ui.component.video.rememberCardResponsiveWidth
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 显示横向滚动的视频分类行。
 *
 * @param title 分类标题。
 * @param videos 当前分类下的视频列表。
 * @param onMoreClick 点击更多按钮时调用。
 * @param onVideoClick 点击视频卡片时调用，参数为视频编号。
 * @param onVideoLongClick 长按视频卡片时调用，参数为视频编号和标题。
 * @param modifier 应用于分类行根布局的修饰符。
 */
@Composable
fun CategoryRow(
    title: String,
    videos: List<HanimeInfo>,
    onMoreClick: () -> Unit,
    onVideoClick: (String) -> Unit,
    onVideoLongClick: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = title,
                fontSize = HanimeTypeScale.TitleMedium.fontSize,
                lineHeight = HanimeTypeScale.TitleMedium.lineHeight,
                letterSpacing = HanimeTypeScale.TitleMedium.letterSpacing,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.more),
                fontSize = HanimeTypeScale.LabelMedium.fontSize,
                lineHeight = HanimeTypeScale.LabelMedium.lineHeight,
                letterSpacing = HanimeTypeScale.LabelMedium.letterSpacing,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(currentSkinShapes().cardCorner))
                    .clickable { onMoreClick() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        val uniqueVideos = remember(videos) { videos.distinctBy { it.videoCode } }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            // 卡片宽度按分类行自身宽度计算：宽屏有导航轨 / 分栏时行宽小于窗口宽度，
            // 按窗口宽度反算会让最后一张卡片被右侧裁掉。
            val (cardWidth, _) = rememberCardResponsiveWidth(availableWidth = maxWidth)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpacingNormal),
                contentPadding = PaddingValues(horizontal = SpacingMedium)
            ) {
                items(uniqueVideos, key = { it.videoCode }) { video ->
                    VideoCardItem(
                        modifier = Modifier.width(cardWidth),
                        videoItem = video,
                        isHorizontalCard = true,
                        onClickVideosItem = onVideoClick,
                        onLongClickVideosItem = onVideoLongClick
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "视频分类行", showSystemUi = false)
@Composable
private fun CategoryRowPreview() {
    ComponentPreview {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MiuixTheme.colorScheme.surface)
        ) {
            CategoryRow(
                title = "最新裏番",
                videos = fakeHomePageVideos,
                onMoreClick = {},
                onVideoClick = {},
                onVideoLongClick = { _, _ -> }
            )
        }
    }
}
