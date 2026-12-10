package com.yenaly.han1meviewer.ui.search.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.util.isNotEmpty
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.model.SearchOption
import com.yenaly.han1meviewer.logic.model.SearchOption.Companion.flatten
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.coui.component.SkinBottomSheet
import com.yenaly.han1meviewer.ui.search.model.AdvancedSearchDialogState
import com.yenaly.han1meviewer.ui.search.model.SearchScopeSection
import com.yenaly.han1meviewer.ui.search.model.searchDateLabel
import com.yenaly.han1meviewer.ui.search.viewmodel.SearchViewModel
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AdvancedSearchSheet(
    viewModel: SearchViewModel,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val histories by remember {
        DatabaseRepo.HanimeAdvancedSearchRepo.getSearchHistories()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    var dialogState by remember { mutableStateOf<AdvancedSearchDialogState?>(null) }
    var selectionVersion by remember { mutableIntStateOf(0) }
    // 弹层可见性：底部面板用布尔驱动，关闭后由路由卸载
    var sheetVisible by remember { mutableStateOf(true) }
    val typeLabel = stringResource(R.string.type)
    val sortLabel = stringResource(R.string.sort_option)
    val tagLabel = stringResource(R.string.tag)
    val brandLabel = stringResource(R.string.brand)
    val releaseDateLabel = stringResource(R.string.release_date)
    val durationLabel = stringResource(R.string.duration)
    val tagScopes = remember(viewModel.tags) { buildTagScopeSections(viewModel.tags) }

    fun updateSelection(block: () -> Unit) {
        block()
        selectionVersion++
    }

    fun selectedOptionValue(options: List<SearchOption>, searchKey: String?): String? {
        return options.firstOrNull { it.searchKey == searchKey }?.value
    }

    val genreTitle = remember(selectionVersion, typeLabel) {
        selectedOptionValue(viewModel.genres, viewModel.genre)?.let { "$typeLabel: $it" }
            ?: typeLabel
    }
    val sortTitle = remember(selectionVersion, sortLabel) {
        selectedOptionValue(viewModel.sortOptions, viewModel.sort)?.let { "$sortLabel: $it" }
            ?: sortLabel
    }
    val selectedTagKeys = remember(selectionVersion) { viewModel.tagMap.flatten() }
    val selectedTagCount = remember(selectionVersion) { selectedTagKeys.size }
    val selectedTagOptions = remember(selectionVersion, tagScopes) {
        tagScopes.flatMap { it.options }
            .filter { it.searchKey in selectedTagKeys }
            .toSet()
    }
    val tagTitle = remember(selectionVersion, tagLabel) {
        if (selectedTagCount > 0) "$tagLabel ($selectedTagCount)" else tagLabel
    }
    val selectedBrandKeys = remember(selectionVersion) { viewModel.brandMap.flatten() }
    val selectedBrandCount = remember(selectionVersion) { selectedBrandKeys.size }
    val selectedBrandOptions = remember(selectionVersion, selectedBrandKeys) {
        viewModel.brands.filter { it.searchKey in selectedBrandKeys }.toSet()
    }
    val brandTitle = remember(selectionVersion, brandLabel) {
        if (selectedBrandCount > 0) "$brandLabel ($selectedBrandCount)" else brandLabel
    }
    // 展示用文案随语言变化；发给服务端的 date 参数仍是 getSearchDate() 的固定口径
    val releaseDateText = searchDateLabel(
        approxTime = viewModel.approxTime,
        year = viewModel.year,
        month = viewModel.month,
    )
    val releaseDateTitle = remember(selectionVersion, releaseDateLabel, releaseDateText) {
        releaseDateText?.let { "$releaseDateLabel: $it" } ?: releaseDateLabel
    }
    val durationTitle = remember(selectionVersion, durationLabel) {
        selectedOptionValue(viewModel.durations, viewModel.duration)?.let { "$durationLabel: $it" }
            ?: durationLabel
    }

    AdvancedSearchDialogHost(
        dialogState = dialogState,
        onDismiss = { dialogState = null },
        updateSelection = ::updateSelection,
    )

    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val sheetMaxHeight = if (windowHeightPx <= 0) {
        560.dp
    } else {
        with(LocalDensity.current) { (windowHeightPx * 0.85f).toDp() }
    }

    // 窗口按皮肤分派：HyperOS 走 Miuix WindowBottomSheet，ColorOS 走 COUI BottomSheet。
    SkinBottomSheet(
        visible = sheetVisible,
        // 只置可见性：库在退场动画结束后回调 onDismissFinished，再由路由卸载弹层。
        // 此前 onDismissRequest 里顺手 onDismiss()，弹层立刻卸载，退出动画根本没有机会播放。
        onDismissRequest = { sheetVisible = false },
        onDismissFinished = onDismiss,
        // 正文是 LazyColumn，自带纵向滚动，面板不再包一层滚动
        scrollableContent = false,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            // 面板圆角走皮肤令牌（当前两套皮肤同为 28dp），换肤后随皮肤变化。
            shape = RoundedCornerShape(currentSkinShapes().sheetCorner),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = sheetMaxHeight)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.advanced_search),
                        style = MiuixTheme.textStyles.headline2,
                    )
                }
                if (histories.isNotEmpty()) {
                    item {
                        AdvancedSearchHistorySection(
                            histories = histories,
                            onDeleteHistory = { history ->
                                scope.launch {
                                    DatabaseRepo.HanimeAdvancedSearchRepo.deleteHistory(history.id)
                                }
                            },
                            onSelectHistory = { history ->
                                viewModel.restoreSearchMap(history)
                                viewModel.triggerNewSearch()
                                // 走退场动画，动画结束后由 onDismissFinished 卸载
                                sheetVisible = false
                            },
                        )
                    }
                }
                item {
                    AdvancedSearchFiltersSection(
                        genreTitle = genreTitle,
                        genreChecked = viewModel.genre != null,
                        onClearGenre = { updateSelection { viewModel.genre = null } },
                        onOpenGenre = {
                            dialogState = AdvancedSearchDialogState.SingleChoice(
                                key = "genre",
                                titleRes = R.string.type,
                                options = viewModel.genres,
                                selectedIndex = viewModel.genres.indexOfFirst { it.searchKey == viewModel.genre },
                                onSelect = { option -> viewModel.genre = option.searchKey },
                                onReset = { viewModel.genre = null },
                            )
                        },
                        sortTitle = sortTitle,
                        sortChecked = viewModel.sort != null,
                        onClearSort = { updateSelection { viewModel.sort = null } },
                        onOpenSort = {
                            dialogState = AdvancedSearchDialogState.SingleChoice(
                                key = "sort",
                                titleRes = R.string.sort_option,
                                options = viewModel.sortOptions,
                                selectedIndex = viewModel.sortOptions.indexOfFirst { it.searchKey == viewModel.sort },
                                onSelect = { option -> viewModel.sort = option.searchKey },
                                onReset = { viewModel.sort = null },
                            )
                        },
                        tagTitle = tagTitle,
                        tagChecked = viewModel.tagMap.isNotEmpty(),
                        onClearTag = { updateSelection { viewModel.tagMap.clear() } },
                        onOpenTag = {
                            dialogState = AdvancedSearchDialogState.MultiChoice(
                                key = "tag",
                                titleRes = R.string.tag,
                                scopes = tagScopes,
                                selected = selectedTagOptions,
                                broad = viewModel.broad,
                                onSave = { selected, broad ->
                                    viewModel.broad = broad
                                    viewModel.tagMap =
                                        groupSelectedTagOptions(selected, viewModel.tags)
                                },
                                onReset = { viewModel.tagMap.clear() },
                            )
                        },
                        brandTitle = brandTitle,
                        brandChecked = viewModel.brandMap.isNotEmpty(),
                        onClearBrand = { updateSelection { viewModel.brandMap.clear() } },
                        onOpenBrand = {
                            dialogState = AdvancedSearchDialogState.MultiChoice(
                                key = "brand",
                                titleRes = R.string.brand,
                                scopes = listOf(SearchScopeSection(R.string.brand, viewModel.brands)),
                                selected = selectedBrandOptions,
                                broad = viewModel.broad,
                                // 模糊搜索是标签配对口径，品牌只有一个分组，不展示该开关
                                showFuzzySearch = false,
                                onSave = { selected, _ ->
                                    viewModel.brandMap.clear()
                                    if (selected.isNotEmpty()) viewModel.brandMap.put(0, selected.toSet())
                                },
                                onReset = { viewModel.brandMap.clear() },
                            )
                        },
                        releaseDateTitle = releaseDateTitle,
                        releaseDateChecked =
                            viewModel.year != null || viewModel.month != null || viewModel.approxTime != null,
                        onClearReleaseDate = {
                            updateSelection {
                                viewModel.year = null
                                viewModel.month = null
                                viewModel.approxTime = null
                            }
                        },
                        onOpenReleaseDate = {
                            dialogState = AdvancedSearchDialogState.ReleaseDate(
                                key = "date",
                                options = viewModel.timeList,
                                initialApproximate = viewModel.approxTime,
                                initialYear = viewModel.year,
                                initialMonth = viewModel.month,
                                onSaveApproximate = { searchKey ->
                                    viewModel.approxTime = searchKey
                                    viewModel.year = null
                                    viewModel.month = null
                                },
                                onSaveSpecific = { year, month ->
                                    viewModel.year = year
                                    viewModel.month = month
                                    viewModel.approxTime = null
                                },
                                onReset = {
                                    viewModel.year = null
                                    viewModel.month = null
                                    viewModel.approxTime = null
                                },
                            )
                        },
                        durationTitle = durationTitle,
                        durationChecked = viewModel.duration != null,
                        onClearDuration = { updateSelection { viewModel.duration = null } },
                        onOpenDuration = {
                            dialogState = AdvancedSearchDialogState.SingleChoice(
                                key = "duration",
                                titleRes = R.string.duration,
                                options = viewModel.durations,
                                selectedIndex = viewModel.durations.indexOfFirst { it.searchKey == viewModel.duration },
                                onSelect = { option -> viewModel.duration = option.searchKey },
                                onReset = { viewModel.duration = null },
                            )
                        },
                    )
                }
                item {
                    AdvancedSearchActionSection(
                        onSearch = {
                            // 与历史项一致：先收起弹层，动画结束后才由 onDismissFinished 卸载
                            sheetVisible = false
                            viewModel.triggerNewSearch()
                            viewModel.insertAdvancedSearchHistory(
                                viewModel.query,
                                viewModel.genre,
                                viewModel.sort,
                                viewModel.broad,
                                viewModel.getSearchDate(),
                                viewModel.duration,
                                viewModel.tagMap.flatten().map { SearchOption(searchKey = it) }
                                    .toSet(),
                                viewModel.brandMap.flatten().map { SearchOption(searchKey = it) }
                                    .toSet(),
                            )
                        },
                    )
                }
            }
        }
    }
}
