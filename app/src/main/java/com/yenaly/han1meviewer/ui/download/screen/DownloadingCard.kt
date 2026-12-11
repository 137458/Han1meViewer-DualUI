package com.yenaly.han1meviewer.ui.download.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.util.file.formatFileSizeV2
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 下载中任务卡片。
 *
 * @param item 下载实体
 * @param onPause 暂停回调
 * @param onResume 恢复回调
 * @param onDelete 删除回调
 * @param modifier 修饰符
 */
@Composable
fun DownloadingItemCard(
    item: HanimeDownloadEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 卡片本身不是按钮：空的 onClick 会让整张卡带上 Role.Button 语义，
    // 读屏播报「按钮」而双击毫无反应（T-g-01）。只保留长按删除这个隐藏快捷方式，
    // 真正的删除入口是卡片右侧的按钮。
    val currentOnDelete by rememberUpdatedState(onDelete)
    // 长按删除是隐藏快捷方式，pointerInput 不带任何无障碍语义，这里补一个读屏可触发的长按动作
    val deleteLongPressLabel = stringResource(R.string.delete)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { currentOnDelete() })
            }
            .semantics {
                onLongClick(label = deleteLongPressLabel) {
                    currentOnDelete()
                    true
                }
            },
        cornerRadius = CardDefaults.CornerRadius,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = item.coverUri ?: item.coverUrl,
                    contentDescription = item.title,
                    placeholder = painterResource(R.drawable.h_chan_loading),
                    error = painterResource(R.drawable.h_chan_load_failed),
                    modifier = Modifier
                        .width(136.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(currentSkinShapes().controlCorner)),
                    contentScale = ContentScale.Crop,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MiuixTheme.textStyles.subtitle,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.quality,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .background(
                                    MiuixTheme.colorScheme.secondaryContainer,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            if (item.state == DownloadState.Downloading) {
                                CircularProgressIndicator(size = 12.dp, strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    painter = painterResource(downloadStateIcon(item.state)),
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MiuixTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = downloadStateText(item.state, item.progress),
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            R.string.download_progress_size,
                            item.downloadedLength.formatFileSizeV2(),
                            item.length.formatFileSizeV2(),
                        ),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HanimeIconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cancel_download),
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.outline
                        )
                    }

                    when (item.state) {
                        DownloadState.Downloading -> {
                            HanimeIconButton(
                                onClick = onPause,
                                modifier = Modifier.size(48.dp),
                                backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_baseline_pause_24),
                                    contentDescription = stringResource(R.string.pause_all),
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }

                        DownloadState.Paused,
                        DownloadState.Queued,
                        DownloadState.Unknown -> {
                            HanimeIconButton(
                                onClick = onResume,
                                modifier = Modifier.size(48.dp),
                                backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = stringResource(R.string.continues),
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }

                        DownloadState.Failed -> {
                            HanimeIconButton(
                                onClick = onResume,
                                modifier = Modifier.size(48.dp),
                                backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.retry),
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }

                        DownloadState.Finished -> Unit
                    }
                }
            }

            val animatedProgress by animateFloatAsState(
                targetValue = item.progress / 100f,
                animationSpec = tween(durationMillis = 300),
            )
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 200)
@Composable
private fun PreviewDownloadingItemCard() {
    ComponentPreview {
        DownloadingItemCard(
            item = HanimeDownloadEntity(
                coverUrl = fakeHomePageVideos.first().coverUrl,
                coverUri = null,
                title = fakeHomePageVideos.first().title,
                addDate = System.currentTimeMillis(),
                videoCode = fakeHomePageVideos.first().videoCode,
                videoUri = "sample.mp4",
                quality = "720P",
                videoUrl = "https://example.com/sample.mp4",
                length = 100L * 1024 * 1024,
                downloadedLength = 45L * 1024 * 1024,
                state = DownloadState.Downloading,
                id = 1,
            ),
            onPause = {},
            onResume = {},
            onDelete = {},
        )
    }
}
