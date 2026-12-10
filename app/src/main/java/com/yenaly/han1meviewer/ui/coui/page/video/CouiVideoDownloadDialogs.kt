// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.video

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeResolution
import com.yenaly.han1meviewer.ui.coui.component.CouiButton
import com.yenaly.han1meviewer.ui.coui.component.CouiDialogButton
import com.yenaly.han1meviewer.ui.coui.component.CouiDialogFrame
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingDivider
import com.yenaly.han1meviewer.ui.coui.component.CouiTextField
import com.yenaly.han1meviewer.ui.video.screen.DownloadConfirmForm
import com.yenaly.han1meviewer.ui.video.screen.DownloadPromptState
import com.yenaly.han1meviewer.ui.video.screen.GROUP_NAME_MAX_LINES
import com.yenaly.han1meviewer.ui.video.screen.GroupSuggestionMenuMaxHeight

/** 弹窗内可点行（画质行 / 组名候选行）的圆角：与 COUI 列表行 12dp 一致。 */
private val ListRowCorner = CouiDimens.Space12

/**
 * 下载画质弹层（ColorOS）。
 *
 * 与 HyperOS 版语义一致：点普通画质走下载流程，点「未知画质」转到官网；
 * 只把载体换成 COUI 弹窗与列表行，画质列表与回调由宿主提供。
 */
@Composable
fun CouiDownloadQualityDialog(
    qualities: List<String>,
    onDismiss: () -> Unit,
    onOpenOfficial: () -> Unit,
    onSelectQuality: (String) -> Unit,
) {
    CouiDialogFrame(
        visible = true,
        title = stringResource(R.string.download),
        onDismissRequest = onDismiss,
        buttons = listOf(
            CouiDialogButton(text = stringResource(R.string.cancel), onClick = onDismiss),
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
                qualities.forEach { quality ->
                    CouiListRow(
                        onClick = {
                            if (quality == HanimeResolution.RES_UNKNOWN) {
                                onOpenOfficial()
                            } else {
                                onSelectQuality(quality)
                            }
                        },
                    ) {
                        CouiText(
                            text = quality,
                            kind = CouiTextKind.ItemTitle,
                            modifier = Modifier.weight(1f),
                        )
                        if (quality == HanimeResolution.RES_UNKNOWN) {
                            CouiText(
                                text = stringResource(R.string.go_to_official),
                                kind = CouiTextKind.ItemSummary,
                                color = CouiTheme.colorScheme.accent,
                            )
                        }
                    }
                }
            }
        },
    )
}

/**
 * 下载确认弹层（ColorOS）。
 *
 * 表单状态（是否自动分组 / 组名 / 组名来源 / 繁简转换）来自共用的 [DownloadConfirmForm]，
 * 这里只负责用 COUI 控件渲染，并把确认结果按原语义交回宿主。
 *
 * @param form 由 rememberDownloadConfirmForm 提供的表单，两套皮肤共用同一份状态
 */
@Composable
internal fun CouiDownloadConfirmDialog(
    prompt: DownloadPromptState,
    form: DownloadConfirmForm,
    onDismiss: () -> Unit,
    onConfirm: (autoGroupName: String?) -> Unit,
    onOpenOfficial: () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    val existingGroup = form.existingGroup
    CouiDialogFrame(
        visible = true,
        title = stringResource(
            if (prompt.oldQuality != null) R.string.sure_to_redownload else R.string.sure_to_download
        ),
        onDismissRequest = onDismiss,
        buttons = listOf(
            CouiDialogButton(
                text = stringResource(R.string.go_to_official),
                onClick = onOpenOfficial,
            ),
            CouiDialogButton(
                text = stringResource(R.string.no),
                onClick = onDismiss,
            ),
            CouiDialogButton(
                text = stringResource(R.string.sure),
                primary = true,
                enabled = form.canConfirm,
                onClick = { onConfirm(form.targetGroupName()) },
            ),
        ),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space10)) {
                CouiText(
                    text = stringResource(R.string.download_video_detail_below),
                    kind = CouiTextKind.ItemTitle,
                )
                prompt.oldQuality?.let { oldQuality ->
                    CouiText(
                        text = stringResource(R.string.check_video_exists_in_download, oldQuality),
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                    )
                }
                CouiText(
                    text = stringResource(R.string.name_with_colon) + form.video.title,
                    kind = CouiTextKind.ItemTitle,
                )
                CouiText(
                    text = stringResource(R.string.quality_with_colon) + if (
                        prompt.oldQuality != null && prompt.oldQuality != prompt.newQuality
                    ) {
                        prompt.oldQuality + " → " + prompt.newQuality
                    } else {
                        prompt.newQuality
                    },
                    kind = CouiTextKind.ItemTitle,
                )
                CouiSettingDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space2),
                    ) {
                        CouiText(
                            text = stringResource(R.string.download_auto_group),
                            kind = CouiTextKind.ItemTitle,
                        )
                        when {
                            !form.autoGroup -> CouiText(
                                text = stringResource(R.string.download_auto_group_summary),
                                kind = CouiTextKind.ItemSummary,
                                color = scheme.onSurfaceVariant,
                            )

                            // 复用已有分组用强调色、新建分组用次要文字色，对应 HyperOS 版的两级着色
                            existingGroup != null -> CouiText(
                                text = stringResource(
                                    R.string.download_auto_group_reuse,
                                    existingGroup.name,
                                ),
                                kind = CouiTextKind.ItemSummary,
                                color = scheme.accent,
                            )

                            else -> CouiText(
                                text = stringResource(
                                    R.string.download_auto_group_create,
                                    form.trimmedGroupName,
                                ),
                                kind = CouiTextKind.ItemSummary,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = form.autoGroup,
                        onCheckedChange = form::onAutoGroupChange,
                    )
                }
                if (form.autoGroup) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
                    ) {
                        CouiTextField(
                            value = form.groupName,
                            onValueChange = form::onGroupNameChange,
                            placeholder = stringResource(R.string.group_name),
                            modifier = Modifier.weight(1f),
                            singleLine = false,
                            lineLimits = TextFieldLineLimits.MultiLine(
                                maxHeightInLines = GROUP_NAME_MAX_LINES,
                            ),
                        )
                        // COUI 输入框没有尾部清除图标，清空动作放在输入框右侧，语义与 HyperOS 版一致
                        if (form.groupName.isNotEmpty()) {
                            CouiButton(
                                text = stringResource(R.string.clear),
                                primary = false,
                                onClick = form::clearGroupName,
                            )
                        }
                    }
                    // 推荐分组候选：沿用 HyperOS 版「输入框下方候选列表」的形态，不自造锚定菜单
                    if (form.hasSuggestions) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = GroupSuggestionMenuMaxHeight)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            form.suggestions.forEach { group ->
                                CouiListRow(onClick = { form.selectSuggestion(group) }) {
                                    CouiText(
                                        text = group.name,
                                        kind = CouiTextKind.ItemTitle,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    CouiDownloadOptionRow(
                        label = stringResource(R.string.download_group_title_from),
                        options = listOf(
                            stringResource(R.string.download_group_title_from_video_title) to false,
                            stringResource(R.string.download_group_title_from_series_name) to true,
                        ),
                        selected = form.nameFromSeriesName,
                        onSelect = form::onNameSourceChange,
                    )
                    CouiDownloadOptionRow(
                        label = stringResource(R.string.download_group_name_quick_tc_sc_conversion),
                        options = listOf(
                            stringResource(R.string.download_group_script_simplified) to false,
                            stringResource(R.string.download_group_script_traditional) to true,
                        ),
                        selected = form.nameTraditional,
                        onSelect = form::onScriptConversionChange,
                    )
                }
                CouiText(
                    text = stringResource(R.string.after_download_tips),
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.onSurfaceVariant,
                )
            }
        },
    )
}

/** 弹窗内的可点列表行：12dp 圆角 + COUI 按压反馈。 */
@Composable
private fun CouiListRow(
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(ListRowCorner, 3f))
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space10),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** 二选一设置行（组名来源 / 繁简转换）：选中项用强调色实心按钮，另一项用次按钮。 */
@Composable
private fun CouiDownloadOptionRow(
    label: String,
    options: List<Pair<String, Boolean>>,
    selected: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space2)) {
        CouiText(
            text = label,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
            options.forEach { (text, value) ->
                CouiButton(
                    text = text,
                    primary = selected == value,
                    onClick = { onSelect(value) },
                )
            }
        }
    }
}
