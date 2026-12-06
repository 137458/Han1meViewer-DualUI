// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.logic.player

import kotlin.math.abs

/**
 * 退到后台时的播放策略，对应设置里的「后台继续播放」语义。
 */
enum class BackgroundPlaybackMode {

    /** 退到后台即停播：默认行为，省电且把解码器让给前台应用。 */
    PAUSE,

    /** 退到后台继续播（只留声音），画面在回到前台后重新贴合。 */
    CONTINUE,
}

/**
 * 生命周期策略配置。
 *
 * @property backgroundMode 普通切后台（非息屏）时是否停播
 * @property pauseWhenScreenOff 息屏是否停播。息屏后没有可看的画面，默认停播，
 * 与 [backgroundMode] 无关——只在用户明确想「关屏听声音」时才需要关掉
 * @property autoResumeAfterBackground 回前台是否自动续播。默认关闭：用户可能只是
 * 下拉通知看一眼，自动出声会很打扰
 * @property positionDriftToleranceMs 回前台时位置漂移超过该容差才 seek 回保存位置
 */
data class PlaybackLifecycleConfig(
    val backgroundMode: BackgroundPlaybackMode = BackgroundPlaybackMode.PAUSE,
    val pauseWhenScreenOff: Boolean = true,
    val autoResumeAfterBackground: Boolean = false,
    val positionDriftToleranceMs: Long = 1_000L,
)

/**
 * 生命周期回调需要执行的动作。
 *
 * 由页面/宿主（拥有 [com.yenaly.han1meviewer.ui.player.HanimePlayerController] 的一侧）
 * 在执行动作后转成内核调用：[Pause] → pause()，[RestorePosition] → seekTo()，
 * [Resume] → 必要时 seekTo() 再 start()。
 */
sealed interface PlaybackLifecycleAction {

    /** 什么都不做。 */
    data object None : PlaybackLifecycleAction

    /** 停播，并已记录停播位置。 */
    data class Pause(val savedPositionMs: Long) : PlaybackLifecycleAction

    /** 只把位置拉回保存点（用户自己按播放时会从这里开始）。 */
    data class RestorePosition(val positionMs: Long) : PlaybackLifecycleAction

    /** 回到保存点继续播放；[seekRequired] 为 false 表示内核位置本来就对。 */
    data class Resume(val positionMs: Long, val seekRequired: Boolean) : PlaybackLifecycleAction
}

/**
 * 播放生命周期决策表（纯 Kotlin，无 Android 依赖，可离线单测）。
 *
 * 只回答「该不该停、回来要不要 seek 回原位置、要不要自动续播」，
 * 不碰内核也不读设置——配置由调用方从
 * [com.yenaly.han1meviewer.logic.prefs.Preferences] 组装后注入，
 * 因此这里没有任何全局状态，多个播放页互不影响。
 *
 * 关键边界（都由用例锁定）：
 * - PiP 与悬浮小窗仍在展示画面，离开前台不停播；
 * - 本来就是暂停态时不记「生命周期暂停」，避免回前台把用户的暂停变成播放；
 * - 回前台时如果播放已经自己恢复（通知栏/PiP 按钮），不再重复干预。
 */
class PlaybackLifecyclePolicy(
    private val config: PlaybackLifecycleConfig = PlaybackLifecycleConfig(),
) {

    /** 当前暂停是否由本策略造成（只有这种暂停才允许自动恢复）。 */
    var pausedByLifecycle: Boolean = false
        private set

    /** 停播时记录的播放位置（ms）。 */
    var savedPositionMs: Long = 0L
        private set

    /**
     * 即将离开前台（ON_PAUSE / ON_STOP）。
     *
     * @param playing 当前是否真的在播放（暂停态返回 [PlaybackLifecycleAction.None]）
     * @param positionMs 当前播放位置
     * @param inPip 是否处于 PiP/悬浮小窗
     * @param screenOff 是否息屏
     */
    fun onLeaveForeground(
        playing: Boolean,
        positionMs: Long,
        inPip: Boolean,
        screenOff: Boolean,
    ): PlaybackLifecycleAction {
        if (inPip) return PlaybackLifecycleAction.None
        if (!playing) return PlaybackLifecycleAction.None
        val shouldPause = if (screenOff) {
            config.pauseWhenScreenOff
        } else {
            config.backgroundMode == BackgroundPlaybackMode.PAUSE
        }
        if (!shouldPause) return PlaybackLifecycleAction.None
        pausedByLifecycle = true
        savedPositionMs = positionMs.coerceAtLeast(0L)
        return PlaybackLifecycleAction.Pause(savedPositionMs)
    }

    /**
     * 回到前台（ON_RESUME / ON_START）。
     *
     * @param kernelPositionMs 内核当前报告的位置，用于判断后台期间是否丢失位置
     * @param playing 当前是否已在播放（后台播放或 PiP 续播时可能为 true）
     */
    fun onEnterForeground(kernelPositionMs: Long, playing: Boolean): PlaybackLifecycleAction {
        if (!pausedByLifecycle) return PlaybackLifecycleAction.None
        pausedByLifecycle = false
        if (playing) return PlaybackLifecycleAction.None
        val seekRequired = abs(kernelPositionMs - savedPositionMs) > config.positionDriftToleranceMs
        return when {
            config.autoResumeAfterBackground ->
                PlaybackLifecycleAction.Resume(savedPositionMs, seekRequired)

            seekRequired -> PlaybackLifecycleAction.RestorePosition(savedPositionMs)
            else -> PlaybackLifecycleAction.None
        }
    }

    /** 换源/重建播放器后清空记忆，避免把上一个视频的位置带到新视频。 */
    fun reset() {
        pausedByLifecycle = false
        savedPositionMs = 0L
    }
}
