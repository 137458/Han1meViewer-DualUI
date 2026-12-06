package com.yenaly.han1meviewer.ui.playlist.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.Playlists
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakePlaylists
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 播放列表项组件。
 *
 * 以卡片形式展示播放列表封面、标题和视频数量，支持点击交互。
 *
 * @param playlist 播放列表数据
 * @param modifier 修饰符；宽度跟随网格单元格，高度由调用方指定
 * @param onClick 点击回调，为 null 时不可点击
 */
@Composable
fun PlaylistItem(
    playlist: Playlists.Playlist,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Card(
        modifier = modifier
            .clickable(enabled = onClick != null) { onClick?.invoke() },
        cornerRadius = 12.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        Column {
            Box(modifier = Modifier.height(100.dp)) {
                RetryableImage(
                    model = playlist.coverUrl ?: "",
                    contentDescription = playlist.title,
                    placeholder = painterResource(R.drawable.h_chan_loading),
                    error = painterResource(R.drawable.h_chan_load_failed),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(
                            Color.Black.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(topStart = 8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.video_count, playlist.total),
                        style = MiuixTheme.textStyles.footnote1.copy(color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = playlist.title,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlaylistItemPreview() {
    ComponentPreview {
        PlaylistItem(
            playlist = fakePlaylists.first(),
            modifier = Modifier.width(180.dp).height(140.dp),
        )
    }
}
