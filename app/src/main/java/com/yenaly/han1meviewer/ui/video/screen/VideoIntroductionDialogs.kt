package com.yenaly.han1meviewer.ui.video.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.CheckInType
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputField
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.settings.PawSwitch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun QuickCheckInDialog(
    video: HanimeVideo,
    onDismiss: () -> Unit,
    onConfirm: (CheckInRecordEntity) -> Unit,
) {
    TextInputDialog(
        visible = true,
        title = video.title,
        fields = listOf(
            TextInputField(
                placeholder = stringResource(R.string.dialog_feeling_hint),
                minLines = 3,
                maxChars = 200,
            ),
        ),
        confirmText = stringResource(R.string.dialog_confirm),
        dismissText = stringResource(R.string.dialog_cancel),
        onDismiss = onDismiss,
        onConfirm = { values ->
            val time = LocalTime.now()
                .format(DateTimeFormatter.ofPattern("HH:mm"))
            val sep = "\u001E"
            val record = CheckInRecordEntity(
                date = java.time.LocalDate.now().toString(),
                time = time,
                type = CheckInType.MASTURBATION.storeName,
                sideDishes = "${video.title}$sep${video.playlist?.video?.firstOrNull { it.isPlaying }?.videoCode ?: ""}".removeSuffix(
                    sep
                ),
                feeling = values.firstOrNull().orEmpty(),
            )
            onConfirm(record)
        },
    )
}

@Composable
internal fun MyListDialog(
    myList: HanimeVideo.MyList,
    onDismiss: () -> Unit,
    onConfirm: (List<Boolean>) -> Unit,
) {
    var selectedStates by remember(myList.myListInfo) {
        mutableStateOf(myList.myListInfo.map { it.isSelected })
    }

    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.add_to_playlist),
        message = null,
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.back),
        onConfirm = { onConfirm(selectedStates) },
        onDismiss = { onDismiss() },
        cancelable = true,
        content = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(
                    items = myList.myListInfo,
                    key = { _, info -> info.code },
                ) { index, info ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = selectedStates[index],
                                onValueChange = { checked ->
                                    selectedStates =
                                        selectedStates.toMutableList().also { it[index] = checked }
                                },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Checkbox(
                            state = if (selectedStates[index]) ToggleableState.On else ToggleableState.Off,
                            onClick = null,
                        )
                        Text(info.title)
                    }
                }
            }
        },
    )
}

@Composable
internal fun PlaylistBottomSheet(
    playlist: HanimeVideo.Playlist,
    onDismiss: () -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
) {
    // 服务器合集数据偶发包含重复 videoCode 条目（首页 CategoryRow 已遭遇过同类问题），
    // 本列表以 videoCode 为 LazyColumn key，重复条目会抛
    // IllegalArgumentException: Key "xxx" was already used，先按 videoCode 去重。
    val uniquePlaylistVideos = remember(playlist) {
        dedupePlaylistVideos(playlist.video)
    }
    val playingIndex = remember(uniquePlaylistVideos) {
        uniquePlaylistVideos.indexOfFirst { it.isPlaying }.coerceAtLeast(0)
    }
    var autoPlayNext by remember { mutableStateOf(Preferences.autoPlayNext) }

    WindowBottomSheet(
        show = true,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.series_video),
                            style = MiuixTheme.textStyles.title4,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            // 条数与列表同源：用去重后的数量，否则服务端返回重复
                            // videoCode 时标题写 ( 12 ) 而实际只渲染 11 条
                            text = stringResource(
                                R.string.blank_brackets,
                                uniquePlaylistVideos.size,
                            ),
                            style = MiuixTheme.textStyles.title4,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }

                    playlist.playlistName?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.auto_play_next),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    PawSwitch(
                        checked = autoPlayNext,
                        onCheckedChange = { checked ->
                            autoPlayNext = checked
                            AppDataStore.settings.set { it.copy(player = it.player.copy(autoPlayNext = checked)) }
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val listState = remember(playlist, playingIndex) {
                LazyListState(firstVisibleItemIndex = playingIndex)
            }
            LaunchedEffect(playingIndex) {
                listState.scrollToItem(playingIndex)
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(uniquePlaylistVideos, key = { it.videoCode }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .background(
                                if (item.isPlaying) {
                                    MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MiuixTheme.colorScheme.surface
                                }
                            )
                            .combinedClickable(
                                enabled = !item.isPlaying,
                                onClick = { onOpenVideo(item) },
                                onLongClick = null,
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncImage(
                            model = item.coverUrl,
                            contentDescription = item.title,
                            modifier = Modifier
                                .width(100.dp)
                                .height(66.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MiuixTheme.textStyles.title4,
                                color = if (item.isPlaying) {
                                    MiuixTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MiuixTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.currentArtist.orEmpty(),
                                style = MiuixTheme.textStyles.footnote1,
                                color = if (item.isPlaying) {
                                    MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                } else {
                                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.duration.orEmpty(),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = if (item.isPlaying) {
                                        MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.views.orEmpty(),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = if (item.isPlaying) {
                                        MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.uploadTime.orEmpty(),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = if (item.isPlaying) {
                                        MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (item.isPlaying) {
                            Text(
                                text = stringResource(R.string.now_playing),
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 合集列表按 videoCode 去重，保留首次出现顺序。
 *
 * 列表渲染的 key 与标题条数都取自同一份结果，避免服务端返回重复条目时
 * 「标题写 ( 12 )、实际只渲染 11 条」。
 */
internal fun dedupePlaylistVideos(videos: List<HanimeInfo>): List<HanimeInfo> =
    videos.distinctBy { it.videoCode }
