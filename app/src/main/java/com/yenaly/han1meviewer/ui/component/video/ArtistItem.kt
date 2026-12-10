package com.yenaly.han1meviewer.ui.component.video

import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.SubscriptionItem
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeArtists
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


/**
 * 艺术家条目组件
 *
 * 圆形头像 + 单行名字，没有卡片/胶囊载体：这里只把取色换成 [MiuixTheme] 色板，
 * 点击/长按仍由 combinedClickable 处理（圆形头像上不需要卡片的矩形按压反馈）。
 *
 * @param artist 艺术家订阅信息，包含名称和头像地址
 * @param onClickArtist 点击回调，参数为艺术家名称
 * @param onLongClickArtist 长按回调，参数为艺术家名称
 * @param modifier 应用于根 [Column] 布局的修饰符，默认 [Modifier]
 *
 * @see SubscriptionItem
 * @see RetryableImage
 */
@Composable
fun ArtistItem(
    artist: SubscriptionItem,
    onClickArtist: (String) -> Unit,
    onLongClickArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(72.dp)
            .combinedClickable(
                onClick = { onClickArtist(artist.artistName) },
                onLongClick = { onLongClickArtist(artist.artistName) },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetryableImage(
            model = artist.avatar,
            // 头像纯装饰：名字在下方已渲染为文本，整项合并语义后重复描述会被读两遍
            contentDescription = null,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(4.dp, MiuixTheme.colorScheme.primaryContainer, CircleShape),
            placeholder = painterResource(R.drawable.h_chan_loading_small),
            error = painterResource(R.drawable.h_chan_load_failed_small),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = artist.artistName,
            fontSize = HanimeTypeScale.LabelSmall.fontSize,
            lineHeight = HanimeTypeScale.LabelSmall.lineHeight,
            letterSpacing = HanimeTypeScale.LabelSmall.letterSpacing,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ArtistItemPreview() {
    ComponentPreview {
        ArtistItem(
            artist = fakeArtists.first(),
            onClickArtist = {},
            onLongClickArtist = {},
        )
    }
}
