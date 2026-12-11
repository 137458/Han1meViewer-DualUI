// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.getchu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.list.lazy.occurrenceKeys
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.getchu.GetchuPreviewDetail
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiMediaThumbShape
import com.yenaly.han1meviewer.ui.coui.component.CouiPageCardShape
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.getchu.screen.rememberGetchuImageLoader
import com.yenaly.han1meviewer.ui.getchu.screen.getchuTextSectionTitle
import com.yenaly.han1meviewer.ui.getchu.viewmodel.GetchuPreviewViewModel
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.GetchuPreviewDetailRoute
import com.yenaly.han1meviewer.ui.preview.model.PreviewImageViewerState
import com.yenaly.han1meviewer.ui.preview.screen.PreviewImageViewerDialog
import com.yenaly.han1meviewer.ui.skin.HanimeImageOverlay

/**
 * Getchu 新番详情的 ColorOS 实现（P4-C3，A 路线）。
 *
 * 详情本身是纯展示数据（[GetchuPreviewDetail]），因此整屏用 COUI 卡片重排：
 * 封面卡 → 信息卡 → 操作胶囊 → 文本段落卡 → 采样图横排 → 关联作品。
 * 图片查看器沿用 HyperOS 的 [PreviewImageViewerDialog]（B 路线，含缩放与翻页手势）。
 */
@Composable
fun CouiGetchuDetailScreen(key: GetchuPreviewDetailRoute) {
    val viewModel: GetchuPreviewViewModel = hiltViewModel()
    val navigator = rememberCouiNavigator()

    val detailState = remember(key.id) { viewModel.detailState(key.id) }
    val state by detailState.collectAsStateWithLifecycle()
    var imageViewerState by remember { mutableStateOf<PreviewImageViewerState?>(null) }
    val imageLoader = rememberGetchuImageLoader()

    LaunchedEffect(key.id) { viewModel.getDetail(key.id) }

    CouiScaffold(
        title = stringResource(R.string.getchu_preview_detail),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CouiPageStateHost(
            state = state,
            modifier = Modifier.fillMaxSize(),
            emptyHint = stringResource(R.string.empty_content),
            onRetry = { viewModel.getDetail(key.id) },
        ) { detail ->
            CouiGetchuDetailContent(
                detail = detail,
                // 滚动节点自己在内侧让出顶栏与底栏：首张封面从顶栏下缘开始，
                // 上滑时从顶栏的渐隐模糊区下方穿过，顶栏因此有真实采样对象。
                contentPadding = PaddingValues(
                    start = CouiDimens.Space16,
                    end = CouiDimens.Space16,
                    top = padding.calculateTopPadding() + CouiDimens.Space16,
                    bottom = padding.calculateBottomPadding() +
                        LocalNavigationSuiteBottomInset.current +
                        CouiDimens.Space16,
                ),
                onOpenImage = { index, images ->
                    imageViewerState = PreviewImageViewerState(images, index)
                },
                onNavigateToDetail = { id -> navigator?.navigateSafely(GetchuPreviewDetailRoute(id)) },
                onNavigateToVideoUrl = { url ->
                    // 预告视频页需要一个视频码占位（与 HyperOS 入口一致，使用 -1）
                    navigator?.navigateSafely(
                        com.yenaly.han1meviewer.ui.navigation.VideoRoute("-1", url)
                    )
                },
                imageLoader = imageLoader,
            )
        }
    }

    imageViewerState?.let { viewer ->
        PreviewImageViewerDialog(
            imageUrls = viewer.imageUrls,
            initialPage = viewer.initialPage,
            onDismiss = { imageViewerState = null },
            imageLoader = imageLoader,
        )
    }
}

/** 详情无状态内容：只吃 [GetchuPreviewDetail] 与回调，供截图与回归使用。 */
@Composable
fun CouiGetchuDetailContent(
    detail: GetchuPreviewDetail,
    onOpenImage: (Int, List<String>) -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToVideoUrl: (String) -> Unit,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(CouiDimens.Space16),
) {
    val uriHandler = LocalUriHandler.current
    val scheme = CouiTheme.colorScheme
    // 与 HyperOS 一致：优先用解析出的段落，缺失时退回商品简介。
    val sections = detail.sections.ifEmpty {
        detail.description?.takeIf { it.isNotBlank() }?.let { description ->
            listOf(GetchuPreviewDetail.TextSection(title = "商品紹介", body = description))
        }.orEmpty()
    }
    val sampleImageKeys = remember(detail.sampleImages) {
        detail.sampleImages.occurrenceKeys { it }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        enableItemAnimation = false,
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CouiPageCardShape)
                    .background(scheme.card),
            ) {
                Box(Modifier.fillMaxWidth().height(260.dp)) {
                    CouiGetchuCover(
                        url = detail.coverUrl,
                        contentDescription = detail.title,
                        imageLoader = imageLoader,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // 标题压在封面下沿，靠渐变保证白字可读。
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, HanimeImageOverlay.Scrim)
                                )
                            )
                    )
                    SelectionContainer(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(CouiDimens.Space14)
                    ) {
                        CouiText(
                            text = detail.title,
                            kind = CouiTextKind.ItemTitle,
                            color = HanimeImageOverlay.Content,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(CouiDimens.Space14),
                    verticalArrangement = Arrangement.spacedBy(CouiDimens.Space6),
                ) {
                    detail.brand?.let { brand ->
                        CouiText(
                            text = "${stringResource(R.string.brand)}: $brand",
                            kind = CouiTextKind.ItemSummary,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    detail.releaseDate?.let { date ->
                        CouiText(
                            text = "${stringResource(R.string.release_date)}: $date",
                            kind = CouiTextKind.ItemSummary,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    detail.price?.let { price ->
                        CouiText(
                            text = price,
                            kind = CouiTextKind.ItemTitle,
                            color = scheme.accent,
                        )
                    }
                }
            }
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
                detail.videoUrls.firstOrNull()?.let { firstUrl ->
                    CouiActionCapsule(
                        text = stringResource(R.string.play_trailer),
                        filled = true,
                        onClick = { onNavigateToVideoUrl(firstUrl) },
                    )
                }
                CouiActionCapsule(
                    text = stringResource(R.string.jump_to_webpage),
                    filled = false,
                    onClick = { uriHandler.openUri(detail.productUrl) },
                )
                // 第二个及以后的预告片：逐行列出，与 HyperOS 的多预告片行为一致。
                detail.videoUrls.drop(1).forEachIndexed { index, url ->
                    CouiActionCapsule(
                        text = "${stringResource(R.string.play_trailer)} ${index + 2}",
                        filled = false,
                        onClick = { onNavigateToVideoUrl(url) },
                    )
                }
            }
        }

        items(sections, key = { it.title }) { section ->
            Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space6)) {
                CouiText(
                    text = getchuTextSectionTitle(section.title),
                    kind = CouiTextKind.GroupTitle,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = CouiDimens.Space4),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CouiPageCardShape)
                        .background(scheme.card)
                        .padding(CouiDimens.Space14),
                ) {
                    SelectionContainer {
                        CouiText(
                            text = section.body,
                            kind = CouiTextKind.ItemSummary,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (detail.sampleImages.isNotEmpty()) {
            item(key = "samples") {
                Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
                    CouiGetchuSectionTitle(stringResource(R.string.getchu_preview_detail))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
                        enableItemAnimation = false,
                    ) {
                        itemsIndexed(detail.sampleImages, key = { index, _ -> sampleImageKeys[index] }) { index, url ->
                            val sampleInteraction = remember(sampleImageKeys[index]) { MutableInteractionSource() }
                            CouiGetchuCover(
                                url = url,
                                contentDescription = stringResource(
                                    R.string.checkin_audit_sample_image,
                                    index + 1
                                ),
                                imageLoader = imageLoader,
                                modifier = Modifier
                                    .width(150.dp)
                                    .height(96.dp)
                                    .clip(CouiMediaThumbShape)
                                    .couiButtonFeedback(CouiTheme.isDark, sampleInteraction)
                                    .clickable(
                                        interactionSource = sampleInteraction,
                                        indication = null,
                                        role = Role.Button,
                                    ) { onOpenImage(index, detail.sampleImages) },
                            )
                        }
                    }
                }
            }
        }

        val related = detail.relatedItems.ifEmpty { detail.seriesItems }
        if (related.isNotEmpty()) {
            item(key = "related") {
                CouiGetchuRelatedRow(
                    title = stringResource(R.string.getchu_series),
                    items = related,
                    onNavigateToDetail = onNavigateToDetail,
                    imageLoader = imageLoader,
                )
            }
        }
    }
}

/**
 * 整行动作胶囊。
 *
 * COUI-Kit 没有通用按钮组件，这里按其圆角与按压反馈规范拼装：
 * [filled] 为真时用强调色底 + onAccent 文字（主操作），否则用卡片底色（次操作）。
 */
@Composable
private fun CouiActionCapsule(
    text: String,
    filled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(
                minWidth = CouiDimens.MinTouchTarget,
                minHeight = CouiDimens.MinTouchTarget,
            )
            .clip(CouiCapsuleShape)
            .background(if (filled) scheme.accent else scheme.container)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = CouiDimens.Space20, vertical = CouiDimens.Space12),
        contentAlignment = Alignment.Center,
    ) {
        CouiText(
            text = text,
            kind = CouiTextKind.ItemTitle,
            color = if (filled) scheme.onAccent else scheme.onSurface,
        )
    }
}