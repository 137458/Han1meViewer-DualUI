package com.yenaly.han1meviewer.ui.component.appbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import top.yukonga.miuix.kmp.basic.Surface as MiuixSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 顶栏背景容器，按皮肤走两套取色。
 *
 * HYPEROS 读 [MiuixTheme.colorScheme]（Miuix 壳层），COLOROS 读 [MaterialTheme.colorScheme]
 * （配色由 CouiSkinTheme 决定，保持既有 ColorOS 视觉）。
 *
 * [TopAppBar] 内部会对自己的 containerColor 再做一次 animateColorAsState，主题补间期间每帧
 * retarget、必然滞后；这里把顶栏容器设为透明，由外层 Surface 画背景。
 *
 * 滚动反馈只动画「重叠比例」这个与主题无关的 Float，颜色直接从当前配色方案取，主题切换时
 * 不会起第二段补间。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HanimeAppBarSurface(
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    content: @Composable () -> Unit,
) {
    // 与 M3 TopAppBar 内部判定一致，阈值放宽到约 3dp：慢拖停在离顶部几个像素处也算到顶
    val overlapped by remember(scrollBehavior) {
        derivedStateOf { (scrollBehavior?.state?.overlappedFraction ?: 0f) > 0.05f }
    }
    val tint by animateFloatAsState(if (overlapped) 1f else 0f, label = "appBarTint")

    when (LocalUiSkin.current) {
        UiSkin.COLOROS -> Surface(
            modifier = modifier.fillMaxWidth(),
            color = lerp(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.surfaceContainer,
                tint,
            ),
            // lerp 的中间色不在 scheme 里，contentColorFor 会返回 Unspecified，显式指定
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            content()
        }

        UiSkin.HYPEROS -> MiuixSurface(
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
}

/**
 * 透明容器 + 显式内容色。显式传色可以保证顶栏文字/图标始终跟着当前动画中的
 * ColorScheme，而不是依赖 TopAppBarDefaults 的默认颜色解析。仅供 COLOROS 分支使用。
 */
@Composable
fun hanimeTopAppBarColors(): TopAppBarColors =
    TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent,
        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor = MaterialTheme.colorScheme.onSurface,
        subtitleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
