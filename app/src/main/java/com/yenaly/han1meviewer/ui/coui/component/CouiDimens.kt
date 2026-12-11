// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults

/**
 * ui/coui 目录内共享的 dp 常量。
 *
 * 目录里 40+ 个文件反复写字面量内边距、间距与圆角（16/12/8/4…），同一个值往往出现几十次，
 * 一旦 COUI 规范调整就要逐处搜改。这里把重复值收敛成一份常量，替换全部是取值不变的等价替换。
 * 名称按下标描述像素值本身，不对应某个具体槽位——语义明确的位置仍优先复用
 * [com.itos.coui.layout.CouiPageDefaults]（行高、图标尺寸、页面形状）与 ui/skin 的 SkinTokens（卡片圆角）。
 *
 * 只用 [MinTouchTarget] 承载无障碍下限，避免各处再写 48.dp。
 *
 * 登记在案的例外（刻意保留字面量：这些值只在单个组件里出现、与具体绘制度量绑定，
 * 抽成「SpaceN」反而会让人以为可以跨组件复用）：
 * - 图片 / 版式固有高度：CouiPreviewPage 的封面 220dp、图片区 240dp、最小高 620dp；
 *   CouiGetchuDetailPage 的封面 260dp 与示例图 150x96dp；CouiGetchuPreviewPage 的 96x132dp、280dp；
 *   CouiWatchHistoryPage 的封面 120x68dp；CouiDailyCheckInDialog 的 180/120/140/90/88dp；
 *   CouiDailyCheckInScreen 的 380dp；SettingsCategoryCouiPage 的 420dp。
 * - 日期格 / 占位：CouiDailyCheckInCalendar 的 52dp 格与 48dp 占位；
 *   CouiContributionReportDialog 的 44dp 格与 48dp 占位。
 * - 单点技术尺寸：CouiStates 的 32dp 加载环与 88dp 按钮最小宽、
 *   CouiNavigationRail 的 80/240dp、CouiChip 的 52dp、CouiSubscriptionPage 的 64/56dp、
 *   CouiProfileScreen 的 72dp、CouiAccountScreen 的 96dp、
 *   HomeSettingsCouiPage 的 320dp 双栏宽度、SettingsCategoryCouiPage 的 30dp 启动图、
 *   CouiContentLibraryPage 的 44dp 入口图标、CouiDailyCheckInDialog 的 48dp 封面。
 * - 描边与零值：1.5dp 图例边框、0.dp 零内边距。
 */
internal object CouiDimens {

    /** 页面与卡片外缘水平留白（16dp），与 [CouiPageDefaults.horizontalMargin] 同源。 */
    val PageHorizontalMargin = CouiPageDefaults.horizontalMargin

    /** 卡片内部标准内边距（16dp），与 [CouiPageDefaults.rowPadding] 同源。 */
    val CardInsidePadding = CouiPageDefaults.rowPadding

    /** 页面底端缓冲留白（16dp），与 [CouiPageDefaults.groupSpacing] 同源。 */
    val PageBottomPadding = CouiPageDefaults.groupSpacing

    /** 1dp：细描边与贴合文字的紧凑内边距。 */
    val Space1 = 1.dp

    /** 2dp：进度角标与紧凑内边距的基线。 */
    val Space2 = 2.dp

    /** 3dp：角标内边距与描边。 */
    val Space3 = 3.dp

    /** 4dp：紧邻元素的最小间距。 */
    val Space4 = 4.dp

    /** 6dp：卡片内元素间距。 */
    val Space6 = 6.dp

    /** 8dp：行内元素与图标间距。 */
    val Space8 = 8.dp

    /** 10dp：卡片与列表项内边距。 */
    val Space10 = 10.dp

    /** 12dp：卡片内组件间距与紧凑圆角。 */
    val Space12 = 12.dp

    /** 14dp：缩略图 / 图标容器的圆角与紧凑内边距。 */
    val Space14 = 14.dp

    /** 16dp：区块间距与页面留白。 */
    val Space16 = 16.dp

    /** 18dp：列表卡片圆角与中号图标。 */
    val Space18 = 18.dp

    /** 20dp：大圆角与大内边距。 */
    val Space20 = 20.dp

    /** 24dp：页面级留白与卡片圆角。 */
    val Space24 = 24.dp

    /** 40dp：顶栏图标框与头像。 */
    val Space40 = 40.dp

    /** Android 无障碍最小触达尺寸：可点击控件的高与宽都不低于该值。 */
    val MinTouchTarget = 48.dp
}
