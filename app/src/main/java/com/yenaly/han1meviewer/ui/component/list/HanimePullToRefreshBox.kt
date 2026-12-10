package com.yenaly.han1meviewer.ui.component.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.PullToRefreshState
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全局统一的下拉刷新容器：Miuix [PullToRefresh]，双皮肤共用同一实现。
 * 页面不要直接用 PullToRefresh 或 Modifier.pullToRefresh。
 *
 * @param state 下拉刷新的视觉状态，调用方一般用默认值即可
 * @param enabled 为 false 时只渲染内容、不挂下拉手势（例如登录页这类不可刷新的页面）
 * @param indicatorTopPadding 指示器距容器顶部的让位，配合
 *   [com.yenaly.han1meviewer.ui.component.layout.CollapsingHeaderBox] 让指示器从条的下方滑出
 */
@Composable
fun HanimePullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: PullToRefreshState = rememberPullToRefreshState(),
    enabled: Boolean = true,
    indicatorTopPadding: Dp = 0.dp,
    scrollBehavior: ScrollBehavior? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    if (!enabled) {
        Box(modifier = modifier) { content() }
        return
    }
    // 指示器的三态文案：Miuix 指示器自带一行状态文本，此处按「下拉 / 松开 / 刷新中」下发本地化文案，
    // 读屏用户据此得到状态（原先文案为空串且字号 0，三态均无任何可读内容）。
    val refreshTexts = listOf(
        stringResource(R.string.pull_to_refresh_pulling),
        stringResource(R.string.pull_to_refresh_release),
        stringResource(R.string.pull_to_refresh_refreshing),
    )
    val liveStateText = when {
        isRefreshing -> refreshTexts[2]
        else -> refreshTexts[0]
    }
    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        // 状态文本随刷新开始/结束变化：liveRegion 让读屏在状态切换时主动播报，
        // 不必等用户去逐个聚焦指示器。
        modifier = modifier.semantics {
            liveRegion = LiveRegionMode.Polite
            stateDescription = liveStateText
        },
        pullToRefreshState = state,
        // 只让位指示器，不缩进内容：与 CollapsingHeaderBox 的顶栏让位配合
        contentPadding = PaddingValues(top = indicatorTopPadding),
        topAppBarScrollBehavior = scrollBehavior,
        color = MiuixTheme.colorScheme.primary,
        refreshTexts = refreshTexts,
        // 不再覆盖 refreshTextStyle：沿用库默认字号，文案才真正可见。
    ) {
        Box { content() }
    }
}
