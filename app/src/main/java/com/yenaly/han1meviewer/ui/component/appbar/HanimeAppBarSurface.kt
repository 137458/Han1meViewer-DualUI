package com.yenaly.han1meviewer.ui.component.appbar

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * Miuix 顶部渐变模糊背景容器。
 *
 * 与官方 `GlassTopAppBar` (`ProgressiveTopAppBarBand`) 保持同一视觉与降级策略：
 * - API 33+ 且传入非空 [backdrop] 时，使用 `progressiveTextureBlur(blurRadius = 32f, curve = 0.6f)`
 *   并叠加 6 段 `surface` 垂直渐变 scrim；
 * - API 31–32 或无 [backdrop] 时，降级为 `GlassTopAppBarDefaults.bandBrush(surface)` 垂直渐隐带；
 * - 背景带向下多延伸 [bandOverhang]（默认 10dp），不增加顶栏自身布局或触摸高度。
 */
/** 判断是否可安全启用 Miuix RuntimeShader 模糊与液态玻璃效果（跳过不支持 AGSL 复杂语法的 Robolectric JVM 环境）。 */
internal fun isLiveBlurShaderSupported(): Boolean =
    isRuntimeShaderSupported() && !Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

@Composable
fun HanimeAppBarSurface(
    modifier: Modifier = Modifier,
    scrollBehavior: ScrollBehavior? = null,
    backdrop: Backdrop? = null,
    bandOverhang: Dp = GlassTopAppBarDefaults.BandOverhang,
    content: @Composable () -> Unit,
) {
    val overlapped by remember(scrollBehavior) {
        derivedStateOf {
            if (scrollBehavior == null) {
                true
            } else {
                scrollBehavior.state.overlappedFraction > 0.05f ||
                    scrollBehavior.state.contentOffset < -1f
            }
        }
    }
    val bandProgress by animateFloatAsState(
        targetValue = if (overlapped) 1f else 0f,
        label = "appBarBlurProgress",
    )
    val surfaceColor = MiuixTheme.colorScheme.surface
    val rawBackdrop = backdrop?.takeIf { isLiveBlurShaderSupported() }
    val progressiveGradient = remember {
        ProgressiveBlur.Top.copy(startFraction = 0.55f, curve = 0.6f)
    }
    val scrimBrush = remember(surfaceColor) {
        Brush.verticalGradient(
            0f to surfaceColor.copy(alpha = 0.56f),
            0.25f to surfaceColor.copy(alpha = 0.48f),
            0.5f to surfaceColor.copy(alpha = 0.34f),
            0.72f to surfaceColor.copy(alpha = 0.16f),
            0.88f to surfaceColor.copy(alpha = 0.05f),
            1f to Color.Transparent,
        )
    }
    val fallbackBrush = remember(surfaceColor) {
        GlassTopAppBarDefaults.bandBrush(surfaceColor)
    }
    val density = LocalDensity.current
    val overhangPx = with(density) { bandOverhang.toPx().coerceAtLeast(0f) }

    Layout(
        modifier = modifier
            .fillMaxWidth()
            // 空白区域消费点击，防止穿透到底下滚过的列表项。
            .pointerInput(Unit) {},
        content = {
            if (rawBackdrop != null) {
                val bandActive = bandProgress > 0.001f
                Box(
                    modifier = Modifier
                        .graphicsLayer { alpha = bandProgress }
                        .progressiveTextureBlur(
                            backdrop = rawBackdrop,
                            shape = RectangleShape,
                            gradient = progressiveGradient,
                            blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                            enabled = bandActive,
                        )
                        .drawWithContent {
                            drawContent()
                            if (bandActive) {
                                drawRect(brush = scrimBrush)
                            }
                        },
                )
            } else {
                Box(
                    modifier = Modifier
                        .graphicsLayer { alpha = bandProgress }
                        .drawBehind {
                            drawRect(brush = fallbackBrush)
                        },
                )
            }
            content()
        },
    ) { measurables, constraints ->
        val foreground = measurables[1].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = constraints.constrainWidth(foreground.width)
        val height = constraints.constrainHeight(foreground.height)
        val bandHeight = (height + overhangPx).roundToInt().coerceAtLeast(height)
        val background = measurables[0].measure(Constraints.fixed(width, bandHeight))
        layout(width, height) {
            background.placeRelative(0, 0)
            foreground.placeRelative(0, 0)
        }
    }
}
