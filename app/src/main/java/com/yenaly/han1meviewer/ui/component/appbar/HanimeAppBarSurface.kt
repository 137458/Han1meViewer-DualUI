package com.yenaly.han1meviewer.ui.component.appbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 顶栏背景容器，双皮肤共用同一份取色逻辑。
 *
 * 颜色统一读 [MiuixTheme.colorScheme]：HyperOS 直接就是 Miuix 视觉，ColorOS 的色板由
 * CouiSkinTheme 从同一份 Colors 派生，因此不需要再分叉。
 *
 * 滚动反馈只动画「重叠比例」这个与主题无关的 Float，颜色直接从当前色板取，主题切换时
 * 不会起第二段补间。
 */
@Composable
fun HanimeAppBarSurface(
    modifier: Modifier = Modifier,
    scrollBehavior: ScrollBehavior? = null,
    content: @Composable () -> Unit,
) {
    // 与 Miuix 顶栏内部判定一致，阈值放宽到约 3dp：慢拖停在离顶部几个像素处也算到顶
    val overlapped by remember(scrollBehavior) {
        derivedStateOf { (scrollBehavior?.state?.overlappedFraction ?: 0f) > 0.05f }
    }
    val tint by animateFloatAsState(if (overlapped) 1f else 0f, label = "appBarTint")

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = lerp(
            MiuixTheme.colorScheme.surface,
            MiuixTheme.colorScheme.surfaceContainer,
            tint,
        ),
    ) {
        content()
    }
}
