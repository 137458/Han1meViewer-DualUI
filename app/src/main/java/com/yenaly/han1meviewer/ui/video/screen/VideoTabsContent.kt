package com.yenaly.han1meviewer.ui.video.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.TabRowWithContour as MiuixTabRowWithContour

/**
 * 播放页标签的种类。
 *
 * 页面分发不再依赖下标（评论关闭、本地下载、相关影片开关都会改变 tab 数量），
 * 而是根据 [VideoTabItem.kind] 映射到对应的页面内容。
 */
enum class VideoTabKind {
    INTRODUCTION,
    COMMENT,
    RELATED,
}

data class VideoTabItem(
    val kind: VideoTabKind,
    @param:StringRes val titleRes: Int,
    val badgeCount: Int = 0,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoTabsContent(
    tabs: List<VideoTabItem>,
    selectedTabIndex: Int,
    onSelectedTabChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tabRow: (@Composable (tabs: List<VideoTabItem>, selectedIndex: Int, onSelected: (Int) -> Unit) -> Unit)? = null,
    pageContent: @Composable (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = selectedTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
        pageCount = { tabs.size.coerceAtLeast(1) },
    )

    LaunchedEffect(selectedTabIndex, tabs.size) {
        if (tabs.isEmpty()) return@LaunchedEffect
        val targetPage = selectedTabIndex.coerceIn(0, tabs.lastIndex)
        if (pagerState.currentPage != targetPage && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(targetPage)
        }
    }

    LaunchedEffect(pagerState.currentPage, tabs.size) {
        if (tabs.isEmpty()) return@LaunchedEffect
        val currentPage = pagerState.currentPage.coerceIn(0, tabs.lastIndex)
        if (currentPage != selectedTabIndex) {
            onSelectedTabChange(currentPage)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (tabs.isNotEmpty()) {
            val onTabSelected: (Int) -> Unit = { index ->
                scope.launch {
                    pagerState.animateScrollToPage(index)
                }
            }
            val currentIndex = pagerState.currentPage.coerceIn(0, tabs.lastIndex)
            if (tabRow != null) {
                // 皮肤自带的标签行：只接管外观，选中/切换仍走同一个 pager
                tabRow(tabs, currentIndex, onTabSelected)
            } else {
                // Miuix TabRow 只接受字符串标签，角标以「标题 数量」形式并入标签文本，
                // 避免遮挡标题尾部（原 Badge 叠角标方案同样有此顾虑）。
                MiuixTabRowWithContour(
                    tabs = tabs.map { item ->
                        val title = stringResource(item.titleRes)
                        if (item.badgeCount > 0) "$title ${item.badgeCount}" else title
                    },
                    selectedTabIndex = currentIndex,
                    onTabSelected = onTabSelected,
                )
            }
        }

        // 不设 beyondViewportPageCount：相邻页（评论页较重：Scaffold + PTR + 列表）
        // 预组合会把整页塞进进场帧，造成导航动画掉帧；各页滚动状态经
        // pager 的 SaveableStateHolder 保留，首次切换时才组合。
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            Box(modifier = Modifier.fillMaxSize()) {
                pageContent(page)
            }
        }
    }
}
