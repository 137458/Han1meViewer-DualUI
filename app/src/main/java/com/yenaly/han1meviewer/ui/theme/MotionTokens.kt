package com.yenaly.han1meviewer.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

/**
 * 动效弹簧令牌。
 *
 * HyperOS 侧的弹簧规格原先逐处写在组件里（ui/component/settings 的猫爪开关、
 * ui/settings/screen 的分类排布对话框等），同一套观感各写一份字面量，改一处就会漂移。
 * 这里按语义收敛，与 [HanimeTypeScale] 同为令牌层：只收跨组件复用的规格，
 * 单文件内的短促时长仍留在各自的私有常量里（见 SettingItem 的 PawSwitchImpactMillis）。
 *
 * 列表入场与页面转场时长统一收敛在同文件的 [HanimeMotion]。
 */
object HanimeSpring {
    /**
     * 回正类弹性：先被边界推开、再低阻尼地来回晃几下回正（猫爪开关撞墙摇晃）。
     *
     * 阻尼比取高回弹档，手势语义是「撞到墙」，与 Material 的 [Spring.DampingRatioNoBouncy] 区分开。
     */
    val BouncyReturn = spring<Float>(
        dampingRatio = Spring.DampingRatioHighBouncy,
        stiffness = Spring.StiffnessMedium,
    )
}

/**
 * 列表入场与页面转场动效时长令牌。
 *
 * 列表入场规格与导航/页面/标签切换的转场时长统一收口于此，避免各调用点散落字面量导致观感漂移。
 */
object HanimeMotion {
    /** item 入场淡入时长。 */
    const val ItemFadeMillis = 100

    /** item 入场缩放的时长：略长于淡入，收缩感更自然。 */
    const val ItemScaleMillis = 180

    /** 相邻 item 的错峰步长。 */
    const val ItemStaggerStepMillis = 12

    /** 错峰上限：靠后的 item 不再继续累加等待。 */
    const val ItemMaxStaggerIndex = 6

    /** 入场缩放的起始比例。 */
    const val ItemScaleFrom = 0.985f

    /** 导航主转场时长（滑入/滑出与淡入）。 */
    const val NavTransitionMillis = 450

    /** 导航旧页面淡出时长。 */
    const val NavFadeOutMillis = 300

    /** 页面内容切换淡入时长。 */
    const val PageFadeInMillis = 300

    /** 页面内容切换淡出时长。 */
    const val PageFadeOutMillis = 200

    /** 标签或子面板切换淡入时长。 */
    const val TabFadeInMillis = 220

    /** 标签或子面板切换淡出时长。 */
    const val TabFadeOutMillis = 160
}
