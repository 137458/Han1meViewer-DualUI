package com.yenaly.han1meviewer.ui.library.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WatchHistoryCard(
    history: WatchHistoryEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val fixTimestamp = { ts: Long -> if (ts < 9999999999L) ts * 1000 else ts }
    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val watchDate =
        remember(history.watchDate) { dateFormatter.format(Date(fixTimestamp(history.watchDate))) }
    val releaseDate =
        remember(history.releaseDate) { dateFormatter.format(Date(fixTimestamp(history.releaseDate))) }
    val progressMinutes = remember(history.progress) { history.progress / 60_000 }
    val shapes = currentSkinShapes()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        cornerRadius = shapes.cardCorner,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MiuixTheme.colorScheme.surfaceVariant)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(shapes.smallCorner))
            ) {
                RetryableImage(
                    model = history.coverUrl,
                    contentDescription = history.title,
                    modifier = Modifier.fillMaxSize(),
                    placeholder = painterResource(R.drawable.h_chan_loading),
                    error = painterResource(R.drawable.h_chan_load_failed),
                    contentScale = ContentScale.Crop,
                )
                if (progressMinutes > 0) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(topEnd = shapes.extraSmallCorner),
                        modifier = Modifier.align(Alignment.BottomStart)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.watch_history_minutes_short,
                                progressMinutes
                            ),
                            fontSize = HanimeTypeScale.LabelSmall.fontSize,
                            lineHeight = HanimeTypeScale.LabelSmall.lineHeight,
                            letterSpacing = HanimeTypeScale.LabelSmall.letterSpacing,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = history.title,
                        fontSize = HanimeTypeScale.LabelLarge.fontSize,
                        lineHeight = HanimeTypeScale.LabelLarge.lineHeight,
                        letterSpacing = HanimeTypeScale.LabelLarge.letterSpacing,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    HanimeIconButton(
                        onClick = onLongClick,
                        modifier = Modifier.size(25.dp),
                        backgroundColor = MiuixTheme.colorScheme.primary,
                        minWidth = 25.dp,
                        minHeight = 25.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.delete_history),
                            tint = MiuixTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                WatchHistoryMeta(
                    iconRes = R.drawable.ic_baseline_access_time_24,
                    label = stringResource(R.string.watch_history_watched_at, watchDate),
                )
                WatchHistoryMeta(
                    iconRes = R.drawable.ic_baseline_play_circle_outline_24,
                    label = stringResource(R.string.watch_history_released_at, releaseDate),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onClick,
                        modifier = Modifier.height(28.dp),
                        cornerRadius = 14.dp,
                        minWidth = 0.dp,
                        minHeight = 28.dp,
                        colors = ButtonDefaults.buttonColors(
                            color = MiuixTheme.colorScheme.primaryContainer, // 改用 primary 强化引导
                            contentColor = MiuixTheme.colorScheme.onPrimaryContainer,
                        ),
                        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_history_24),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.watch_history_resume_watch),
                            fontSize = HanimeTypeScale.LabelMedium.fontSize,
                            lineHeight = HanimeTypeScale.LabelMedium.lineHeight,
                            letterSpacing = HanimeTypeScale.LabelMedium.letterSpacing,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchHistoryMeta(
    iconRes: Int,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            fontSize = HanimeTypeScale.BodyMedium.fontSize,
            lineHeight = HanimeTypeScale.BodyMedium.lineHeight,
            letterSpacing = HanimeTypeScale.BodyMedium.letterSpacing,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
