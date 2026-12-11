package com.yenaly.han1meviewer.ui.getchu.screen

import android.annotation.SuppressLint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.component.list.PageContent
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.dialog.ChoiceDialog
import com.yenaly.han1meviewer.ui.component.list.isFirstPageEmpty
import com.yenaly.han1meviewer.ui.component.list.isFirstPageError
import com.yenaly.han1meviewer.ui.component.list.isFirstPageLoading
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.getchu.viewmodel.GetchuPreviewViewModel
import com.yenaly.han1meviewer.util.net.toNetworkErrorMessageRes
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun GetchuPreviewScreen(
    onBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    viewModel: GetchuPreviewViewModel,
) {
    var dateCode by rememberSaveable { mutableStateOf(currentGetchuDateCode()) }
    var monthMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val currentMonthCode = remember { currentGetchuDateCode() }
    val state = viewModel.previewFlow.collectAsStateWithLifecycle().value
    val dateLabel = remember(dateCode) { getchuDateLabel(dateCode) }
    val monthOptions = remember(currentMonthCode) { getchuMonthOptions(currentMonthCode) }
    val loadingHint = rememberRandomLoadingHint()
    val imageLoader = rememberGetchuImageLoader()
    LaunchedEffect(dateCode) { viewModel.getPreview(dateCode) }

    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    HanimeScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        onBack = onBack,
        scrollBehavior = scrollBehavior,
        // 标题本身是月份选择入口（带下拉菜单），走 titleContent 插槽
        titleContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { monthMenuExpanded = true },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.getchu_preview_title, dateLabel),
                    modifier = Modifier.weight(1f, fill = false),
                    style = MiuixTheme.textStyles.title1,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MiuixTheme.colorScheme.onBackground,
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MiuixTheme.colorScheme.onBackground,
                )
            }
        },
        actions = {
            // 月份只能在对话框给出的选项区间内翻动，否则选中月份会落在选项之外
            val monthIndex = monthOptions.indexOf(dateCode)
            HanimeIconButton(
                onClick = { dateCode = shiftGetchuMonthCode(dateCode, -1) },
                enabled = monthIndex != 0,
                backgroundColor = MiuixTheme.colorScheme.primary,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Default.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.previous_month),
                    tint = MiuixTheme.colorScheme.onPrimary,
                )
            }
            HanimeIconButton(
                onClick = { dateCode = shiftGetchuMonthCode(dateCode, 1) },
                enabled = monthIndex != monthOptions.lastIndex,
                backgroundColor = MiuixTheme.colorScheme.primary,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Default.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.next_month),
                    tint = MiuixTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { innerPadding ->
        val showContent = !state.isFirstPageLoading && !state.isFirstPageError &&
            !(state.isFirstPageEmpty || state.dataOrNull?.groups?.isEmpty() == true)
        PageContent(
            isLoading = state.isFirstPageLoading,
            isError = state.isFirstPageError,
            isEmpty = state.isFirstPageEmpty || state.dataOrNull?.groups?.isEmpty() == true,
            errorMessage = (state as? PageState.Error)?.throwable?.toNetworkErrorMessageRes()?.let {
                stringResource(it)
            } ?: "",
            onRetry = { viewModel.getPreview(dateCode) },
            modifier = if (showContent) {
                Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            },
            loadingMessage = loadingHint
        ) {
            state.dataOrNull?.let { preview ->
                GetchuPreviewContent(
                    preview = preview,
                    onOpenDetail = onNavigateToDetail,
                    imageLoader = imageLoader,
                    contentPadding = innerPadding,
                )
            }
        }
    }

    // 月份选择：M3 DropdownMenu 换成 Miuix 单选对话框（原有 dateCode 语义不变）
    if (monthMenuExpanded) {
        ChoiceDialog(
            title = stringResource(R.string.getchu_preview),
            options = monthOptions.map { getchuDateLabel(it) to it },
            selectedValue = dateCode,
            onDismiss = { monthMenuExpanded = false },
            onSelect = { selected ->
                dateCode = selected
                monthMenuExpanded = false
            },
        )
    }
}

@SuppressLint("ViewModelConstructorInComposable")
@Preview
@Composable
private fun GetchuPreviewScreenPreview() {
    ComponentPreview {
        GetchuPreviewScreen(
            onBack = {},
            onNavigateToDetail = { _ -> },
            viewModel = GetchuPreviewViewModel()
        )
    }
}
