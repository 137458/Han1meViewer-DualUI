// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiMediaThumbShape
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.library.screen.ContentLibraryEntry
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.ContentLibraryRoute
import com.yenaly.han1meviewer.ui.navigation.DownloadRoute
import com.yenaly.han1meviewer.ui.navigation.MyFavVideoRoute
import com.yenaly.han1meviewer.ui.navigation.MyPlaylistRoute
import com.yenaly.han1meviewer.ui.navigation.MyWatchLaterRoute
import com.yenaly.han1meviewer.ui.navigation.WatchHistoryRoute
import com.yenaly.han1meviewer.util.ext.findActivityOrNull

/** 入口卡的图标底托圆角：COUI 卡片内的小图标块，与 COUI 缩略图共用同一档 14dp。 */
private val CouiEntryIconShape = CouiMediaThumbShape

/** 展开宽度断点：Material 3 自适应规范 WIDTH_DP_EXPANDED_LOWER_BOUND 的 840dp。 */
private const val CouiLibraryExpandedWidthDp = 840f

/** 展开宽度下的固定列数。 */
private const val CouiLibraryExpandedColumns = 2

/** 内容库入口 → 目标路由。五条目标路由的自有页面不在本批次，入口跳转本身与 HyperOS 一致。 */
internal fun couiLibraryRouteFor(entry: ContentLibraryEntry): NavKey = when (entry) {
    ContentLibraryEntry.Favorite -> MyFavVideoRoute
    ContentLibraryEntry.WatchLater -> MyWatchLaterRoute
    ContentLibraryEntry.Playlist -> MyPlaylistRoute
    ContentLibraryEntry.History -> WatchHistoryRoute
    ContentLibraryEntry.Download -> DownloadRoute
}

/**
 * ContentLibraryRoute 的 ColorOS 页面。
 *
 * 单栏入口列表：点击入口直接压栈到对应路由（HyperOS 手机分支同样是单栏 + 压栈），
 * 达到展开宽度时也保持单栏——双栏列表-详情是本页已知缺口，见交付报告。
 */
@Composable
fun CouiContentLibraryScreen(key: ContentLibraryRoute) {
    val context = LocalContext.current
    val navigator = rememberCouiNavigator()
    val isLoggedIn by AppDataStore.session.isLoggedIn.collectAsStateWithLifecycle()
    CouiContentLibraryContent(
        isLoggedIn = isLoggedIn,
        onEntryClick = { entry ->
            if (couiLibraryEntryLocked(entry.requiresLogin, isLoggedIn)) {
                context.findActivityOrNull<MainActivity>()?.gotoLoginActivity()
            } else {
                navigator?.navigateSafely(couiLibraryRouteFor(entry))
            }
        },
    )
}

/**
 * 内容库入口列表（无状态）。
 *
 * 入口的顺序、标题与登录要求继续由 [ContentLibraryEntry] 单一来源维护，
 * 这里只决定 COUI 的呈现形态。
 */
@Composable
fun CouiContentLibraryContent(
    isLoggedIn: Boolean,
    onEntryClick: (ContentLibraryEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    CouiScaffold(
        modifier = modifier,
        title = stringResource(R.string.content_library),
        onBack = null,
    ) { paddingValues ->
        CouiContentLibraryEntryGrid(
            isLoggedIn = isLoggedIn,
            onEntryClick = onEntryClick,
            contentPadding = PaddingValues(
                start = CouiDimens.PageHorizontalMargin,
                end = CouiDimens.PageHorizontalMargin,
                top = paddingValues.calculateTopPadding() + CouiDimens.PageHorizontalMargin,
                bottom = paddingValues.calculateBottomPadding() +
                    LocalNavigationSuiteBottomInset.current +
                    CouiDimens.PageBottomPadding,
            ),
        )
    }
}

@Composable
private fun CouiContentLibraryEntryGrid(
    isLoggedIn: Boolean,
    onEntryClick: (ContentLibraryEntry) -> Unit,
    contentPadding: PaddingValues,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // 展开宽度（>=840dp）也只渲染列表：HyperOS 的双栏列表-详情不在本批次范围。
        val expanded = maxWidth.value >= CouiLibraryExpandedWidthDp
        val columns = if (expanded) {
            CouiLibraryExpandedColumns
        } else {
            couiLibraryGridColumns(maxWidth.value)
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(CouiLibraryGridItemSpacingDp.dp),
            verticalArrangement = Arrangement.spacedBy(CouiLibraryGridItemSpacingDp.dp),
            enableItemAnimation = false,
        ) {
            items(
                count = ContentLibraryEntry.entries.size,
                key = { index -> ContentLibraryEntry.entries[index].name },
            ) { index ->
                val entry = ContentLibraryEntry.entries[index]
                CouiContentLibraryEntryCard(
                    entry = entry,
                    locked = couiLibraryEntryLocked(entry.requiresLogin, isLoggedIn),
                    onClick = { onEntryClick(entry) },
                )
            }
        }
    }
}

/** 单个入口卡：图标 + 标题 + 说明，登录后可用的入口未登录时追加状态标签。 */
@Composable
private fun CouiContentLibraryEntryCard(
    entry: ContentLibraryEntry,
    locked: Boolean,
    onClick: () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    CouiCard(onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CouiEntryIconShape)
                    .background(scheme.container),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = rememberVectorPainter(entry.icon),
                    contentDescription = null,
                    modifier = Modifier.size(CouiDimens.Space24),
                    colorFilter = ColorFilter.tint(if (locked) scheme.onSurfaceVariant else scheme.accent),
                )
            }
            CouiContentLibraryEntryTexts(
                entry = entry,
                locked = locked,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 入口卡文字区：宽度由调用处的 RowScope 通过 [modifier] 给定。 */
@Composable
private fun CouiContentLibraryEntryTexts(
    entry: ContentLibraryEntry,
    locked: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = CouiTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space2),
    ) {
        Text(
            text = stringResource(entry.titleRes),
            kind = CouiTextKind.ItemTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(entry.descriptionRes),
            kind = CouiTextKind.ItemSummary,
            color = scheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (locked) {
            CouiTag(text = stringResource(R.string.not_logged_in))
        }
    }
}

