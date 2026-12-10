// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

/**
 * COUI 材质的降级阈值：ui/coui/component 内所有系统版本判断的唯一来源。
 *
 * 应用侧存在两条互相独立、互不替代的材质线，两档都以真实 AAR 为准：
 *
 * 1. [FLOATING_MIN_SDK]（34）——应用自建的浮动材质组件：顶栏按钮 / 文字动作
 *    （[CouiTopBarAction]）、顶栏返回按钮（[CouiScaffold]）、分类栏（[CouiChipRow]）、
 *    底栏（[CouiFloatingBar]）、回复条（[CouiCommentReplyBar]）与正文采样源
 *    （[rememberCouiBodyBackdrop]）。这些组件在 31–33 上各有同几何的实心降级分支，
 *    34 起才切到库的浮动材质实现。
 * 2. 库侧窗口材质（33）——弹窗 / 面板材质与窗口采样源，入口是 [CouiWindowBackdrop]。库自己在
 *    `CouiDialogDefaults.isMaterialSupported()` 里写死 `SDK_INT >= 33`
 *    （coui 0.0.1-alpha25，见 [CouiWindowBackdrop] 的核实记录），应用不再另写一份。
 *
 * 两档不一致是当前的有意取舍：把应用侧浮动组件下调到 33 需要逐组件核对 33 上的
 * RuntimeShader 路径，属真机验证项（见批次报告 T-a-06 / T-e-46 的未完成项）。
 */
internal object CouiMaterialTier {

    /** 应用自建浮动材质组件的最低系统版本。 */
    const val FLOATING_MIN_SDK = 34
}
