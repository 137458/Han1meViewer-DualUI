package com.yenaly.han1meviewer.ui.video.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeResolution
import com.yenaly.han1meviewer.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.model.ResolutionLinkMap
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputField
import com.yenaly.han1meviewer.ui.component.dialog.TripleButtonDialog
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.settings.PawSwitch
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.util.text.toSimplified
import com.yenaly.han1meviewer.util.text.toTraditional
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet

/**
 * 分组名下拉搜索最多展示的结果数量与其高度上限。
 */
private const val MAX_GROUP_SUGGESTIONS = 8
private val GroupSuggestionMenuMaxHeight = 180.dp

/**
 * 分组名输入框最多显示的行数，超出后输入框内可滚动。
 */
private const val GROUP_NAME_MAX_LINES = 3

/**
 * 下载确认对话框内容区的最大高度占屏幕高度的比例。
 */
private const val DIALOG_CONTENT_HEIGHT_RATIO = 0.6f

@Composable
internal fun DownloadQualityDialog(
    videoUrls: ResolutionLinkMap,
    onDismiss: () -> Unit,
    onOpenOfficial: () -> Unit,
    onSelectQuality: (String) -> Unit,
) {
    val qualities = videoUrls.keys.toList()
    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.download),
        message = null,
        confirmText = null,
        dismissText = stringResource(R.string.cancel),
        onConfirm = {  },
        onDismiss = { onDismiss() },
        cancelable = true,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                qualities.forEach { quality ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = false,
                                onClick = {
                                    if (quality == HanimeResolution.RES_UNKNOWN) {
                                        onOpenOfficial()
                                    } else {
                                        onSelectQuality(quality)
                                    }
                                },
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(quality)
                        if (quality == HanimeResolution.RES_UNKNOWN) {
                            Text(
                                text = stringResource(R.string.go_to_official),
                                color = MiuixTheme.colorScheme.primary,
                                style = MiuixTheme.textStyles.footnote1,
                            )
                        }
                    }
                }
            }
        },
    )
}

/**
 * 按「快速繁简转换」的选择把文本转为繁体或简体。
 */
private fun String.toChineseScript(traditional: Boolean): String {
    return if (traditional) toTraditional() else toSimplified()
}

/**
 * 自动分组的默认分组名。
 *
 * 影片标题与详情页主标题（[TitleSection]）一致，没有中文标题时退回原名；
 * 系列名称没有时同样退回影片标题。最后按 [traditional] 快速转换繁简。
 *
 * @param nameFromSeriesName 组名是否来自系列名称
 */
private fun HanimeVideo.suggestedGroupName(
    nameFromSeriesName: Boolean,
    traditional: Boolean,
): String {
    val videoTitle = chineseTitle?.takeIf { it.isNotBlank() } ?: title
    val seriesName = playlist?.playlistName?.takeIf { it.isNotBlank() }
    val baseName = if (nameFromSeriesName) seriesName ?: videoTitle else videoTitle
    return baseName.toChineseScript(traditional)
}

/**
 * 分组名的模糊匹配：忽略大小写，并把繁简、日文汉字归一化后再比对；
 * 输入为空时列出全部分组，方便直接挑选。
 */
private fun DownloadGroupEntity.matchesGroupQuery(query: String): Boolean {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return true
    if (name.contains(trimmed, ignoreCase = true)) return true
    return name.toSimplified().contains(trimmed.toSimplified(), ignoreCase = true)
}

@Composable
internal fun DownloadConfirmDialog(
    video: HanimeVideo,
    prompt: DownloadPromptState,
    groups: List<DownloadGroupEntity>,
    recommendedGroupId: Int?,
    onDismiss: () -> Unit,
    onConfirm: (autoGroupName: String?) -> Unit,
    onOpenOfficial: () -> Unit,
) {
    var autoGroup by remember { mutableStateOf(Preferences.downloadAutoGroup) }
    var nameFromSeriesName by remember {
        mutableStateOf(Preferences.downloadGroupNameFromSeriesName)
    }
    var nameTraditional by remember { mutableStateOf(Preferences.downloadGroupNameTraditional) }
    var groupName by remember {
        mutableStateOf(video.suggestedGroupName(nameFromSeriesName, nameTraditional))
    }
    var groupNameExpanded by remember { mutableStateOf(false) }
    // 用户手动改过名称后，切换下方的组名来源/繁简转换或推荐分组都不再覆盖它
    var groupNameEdited by remember { mutableStateOf(false) }

    val recommendedGroup = remember(groups, recommendedGroupId) {
        groups.firstOrNull { it.id == recommendedGroupId }
    }
    // 同系列已有分组时推荐该分组，优先于按组名来源生成的名字
    LaunchedEffect(recommendedGroup) {
        if (recommendedGroup != null && !groupNameEdited) {
            groupName = recommendedGroup.name
        }
    }

    fun regenerateGroupName() {
        if (!groupNameEdited) {
            groupName = video.suggestedGroupName(nameFromSeriesName, nameTraditional)
        }
    }

    fun onNameSourceChange(fromSeriesName: Boolean) {
        nameFromSeriesName = fromSeriesName
        AppDataStore.settings.set { it.copy(download = it.download.copy(groupNameFromSeriesName = fromSeriesName)) }
        regenerateGroupName()
    }

    fun onScriptConversionChange(toTraditional: Boolean) {
        nameTraditional = toTraditional
        AppDataStore.settings.set { it.copy(download = it.download.copy(groupNameTraditional = toTraditional)) }
        regenerateGroupName()
    }

    val selectableGroups = remember(groups) {
        groups.filter { it.id != DownloadGroupEntity.DEFAULT_GROUP_ID }
    }
    val groupSuggestions = remember(groupName, selectableGroups) {
        selectableGroups.filter { it.matchesGroupQuery(groupName) }
            .take(MAX_GROUP_SUGGESTIONS)
    }

    val trimmedGroupName = groupName.trim()
    val existingGroup = groups.firstOrNull { it.name == trimmedGroupName }
    val suggestionsExpanded = groupNameExpanded && groupSuggestions.isNotEmpty()

    TripleButtonDialog(
        visible = true,
        title = stringResource(
            if (prompt.oldQuality != null) R.string.sure_to_redownload else R.string.sure_to_download
        ),
        positiveText = stringResource(R.string.sure),
        negativeText = stringResource(R.string.no),
        neutralText = stringResource(R.string.go_to_official),
        onPositive = {
            val target = trimmedGroupName.takeIf { autoGroup && it.isNotEmpty() }
            onConfirm(target)
        },
        onNegative = onDismiss,
        onNeutral = onOpenOfficial,
        onDismiss = onDismiss,
        positiveEnabled = !autoGroup || trimmedGroupName.isNotEmpty(),
        content = {
            BoxWithConstraints {
                Column(
                    modifier = Modifier
                        .heightIn(max = maxHeight * DIALOG_CONTENT_HEIGHT_RATIO)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(stringResource(R.string.download_video_detail_below))
                    prompt.oldQuality?.let {
                        Text(stringResource(R.string.check_video_exists_in_download, it))
                    }
                    Text(stringResource(R.string.name_with_colon) + video.title)
                    Text(
                        stringResource(R.string.quality_with_colon) + if (
                            prompt.oldQuality != null && prompt.oldQuality != prompt.newQuality
                        ) {
                            "${prompt.oldQuality} → ${prompt.newQuality}"
                        } else {
                            prompt.newQuality
                        }
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(stringResource(R.string.download_auto_group))
                            when {
                                !autoGroup -> Text(
                                    text = stringResource(R.string.download_auto_group_summary),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
    
                                existingGroup != null -> DownloadGroupTargetHint(
                                    icon = Icons.Outlined.FolderOpen,
                                    text = stringResource(
                                        R.string.download_auto_group_reuse,
                                        existingGroup.name,
                                    ),
                                    color = MiuixTheme.colorScheme.primary,
                                )
    
                                else -> DownloadGroupTargetHint(
                                    icon = Icons.Outlined.CreateNewFolder,
                                    text = stringResource(
                                        R.string.download_auto_group_create,
                                        trimmedGroupName,
                                    ),
                                    color = MiuixTheme.colorScheme.secondaryVariant,
                                )
                            }
                        }
                        PawSwitch(
                            checked = autoGroup,
                            onCheckedChange = { checked ->
                                autoGroup = checked
                                AppDataStore.settings.set { it.copy(download = it.download.copy(autoGroup = checked)) }
                            },
                        )
                    }
                    if (autoGroup) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val groupNameState = rememberSyncedTextFieldState(groupName) { value ->
                                groupName = value.replace("\n", "")
                                groupNameEdited = true
                                groupNameExpanded = true
                            }
                            TextField(
                                state = groupNameState,
                                label = stringResource(R.string.group_name),
                                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = GROUP_NAME_MAX_LINES),
                                trailingIcon = {
                                    if (groupName.isNotEmpty()) {
                                        HanimeIconButton(
                                            onClick = {
                                                // 清空即回到「按上方选项自动命名」的状态
                                                groupName = ""
                                                groupNameEdited = false
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Clear,
                                                contentDescription = stringResource(R.string.close),
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            // Miuix 没有锚定输入框的展开菜单，推荐分组改为输入框下方的候选行
                            if (suggestionsExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = GroupSuggestionMenuMaxHeight)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    groupSuggestions.forEach { group ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    groupName = group.name
                                                    groupNameEdited = true
                                                    groupNameExpanded = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = group.name,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        DownloadGroupOptionRow(
                            label = stringResource(R.string.download_group_title_from),
                            options = listOf(
                                stringResource(R.string.download_group_title_from_video_title) to false,
                                stringResource(R.string.download_group_title_from_series_name) to true,
                            ),
                            selected = nameFromSeriesName,
                            onSelect = ::onNameSourceChange,
                        )
                        DownloadGroupOptionRow(
                            label = stringResource(R.string.download_group_name_quick_tc_sc_conversion),
                            options = listOf(
                                stringResource(R.string.download_group_script_simplified) to false,
                                stringResource(R.string.download_group_script_traditional) to true,
                            ),
                            selected = nameTraditional,
                            onSelect = ::onScriptConversionChange,
                        )
                    }
                    Text(
                        text = stringResource(R.string.after_download_tips),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        },
    )
}

/**
 * 分组名最终去向的提示行，复用已有分组与新建分组用图标和颜色区分。
 */
@Composable
private fun DownloadGroupTargetHint(
    icon: ImageVector,
    text: String,
    color: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = color,
        )
    }
}

/**
 * 分组名的选择行，如「组名来自：影片标题 / 系列名称」。
 */
@Composable
private fun <T> DownloadGroupOptionRow(
    label: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (text, value) ->
                val isSelected = selected == value
                Button(
                    onClick = { onSelect(value) },
                    colors = if (isSelected) {
                        ButtonDefaults.buttonColorsPrimary()
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                ) {
                    Text(text)
                }
            }
        }
    }
}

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
        playlist.video.distinctBy { it.videoCode }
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
                            text = stringResource(R.string.blank_brackets, playlist.video.size),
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
