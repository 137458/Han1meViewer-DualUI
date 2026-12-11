package com.yenaly.han1meviewer.ui.library.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.settings.ExpressiveEntryCard
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.video.LocalVideoGridAvailableWidth
import com.yenaly.han1meviewer.ui.library.ContentLibraryDetailRoutePane
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.LocalTabReselectTick
import com.yenaly.han1meviewer.ui.theme.HanimeMotion
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 展开宽度阈值，沿用 Material 3 自适应规范中 WIDTH_DP_EXPANDED_LOWER_BOUND 的 840dp。 */
private val ContentLibraryExpandedWidthBreakpoint = 840.dp

/**
 * 内容库一级页面（导航宿主入口）。
 *
 * 保留对外导航签名不变，默认装配 [ContentLibraryDetailRoutePane]；无状态双栏布局逻辑
 * 由 [ContentLibraryContent] 承载，并允许外部传入自定义 [detailContent] 进行隔离测试。
 */
@Composable
fun ContentLibraryScreen(
    isLoggedIn: Boolean,
    onRequireLogin: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToLocalVideo: (String, String?) -> Unit,
    modifier: Modifier = Modifier,
    detailContent: (@Composable (entry: ContentLibraryEntry, onBack: (() -> Unit)?) -> Unit)? = null,
) {
    ContentLibraryContent(
        isLoggedIn = isLoggedIn,
        onRequireLogin = onRequireLogin,
        modifier = modifier,
        detailContent = detailContent ?: { entry, onBack ->
            ContentLibraryDetailRoutePane(
                entry = entry,
                onBack = onBack,
                onNavigateToVideo = onNavigateToVideo,
                onNavigateToLocalVideo = onNavigateToLocalVideo,
            )
        },
    )
}

/**
 * 内容库无状态双栏布局容器。
 *
 * 手机使用单栏，平板/折叠屏展开宽度使用列表-详情双栏。
 * 通过 [movableContentOf] 保活左右两栏组合实例，确保窗口宽度跨越 840dp 时不销毁重建状态；
 * 统一以 `selectedEntry` 记录显式选中的入口（单栏返回后清空；双栏未显式选中时展示 `defaultEntry`）。
 */
@Composable
fun ContentLibraryContent(
    isLoggedIn: Boolean,
    onRequireLogin: () -> Unit,
    modifier: Modifier = Modifier,
    detailContent: @Composable (entry: ContentLibraryEntry, onBack: (() -> Unit)?) -> Unit,
) {
    val defaultEntry = remember(isLoggedIn) {
        ContentLibraryEntry.entries.firstOrNull { !it.requiresLogin || isLoggedIn }
            ?: ContentLibraryEntry.entries.first()
    }
    // 统一状态语义：null 代表单栏处于一级网格页；进入双栏或选中具体入口后派生为有效详情项。
    var selectedEntryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedEntry = selectedEntryName?.let { name ->
        ContentLibraryEntry.entries.firstOrNull { it.name == name }
    }?.takeIf { !it.requiresLogin || isLoggedIn }
    val activeEntry = selectedEntry ?: defaultEntry

    val currentIsLoggedIn by rememberUpdatedState(isLoggedIn)
    val currentOnRequireLogin by rememberUpdatedState(onRequireLogin)
    val currentDetailContent by rememberUpdatedState(detailContent)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useTwoPane = maxWidth >= ContentLibraryExpandedWidthBreakpoint

        // 双栏的详情栏常驻、不是导航目的地，没有可退的上一级：传 null 让详情页隐藏返回键，
        // 否则顶栏会留一个点了没反应的返回按钮。
        val closeDetail: (() -> Unit)? = if (useTwoPane) {
            null
        } else {
            { selectedEntryName = null }
        }
        val onEntryClick: (ContentLibraryEntry) -> Unit = { entry ->
            if (entry.requiresLogin && !currentIsLoggedIn) {
                currentOnRequireLogin()
            } else {
                selectedEntryName = entry.name
            }
        }
        val currentCloseDetail by rememberUpdatedState(closeDetail)
        val currentOnEntryClick by rememberUpdatedState(onEntryClick)

        // 保活左右两栏，跨 840dp 仅移动挂载槽位而不重建内部状态。
        val listPane = remember {
            movableContentOf { twoPane: Boolean ->
                ContentLibraryListPane(
                    isLoggedIn = currentIsLoggedIn,
                    useTwoPane = twoPane,
                    onEntryClick = currentOnEntryClick,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        val detailPane = remember {
            movableContentOf { entry: ContentLibraryEntry ->
                ContentLibraryDetailPaneHost(
                    entry = entry,
                    onBack = currentCloseDetail,
                    detailContent = currentDetailContent,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        BackHandler(enabled = !useTwoPane && selectedEntry != null) {
            closeDetail?.invoke()
        }

        if (useTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    listPane(true)
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    detailPane(activeEntry)
                }
            }
        } else {
            AnimatedContent(
                targetState = selectedEntry,
                transitionSpec = {
                    fadeIn(tween(HanimeMotion.TabFadeInMillis)) togetherWith
                        fadeOut(tween(HanimeMotion.TabFadeOutMillis))
                },
                label = "ContentLibraryPaneAnimation",
            ) { currentEntry ->
                if (currentEntry == null) {
                    listPane(false)
                } else {
                    detailPane(currentEntry)
                }
            }
        }
    }
}

@Composable
private fun ContentLibraryListPane(
    isLoggedIn: Boolean,
    useTwoPane: Boolean,
    onEntryClick: (ContentLibraryEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (useTwoPane) {
        // 双栏没有页面壳，导航栏留白只能由列表内容自己让出。
        val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Column(
            modifier = modifier
                .fillMaxSize()
                // 双栏的列表栏没有顶栏，标题区自己让出状态栏高度；单栏走 HanimeScaffold
                // 的 innerPadding，不走这条分支。
                .statusBarsPadding(),
        ) {
            Column(
                modifier = Modifier.padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 20.dp,
                    bottom = 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.content_library),
                    color = MiuixTheme.colorScheme.onBackground,
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                    letterSpacing = 0.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.content_library_pane_subtitle),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.25.sp,
                )
            }
            ContentLibraryEntryList(
                isLoggedIn = isLoggedIn,
                onEntryClick = onEntryClick,
                contentPadding = PaddingValues(
                    start = SpacingMedium,
                    end = SpacingMedium,
                    bottom = navigationBarBottom + 24.dp,
                ),
            )
        }
    } else {
        val scrollBehavior = rememberPinnedAppBarScrollBehavior()
        HanimeScaffold(
            modifier = modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            title = stringResource(R.string.content_library),
            onBack = null,
            scrollBehavior = scrollBehavior,
        ) { paddingValues ->
            ContentLibraryEntryList(
                isLoggedIn = isLoggedIn,
                onEntryClick = onEntryClick,
                contentPadding = PaddingValues(
                    start = SpacingMedium,
                    end = SpacingMedium,
                    top = paddingValues.calculateTopPadding() + SpacingMedium,
                    // 导航栏留白来自页面壳，浮层底栏的占位高度由外壳量出后经
                    // LocalNavigationSuiteBottomInset 传入，两者相加才让最后一行浮到底栏之上。
                    bottom = paddingValues.calculateBottomPadding() +
                        LocalNavigationSuiteBottomInset.current +
                        SpacingMedium,
                ),
            )
        }
    }
}

@Composable
private fun ContentLibraryEntryList(
    isLoggedIn: Boolean,
    onEntryClick: (ContentLibraryEntry) -> Unit,
    contentPadding: PaddingValues,
) {
    val gridState = rememberLazyGridState()
    val reselectTick = LocalTabReselectTick.current
    var lastReselectTick by rememberSaveable { mutableStateOf(reselectTick) }
    LaunchedEffect(reselectTick) {
        if (reselectTick != lastReselectTick) {
            lastReselectTick = reselectTick
            gridState.animateScrollToItem(0)
        }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val layoutDirection = LocalLayoutDirection.current
        val horizontalPadding =
            contentPadding.calculateStartPadding(layoutDirection) +
                contentPadding.calculateEndPadding(layoutDirection)
        val itemSpacing = 12.dp
        val minCardWidth = 150.dp
        val columns = maxOf(
            2,
            ((maxWidth - horizontalPadding + itemSpacing) /
                (minCardWidth + itemSpacing)).toInt(),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
        ) {
            items(
                items = ContentLibraryEntry.entries,
                key = { it.name },
            ) { entry ->
                ExpressiveEntryCard(
                    icon = entry.icon,
                    title = stringResource(entry.titleRes),
                    subtitle = stringResource(entry.descriptionRes),
                    subtitleMinLines = 2,
                    locked = entry.requiresLogin && !isLoggedIn,
                    onClick = { onEntryClick(entry) },
                )
            }
        }
    }
}

@Composable
private fun ContentLibraryDetailPaneHost(
    entry: ContentLibraryEntry,
    onBack: (() -> Unit)?,
    detailContent: @Composable (entry: ContentLibraryEntry, onBack: (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // 双栏时视频网格使用详情面板的实际宽度，而不是整个窗口宽度。
        CompositionLocalProvider(
            LocalVideoGridAvailableWidth provides maxWidth,
        ) {
            detailContent(entry, onBack)
        }
    }
}
