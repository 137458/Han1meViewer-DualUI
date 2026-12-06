// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.ui.unit.dp

/**
 * ui/coui 目录内共享的 dp 常量。
 *
 * 目录里 40+ 个文件反复写字面量内边距、间距与圆角（16/12/8/4…），同一个值往往出现几十次，
 * 一旦 COUI 规范调整就要逐处搜改。这里把重复值收敛成一份常量，替换全部是取值不变的等价替换。
 * 名称按下标描述像素值本身，不对应某个具体槽位——语义明确的位置仍优先复用
 * [com.itos.coui.layout.CouiPageDefaults]（行高、图标尺寸、页面形状）与 ui/skin 的 SkinTokens（卡片圆角）。
 *
 * 只用 [MinTouchTarget] 承载无障碍下限，避免各处再写 48.dp。
 */
internal object CouiDimens {

    /** 2dp：进度角标与紧凑内边距的基线。 */
    val Space2 = 2.dp

    /** 4dp：紧邻元素的最小间距。 */
    val Space4 = 4.dp

    /** 6dp：卡片内元素间距。 */
    val Space6 = 6.dp

    /** 8dp：行内元素与图标间距。 */
    val Space8 = 8.dp

    /** 10dp：卡片与列表项内边距。 */
    val Space10 = 10.dp

    /** 12dp：页面横向内边距与常规圆角。 */
    val Space12 = 12.dp

    /** 16dp：区块间距与页面留白。 */
    val Space16 = 16.dp

    /** 20dp：大圆角与大内边距。 */
    val Space20 = 20.dp

    /** 24dp：页面级留白与卡片圆角。 */
    val Space24 = 24.dp

    /** Android 无障碍最小触达尺寸：可点击控件的高与宽都不低于该值。 */
    val MinTouchTarget = 48.dp
}
