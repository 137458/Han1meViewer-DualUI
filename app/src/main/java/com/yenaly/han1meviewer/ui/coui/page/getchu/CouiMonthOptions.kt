// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.getchu

import com.yenaly.han1meviewer.ui.getchu.screen.getchuDateLabel
import com.yenaly.han1meviewer.ui.getchu.screen.getchuMonthOptions

/** 月份选择项：COUI 分类栏只吃标签，代码跟着标签一起带走，避免再反查。 */
internal data class CouiMonthOption(
    val label: String,
    val code: String,
)

/** 以 [centerCode] 为中心取前后各 12 个月，与 HyperOS 月份下拉的候选集一致。 */
internal fun couiMonthOptions(centerCode: String): List<CouiMonthOption> =
    getchuMonthOptions(centerCode).map { code -> CouiMonthOption(getchuDateLabel(code), code) }

/**
 * 当前月份在候选集里的下标。
 *
 * 候选集窗口固定以"本月"为中心，任何越界（例如缓存的旧月份）都回落到窗口中心，
 * 保证分类栏永远有合法选中项。
 */
internal fun couiSelectedMonthIndex(options: List<CouiMonthOption>, dateCode: String): Int {
    if (options.isEmpty()) return -1
    val found = options.indexOfFirst { it.code == dateCode }
    return if (found >= 0) found else options.size / 2
}
