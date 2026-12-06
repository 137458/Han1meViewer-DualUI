// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.player

import com.yenaly.han1meviewer.logic.player.PlaybackDegradeStep
import com.yenaly.han1meviewer.logic.player.PlaybackStallWatchdog
import com.yenaly.han1meviewer.logic.player.StallSignal
import com.yenaly.han1meviewer.logic.player.StallVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [PlaybackStallWatchdog] 判定测试：何时报缓冲、何时恢复、何时判死、何时降级。
 *
 * 所有时间戳都是调用方给的时间线（不依赖真实时钟），断言具体信号与降级档位。
 */
class PlaybackStallWatchdogTest {

    @Test
    fun `no advance with empty cache reports buffering once then recovered`() {
        val dog = PlaybackStallWatchdog()
        dog.reset(0L, 0L)

        // 3s 内：还在阈值内，不报
        assertEquals(
            StallVerdict(StallSignal.NONE),
            dog.sample(2_000L, 0L, cacheMs = 0L, paused = false, playing = true),
        )
        // 超过 3s 且缓存空：报一次缓冲
        assertEquals(
            StallVerdict(StallSignal.BUFFERING),
            dog.sample(4_000L, 0L, cacheMs = 0L, paused = false, playing = true),
        )
        // 同一段卡顿不重复上报
        assertEquals(
            StallVerdict(StallSignal.NONE),
            dog.sample(5_000L, 0L, cacheMs = 0L, paused = false, playing = true),
        )
        // 缓存回填：恢复
        assertEquals(
            StallVerdict(StallSignal.RECOVERED),
            dog.sample(6_000L, 0L, cacheMs = 4_000L, paused = false, playing = true),
        )
    }

    @Test
    fun `no advance with healthy cache is not a stall`() {
        val dog = PlaybackStallWatchdog()
        dog.reset(0L, 0L)

        assertEquals(
            StallVerdict(StallSignal.NONE),
            dog.sample(5_000L, 0L, cacheMs = 8_000L, paused = false, playing = true),
        )
    }

    @Test
    fun `stall lasting the whole error window reports stalled error`() {
        val dog = PlaybackStallWatchdog()
        dog.reset(0L, 100_000L)

        assertEquals(
            StallVerdict(StallSignal.BUFFERING),
            dog.sample(4_000L, 100_000L, cacheMs = 0L, paused = false, playing = true),
        )

        var signal = StallSignal.NONE
        var now = 5_000L
        while (now <= 25_000L) {
            signal = dog.sample(now, 100_000L, cacheMs = 0L, paused = false, playing = true).signal
            if (signal == StallSignal.STALLED_ERROR) break
            now += 1_000L
        }

        assertEquals(StallSignal.STALLED_ERROR, signal)
        // 判定发生在 20s 窗口边界（含），不允许拖到窗口之后
        assertTrue("stalled error must fire within 25s, fired at $now", now <= 25_000L)
        assertEquals(20_000L, now)
    }

    @Test
    fun `paused playback never reports a stall and clears the episode`() {
        val dog = PlaybackStallWatchdog()
        dog.reset(0L, 0L)

        assertEquals(
            StallVerdict(StallSignal.BUFFERING),
            dog.sample(4_000L, 0L, cacheMs = 0L, paused = false, playing = true),
        )
        assertEquals(
            StallVerdict(StallSignal.RECOVERED),
            dog.sample(5_000L, 0L, cacheMs = 0L, paused = true, playing = true),
        )
        // 暂停期间无论多久都不再报
        assertEquals(
            StallVerdict(StallSignal.NONE),
            dog.sample(40_000L, 0L, cacheMs = 0L, paused = true, playing = true),
        )
    }

    @Test
    fun `not yet playing samples only rebase the baseline`() {
        val dog = PlaybackStallWatchdog()
        dog.reset(0L, 0L)

        assertEquals(
            StallVerdict(StallSignal.NONE),
            dog.sample(9_000L, 0L, cacheMs = 0L, paused = false, playing = false),
        )
        // 基线被重置到 9s：紧接着的 0.5s 不应判卡顿
        assertEquals(
            StallVerdict(StallSignal.NONE),
            dog.sample(9_500L, 0L, cacheMs = 0L, paused = false, playing = true),
        )
    }

    @Test
    fun `position advance keeps the watchdog quiet`() {
        val dog = PlaybackStallWatchdog()
        dog.reset(0L, 0L)

        assertEquals(
            StallVerdict(StallSignal.NONE),
            dog.sample(3_500L, 3_500L, cacheMs = 0L, paused = false, playing = true),
        )
        assertEquals(
            StallVerdict(StallSignal.NONE),
            dog.sample(4_000L, 3_500L, cacheMs = 0L, paused = false, playing = true),
        )
    }

    @Test
    fun `repeated stall episodes walk the degrade ladder once per step`() {
        val dog = PlaybackStallWatchdog()
        dog.reset(0L, 0L)

        val first = stallEpisode(dog, startMs = 0L)
        assertEquals(StallSignal.BUFFERING, first.signal)
        assertEquals(PlaybackDegradeStep.NONE, first.degrade)

        val second = stallEpisode(dog, startMs = 10_000L)
        assertEquals(StallSignal.BUFFERING, second.signal)
        assertEquals(PlaybackDegradeStep.DISABLE_SUPER_RESOLUTION, second.degrade)

        val third = stallEpisode(dog, startMs = 20_000L)
        assertEquals(PlaybackDegradeStep.NONE, third.degrade)

        val fourth = stallEpisode(dog, startMs = 30_000L)
        assertEquals(StallSignal.BUFFERING, fourth.signal)
        assertEquals(PlaybackDegradeStep.SHRINK_CACHE, fourth.degrade)
    }

    /** 制造一次完整卡顿：重置基线后在 +4s 采样（必然越过 3s 阈值且缓存为空）。 */
    private fun stallEpisode(dog: PlaybackStallWatchdog, startMs: Long): StallVerdict {
        dog.reset(startMs, 0L)
        return dog.sample(startMs + 4_000L, 0L, cacheMs = 0L, paused = false, playing = true)
    }
}
