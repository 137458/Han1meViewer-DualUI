// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.component.feedback

import android.content.Context
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.network.NetworkError
import com.yenaly.han1meviewer.logic.network.NetworkErrorAdvice

/**
 * 把 logic 层的 [NetworkError] 接进既有反馈通道（[GlobalToasts] / [ActionPrompts]）。
 *
 * 判定与文案都在 logic 层，这里只做「分类 → 通道」的转换：
 * - [GlobalToasts] 的强调色由建议动作决定，文案取自既有 string 资源；
 * - 可重试的失败额外给一条带「重试」操作的底部提示，用户不必退出去再点一次。
 *
 * 这里只新增函数：既有的 NetworkRepo 抛错与页面错误态签名一律不动。
 */

/** 能自行恢复的失败用警告色，需要用户干预的用错误色。 */
internal fun NetworkErrorAdvice.toToastLevel(): GlobalToasts.ToastLevel = when (this) {
    NetworkErrorAdvice.RETRY,
    NetworkErrorAdvice.WAIT,
    NetworkErrorAdvice.SWITCH_NETWORK -> GlobalToasts.ToastLevel.WARNING

    NetworkErrorAdvice.FEEDBACK -> GlobalToasts.ToastLevel.ERROR
}

/**
 * 用 Toast 展示一次网络失败。
 *
 * 不可重试的失败停留更久，因为用户需要读清楚「内容不存在 / 结构解析失败」这类结论。
 */
fun NetworkError.showToast(context: Context) {
    GlobalToasts.show(
        message = context.getString(messageRes),
        level = advice.toToastLevel(),
        durationMillis = if (isRetryable) {
            GlobalToasts.ToastDuration.NORMAL.millis
        } else {
            GlobalToasts.ToastDuration.LONG.millis
        },
    )
}

/**
 * 可重试的失败再补一条带「重试」操作的底部提示。
 *
 * @return 是否真的弹出了提示；不可重试时返回 false，交给页面显示错误态。
 */
fun NetworkError.showRetryPrompt(context: Context, onRetry: () -> Unit): Boolean {
    if (!isRetryable) return false
    ActionPrompts.show(
        message = context.getString(messageRes),
        actionLabel = context.getString(R.string.retry),
        onAction = onRetry,
    )
    return true
}
