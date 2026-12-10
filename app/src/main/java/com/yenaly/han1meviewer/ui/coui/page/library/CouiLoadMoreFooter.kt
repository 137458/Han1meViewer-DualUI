// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isLoadingNextPage
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens

/** 页脚文案与可点性；null 表示当前没有要展示的状态。 */
private data class CouiLoadMoreLabel(val text: String, val clickable: Boolean, val color: Color)

/**
 * COUI 分页页脚：加载中 / 加载失败可重试 / 已加载完。
 *
 * 与 HyperOS 的 LoadMoreFooter 语义一致，只把载体换成 COUI 文本与配色；
 * 触发下一页仍由 ui.component.list.lazy 的 LoadMoreEffect 负责。
 */
@Composable
fun CouiLoadMoreFooter(
    state: PageState<PagedList<*>>,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val label = couiLoadMoreLabel(state, onRetry != null) ?: return
    // 重试入口与同页 COUI 组件统一走库的按压反馈，避免在 ColorOS 皮肤下继承 Miuix 的指示器（T-g-16）。
    val interaction = remember { MutableInteractionSource() }
    val click = if (label.clickable && onRetry != null) {
        Modifier
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
            ) { onRetry() }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(click)
            .padding(vertical = CouiDimens.Space16),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label.text, kind = CouiTextKind.ItemSummary, color = label.color)
    }
}

/** 状态 → 文案的纯映射；读字符串与配色需要在组合环境，因此单独成 composable 函数。 */
@Composable
private fun couiLoadMoreLabel(
    state: PageState<PagedList<*>>,
    hasRetry: Boolean,
): CouiLoadMoreLabel? {
    val scheme = CouiTheme.colorScheme
    val paged = state.dataOrNull
    return when {
        state is PageState.Error -> CouiLoadMoreLabel(
            text = stringResource(R.string.load_failed_retry),
            clickable = hasRetry,
            color = scheme.accent,
        )

        state is PageState.Loading || state.isLoadingNextPage -> CouiLoadMoreLabel(
            text = stringResource(R.string.loading),
            clickable = false,
            color = scheme.onSurfaceVariant,
        )

        paged != null && !paged.hasMore -> CouiLoadMoreLabel(
            text = stringResource(R.string.load_complete_with_pages, paged.page),
            clickable = false,
            color = scheme.onSurfaceVariant,
        )

        else -> null
    }
}
