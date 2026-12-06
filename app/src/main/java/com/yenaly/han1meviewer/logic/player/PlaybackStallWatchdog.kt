// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.logic.player

import kotlin.math.abs

/**
 * 看门狗单次采样得出的信号。
 */
enum class StallSignal {

    /** 一切正常，无需动作。 */
    NONE,

    /** 播放位置停滞且缓冲已空：UI 应显示缓冲态。 */
    BUFFERING,

    /** 从卡顿中恢复：UI 应回到播放态。 */
    RECOVERED,

    /** 停滞贯穿整个判死窗口且位置没有净前进：播放已死，按错误处理。 */
    STALLED_ERROR,
}

/**
 * 卡顿自动降级档位，声明顺序即严重程度（[NONE] 最低）。
 *
 * 只在同一内核实例内逐级升级，不回落——降级是为了先保住播放，
 * 恢复后由用户自己把画质调回来。
 */
enum class PlaybackDegradeStep {

    /** 不降级。 */
    NONE,

    /** 关掉 Anime4K 等 GPU 超分特效（最贵的一环）。 */
    DISABLE_SUPER_RESOLUTION,

    /** 收缩解复用缓存，再通知宿主考虑降清晰度。 */
    SHRINK_CACHE,
}

/**
 * 看门狗判定结果。
 *
 * @property signal 本次采样的播放信号
 * @property degrade 本次采样需要执行的降级档位，同一档只报一次
 */
data class StallVerdict(
    val signal: StallSignal = StallSignal.NONE,
    val degrade: PlaybackDegradeStep = PlaybackDegradeStep.NONE,
)

/**
 * 卡顿看门狗阈值。
 *
 * @property stallThresholdMs 位置停止前进超过该时长视为卡顿
 * @property cacheEmptyMs 缓冲余量低于该值才与「位置不前进」共同判定为网络类卡顿
 * @property errorWindowMs 判死窗口
 * @property minAdvanceMs 窗口内净前进不足该值即判定播放已死
 * @property positionEpsilonMs 位置变化小于该值不算前进（防止抖动被当成前进）
 * @property degradeSuperResolutionAfterEpisodes 第几次卡顿开始关超分
 * @property degradeCacheAfterEpisodes 第几次卡顿开始收缩缓存
 */
data class StallTuning(
    val stallThresholdMs: Long = 3_000L,
    val cacheEmptyMs: Long = 1_000L,
    val errorWindowMs: Long = 20_000L,
    val minAdvanceMs: Long = 500L,
    val positionEpsilonMs: Long = 10L,
    val degradeSuperResolutionAfterEpisodes: Int = 2,
    val degradeCacheAfterEpisodes: Int = 4,
)

/**
 * 播放卡顿看门狗（纯 Kotlin 状态机，时间由调用方给，可离线单测）。
 *
 * 触发背景：mpv 配置了 cache-pause=no，缓存耗尽/断网时 paused-for-cache 不置位、
 * time-pos 停走但没有任何事件可映射，UI 会一直停在「播放中」；ExoPlayer 在
 * 网络卡死时也可能长期停在 READY + 不动。两个内核共用同一套判定：
 *
 * 1. 未播放或用户暂停：只重置基线，从不报卡顿；
 * 2. 位置停止前进超过 [StallTuning.stallThresholdMs] 且缓冲余量低于
 *    [StallTuning.cacheEmptyMs] → 报一次 [StallSignal.BUFFERING]；
 * 3. 位置重新前进或缓冲回填 → 报一次 [StallSignal.RECOVERED]；
 * 4. 停滞贯穿 [StallTuning.errorWindowMs] 且窗口内净前进不足
 *    [StallTuning.minAdvanceMs] → [StallSignal.STALLED_ERROR]（防重连微动骗过检测）。
 *
 * 同一实例内累计的卡顿段数达到阈值后给出降级档位（见 [PlaybackDegradeStep]），
 * 每档只给一次，由内核决定怎么落地。
 *
 * 帧率类指标（掉帧计数）两个内核都拿不到，因此卡顿以「播放位置是否前进」为准，
 * 这也是 mpv 事件模型下唯一可靠的信号。
 */
class PlaybackStallWatchdog(
    private val tuning: StallTuning = StallTuning(),
) {

    private var started = false
    private var lastProgressAtMs = 0L
    private var lastSeenPositionMs = 0L
    private var checkpointAtMs = 0L
    private var checkpointPositionMs = 0L
    private var stalled = false
    private var appliedDegrade = PlaybackDegradeStep.NONE

    /** 本次会话累计的卡顿段数（一次卡顿只计一次）。 */
    var stallEpisodes: Int = 0
        private set

    /**
     * 播放真正开始时重置基线；不调用时首次采样也会自动建立基线。
     *
     * 只重置位置基线，不清空卡顿计数与已生效的降级档位——降级在同一内核
     * 实例内单调升级，换源会重建内核实例，自然重新开始计数。
     */
    fun reset(nowMs: Long, positionMs: Long) {
        started = true
        rebase(nowMs, positionMs)
        stalled = false
    }

    /**
     * 采样一次。
     *
     * @param nowMs 单调时钟（不同调用方用同一时钟即可）
     * @param positionMs 当前播放位置（ms）
     * @param cacheMs 当前缓冲余量（已下载但未播的长度，ms）
     * @param paused 是否用户暂停/预加载暂停
     * @param playing 是否处于播放中（未开始播放时传 false）
     */
    fun sample(
        nowMs: Long,
        positionMs: Long,
        cacheMs: Long,
        paused: Boolean,
        playing: Boolean,
    ): StallVerdict {
        if (!started) {
            started = true
            rebase(nowMs, positionMs)
            return StallVerdict()
        }
        if (paused || !playing) {
            // 暂停/未播放时位置本就不动，不视为卡顿；已有卡顿段随之结束
            val recovered = stalled
            rebase(nowMs, positionMs)
            stalled = false
            return StallVerdict(if (recovered) StallSignal.RECOVERED else StallSignal.NONE)
        }
        if (abs(positionMs - lastSeenPositionMs) >= tuning.positionEpsilonMs) {
            lastProgressAtMs = nowMs
            lastSeenPositionMs = positionMs
            // 往回跳或已正常推进到阈值：同步窗口基线
            if (positionMs < checkpointPositionMs ||
                positionMs - checkpointPositionMs >= tuning.minAdvanceMs
            ) {
                checkpointAtMs = nowMs
                checkpointPositionMs = positionMs
            }
        }
        val cacheEmpty = cacheMs < tuning.cacheEmptyMs
        if (cacheEmpty &&
            nowMs - checkpointAtMs >= tuning.errorWindowMs &&
            positionMs - checkpointPositionMs < tuning.minAdvanceMs
        ) {
            stalled = false
            return StallVerdict(StallSignal.STALLED_ERROR)
        }
        if (cacheEmpty && nowMs - lastProgressAtMs > tuning.stallThresholdMs) {
            if (!stalled) {
                stalled = true
                stallEpisodes += 1
                return StallVerdict(StallSignal.BUFFERING, nextDegradeStep())
            }
            return StallVerdict(StallSignal.NONE)
        }
        if (stalled) {
            stalled = false
            return StallVerdict(StallSignal.RECOVERED)
        }
        return StallVerdict()
    }

    /** 当前已生效的降级档位（内核可据此避免重复应用）。 */
    val currentDegrade: PlaybackDegradeStep
        get() = appliedDegrade

    private fun rebase(nowMs: Long, positionMs: Long) {
        lastProgressAtMs = nowMs
        lastSeenPositionMs = positionMs
        checkpointAtMs = nowMs
        checkpointPositionMs = positionMs
    }

    private fun nextDegradeStep(): PlaybackDegradeStep {
        val step = when {
            stallEpisodes >= tuning.degradeCacheAfterEpisodes -> PlaybackDegradeStep.SHRINK_CACHE
            stallEpisodes >= tuning.degradeSuperResolutionAfterEpisodes ->
                PlaybackDegradeStep.DISABLE_SUPER_RESOLUTION

            else -> PlaybackDegradeStep.NONE
        }
        if (step.ordinal <= appliedDegrade.ordinal) return PlaybackDegradeStep.NONE
        appliedDegrade = step
        return step
    }
}
