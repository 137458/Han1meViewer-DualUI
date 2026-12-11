package com.yenaly.han1meviewer.ui.getchu.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.yenaly.han1meviewer.ui.component.list.lazy.occurrenceKeys
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.getchu.GetchuPreviewDetail
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyRow
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeGetchuPreviewDetail
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GetchuPreviewDetailContent(
    detail: GetchuPreviewDetail,
    onOpenImage: (Int, List<String>) -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToVideoUrl: (String) -> Unit,
    imageLoader: ImageLoader,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val uriHandler = LocalUriHandler.current
    val sampleImageKeys = remember(detail.sampleImages) { detail.sampleImages.occurrenceKeys { it } }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        contentPadding = PaddingValues(
            start = SpacingMedium,
            end = SpacingMedium,
            top = contentPadding.calculateTopPadding() + SpacingMedium,
            bottom = contentPadding.calculateBottomPadding() + SpacingMedium,
        ),
        verticalArrangement = Arrangement.spacedBy(SpacingMedium),
    ) {
        item {
            Card(
                cornerRadius = CardDefaults.CornerRadius,
                insideMargin = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    ) {
                        AsyncImage(
                            model = getchuImageRequest(detail.coverUrl),
                            imageLoader = imageLoader,
                            contentDescription = detail.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            placeholder = painterResource(R.drawable.h_chan_loading),
                            error = painterResource(R.drawable.h_chan_load_failed)
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    // 封面遮罩固定压黑：文字是白色，遮罩若跟随主题在深色下变成
                                    // 半透明白，白字压浅底就读不出来。图片上的前景不随明暗反转。
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.8f)
                                        )
                                    )
                                )
                        )

                        SelectionContainer(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = detail.title,
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            detail.brand?.let {
                                Text(
                                    text = "${stringResource(R.string.brand)}: $it",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                            detail.releaseDate?.let {
                                Text(
                                    text = "${stringResource(R.string.release_date)}: $it",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                            detail.price?.let {
                                Text(
                                    text = it,
                                    style = MiuixTheme.textStyles.title2,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.primary // 价格高亮
                                )
                            }
                        }

                        HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (detail.videoUrls.isNotEmpty()) {
                                Button(
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigateToVideoUrl(detail.videoUrls.first()) },
                                    insideMargin = PaddingValues(vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.play_trailer),
                                        color = MiuixTheme.colorScheme.onPrimary,
                                    )
                                }
                            }

                            // 次级操作：M3 OutlinedButton 换成 Miuix Card(onClick) 承载（无描边按钮）
                            Card(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 16.dp,
                                insideMargin = PaddingValues(vertical = 12.dp),
                                onClick = { uriHandler.openUri(detail.productUrl) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceContainer,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.jump_to_webpage),
                                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                                    )
                                }
                            }
                        }

                        if (detail.videoUrls.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                detail.videoUrls.drop(1).forEachIndexed { index, url ->
                                    // 次级操作：M3 TextButton 换成 Miuix Card(onClick)
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 16.dp,
                                        insideMargin = PaddingValues(vertical = 12.dp),
                                        onClick = { onNavigateToVideoUrl(url) },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayCircleOutline,
                                                contentDescription = null,
                                                tint = MiuixTheme.colorScheme.onSurfaceContainer,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "${stringResource(R.string.play_trailer)} ${index + 2}",
                                                color = MiuixTheme.colorScheme.onSurfaceContainer,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val textSections = detail.sections.ifEmpty {
            detail.description
                ?.takeIf { it.isNotBlank() }
                ?.let { description ->
                    listOf(
                        GetchuPreviewDetail.TextSection(
                            title = "商品紹介",
                            body = description,
                        )
                    )
                }
                .orEmpty()
        }
        items(textSections, key = { it.title }) { section ->
            GetchuTextSection(section = section)
        }

        if (detail.sampleImages.isNotEmpty()) {
            item {
                Column {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(
                            detail.sampleImages,
                            key = { index, _ -> sampleImageKeys[index] }) { index, url ->
                            Card(
                                onClick = { onOpenImage(index, detail.sampleImages) },
                                cornerRadius = 16.dp,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                AsyncImage(
                                    model = getchuImageRequest(url),
                                    imageLoader = imageLoader,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .width(150.dp)
                                        .height(96.dp),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                        }
                    }
                }
            }
        }

        val relatedItems = detail.relatedItems.ifEmpty { detail.seriesItems }
        if (relatedItems.isNotEmpty()) {
            item {
                GetchuRelatedRow(
                    title = stringResource(R.string.getchu_series),
                    items = relatedItems,
                    onNavigateToDetail = onNavigateToDetail,
                    imageLoader = imageLoader
                )
            }
        }
    }
}


@Preview
@Composable
private fun GetchuPreviewDetailContentPreview() {
    ComponentPreview {
        val context = LocalContext.current
        GetchuPreviewDetailContent(
            detail = fakeGetchuPreviewDetail,
            onOpenImage = { _, _ -> },
            onNavigateToDetail = {},
            onNavigateToVideoUrl = {},
            imageLoader = ImageLoader(context).newBuilder().build()
        )
    }
}
