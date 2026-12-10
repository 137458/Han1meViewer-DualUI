// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.util.net.toNetworkErrorMessageRes

/** 页面状态到 COUI 展示分支的枚举；纯值类型，便于脱离组合环境做单测。 */
internal enum class CouiPageBranch {
    /** 有数据：直接渲染内容。 */
    Content,

    /** 有数据但刷新失败：渲染缓存内容，并在顶部叠加错误条。 */
    ContentWithError,

    /** 首次加载中。 */
    Loading,

    /** 无数据（含分页到底）。 */
    Empty,

    /** 加载失败且无缓存。 */
    Error,
}

/**
 * [PageState] → 展示分支的唯一映射。
 *
 * [PageState.Error] 携带 [PageState.Error.cachedInfo] 时仍算"有数据"，走
 * [CouiPageBranch.ContentWithError]；没有缓存才是纯错误态。
 */
internal fun <T> couiPageBranchOf(state: PageState<T>): CouiPageBranch = when (state) {
    is PageState.Success -> CouiPageBranch.Content
    is PageState.Error -> if (state.cachedInfo != null) {
        CouiPageBranch.ContentWithError
    } else {
        CouiPageBranch.Error
    }

    PageState.Loading -> CouiPageBranch.Loading
    PageState.Empty, PageState.NoMoreData -> CouiPageBranch.Empty
}

/** 首次加载态：居中环形进度 + 可选提示。 */
@Composable
fun CouiLoadingState(modifier: Modifier = Modifier, message: String? = null) {
    Column(
        modifier = modifier.fillMaxSize().padding(CouiDimens.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CouiLoadingIndicator()
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(CouiDimens.Space12))
            Text(
                text = message,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 环形进度指示器。
 *
 * COUI-Kit 没有通用不确定进度组件（ConicGlowProgressBar 是歌曲进度且需 API 33），
 * 因此用基础 Canvas 绘制一段旋转圆弧，只占用主题强调色，不引入额外依赖。
 */
@Composable
private fun CouiLoadingIndicator(modifier: Modifier = Modifier) {
    val color = CouiTheme.colorScheme.accent
    val transition = rememberInfiniteTransition(label = "couiLoading")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "rotation",
    )
    val sweep by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sweep",
    )
    Canvas(modifier.size(32.dp)) {
        val stroke = CouiDimens.Space3.toPx()
        drawArc(
            color = color,
            startAngle = rotation,
            sweepAngle = sweep * 360f,
            useCenter = false,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

/** 空态：主提示 + 可选副提示。 */
@Composable
fun CouiEmptyState(modifier: Modifier = Modifier, hint: String, subHint: String = "") {
    Column(
        modifier = modifier.fillMaxSize().padding(CouiDimens.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = hint, kind = CouiTextKind.ItemTitle)
        if (subHint.isNotBlank()) {
            Spacer(Modifier.height(CouiDimens.Space8))
            Text(
                text = subHint,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 错误态：错误文案 + 可选重试。
 *
 * 文案优先级：[message]（调用方已本地化）→ [throwable]（经 [toNetworkErrorMessageRes] 映射为
 * 本地化文案，与 HyperOS 侧 PageContent 同一口径）→ 通用 [R.string.load_failed]。
 * 不要直接把 `throwable.message` 交给这里，那是英文技术文本。
 */
@Composable
fun CouiErrorState(
    modifier: Modifier = Modifier,
    message: String? = null,
    throwable: Throwable? = null,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(CouiDimens.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message?.takeIf { it.isNotBlank() }
                ?: throwable?.let { stringResource(it.toNetworkErrorMessageRes()) }
                ?: stringResource(R.string.load_failed),
            kind = CouiTextKind.ItemTitle,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (onRetry != null) {
            Spacer(Modifier.height(CouiDimens.Space16))
            CouiRetryButton(onRetry)
        }
    }
}

/** 强调色胶囊重试按钮；COUI-Kit 未提供通用按钮组件，这里按其圆角与按压反馈规则拼装。 */
@Composable
private fun CouiRetryButton(onRetry: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val dark = CouiTheme.isDark
    val scheme = CouiTheme.colorScheme
    Box(
        Modifier
            .defaultMinSize(minWidth = 88.dp, minHeight = CouiDimens.MinTouchTarget)
            .clip(CouiShape(CouiDimens.Space20, 3f))
            .background(scheme.accent)
            .couiButtonFeedback(dark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onRetry,
            )
            .padding(horizontal = CouiDimens.Space20, vertical = CouiDimens.Space8),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = stringResource(R.string.retry), kind = CouiTextKind.ItemTitle, color = scheme.onAccent)
    }
}

/**
 * [PageState] 宿主：按 [couiPageBranchOf] 的分支渲染内容、加载、空态与错误。
 *
 * 有缓存数据的刷新失败不清空页面，只在内容上方叠加错误条。
 */
@Composable
fun <T> CouiPageStateHost(
    state: PageState<T>,
    modifier: Modifier = Modifier,
    emptyHint: String,
    loadingMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    content: @Composable (T) -> Unit,
) {
    val info = state.dataOrNull
    when (couiPageBranchOf(state)) {
        CouiPageBranch.Content -> if (info != null) {
            Box(modifier) { content(info) }
        } else {
            CouiEmptyState(modifier = modifier, hint = emptyHint)
        }

        CouiPageBranch.ContentWithError -> if (info != null) {
            Column(modifier.fillMaxSize()) {
                CouiErrorBar(
                    throwable = (state as? PageState.Error)?.throwable,
                    onRetry = onRetry,
                )
                Box(Modifier.weight(1f)) { content(info) }
            }
        } else {
            CouiErrorState(
                modifier = modifier,
                throwable = (state as? PageState.Error)?.throwable,
                onRetry = onRetry,
            )
        }

        CouiPageBranch.Loading -> CouiLoadingState(modifier = modifier, message = loadingMessage)
        CouiPageBranch.Empty -> CouiEmptyState(modifier = modifier, hint = emptyHint)
        CouiPageBranch.Error -> CouiErrorState(
            modifier = modifier,
            throwable = (state as? PageState.Error)?.throwable,
            onRetry = onRetry,
        )
    }
}

/** 缓存内容顶部的错误条：一行错误文案 + 可选重试。 */
@Composable
private fun CouiErrorBar(throwable: Throwable?, onRetry: (() -> Unit)?) {
    val interaction = remember { MutableInteractionSource() }
    val dark = CouiTheme.isDark
    val scheme = CouiTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().background(scheme.card).padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = throwable?.let { stringResource(it.toNetworkErrorMessageRes()) }
                ?: stringResource(R.string.load_failed),
            kind = CouiTextKind.ItemSummary,
            color = scheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (onRetry != null) {
            Spacer(Modifier.width(CouiDimens.Space12))
            // 错误条只有一行高，文字按钮本身撑不到 48dp，用最小触达区包裹后仍保持文字居中。
            Box(
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = CouiDimens.MinTouchTarget,
                        minHeight = CouiDimens.MinTouchTarget,
                    )
                    .clip(CouiShape(CouiDimens.Space12, 3f))
                    .couiButtonFeedback(dark, interaction)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = onRetry,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.retry),
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.accent,
                )
            }
        }
    }
}
