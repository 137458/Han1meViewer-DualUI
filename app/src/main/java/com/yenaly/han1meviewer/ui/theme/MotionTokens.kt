package com.yenaly.han1meviewer.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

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
 * Miuix 官方程序化导航弹簧缓动（`NavSettleEasing(response = 0.8f, damping = 0.95f)`）。
 *
 * 将欠阻尼弹簧的阶跃响应烘焙进固定时长的 [Easing]：1/5 时长到达约 48%，
 * 尾段长而柔和，在 `[0, 1]` 区间内单调递增且不过冲，与 `lib-miuix/miuix-nav` 逐点一致。
 */
@Immutable
private class MiuixSettleEasing(
    response: Float,
    damping: Float,
) : Easing {
    private val r: Float
    private val w: Float
    private val c2: Float

    init {
        val tau = 2.0 * PI
        val omega = tau / response
        val k = omega * omega
        val c = damping * 2.0 * tau / response

        w = (sqrt(4.0 * k - c * c) / 2.0).toFloat()
        r = (-c / 2.0).toFloat()
        c2 = r / w
    }

    override fun transform(fraction: Float): Float {
        if (fraction <= 0f) return 0f
        if (fraction >= 1f) return 1f
        val t = fraction.toDouble()
        val decay = exp(r * t)
        return (decay * (-cos(w * t) + c2 * sin(w * t)) + 1.0).toFloat().coerceIn(0f, 1f)
    }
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

    /** Miuix 官方程序化页面转场时长（对应 `NavMotion.Default.programmatic` 500ms）。 */
    const val MiuixNavTransitionMillis = 500

    /** Miuix 官方程序化页面转场缓动曲线（`response = 0.8f, damping = 0.95f`）。 */
    val MiuixNavProgrammaticEasing: Easing = MiuixSettleEasing(response = 0.8f, damping = 0.95f)

    /** Miuix 官方层间黑色遮罩最大透明度（对应 `NavDisplayEffects.dimAmount = 0.5f`）。 */
    const val MiuixNavUnderlayDimAlpha = 0.5f

    /** 保留旧常量名，避免外部测试或调用点中断，数值已对齐 500ms。 */
    const val NavTransitionMillis = MiuixNavTransitionMillis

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
