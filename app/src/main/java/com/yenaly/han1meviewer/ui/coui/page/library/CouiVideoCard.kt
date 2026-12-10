// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.VideoItemType
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiMediaThumbShape
import com.yenaly.han1meviewer.ui.skin.HanimeImageOverlay
import com.yenaly.han1meviewer.util.text.DisplayTextLocalizer

/** 视频卡片圆角：与 COUI 页面卡片同一组几何（卡体 20dp 三阶圆角收缩到卡内缩略图 14dp）。 */
private val CouiVideoCardShape = CouiShape(CouiDimens.Space20, 3f)

/**
 * COUI 视频卡片：封面 + 标题 + 作者，点击进详情，长按触发列表的删除入口。
 *
 * 封面继续用项目统一的 [RetryableImage]（失败自动换 query 重试一次），
 * 版式与配色走 COUI：卡底 [CouiTheme.colorScheme.card]，标题用 ItemTitle，
 * 次要用 ItemSummary，按压反馈用 couiButtonFeedback。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CouiVideoCard(
    video: VideoItemType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val scheme = CouiTheme.colorScheme
    Column(
        modifier = modifier
            .clip(CouiVideoCardShape)
            .background(scheme.card)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(CouiDimens.Space8),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space6),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(CouiMediaThumbShape),
        ) {
            RetryableImage(
                model = video.coverUrl,
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize(),
                placeholder = painterResource(R.drawable.h_chan_loading),
                error = painterResource(R.drawable.h_chan_load_failed),
                contentScale = ContentScale.Crop,
            )
            // 封面底部的观看数 / 时长条：半透明渐变保证浅色封面上也读得清。
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, HanimeImageOverlay.Scrim),
                        ),
                    )
                    .padding(horizontal = CouiDimens.Space6, vertical = CouiDimens.Space3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                video.views?.let {
                    Text(
                        text = DisplayTextLocalizer.localizeViews(it),
                        kind = CouiTextKind.ItemSummary,
                        color = HanimeImageOverlay.Content,
                        maxLines = 1,
                    )
                }
                Box(Modifier.weight(1f))
                video.duration?.let {
                    Text(
                        text = it,
                        kind = CouiTextKind.ItemSummary,
                        color = HanimeImageOverlay.Content,
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            modifier = Modifier.padding(horizontal = CouiDimens.Space2),
            text = video.title,
            kind = CouiTextKind.ItemTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val artist = video.currentArtist
        if (!artist.isNullOrBlank()) {
            Text(
                modifier = Modifier.padding(horizontal = CouiDimens.Space2),
                text = artist,
                kind = CouiTextKind.ItemSummary,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
