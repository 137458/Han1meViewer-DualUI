// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.library

import com.yenaly.han1meviewer.logic.model.OnlineWatchHistorySort

/**
 * C2 内容库 / 观看历史页面的纯计算。
 *
 * 这些函数不碰 Compose、不碰 Android、也不持有任何页面状态，因此可以脱离组合环境单测；
 * 页面文件只负责把它们接到 COUI 组件上。
 */

/** 内容库入口网格的间距、最小卡宽与左右留白（dp）。 */
internal const val CouiLibraryGridItemSpacingDp = 12f
internal const val CouiLibraryGridMinCardWidthDp = 150f
internal const val CouiLibraryGridHorizontalPaddingDp = 16f

/** 收藏 / 稍后观看等入口是否需要登录才能进入。 */
internal fun couiLibraryEntryLocked(requiresLogin: Boolean, isLoggedIn: Boolean): Boolean =
    requiresLogin && !isLoggedIn

/**
 * 入口卡片网格的列数：可用宽度扣掉左右留白后按最小卡宽均分，最少保持两列。
 */
internal fun couiLibraryGridColumns(
    availableWidthDp: Float,
    horizontalPaddingDp: Float = CouiLibraryGridHorizontalPaddingDp,
    itemSpacingDp: Float = CouiLibraryGridItemSpacingDp,
    minCardWidthDp: Float = CouiLibraryGridMinCardWidthDp,
): Int {
    val usable = (availableWidthDp - horizontalPaddingDp * 2f).coerceAtLeast(0f)
    val fitting = ((usable + itemSpacingDp) / (minCardWidthDp + itemSpacingDp)).toInt()
    return maxOf(2, fitting)
}

/** 在线历史的排序项顺序：最新 → 热门 → 最早，与 HyperOS 的排序标签一致。 */
private val CouiOnlineSortOrder = listOf(
    OnlineWatchHistorySort.Latest,
    OnlineWatchHistorySort.Popular,
    OnlineWatchHistorySort.Oldest,
)

/** 排序枚举 → 标签下标；未知值落到「最新」。 */
internal fun couiOnlineSortIndex(sort: OnlineWatchHistorySort): Int =
    CouiOnlineSortOrder.indexOf(sort).takeIf { it >= 0 } ?: 0

/** 标签下标 → 排序枚举；越界落到「最新」，避免分类栏越界崩。 */
internal fun couiOnlineSortAt(index: Int): OnlineWatchHistorySort =
    CouiOnlineSortOrder.getOrElse(index) { OnlineWatchHistorySort.Latest }

/**
 * 观看进度（毫秒）→ 分钟数。
 *
 * 历史表里的进度单位是毫秒；不足一分钟按 0 处理，卡片据此决定是否显示进度角标。
 */
internal fun couiHistoryProgressMinutes(progressMillis: Long): Long =
    (progressMillis / 60_000L).coerceAtLeast(0L)

/**
 * 历史的秒/毫秒时间戳归一：老库里可能只存到秒。
 *
 * 阈值取 9999999999（约 2286 年的时间戳上界），小于它的按秒处理。
 */
internal fun couiHistoryTimestampMillis(timestamp: Long): Long =
    if (timestamp < 9_999_999_999L) timestamp * 1000L else timestamp
