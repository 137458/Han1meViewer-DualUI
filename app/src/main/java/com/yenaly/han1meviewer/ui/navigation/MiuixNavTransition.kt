package com.yenaly.han1meviewer.ui.navigation

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.RoundedCorner
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.yenaly.han1meviewer.ui.theme.HanimeMotion
import top.yukonga.miuix.kmp.squircle.absoluteSquircleClip

/**
 * Miuix 官方推入（Push）转场：
 * 顶层进入页全宽不透明从右侧滑入（无淡入，避免白底重影闪烁）；
 * 下层被覆盖页向左做 1/4 宽度视差并轻微淡出至 0.9（无缩放）。
 * 曲线对齐 `NavMotion.Default.programmatic`（500ms + `MiuixNavProgrammaticEasing`）。
 */
internal fun miuixPushTransform(
    scope: AnimatedContentTransitionScope<Scene<NavKey>>,
): ContentTransform = with(scope) {
    val easing = HanimeMotion.MiuixNavProgrammaticEasing
    val duration = HanimeMotion.MiuixNavTransitionMillis
    val enter = slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(durationMillis = duration, easing = easing),
    )
    val exit = slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        targetOffset = { it / 4 },
        animationSpec = tween(durationMillis = duration, easing = easing),
    ) + fadeOut(
        animationSpec = tween(durationMillis = duration, easing = easing),
        targetAlpha = 0.9f,
    )
    ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = 1f,
    )
}

/**
 * Miuix 官方弹出（Pop / PredictivePop）转场：
 * 下层被揭开页从左侧 1/4 宽度滑回并由 0.9 淡入至 1.0（无缩放）；
 * 顶层退出页全宽不透明向右滑出。
 *
 * [predictive] 为 true 时采用 [LinearEasing]，保证与系统返回手势 1:1 线性跟手。
 */
internal fun miuixPopTransform(
    scope: AnimatedContentTransitionScope<Scene<NavKey>>,
    suppressed: Boolean,
    predictive: Boolean = false,
): ContentTransform {
    if (suppressed) {
        return EnterTransition.None togetherWith ExitTransition.None
    }
    return with(scope) {
        val easing = if (predictive) LinearEasing else HanimeMotion.MiuixNavProgrammaticEasing
        val duration = HanimeMotion.MiuixNavTransitionMillis
        val enter = slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            initialOffset = { it / 4 },
            animationSpec = tween(durationMillis = duration, easing = easing),
        ) + fadeIn(
            animationSpec = tween(durationMillis = duration, easing = easing),
            initialAlpha = 0.9f,
        )
        val exit = slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(durationMillis = duration, easing = easing),
        )
        ContentTransform(
            targetContentEnter = enter,
            initialContentExit = exit,
            targetContentZIndex = -1f,
        )
    }
}

/**
 * Miuix 导航视觉效果追踪器，供 [MiuixNavSceneDecoratorStrategy] 读取当前转场方向与手势状态。
 */
internal class MiuixTransitionTracker {
    var isPop by mutableStateOf(false)
    var isPredictivePop by mutableStateOf(false)
    var isSuppressed by mutableStateOf(false)
}

/**
 * 还原 Miuix 官方 `NavDisplayEffects(enableCornerClip = true, cornerClipMode = Leading, dimAmount = 0.5f)`：
 * - 转场进行中对顶层滑动页前缘施加系统屏幕圆角裁剪（静止态零裁剪）；
 * - 在下层被覆盖页上方叠绘最高 0.5f 透明度的黑色遮罩。
 */
@Composable
internal fun rememberMiuixNavSceneDecoratorStrategy(
    tracker: MiuixTransitionTracker,
): SceneDecoratorStrategy<NavKey> {
    val cornerRadius = rememberSystemScreenCornerRadius()
    val cornerRadiusState = rememberUpdatedState(cornerRadius)
    return remember(tracker) {
        SceneDecoratorStrategy { scene ->
            MiuixNavDecoratedScene(
                delegate = scene,
                cornerRadius = cornerRadiusState,
                tracker = tracker,
            )
        }
    }
}

private class MiuixNavDecoratedScene(
    private val delegate: Scene<NavKey>,
    private val cornerRadius: State<Dp>,
    private val tracker: MiuixTransitionTracker,
) : Scene<NavKey> {
    override val key: Any = delegate.key
    override val entries: List<NavEntry<NavKey>> = delegate.entries
    override val previousEntries: List<NavEntry<NavKey>> = delegate.previousEntries
    override val metadata: Map<String, Any> = delegate.metadata

    override val content: @Composable () -> Unit = {
        val transition = LocalNavAnimatedContentScope.current.transition
        val currentState = transition.currentState
        val targetState = transition.targetState
        val isTransitionActive = transition.isRunning || currentState != targetState
        val isPop = tracker.isPop
        val isPredictive = tracker.isPredictivePop
        val isSuppressed = tracker.isSuppressed

        val isTopSliding = isTransitionActive && !isSuppressed && (
            (!isPop && targetState == EnterExitState.Visible) ||
                (isPop && targetState == EnterExitState.PostExit)
        )
        val isUnderlay = isTransitionActive && !isSuppressed && !isTopSliding

        val dimAlpha by transition.animateFloat(
            transitionSpec = {
                val easing = if (isPredictive) {
                    LinearEasing
                } else {
                    HanimeMotion.MiuixNavProgrammaticEasing
                }
                tween(
                    durationMillis = HanimeMotion.MiuixNavTransitionMillis,
                    easing = easing,
                )
            },
            label = "miuixUnderlayDim",
        ) { state ->
            when (state) {
                EnterExitState.Visible -> 0f
                EnterExitState.PostExit -> HanimeMotion.MiuixNavUnderlayDimAlpha
                EnterExitState.PreEnter -> if (isPop) HanimeMotion.MiuixNavUnderlayDimAlpha else 0f
            }
        }

        val radius = cornerRadius.value
        val layoutDirection = LocalLayoutDirection.current
        val clipModifier = if (isTopSliding && radius > 0.dp) {
            if (layoutDirection == LayoutDirection.Ltr) {
                Modifier.absoluteSquircleClip(
                    topLeft = radius,
                    topRight = 0.dp,
                    bottomRight = 0.dp,
                    bottomLeft = radius,
                )
            } else {
                Modifier.absoluteSquircleClip(
                    topLeft = 0.dp,
                    topRight = radius,
                    bottomRight = radius,
                    bottomLeft = 0.dp,
                )
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(clipModifier)
                .drawWithContent {
                    drawContent()
                    if (isUnderlay && dimAlpha > 0.001f) {
                        drawRect(Color.Black.copy(alpha = dimAlpha))
                    }
                },
        ) {
            delegate.content()
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MiuixNavDecoratedScene) return false
        return delegate == other.delegate && tracker === other.tracker
    }

    override fun hashCode(): Int = 31 * delegate.hashCode() + System.identityHashCode(tracker)
}

/** 读取设备底部屏幕圆角半径（与 Miuix `rememberNavSystemCornerRadius` 同源）。 */
@Composable
private fun rememberSystemScreenCornerRadius(): Dp {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val view = LocalView.current
    val insets = view.rootWindowInsets
    val radiusPx = remember(context, view, insets) {
        val fromInsets = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            insets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.takeIf { it > 0 }
        } else {
            null
        }
        fromInsets ?: readSystemBottomCornerRadiusPx(context)
    }
    return (radiusPx / density).dp
}

@SuppressLint("DiscouragedApi")
private fun readSystemBottomCornerRadiusPx(context: Context): Int {
    val id = context.resources.getIdentifier("rounded_corner_radius_bottom", "dimen", "android")
    return if (id > 0) context.resources.getDimensionPixelSize(id) else 0
}
