package com.yenaly.han1meviewer.ui.download.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.constant.LOCAL_DATE_TIME_FORMAT
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.download.VideoWithCategories
import com.yenaly.han1meviewer.logic.model.DownloadHeaderNode
import com.yenaly.han1meviewer.logic.model.DownloadItemNode
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeDownloadedNodes
import com.yenaly.han1meviewer.util.file.formatFileSizeV2
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * 已下载视频分组头部卡片。
 *
 * @param header 分组节点
 * @param onToggle 展开/折叠回调
 * @param onRename 重命名回调
 */
@Composable
fun DownloadGroupHeader(
    header: DownloadHeaderNode,
    onToggle: () -> Unit,
    onRename: () -> Unit,
) {
    // 同时提供显式编辑按钮与长按重命名入口，并保留读屏动作说明
    val renameHint = stringResource(R.string.long_press_to_rename_group)
    Card(
        cornerRadius = CardDefaults.CornerRadius,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onToggle,
                    onLongClickLabel = renameHint,
                    onLongClick = onRename,
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HanimeIconButton(
                onClick = onToggle,
                modifier = Modifier.size(48.dp),
                backgroundColor = MiuixTheme.colorScheme.primary,
            ) {
                Icon(
                    painter = painterResource(
                        if (header.isExpanded) R.drawable.ic_baseline_fold_24
                        else R.drawable.ic_baseline_list_24
                    ),
                    contentDescription = stringResource(
                        if (header.isExpanded) R.string.collapse else R.string.expand
                    ),
                    tint = MiuixTheme.colorScheme.onPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = header.groupKey,
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.video_count, header.originalVideos.size),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            HanimeIconButton(
                onClick = onRename,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_edit_24),
                    contentDescription = renameHint,
                    modifier = Modifier.size(20.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Surface(
                onClick = onToggle,
                shape = RoundedCornerShape(currentSkinShapes().capsuleCorner),
                color = MiuixTheme.colorScheme.secondaryContainer,
                contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text = if (header.isExpanded) stringResource(R.string.collapse)
                    else stringResource(R.string.expand),
                    style = MiuixTheme.textStyles.footnote1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/**
 * 已下载视频卡片。
 *
 * @param item 视频及分组信息
 * @param onOpenVideo 打开视频详情
 * @param onLocalPlayback 本地播放
 * @param onExternalPlayback 外部播放器
 * @param onDeleteVideo 删除视频
 * @param onMoveGroup 移动到其他分组
 * @param isMultiSelect 是否多选模式
 * @param isSelected 是否已选中
 * @param onToggleSelect 切换选中状态
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalTime::class)
@Composable
fun DownloadedVideoCard(
    item: VideoWithCategories,
    onOpenVideo: () -> Unit,
    onLocalPlayback: () -> Unit,
    onExternalPlayback: () -> Unit,
    onDeleteVideo: () -> Unit,
    onMoveGroup: () -> Unit,
    isMultiSelect: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: (() -> Unit)? = null,
) {
    val addedTime = if (!LocalInspectionMode.current) {
        remember(item.video.addDate) {
            Instant.fromEpochMilliseconds(item.video.addDate)
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .format(LOCAL_DATE_TIME_FORMAT)
        }
    } else {
        "2024-01-01 12:00"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMultiSelect) Modifier.combinedClickable(
                    onClick = { onToggleSelect?.invoke() },
                    onLongClick = {},
                ) else Modifier.combinedClickable(
                    onClick = onOpenVideo,
                    onLongClick = onMoveGroup,
                )
            ),
        cornerRadius = CardDefaults.CornerRadius,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(5.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box {
                    AsyncImage(
                        model = item.video.coverUri ?: item.video.coverUrl,
                        contentDescription = item.video.title,
                        placeholder = painterResource(R.drawable.h_chan_loading),
                        error = painterResource(R.drawable.h_chan_load_failed),
                        modifier = Modifier
                            .width(150.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    if (isMultiSelect) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp),
                            shape = RoundedCornerShape(currentSkinShapes().smallCorner),
                            color = if (isSelected)
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.9f)
                            else
                                MiuixTheme.colorScheme.surface.copy(alpha = 0.6f),
                        ) {
                            Checkbox(
                                state = if (isSelected) ToggleableState.On else ToggleableState.Off,
                                onClick = { onToggleSelect?.invoke() },
                                modifier = Modifier.size(48.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.video.title,
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = addedTime,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onOpenVideo,
                            shape = RoundedCornerShape(currentSkinShapes().capsuleCorner),
                            color = MiuixTheme.colorScheme.tertiaryContainer,
                            contentColor = MiuixTheme.colorScheme.onTertiaryContainer,
                        ) {
                            Text(
                                text = item.video.videoCode,
                                style = MiuixTheme.textStyles.footnote1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = item.video.quality,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        VerticalDivider(
                            modifier = Modifier.height(14.dp),
                            thickness = 2.dp,
                            color = MiuixTheme.colorScheme.outline,
                        )
                        Text(
                            text = item.video.length.formatFileSizeV2(),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Button(
                    onClick = onDeleteVideo,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = Color.Transparent,
                        disabledColor = Color.Transparent,
                        contentColor = MiuixTheme.colorScheme.primary,
                        disabledContentColor = MiuixTheme.colorScheme.disabledOnPrimary,
                    ),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_delete_24),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.delete))
                }

                Button(
                    onClick = onExternalPlayback,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = Color.Transparent,
                        disabledColor = Color.Transparent,
                        contentColor = MiuixTheme.colorScheme.primary,
                        disabledContentColor = MiuixTheme.colorScheme.disabledOnPrimary,
                    ),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ext_link),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.ext_player))
                }

                Button(
                    onClick = onLocalPlayback,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = Color.Transparent,
                        disabledColor = Color.Transparent,
                        contentColor = MiuixTheme.colorScheme.primary,
                        disabledContentColor = MiuixTheme.colorScheme.disabledOnPrimary,
                    ),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_play_arrow_24),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.local_playback))
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun PreviewDownloadGroupHeader() {
    val header = (fakeDownloadedNodes.first() as? DownloadHeaderNode)
        ?: return
    ComponentPreview {
        DownloadGroupHeader(
            header = header,
            onToggle = {},
            onRename = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun PreviewDownloadedVideoCard() {
    val node = fakeDownloadedNodes
        .filterIsInstance<DownloadItemNode>()
        .firstOrNull()?.data
        ?: return
    ComponentPreview {
        DownloadedVideoCard(
            item = node,
            onOpenVideo = {},
            onLocalPlayback = {},
            onExternalPlayback = {},
            onDeleteVideo = {},
            onMoveGroup = {},
            isMultiSelect = true,
            isSelected = true
        )
    }
}
