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
 * 列表入场动画的时长与错峰参数在 [com.yenaly.han1meviewer.ui.component.list.lazy.HanimeMotion]，
 * 那是列表专用规格，不并入此处。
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
