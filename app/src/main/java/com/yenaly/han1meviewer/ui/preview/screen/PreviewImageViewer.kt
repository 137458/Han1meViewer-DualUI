package com.yenaly.han1meviewer.ui.preview.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 预览图片查看器弹窗。支持翻页浏览、双击/双指缩放。
 *
 * 皮肤例外（T-00-C5）：COUI 没有全屏图片查看器容器（库的 Dialog / BottomSheet 都是内容面板，
 * 不能承担全屏手势层），本窗口两皮肤共用同一个裸 [Dialog] + 自绘全屏层，不按皮肤分派。
 *
 * @param imageUrls 图片 URL 列表
 * @param initialPage 初始展示的图片索引
 * @param onDismiss 关闭回调
 */
@Composable
fun PreviewImageViewerDialog(
    imageUrls: List<String>,
    initialPage: Int,
    onDismiss: () -> Unit,
    imageLoader: ImageLoader? = null,
) {
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { imageUrls.size.coerceAtLeast(1) })
    var isCurrentImageZoomed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val resolvedImageLoader = imageLoader ?: SingletonImageLoader.get(context)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MiuixTheme.colorScheme.surface,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                    userScrollEnabled = !isCurrentImageZoomed,
                    verticalAlignment = Alignment.CenterVertically,
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize(),
                    ) {
                        AsyncImage(
                            model = imageUrls[page],
                            imageLoader = resolvedImageLoader,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = 0.24f },
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MiuixTheme.colorScheme.surface.copy(alpha = 0.18f),
                                            MiuixTheme.colorScheme.surface.copy(alpha = 0.42f),
                                        )
                                    )
                                )
                        )
                        // 中间这层 Fit 全幅图与顶层 ZoomablePreviewImage 几何完全一致、
                        // 100% 被遮挡，纯属重复解码，已移除；氛围背景只保留淡影 + 渐变
                        ZoomablePreviewImage(
                            imageUrl = imageUrls[page],
                            imageLoader = resolvedImageLoader,
                            isActivePage = pagerState.currentPage == page,
                            onZoomStateChange = { zoomed ->
                                if (pagerState.currentPage == page) {
                                    isCurrentImageZoomed = zoomed
                                }
                            },
                            onDismiss = onDismiss,
                        )
                    }
                }

                LaunchedEffect(pagerState.currentPage) {
                    isCurrentImageZoomed = false
                }

                HanimeIconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        // 独立 Dialog 窗口（decorFitsSystemWindows = false），不在主外壳内，
                        // 系统栏避让只能由本窗口自己承担。
                        .statusBarsPadding()
                        .padding(16.dp)
                        .background(
                            MiuixTheme.colorScheme.surface.copy(alpha = 0.72f),
                            CircleShape
                        ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                        contentDescription = stringResource(R.string.back),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }

                if (imageUrls.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            // 同上：全屏图片查看器是独立窗口，页码条自己让出导航栏高度。
                            .navigationBarsPadding()
                            .padding(bottom = 24.dp)
                            .background(
                                MiuixTheme.colorScheme.surface.copy(alpha = 0.72f),
                                RoundedCornerShape(currentSkinShapes().capsuleCorner)
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        repeat(imageUrls.size) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 8.dp else 6.dp)
                                    .background(
                                        color = if (selected) Color.White else Color.White.copy(
                                            alpha = 0.45f
                                        ),
                                        shape = CircleShape,
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${pagerState.currentPage + 1}/${imageUrls.size}",
                            color = MiuixTheme.colorScheme.onSurface,
                            style = MiuixTheme.textStyles.footnote2,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 可缩放的预览图片组件。
 *
 * @param imageUrl 图片 URL
 * @param isActivePage 是否为当前活跃页
 * @param onZoomStateChange 缩放状态变化回调
 * @param onDismiss 单击关闭回调
 */
@Composable
fun ZoomablePreviewImage(
    imageUrl: String,
    isActivePage: Boolean,
    onZoomStateChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    imageLoader: ImageLoader,
) {
    // 手势回调只在 pointerInput 的 key 变化时重建，用局部 var 会被旧快照捕获；
    // 缩放与位移放进状态对象，由回调每次读最新值
    val scaleState = remember(imageUrl) { mutableFloatStateOf(1f) }
    val offsetState = remember(imageUrl) { mutableStateOf(Offset.Zero) }
    val zoomed = scaleState.floatValue > 1.01f

    LaunchedEffect(zoomed, isActivePage) {
        if (isActivePage) {
            onZoomStateChange(zoomed)
        }
    }

    AsyncImage(
        model = imageUrl,
        imageLoader = imageLoader,
        contentDescription = null,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(imageUrl, zoomed) {
                detectTapGestures(
                    onTap = {
                        if (!zoomed) onDismiss()
                    },
                    onDoubleTap = {
                        if (scaleState.floatValue > 1.01f) {
                            scaleState.floatValue = 1f
                            offsetState.value = Offset.Zero
                        } else {
                            scaleState.floatValue = 2f
                        }
                    },
                )
            }
            .then(
                if (zoomed) {
                    Modifier.pointerInput(imageUrl) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scaleState.floatValue * zoom).coerceIn(1f, 4f)
                            scaleState.floatValue = newScale
                            offsetState.value = if (newScale <= 1f) {
                                Offset.Zero
                            } else {
                                clampZoomPan(
                                    offset = offsetState.value + pan,
                                    scale = newScale,
                                    containerWidth = size.width.toFloat(),
                                    containerHeight = size.height.toFloat(),
                                )
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                scaleX = scaleState.floatValue
                scaleY = scaleState.floatValue
                translationX = offsetState.value.x
                translationY = offsetState.value.y
            },
        contentScale = ContentScale.Fit,
    )
}

/**
 * 缩放拖动后的位移钳制。
 *
 * [scale] 倍下最多只能移动「多出来的那一半」，否则可以把图片拖到完全离开
 * 可视区，且只能靠双击复位才拖得回来。
 */
internal fun clampZoomPan(
    offset: Offset,
    scale: Float,
    containerWidth: Float,
    containerHeight: Float,
): Offset {
    if (scale <= 1f) return Offset.Zero
    val maxX = (scale - 1f) * containerWidth / 2f
    val maxY = (scale - 1f) * containerHeight / 2f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY),
    )
}
