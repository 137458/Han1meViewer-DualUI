package com.yenaly.han1meviewer.ui.home.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.logic.model.Announcement
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeAnnouncements
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePage
import com.yenaly.han1meviewer.ui.home.model.HomeData
import com.yenaly.han1meviewer.ui.home.model.HomeHeroHorizontalPadding
import com.yenaly.han1meviewer.ui.home.model.HomeHeroPanelSpacing
import com.yenaly.han1meviewer.ui.home.model.HomeHeroSpec
import com.yenaly.han1meviewer.ui.home.model.HomeUiEvent
import com.yenaly.han1meviewer.ui.home.buildCategoryList
import com.yenaly.han1meviewer.ui.home.buildHomeHeroItems
import com.yenaly.han1meviewer.ui.announcement.AnnouncementCard
import com.yenaly.han1meviewer.ui.announcement.AnnouncementPanel
import com.yenaly.han1meviewer.ui.home.component.BannerCarousel
import com.yenaly.han1meviewer.ui.home.component.CategoryRow
import com.yenaly.han1meviewer.ui.home.component.HeroQueue
import com.yenaly.han1meviewer.ui.home.model.rememberHomeHeroSpec
import com.yenaly.han1meviewer.ui.home.toAdvancedSearchParams
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.LocalTabReselectTick
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch

/**
 * 渲染首页可滚动内容区域。
 *
 * 轮播数据由官网运营位与下方分类行中的视频混排而成，见 [buildHomeHeroItems]。平板大屏下
 * 轮播会与右侧内容（公告优先，否则为待播队列）以左右分栏的形式组成 Hero 区域，详见
 * [rememberHomeHeroSpec]。
 *
 * @param data 主页数据
 * @param onEvent 主页事件回调
 * @param onCloseAnnouncement 关闭公告时调用。
 * @param modifier 应用于列表根布局的修饰符。
 * @param contentPadding 页面壳让出的内边距，折进列表的 `contentPadding`；底部浮层高度由
 *   本组件自行叠加，调用方只需传入页面壳的 `PaddingValues`。
 */
@Composable
fun HomePageContent(
    data: HomeData,
    onEvent: (HomeUiEvent) -> Unit,
    onCloseAnnouncement: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val announcements = remember(data.announcements) {
        data.announcements.filter { it.isActive }
    }
    val categories = remember(data.page) {
        buildCategoryList(data.page)
    }
    val heroItems = remember(data.page, categories) {
        buildHomeHeroItems(data.page, categories)
    }
    val listState = rememberLazyListState()
    val reselectTick = LocalTabReselectTick.current
    var lastReselectTick by rememberSaveable { mutableStateOf(reselectTick) }
    LaunchedEffect(reselectTick) {
        if (reselectTick != lastReselectTick) {
            lastReselectTick = reselectTick
            listState.animateScrollToItem(0)
        }
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val heroSpec = rememberHomeHeroSpec(
        hasSideContent = announcements.isNotEmpty() || heroItems.size > 1,
        containerWidth = maxWidth,
        containerHeight = maxHeight,
    )
    val heroPagerState = rememberPagerState(pageCount = { heroItems.size.coerceAtLeast(1) })
    val scope = rememberCoroutineScope()
    val onHeroItemClick: (String?) -> Unit = { videoCode ->
        videoCode?.let { onEvent(HomeUiEvent.OpenVideo(it)) }
    }
    val onAnnouncementClick: (Announcement) -> Unit = { announcement ->
        onEvent(HomeUiEvent.ShowAnnouncementDialog(announcement))
    }
    val sidePanelWidth = (heroSpec as? HomeHeroSpec.Constrained)?.panelWidth
    val showAnnouncementInSidePanel = sidePanelWidth != null && announcements.isNotEmpty()

    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        // 页面壳不再把内边距加在滚动节点外层：顶栏让位与导航栏留白折进 contentPadding，
        // 底栏浮层高度经 LocalNavigationSuiteBottomInset 下发（不含导航栏留白），
        // 正文才能从顶栏模糊区下方滚过且最后一行不被浮层永久遮挡。
        contentPadding = PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection),
            top = contentPadding.calculateTopPadding(),
            end = contentPadding.calculateEndPadding(layoutDirection),
            bottom = contentPadding.calculateBottomPadding() +
                LocalNavigationSuiteBottomInset.current + SpacingNormal,
        ),
        enableItemAnimation = true,
    ) {
        item(key = "banner") {
            when (heroSpec) {
                HomeHeroSpec.Default -> BannerCarousel(
                    items = heroItems,
                    onItemClick = onHeroItemClick,
                    modifier = Modifier.padding(
                        horizontal = HomeHeroHorizontalPadding,
                        vertical = 6.dp
                    ),
                    pagerState = heroPagerState
                )

                is HomeHeroSpec.Constrained -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HomeHeroHorizontalPadding, vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BannerCarousel(
                        items = heroItems,
                        onItemClick = onHeroItemClick,
                        size = heroSpec.bannerSize,
                        pagerState = heroPagerState
                    )
                    if (sidePanelWidth != null) {
                        Spacer(Modifier.width(HomeHeroPanelSpacing))
                        val sidePanelModifier = Modifier
                            .width(sidePanelWidth)
                            .height(heroSpec.bannerSize.height)
                        if (showAnnouncementInSidePanel) {
                            AnnouncementPanel(
                                announcements = announcements,
                                onAnnouncementClick = onAnnouncementClick,
                                onClose = onCloseAnnouncement,
                                modifier = sidePanelModifier
                            )
                        } else {
                            HeroQueue(
                                items = heroItems,
                                currentIndex = heroPagerState.currentPage,
                                onItemClick = { index ->
                                    scope.launch { heroPagerState.animateScrollToPage(index) }
                                },
                                modifier = sidePanelModifier
                            )
                        }
                    }
                }
            }
        }
        if (announcements.isNotEmpty() && !showAnnouncementInSidePanel) {
            item(key = "announcement") {
                AnnouncementCard(
                    announcements = announcements,
                    onAnnouncementClick = onAnnouncementClick,
                    onClose = onCloseAnnouncement,
                    modifier = Modifier.padding(
                        horizontal = HomeHeroHorizontalPadding,
                        vertical = 4.dp
                    )
                )
            }
        }
        categories.forEach { category ->
            item(key = "category_${category.titleRes}") {
                CategoryRow(
                    title = stringResource(category.titleRes),
                    videos = category.videos,
                    onMoreClick = {
                        val params = category.toAdvancedSearchParams()
                        if (params.isNotEmpty()) {
                            onEvent(HomeUiEvent.NavigateToSearchAdvanced(params))
                        }
                    },
                    onVideoClick = { code ->
                        onEvent(HomeUiEvent.OpenVideo(code))
                    },
                    onVideoLongClick = { code, title ->
                        onEvent(HomeUiEvent.LongPressVideoCopy(code, title))
                    },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
    }
}

@Preview(showBackground = true, name = "首页主内容")
@Composable
private fun HomePageContentPreview() {
    ComponentPreview {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface)
        ) {
            HomePageContent(
                data = HomeData(
                    page = fakeHomePage,
                    announcements = fakeAnnouncements,
                ),
                onEvent = {},
                onCloseAnnouncement = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "首页主内容（平板）", widthDp = 1280, heightDp = 800)
@Composable
private fun HomePageContentTabletPreview() {
    ComponentPreview {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface)
        ) {
            HomePageContent(
                data = HomeData(
                    page = fakeHomePage,
                    announcements = fakeAnnouncements,
                ),
                onEvent = {},
                onCloseAnnouncement = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "首页主内容（平板·待播队列）", widthDp = 1280, heightDp = 800)
@Composable
private fun HomePageContentTabletPreviewWithQueue() {
    ComponentPreview {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface)
        ) {
            HomePageContent(
                data = HomeData(
                    page = fakeHomePage,
                    announcements = persistentListOf(),
                ),
                onEvent = {},
                onCloseAnnouncement = {},
            )
        }
    }
}
