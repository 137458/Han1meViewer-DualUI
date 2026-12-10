package com.yenaly.han1meviewer.ui.video.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.model.HanimeResolution
import com.yenaly.han1meviewer.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.model.ResolutionLinkMap
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.TripleButtonDialog
import com.yenaly.han1meviewer.ui.component.settings.PawSwitch
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.coui.page.video.CouiDownloadConfirmDialog
import com.yenaly.han1meviewer.ui.coui.page.video.CouiDownloadQualityDialog
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import com.yenaly.han1meviewer.util.text.toSimplified
import com.yenaly.han1meviewer.util.text.toTraditional
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 分组名下拉搜索最多展示的结果数量与其高度上限。
 */
private const val MAX_GROUP_SUGGESTIONS = 8
internal val GroupSuggestionMenuMaxHeight = 180.dp

/**
 * 分组名输入框最多显示的行数，超出后输入框内可滚动。
 */
internal const val GROUP_NAME_MAX_LINES = 3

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

    // 皮肤分派：只换弹窗外观，画质列表与回调不变
    if (LocalUiSkin.current == UiSkin.COLOROS) {
        CouiDownloadQualityDialog(
            qualities = qualities,
            onDismiss = onDismiss,
            onOpenOfficial = onOpenOfficial,
            onSelectQuality = onSelectQuality,
        )
        return
    }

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

/**
 * 下载确认弹窗的表单状态。
 *
 * 「是否自动分组 / 组名 / 组名来源 / 繁简转换」的读写集中在这里。两套皮肤只换渲染：
 * HyperOS 走本文件下方的 Miuix 分支，ColorOS 走 ui/coui 的 COUI 分支，
 * 偏好写入与组名推导不重复实现。
 */
@Stable
internal class DownloadConfirmForm(val video: HanimeVideo) {

    /**
     * 已有分组与推荐分组 id：由调用方每次组合刷新（分组可能晚于弹窗到达），
     * 只在派生计算中读取。不作为重建表单的键——重建会清空用户已输入的组名。
     */
    var groups: List<DownloadGroupEntity> = emptyList()
    var recommendedGroupId: Int? = null

    var autoGroup by mutableStateOf(Preferences.downloadAutoGroup)
    var nameFromSeriesName by mutableStateOf(Preferences.downloadGroupNameFromSeriesName)
    var nameTraditional by mutableStateOf(Preferences.downloadGroupNameTraditional)
    var groupName by mutableStateOf(video.suggestedGroupName(nameFromSeriesName, nameTraditional))

    /** 用户手动改过名称后，切换组名来源 / 繁简转换 / 推荐分组都不再覆盖它。 */
    var groupNameEdited by mutableStateOf(false)
        private set

    /** 候选组名是否展开：输入后展开，选中候选后收起。 */
    var suggestionsExpanded by mutableStateOf(false)
        private set

    private val recommendedGroup: DownloadGroupEntity?
        get() = groups.firstOrNull { it.id == recommendedGroupId }

    /** 可挑选的分组（排除默认分组）。 */
    val selectableGroups: List<DownloadGroupEntity>
        get() = groups.filter { it.id != DownloadGroupEntity.DEFAULT_GROUP_ID }

    /** 按当前输入过滤后的候选分组。 */
    val suggestions: List<DownloadGroupEntity>
        get() = selectableGroups.filter { it.matchesGroupQuery(groupName) }
            .take(MAX_GROUP_SUGGESTIONS)

    /** 候选行是否可见。 */
    val hasSuggestions: Boolean
        get() = suggestionsExpanded && suggestions.isNotEmpty()

    val trimmedGroupName: String
        get() = groupName.trim()

    /** 与输入同名的已有分组（决定「复用」还是「新建」提示）。 */
    val existingGroup: DownloadGroupEntity?
        get() = groups.firstOrNull { it.name == trimmedGroupName }

    /** 确认按钮是否可用：不自动分组，或组名非空。 */
    val canConfirm: Boolean
        get() = !autoGroup || trimmedGroupName.isNotEmpty()

    /** 提交给业务层的目标分组名，null 表示不自动分组。 */
    fun targetGroupName(): String? = trimmedGroupName.takeIf { autoGroup && it.isNotEmpty() }

    /** 首次组合时应用推荐分组（用户没手动改过名字才生效）。 */
    fun applyRecommendedGroup() {
        val group = recommendedGroup
        if (group != null && !groupNameEdited) groupName = group.name
    }

    fun onGroupNameChange(value: String) {
        groupName = value.replace("\n", "")
        groupNameEdited = true
        suggestionsExpanded = true
    }

    /** 清空组名：回到「按上方选项自动命名」的状态。 */
    fun clearGroupName() {
        groupName = ""
        groupNameEdited = false
    }

    fun selectSuggestion(group: DownloadGroupEntity) {
        groupName = group.name
        groupNameEdited = true
        suggestionsExpanded = false
    }

    fun onAutoGroupChange(checked: Boolean) {
        autoGroup = checked
        AppDataStore.settings.set { it.copy(download = it.download.copy(autoGroup = checked)) }
    }

    fun onNameSourceChange(fromSeriesName: Boolean) {
        nameFromSeriesName = fromSeriesName
        AppDataStore.settings.set {
            it.copy(download = it.download.copy(groupNameFromSeriesName = fromSeriesName))
        }
        regenerateGroupName()
    }

    fun onScriptConversionChange(toTraditional: Boolean) {
        nameTraditional = toTraditional
        AppDataStore.settings.set {
            it.copy(download = it.download.copy(groupNameTraditional = toTraditional))
        }
        regenerateGroupName()
    }

    private fun regenerateGroupName() {
        if (!groupNameEdited) {
            groupName = video.suggestedGroupName(nameFromSeriesName, nameTraditional)
        }
    }
}

/**
 * 取下载确认表单，并同步分组列表与推荐分组。
 *
 * 表单只按 [video] 重建：弹窗存续期间分组列表刷新不应清空用户已输入的组名。
 */
@Composable
internal fun rememberDownloadConfirmForm(
    video: HanimeVideo,
    groups: List<DownloadGroupEntity>,
    recommendedGroupId: Int?,
): DownloadConfirmForm {
    val form = remember(video) { DownloadConfirmForm(video) }
    form.groups = groups
    form.recommendedGroupId = recommendedGroupId
    // 与既有行为一致：推荐分组出现或变化时补一次组名（分组列表可能晚于弹窗到达）
    LaunchedEffect(form, recommendedGroupId) { form.applyRecommendedGroup() }
    return form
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
    val form = rememberDownloadConfirmForm(
        video = video,
        groups = groups,
        recommendedGroupId = recommendedGroupId,
    )

    // 皮肤分派：只换弹窗外观与控件；表单状态与偏好写入共用同一个 [DownloadConfirmForm]
    if (LocalUiSkin.current == UiSkin.COLOROS) {
        CouiDownloadConfirmDialog(
            prompt = prompt,
            form = form,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
            onOpenOfficial = onOpenOfficial,
        )
        return
    }

    val existingGroup = form.existingGroup
    TripleButtonDialog(
        visible = true,
        title = stringResource(
            if (prompt.oldQuality != null) R.string.sure_to_redownload else R.string.sure_to_download
        ),
        positiveText = stringResource(R.string.sure),
        negativeText = stringResource(R.string.no),
        neutralText = stringResource(R.string.go_to_official),
        onPositive = { onConfirm(form.targetGroupName()) },
        onNegative = onDismiss,
        onNeutral = onOpenOfficial,
        onDismiss = onDismiss,
        positiveEnabled = form.canConfirm,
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
                            prompt.oldQuality + " → " + prompt.newQuality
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
                                !form.autoGroup -> Text(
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
                                        form.trimmedGroupName,
                                    ),
                                    color = MiuixTheme.colorScheme.secondaryVariant,
                                )
                            }
                        }
                        PawSwitch(
                            checked = form.autoGroup,
                            onCheckedChange = form::onAutoGroupChange,
                        )
                    }
                    if (form.autoGroup) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val groupNameState = rememberSyncedTextFieldState(form.groupName) { value ->
                                form.onGroupNameChange(value)
                            }
                            TextField(
                                state = groupNameState,
                                label = stringResource(R.string.group_name),
                                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = GROUP_NAME_MAX_LINES),
                                trailingIcon = {
                                    if (form.groupName.isNotEmpty()) {
                                        HanimeIconButton(onClick = form::clearGroupName) {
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
                            if (form.hasSuggestions) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = GroupSuggestionMenuMaxHeight)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    form.suggestions.forEach { group ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { form.selectSuggestion(group) }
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
                            selected = form.nameFromSeriesName,
                            onSelect = form::onNameSourceChange,
                        )
                        DownloadGroupOptionRow(
                            label = stringResource(R.string.download_group_name_quick_tc_sc_conversion),
                            options = listOf(
                                stringResource(R.string.download_group_script_simplified) to false,
                                stringResource(R.string.download_group_script_traditional) to true,
                            ),
                            selected = form.nameTraditional,
                            onSelect = form::onScriptConversionChange,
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