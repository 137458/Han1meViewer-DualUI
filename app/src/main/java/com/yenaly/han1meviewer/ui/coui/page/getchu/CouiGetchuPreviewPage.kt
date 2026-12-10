// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.getchu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.getchu.GetchuPreview
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyRow
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiMediaThumbShape
import com.yenaly.han1meviewer.ui.coui.component.CouiPageCardShape
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.getchu.screen.createGetchuImageLoader
import com.yenaly.han1meviewer.ui.getchu.screen.currentGetchuDateCode
import com.yenaly.han1meviewer.ui.getchu.screen.getchuDateLabel
import com.yenaly.han1meviewer.ui.getchu.screen.getchuImageRequest
import com.yenaly.han1meviewer.ui.getchu.viewmodel.GetchuPreviewViewModel
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.GetchuPreviewDetailRoute
import com.yenaly.han1meviewer.ui.navigation.GetchuPreviewRoute

/**
 * Getchu 新番预告列表的 ColorOS 实现（P4-C3，A 路线）。
 *
 * HyperOS 用顶栏下拉菜单切换月份，这里换成 COUI 分类栏（[CouiChipRow]）：一条受控单选行
 * 同时承担"显示当前月份"与"跳月"，不再需要额外弹层。列表本体按 COUI 卡片重排。
 *
 * 图片必须走 [createGetchuImageLoader] 的专用 OkHttp 客户端（getchu 需要 Referer/Cookie），
 * 因此这里用 coil 的 AsyncImage 显式传入 imageLoader，而不是走全局单例。
 */
@Composable
fun CouiGetchuPreviewScreen(key: GetchuPreviewRoute) {
    val viewModel: GetchuPreviewViewModel = hiltViewModel()
    val navigator = rememberCouiNavigator()
    val context = LocalContext.current

    val currentMonthCode = remember { currentGetchuDateCode() }
    var dateCode by rememberSaveable { mutableStateOf(currentMonthCode) }
    val state by viewModel.previewFlow.collectAsStateWithLifecycle()
    val imageLoader = remember(context) { createGetchuImageLoader(context) }
    val monthOptions = remember(currentMonthCode) { couiMonthOptions(currentMonthCode) }
    val selectedMonthIndex = couiSelectedMonthIndex(monthOptions, dateCode)

    LaunchedEffect(dateCode) { viewModel.getPreview(dateCode) }

    CouiScaffold(
        title = stringResource(R.string.getchu_preview_title, getchuDateLabel(dateCode)),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        // 月份分类栏是页面自备的固定头，必须留在顶栏下方；因此这里只让出顶栏，
        // 底部的导航栏留白与浮层底栏占位折进列表的 contentPadding，
        // 列表才能一路滚到底栏之下，最后一条不被浮层永久遮挡。
        Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            CouiChipRow(
                items = monthOptions.map { it.label },
                selectedIndex = selectedMonthIndex,
                onSelect = { index ->
                    monthOptions.getOrNull(index)?.let { option -> dateCode = option.code }
                },
                modifier = Modifier.padding(horizontal = CouiDimens.Space12),
            )
            CouiPageStateHost(
                state = state,
                modifier = Modifier.fillMaxSize(),
                emptyHint = stringResource(R.string.empty_content),
                onRetry = { viewModel.getPreview(dateCode) },
            ) { preview ->
                CouiGetchuPreviewContent(
                    preview = preview,
                    onOpenDetail = { id -> navigator?.navigateSafely(GetchuPreviewDetailRoute(id)) },
                    imageLoader = imageLoader,
                    contentPadding = PaddingValues(
                        start = CouiDimens.Space16,
                        end = CouiDimens.Space16,
                        top = CouiDimens.Space8,
                        bottom = padding.calculateBottomPadding() +
                            LocalNavigationSuiteBottomInset.current +
                            CouiDimens.Space8,
                    ),
                )
            }
        }
    }
}

/** 预告列表无状态内容：按发售日分组的 COUI 卡片列表，供截图与回归使用。 */
@Composable
fun CouiGetchuPreviewContent(
    preview: GetchuPreview,
    onOpenDetail: (String) -> Unit,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = CouiDimens.Space16,
        vertical = CouiDimens.Space8,
    ),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        enableItemAnimation = false,
    ) {
        preview.groups.forEach { group ->
            item(key = "date-${group.releaseDate}") {
                CouiText(
                    text = group.releaseDate,
                    kind = CouiTextKind.GroupTitle,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = CouiDimens.Space4, top = CouiDimens.Space4),
                )
            }
            items(group.items, key = { it.id }) { item ->
                CouiGetchuItemCard(
                    item = item,
                    onClick = { onOpenDetail(item.id) },
                    imageLoader = imageLoader,
                )
            }
        }
    }
}

/** 单条预告：左封面右文案，整卡可点。 */
@Composable
internal fun CouiGetchuItemCard(
    item: GetchuPreview.Item,
    onClick: () -> Unit,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CouiPageCardShape)
            .background(scheme.card)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(CouiDimens.Space12),
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
    ) {
        CouiGetchuCover(
            url = item.coverUrl,
            contentDescription = item.title,
            imageLoader = imageLoader,
            modifier = Modifier
                .width(96.dp)
                .height(132.dp)
                .clip(CouiMediaThumbShape),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CouiDimens.Space6),
        ) {
            CouiText(
                text = item.title,
                kind = CouiTextKind.ItemTitle,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            item.brand?.let { brand ->
                CouiText(
                    text = "${stringResource(R.string.brand)}: $brand",
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            item.price?.let { price ->
                CouiText(
                    text = "$price (JPY)",
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.accent,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Getchu 封面：统一占位图与专用 imageLoader，避免各处重复三行参数。 */
@Composable
internal fun CouiGetchuCover(
    url: String?,
    contentDescription: String?,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = getchuImageRequest(url),
        imageLoader = imageLoader,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        placeholder = painterResource(R.drawable.h_chan_loading),
        error = painterResource(R.drawable.h_chan_load_failed),
    )
}

/** 段落标题：详情页各段落与关联作品横排共用同一组排版。 */
@Composable
internal fun CouiGetchuSectionTitle(text: String) {
    CouiText(
        text = text,
        kind = CouiTextKind.GroupTitle,
        color = CouiTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = CouiDimens.Space4),
    )
}

/** 关联作品横排：宽度略大于屏宽，露出下一张以提示可横向滚动。 */
@Composable
internal fun CouiGetchuRelatedRow(
    title: String,
    items: List<GetchuPreview.Item>,
    onNavigateToDetail: (String) -> Unit,
    imageLoader: ImageLoader,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
        CouiText(
            text = title,
            kind = CouiTextKind.GroupTitle,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = CouiDimens.Space4),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
            enableItemAnimation = false,
        ) {
            items(items, key = { it.id }) { item ->
                Box(Modifier.width(280.dp)) {
                    CouiGetchuItemCard(
                        item = item,
                        onClick = { onNavigateToDetail(item.id) },
                        imageLoader = imageLoader,
                    )
                }
            }
        }
    }
}