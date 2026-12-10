package com.yenaly.han1meviewer.ui.search.screen

import android.util.SparseArray
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.SEARCH_YEAR_RANGE_END
import com.yenaly.han1meviewer.constant.SEARCH_YEAR_RANGE_START
import com.yenaly.han1meviewer.logic.entity.HanimeAdvancedSearchHistoryEntity
import com.yenaly.han1meviewer.logic.model.SearchOption
import com.yenaly.han1meviewer.logic.model.SearchOption.Companion.get
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.TripleButtonDialog
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.settings.PawSwitch
import com.yenaly.han1meviewer.ui.component.settings.SettingChoiceItem
import com.yenaly.han1meviewer.ui.component.video.SelectableTag
import com.yenaly.han1meviewer.ui.search.model.AdvancedSearchDialogState
import com.yenaly.han1meviewer.ui.search.model.SearchScopeSection
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val advancedSearchTagScopeResIds = listOf(
    R.string.video_attr,
    R.string.relationship,
    R.string.characteristics,
    R.string.appearance_and_figure,
    R.string.story_plot,
    R.string.story_location,
    R.string.sex_position,
)

@Composable
internal fun AdvancedSearchDialogHost(
    dialogState: AdvancedSearchDialogState?,
    onDismiss: () -> Unit,
    updateSelection: (block: () -> Unit) -> Unit,
) {
    when (dialogState) {
        null -> Unit
        is AdvancedSearchDialogState.SingleChoice -> AdvancedSearchSingleChoiceDialog(
            state = dialogState,
            onDismiss = onDismiss,
            updateSelection = updateSelection,
        )

        is AdvancedSearchDialogState.MultiChoice -> AdvancedSearchMultiChoiceDialog(
            state = dialogState,
            onDismiss = onDismiss,
            updateSelection = updateSelection,
        )

        is AdvancedSearchDialogState.ReleaseDate -> AdvancedSearchReleaseDateDialog(
            state = dialogState,
            onDismiss = onDismiss,
            updateSelection = updateSelection,
        )
    }
}

@Composable
private fun rememberDialogContentMaxHeight(): Dp {
    val density = LocalDensity.current
    val screenHeight = with(density) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    return (screenHeight * 0.6f).coerceIn(240.dp, 420.dp)
}

@Composable
private fun AdvancedSearchSingleChoiceDialog(
    state: AdvancedSearchDialogState.SingleChoice,
    onDismiss: () -> Unit,
    updateSelection: (block: () -> Unit) -> Unit,
) {
    TripleButtonDialog(
        visible = true,
        title = stringResource(state.titleRes),
        negativeText = stringResource(R.string.cancel),
        neutralText = stringResource(R.string.reset),
        onNegative = onDismiss,
        onNeutral = {
            updateSelection(state.onReset)
            onDismiss()
        },
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier
                    .heightIn(max = rememberDialogContentMaxHeight())
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.options.forEachIndexed { index, option ->
                    SettingChoiceItem(
                        title = option.value,
                        selected = index == state.selectedIndex,
                        onClick = {
                            updateSelection { state.onSelect(option) }
                            onDismiss()
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun AdvancedSearchMultiChoiceDialog(
    state: AdvancedSearchDialogState.MultiChoice,
    onDismiss: () -> Unit,
    updateSelection: (block: () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val selected = remember(state.key) {
        mutableStateListOf<SearchOption>().apply { addAll(state.selected) }
    }
    var broad by remember(state.key) { mutableStateOf(state.broad) }
    val pagerState = rememberPagerState(pageCount = { state.scopes.size })

    TripleButtonDialog(
        visible = true,
        title = stringResource(state.titleRes),
        positiveText = stringResource(R.string.save),
        negativeText = stringResource(R.string.cancel),
        neutralText = stringResource(R.string.reset),
        onPositive = {
            updateSelection { state.onSave(selected.toSet(), broad) }
            onDismiss()
        },
        onNegative = onDismiss,
        onNeutral = {
            updateSelection(state.onReset)
            onDismiss()
        },
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier.heightIn(max = rememberDialogContentMaxHeight()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 模糊搜索是标签配对的口径（「任一标签」而非「全部标签」），品牌分组不展示这个开关
                if (state.showFuzzySearch) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.pair_widely),
                                style = MiuixTheme.textStyles.title3,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.pair_widely_alert),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        PawSwitch(
                            checked = broad,
                            onCheckedChange = { broad = it },
                        )
                    }
                }
                // M3 PrimaryScrollableTabRow + Tab → Miuix TabRowWithContour（字符串标签，自带横向滚动 + 轮廓光）
                TabRowWithContour(
                    tabs = state.scopes.map { stringResource(it.titleRes) },
                    selectedTabIndex = pagerState.currentPage,
                    onTabSelected = { index ->
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.height(320.dp),
                    verticalAlignment = Alignment.Top,
                ) { page ->
                    val scopeSection = state.scopes[page]
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(scopeSection.spanCount),
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(scopeSection.options, key = { it.searchKey.orEmpty() }) { option ->
                            SelectableTag(
                                text = option.value,
                                selected = option in selected,
                                onClick = {
                                    if (option in selected) {
                                        selected.remove(option)
                                    } else {
                                        selected.add(option)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        },
    )
}

/**
 * 年 / 月滚轮：标题 + Miuix [NumberPicker]。
 *
 * [NumberPicker] 没有标题槽，标题按原来的 title3 + primary 样式留在外层；
 * 吸附、中心项高亮与「打开即定位到选中项」都由库的 value / range 决定，不再自写列表。
 */
@Composable
private fun NumberWheelColumn(
    title: String,
    range: IntRange,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            text = title,
            style = MiuixTheme.textStyles.title3,
            color = MiuixTheme.colorScheme.primary,
        )
        NumberPicker(
            value = value,
            onValueChange = onValueChange,
            range = range,
            label = { it.toString() },
        )
    }
}

@Composable
private fun AdvancedSearchReleaseDateDialog(
    state: AdvancedSearchDialogState.ReleaseDate,
    onDismiss: () -> Unit,
    updateSelection: (block: () -> Unit) -> Unit,
) {
    var selectedTab by remember(state.key) {
        mutableIntStateOf(if (state.initialApproximate != null) 1 else 0)
    }
    var yearOnly by remember(state.key) {
        mutableStateOf(state.initialMonth == null)
    }
    var selectedYear by remember(state.key) {
        mutableIntStateOf(state.initialYear ?: SEARCH_YEAR_RANGE_END)
    }
    var selectedMonth by remember(state.key) {
        mutableIntStateOf(state.initialMonth ?: 1)
    }
    var selectedApproximate by remember(state.key) {
        mutableStateOf(state.initialApproximate)
    }

    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.release_date),
        message = null,
        confirmText = stringResource(R.string.save),
        dismissText = null,
        onConfirm = {
                if (selectedTab == 0) {
                    updateSelection {
                        state.onSaveSpecific(selectedYear, if (yearOnly) null else selectedMonth)
                    }
                } else {
                    updateSelection { state.onSaveApproximate(selectedApproximate) }
                }
                onDismiss()
            },
        onDismiss = { onDismiss() },
        cancelable = true,
        content = {
            Column(
                modifier = Modifier.heightIn(max = rememberDialogContentMaxHeight()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // M3 FilledTonalButton 切换组 → 自绘胶囊（与 AdvancedSearchChip 同一套做法）
                    CriteriaPill(
                        label = stringResource(R.string.specific_y_m),
                        selected = selectedTab == 0,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 0 },
                    )
                    CriteriaPill(
                        label = stringResource(R.string.approximate_range),
                        selected = selectedTab == 1,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 1 },
                    )
                }
                if (selectedTab == 0) {
                    TextButton(
                        text = stringResource(
                            if (yearOnly) R.string.switch_to_year_month else R.string.switch_to_year
                        ),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        onClick = { yearOnly = !yearOnly },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        NumberWheelColumn(
                            title = stringResource(R.string.year),
                            range = SEARCH_YEAR_RANGE_START..SEARCH_YEAR_RANGE_END,
                            value = selectedYear,
                            modifier = Modifier.weight(1f),
                            onValueChange = { selectedYear = it },
                        )
                        if (!yearOnly) {
                            NumberWheelColumn(
                                title = stringResource(R.string.month),
                                range = 1..12,
                                value = selectedMonth,
                                modifier = Modifier.weight(1f),
                                onValueChange = { selectedMonth = it },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.options, key = { it.searchKey.orEmpty() }) { option ->
                            SettingChoiceItem(
                                title = option.value,
                                selected = selectedApproximate == option.searchKey,
                                onClick = { selectedApproximate = option.searchKey },
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
internal fun AdvancedSearchHistorySection(
    histories: List<HanimeAdvancedSearchHistoryEntity>,
    onDeleteHistory: (HanimeAdvancedSearchHistoryEntity) -> Unit,
    onSelectHistory: (HanimeAdvancedSearchHistoryEntity) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.advanced_search_combination),
            style = MiuixTheme.textStyles.title2,
            color = MiuixTheme.colorScheme.onSurface,
        )
        LazyColumn(
            modifier = Modifier.heightIn(max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(histories, key = { it.id }) { history ->
                AdvancedSearchHistoryCard(
                    history = history,
                    onDelete = { onDeleteHistory(history) },
                    onClick = { onSelectHistory(history) },
                )
            }
        }
    }
}

@Composable
internal fun AdvancedSearchFiltersSection(
    genreTitle: String,
    genreChecked: Boolean,
    onClearGenre: () -> Unit,
    onOpenGenre: () -> Unit,
    sortTitle: String,
    sortChecked: Boolean,
    onClearSort: () -> Unit,
    onOpenSort: () -> Unit,
    tagTitle: String,
    tagChecked: Boolean,
    onClearTag: () -> Unit,
    onOpenTag: () -> Unit,
    brandTitle: String,
    brandChecked: Boolean,
    onClearBrand: () -> Unit,
    onOpenBrand: () -> Unit,
    releaseDateTitle: String,
    releaseDateChecked: Boolean,
    onClearReleaseDate: () -> Unit,
    onOpenReleaseDate: () -> Unit,
    durationTitle: String,
    durationChecked: Boolean,
    onClearDuration: () -> Unit,
    onOpenDuration: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        maxItemsInEachRow = 2,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AdvancedSearchChip(
            title = genreTitle,
            checked = genreChecked,
            modifier = Modifier.weight(1f),
            onLongClick = onClearGenre,
            onClick = onOpenGenre,
        )
        AdvancedSearchChip(
            title = sortTitle,
            checked = sortChecked,
            modifier = Modifier.weight(1f),
            onLongClick = onClearSort,
            onClick = onOpenSort,
        )
        AdvancedSearchChip(
            title = tagTitle,
            checked = tagChecked,
            modifier = Modifier.weight(1f),
            onLongClick = onClearTag,
            onClick = onOpenTag,
        )
        AdvancedSearchChip(
            title = brandTitle,
            checked = brandChecked,
            modifier = Modifier.weight(1f),
            onLongClick = onClearBrand,
            onClick = onOpenBrand,
        )
        AdvancedSearchChip(
            title = releaseDateTitle,
            checked = releaseDateChecked,
            modifier = Modifier.weight(1f),
            onLongClick = onClearReleaseDate,
            onClick = onOpenReleaseDate,
        )
        AdvancedSearchChip(
            title = durationTitle,
            checked = durationChecked,
            modifier = Modifier.weight(1f),
            onLongClick = onClearDuration,
            onClick = onOpenDuration,
        )
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun AdvancedSearchActionSection(
    onSearch: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.search_options_tips),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        HanimeIconButton(
            onClick = onSearch,
            modifier = Modifier.size(60.dp),
            backgroundColor = MiuixTheme.colorScheme.primary,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_search_24),
                contentDescription = stringResource(R.string.search),
                tint = MiuixTheme.colorScheme.onPrimary,
            )
        }
    }
}

/** 双态胶囊按钮：Miuix 无 FilledTonalButton，用 Surface 自绘选中态。 */
@Composable
private fun CriteriaPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        // 圆角走皮肤令牌：取值与原硬编码 16.dp 完全一致（cardCorner），替代仅换来源、零视觉变化。
        shape = RoundedCornerShape(currentSkinShapes().tightCorner),
        color = if (selected) {
            MiuixTheme.colorScheme.primary
        } else {
            MiuixTheme.colorScheme.surfaceContainer
        },
        contentColor = if (selected) {
            MiuixTheme.colorScheme.onPrimary
        } else {
            MiuixTheme.colorScheme.onSurfaceVariantSummary
        },
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            style = MiuixTheme.textStyles.footnote1,
        )
    }
}

internal fun buildTagScopeSections(
    tags: Map<String, List<SearchOption>>,
): List<SearchScopeSection> {
    return advancedSearchTagScopeResIds.map { scopeRes ->
        SearchScopeSection(scopeRes, tags[scopeRes])
    }
}

internal fun groupSelectedTagOptions(
    selected: Set<SearchOption>,
    tags: Map<String, List<SearchOption>>,
): SparseArray<Set<SearchOption>> {
    return SparseArray<Set<SearchOption>>().also { grouped ->
        advancedSearchTagScopeResIds.forEach { scopeRes ->
            val selectedInScope = tags[scopeRes].filterTo(mutableSetOf()) { it in selected }
            if (selectedInScope.isNotEmpty()) {
                grouped.put(scopeRes, selectedInScope)
            }
        }
    }
}
