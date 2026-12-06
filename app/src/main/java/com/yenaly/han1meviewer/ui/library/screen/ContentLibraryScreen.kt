package com.yenaly.han1meviewer.ui.library.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.settings.ExpressiveEntryCard
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.download.DownloadRouteScreen
import com.yenaly.han1meviewer.ui.library.FavVideoRouteScreen
import com.yenaly.han1meviewer.ui.playlist.MyPlaylistRouteScreen
import com.yenaly.han1meviewer.ui.library.WatchHistoryRouteScreen
import com.yenaly.han1meviewer.ui.library.WatchLaterRouteScreen
import com.yenaly.han1meviewer.ui.component.video.LocalVideoGridAvailableWidth
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 展开宽度阈值，沿用 Material 3 自适应规范中 WIDTH_DP_EXPANDED_LOWER_BOUND 的 840dp。 */
private val ContentLibraryExpandedWidthBreakpoint = 840.dp

/**
 * 内容库一级页面。
 *
 * 手机使用单栏，平板/折叠屏展开宽度使用列表-详情双栏。
 */
@Composable
fun ContentLibraryScreen(
    isLoggedIn: Boolean,
    onRequireLogin: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToLocalVideo: (String, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val defaultEntry = remember(isLoggedIn) {
        ContentLibraryEntry.entries.firstOrNull { !it.requiresLogin || isLoggedIn }
            ?: ContentLibraryEntry.entries.first()
    }
    // 双栏模式下切换分类只替换详情内容，不再叠加新的详情层。
    var selectedEntryName by rememberSaveable { mutableStateOf<String?>(null) }
    val detailEntry = selectedEntryName
        ?.let { name -> ContentLibraryEntry.entries.firstOrNull { it.name == name } }
        ?: defaultEntry

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useTwoPane = maxWidth >= ContentLibraryExpandedWidthBreakpoint

        val closeDetail: () -> Unit = { selectedEntryName = null }
        val onEntryClick: (ContentLibraryEntry) -> Unit = { entry ->
            if (entry.requiresLogin && !isLoggedIn) {
                onRequireLogin()
            } else {
                selectedEntryName = entry.name
            }
        }

        BackHandler(enabled = !useTwoPane && selectedEntryName != null) {
            closeDetail()
        }

        if (useTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                ContentLibraryListPane(
                    isLoggedIn = isLoggedIn,
                    useTwoPane = true,
                    onEntryClick = onEntryClick,
                    modifier = Modifier.weight(1f),
                )
                ContentLibraryDetailPaneHost(
                    entry = detailEntry,
                    onBack = closeDetail,
                    onNavigateToVideo = onNavigateToVideo,
                    onNavigateToLocalVideo = onNavigateToLocalVideo,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            AnimatedContent(
                targetState = selectedEntryName,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "ContentLibraryPaneAnimation",
            ) { entryName ->
                if (entryName == null) {
                    ContentLibraryListPane(
                        isLoggedIn = isLoggedIn,
                        useTwoPane = false,
                        onEntryClick = onEntryClick,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    ContentLibraryDetailPaneHost(
                        entry = ContentLibraryEntry.entries
                            .firstOrNull { it.name == entryName } ?: defaultEntry,
                        onBack = closeDetail,
                        onNavigateToVideo = onNavigateToVideo,
                        onNavigateToLocalVideo = onNavigateToLocalVideo,
                        modifier = Modifier.fillMaxSize(),
                    )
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
        Column(
            modifier = modifier
                .fillMaxSize()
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
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 24.dp,
                ),
            )
        }
    } else {
        HanimeScaffold(
            modifier = modifier.fillMaxSize(),
            title = stringResource(R.string.content_library),
            onBack = null,
        ) { paddingValues ->
            ContentLibraryEntryList(
                isLoggedIn = isLoggedIn,
                onEntryClick = onEntryClick,
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = paddingValues.calculateTopPadding() + 16.dp,
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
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
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToLocalVideo: (String, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // 双栏时视频网格使用详情面板的实际宽度，而不是整个窗口宽度。
        CompositionLocalProvider(
            LocalVideoGridAvailableWidth provides maxWidth,
        ) {
            ContentLibraryDetailPane(
                entry = entry,
                onBack = onBack,
                onNavigateToVideo = onNavigateToVideo,
                onNavigateToLocalVideo = onNavigateToLocalVideo,
            )
        }
    }
}

@Composable
private fun ContentLibraryDetailPane(
    entry: ContentLibraryEntry,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToLocalVideo: (String, String?) -> Unit,
) {
    when (entry) {
        ContentLibraryEntry.Favorite -> FavVideoRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
        )

        ContentLibraryEntry.WatchLater -> WatchLaterRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
        )

        ContentLibraryEntry.Playlist -> MyPlaylistRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
        )

        ContentLibraryEntry.History -> WatchHistoryRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
        )

        ContentLibraryEntry.Download -> DownloadRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
            onNavigateToLocalVideo = onNavigateToLocalVideo,
        )
    }
}
