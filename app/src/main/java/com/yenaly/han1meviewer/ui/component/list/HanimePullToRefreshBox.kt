package com.yenaly.han1meviewer.ui.component.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        pullToRefreshState = state,
        // 只让位指示器，不缩进内容：与 CollapsingHeaderBox 的顶栏让位配合
        contentPadding = PaddingValues(top = indicatorTopPadding),
        topAppBarScrollBehavior = scrollBehavior,
        color = MiuixTheme.colorScheme.primary,
        // Miuix 的指示器自带一行状态文案；本项目的下拉刷新一直是无文案的纯指示器，
        // 这里把文案字号收为 0，保持与既有页面一致的观感。
        refreshTexts = listOf(""),
        refreshTextStyle = TextStyle(fontSize = 0.sp, lineHeight = 0.sp),
    ) {
        Box { content() }
    }
}
