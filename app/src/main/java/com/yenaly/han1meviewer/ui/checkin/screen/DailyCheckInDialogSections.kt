package com.yenaly.han1meviewer.ui.checkin.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.CheckInType
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.ui.checkin.model.SideDishCodec
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.component.video.SelectableTag
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * 新增打卡表单。
 *
 * @param watchHistory 最近观看记录
 * @param onNavigateToVideo 跳转到视频详情的回调
 * @param onAddRecord 提交打卡记录的回调 (time, type, sideDishes, feeling)
 * @param onDismiss 取消/关闭回调
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddCheckInForm(
    watchHistory: List<WatchHistoryEntity>,
    onNavigateToVideo: (String) -> Unit,
    onAddRecord: (String, String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedType by rememberSaveable { mutableStateOf(CheckInType.MASTURBATION) }
    val sideDishes = rememberSaveable(
        saver = listSaver<SnapshotStateList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() },
        )
    ) { mutableStateListOf() }
    var sideDishInput by rememberSaveable { mutableStateOf("") }
    var feeling by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = stringResource(R.string.dialog_type_label),
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CheckInType.entries.forEach { type ->
                SelectableTag(
                    text = stringResource(type.displayNameRes),
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.dialog_sidedish_label),
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp),
        )

        if (sideDishes.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                sideDishes.forEach { dish ->
                    val dishIdx = sideDishes.indexOf(dish)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SelectableTag(
                            text = SideDishCodec.titleOf(dish),
                            selected = true,
                            onClick = { sideDishes.removeAt(dishIdx) },
                        )
                        HanimeIconButton(
                            onClick = { sideDishes.removeAt(dishIdx) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.remove),
                                modifier = Modifier.size(16.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }

        if (sideDishes.size < 5) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val sideDishState = rememberSyncedTextFieldState(sideDishInput) { sideDishInput = it }
                TextField(
                    state = sideDishState,
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.dialog_sidedish_hint),
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                )
                Button(
                    onClick = {
                        val trimmed = sideDishInput.trim()
                        if (trimmed.isNotEmpty() && sideDishes.none { SideDishCodec.titleOf(it) == trimmed }) {
                            sideDishes.add(SideDishCodec.item(trimmed))
                            sideDishInput = ""
                        }
                    },
                    enabled = sideDishInput.trim().isNotEmpty() && sideDishes.size < 5,
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.add),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }

        if (watchHistory.isNotEmpty() && sideDishes.size < 5) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.dialog_recent_watched),
                style = MiuixTheme.textStyles.subtitle,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            watchHistory.forEach { watch ->
                WatchHistoryItem(
                    watch = watch,
                    onNavigateToVideo = { onNavigateToVideo(watch.videoCode) },
                    onClick = {
                        val dishStr = SideDishCodec.item(watch.title, watch.videoCode)
                        if (sideDishes.none { SideDishCodec.titleOf(it) == watch.title } && sideDishes.size < 5) {
                            sideDishes.add(dishStr)
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.dialog_feeling_label),
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        val feelingState = rememberSyncedTextFieldState(feeling) { feeling = it }
        TextField(
            state = feelingState,
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
            label = stringResource(R.string.dialog_feeling_hint),
            useLabelAsPlaceholder = true,
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 3),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                text = stringResource(R.string.dialog_cancel),
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    color = androidx.compose.ui.graphics.Color.Transparent,
                    textColor = MiuixTheme.colorScheme.primary,
                ),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val dishes = SideDishCodec.encode(sideDishes)
                    val now = LocalTime.now()
                    onAddRecord(
                        now.format(DateTimeFormatter.ofPattern("HH:mm")),
                        selectedType.storeName,
                        dishes,
                        feeling
                    )
                },
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(
                    text = stringResource(R.string.dialog_confirm),
                    style = MiuixTheme.textStyles.button,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * 已有打卡记录项。展示单条打卡的类型、时间、配菜视频、感想等。
 *
 * @param index 序号
 * @param record 打卡记录实体
 * @param coverUrlMap 视频 code -> 封面 URL 的映射
 * @param onNavigateToVideo 跳转到视频详情的回调
 * @param onDelete 删除此记录的回调
 */
@Composable
internal fun ExistingRecordItem(
    index: Int,
    record: CheckInRecordEntity,
    coverUrlMap: Map<String, String>,
    onNavigateToVideo: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val sideDishItems = remember(record.sideDishes) {
        SideDishCodec.decode(record.sideDishes).map { item ->
            SideDishCodec.titleOf(item) to SideDishCodec.videoCodeOf(item)
        }
    }
    val coverItems = sideDishItems.filter { (_, code) -> code.isNotBlank() && coverUrlMap[code] != null }
    val customItems = sideDishItems.filter { (_, code) -> code.isBlank() || coverUrlMap[code] == null }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        cornerRadius = 12.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MiuixTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(24.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$index",
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MiuixTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = stringResource(CheckInType.fromDisplayName(record.type).displayNameRes),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    if (record.time.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MiuixTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = record.time,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                HanimeIconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.delete),
                        modifier = Modifier.size(16.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
                    )
                }
            }

            if (coverItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    coverItems.forEach { (title, code) ->
                        val coverUrl = coverUrlMap.getValue(code)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 140.dp)
                        ) {
                            Card(
                                cornerRadius = 8.dp,
                                insideMargin = PaddingValues(0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 90.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onNavigateToVideo(code) },
                            ) {
                                AsyncImage(
                                    model = coverUrl,
                                    contentDescription = title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = title,
                                style = MiuixTheme.textStyles.footnote2,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            if (customItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    customItems.forEach { (title, code) ->
                        val hasVideoCode = code.isNotBlank()
                        Text(
                            text = title,
                            style = MiuixTheme.textStyles.footnote1,
                            color = if (hasVideoCode) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                            modifier = if (hasVideoCode) {
                                Modifier.clickable(role = Role.Button) {
                                    onNavigateToVideo(code)
                                }
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }

            if (record.feeling.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = record.feeling,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}

/**
 * 播放历史条目，在打卡弹窗中用作"配菜"快速选择。
 *
 * @param watch 播放历史实体
 * @param onNavigateToVideo 跳转到视频详情的回调
 * @param onClick 点击添加到配菜的回调
 */
@Composable
internal fun WatchHistoryItem(
    watch: WatchHistoryEntity,
    onNavigateToVideo: () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = watch.coverUrl,
                contentDescription = watch.title,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(role = Role.Button, onClick = onNavigateToVideo),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = onClick)
            ) {
                Text(
                    text = watch.title,
                    style = MiuixTheme.textStyles.footnote1,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.dialog_add_sidedish),
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onClick)
                    .heightIn(min = 48.dp)
                    .wrapContentHeight(Alignment.CenterVertically),
            )
        }
    }
}

@Preview
@Composable
private fun PreviewWatchHistoryItem() {
    WatchHistoryItem(
        watch = WatchHistoryEntity(
            coverUrl = "",
            title = "Sample video",
            releaseDate = 0,
            watchDate = 0,
            videoCode = "abc123",
        ),
        onNavigateToVideo = {},
        onClick = {},
    )
}
