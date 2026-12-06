// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.player

import com.yenaly.han1meviewer.logic.player.BackgroundPlaybackMode
import com.yenaly.han1meviewer.logic.player.PlaybackLifecycleAction
import com.yenaly.han1meviewer.logic.player.PlaybackLifecycleConfig
import com.yenaly.han1meviewer.logic.player.PlaybackLifecyclePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [PlaybackLifecyclePolicy] 决策表测试：离开/回到前台、息屏、PiP 与「后台继续播放」开关。
 *
 * 断言的都是具体动作与位置，验证「什么时机停播、回来恢复到哪」。
 */
class PlaybackLifecyclePolicyTest {

    @Test
    fun `screen off while playing pauses and records exact position`() {
        val policy = PlaybackLifecyclePolicy()

        val action = policy.onLeaveForeground(
            playing = true,
            positionMs = 12_345L,
            inPip = false,
            screenOff = true,
        )

        assertEquals(PlaybackLifecycleAction.Pause(12_345L), action)
        assertTrue(policy.pausedByLifecycle)
        assertEquals(12_345L, policy.savedPositionMs)
    }

    @Test
    fun `plain background pauses by default and returns without seek when position intact`() {
        val policy = PlaybackLifecyclePolicy()

        assertEquals(
            PlaybackLifecycleAction.Pause(30_000L),
            policy.onLeaveForeground(true, 30_000L, inPip = false, screenOff = false),
        )
        // 回来时内核仍在原位：不续播、也不做多余 seek
        assertEquals(
            PlaybackLifecycleAction.None,
            policy.onEnterForeground(kernelPositionMs = 30_000L, playing = false),
        )
        assertFalse(policy.pausedByLifecycle)
    }

    @Test
    fun `continue-in-background keeps playing for plain background but still pauses on screen off`() {
        val policy = PlaybackLifecyclePolicy(
            PlaybackLifecycleConfig(backgroundMode = BackgroundPlaybackMode.CONTINUE),
        )

        assertEquals(
            PlaybackLifecycleAction.None,
            policy.onLeaveForeground(true, 5_000L, inPip = false, screenOff = false),
        )
        assertFalse(policy.pausedByLifecycle)

        assertEquals(
            PlaybackLifecycleAction.Pause(5_000L),
            policy.onLeaveForeground(true, 5_000L, inPip = false, screenOff = true),
        )
    }

    @Test
    fun `picture in picture never stops playback`() {
        val policy = PlaybackLifecyclePolicy()

        assertEquals(
            PlaybackLifecycleAction.None,
            policy.onLeaveForeground(true, 8_000L, inPip = true, screenOff = false),
        )
        assertEquals(
            PlaybackLifecycleAction.None,
            policy.onLeaveForeground(true, 8_000L, inPip = true, screenOff = true),
        )
        assertFalse(policy.pausedByLifecycle)
    }

    @Test
    fun `leaving while already paused is not recorded as lifecycle pause`() {
        val policy = PlaybackLifecyclePolicy()

        assertEquals(
            PlaybackLifecycleAction.None,
            policy.onLeaveForeground(playing = false, positionMs = 9_000L, inPip = false, screenOff = true),
        )
        assertEquals(
            PlaybackLifecycleAction.None,
            policy.onEnterForeground(kernelPositionMs = 9_000L, playing = false),
        )
        assertFalse(policy.pausedByLifecycle)
    }

    @Test
    fun `position drift beyond tolerance restores the saved position`() {
        val policy = PlaybackLifecyclePolicy(
            PlaybackLifecycleConfig(positionDriftToleranceMs = 1_000L),
        )
        policy.onLeaveForeground(true, 40_000L, inPip = false, screenOff = true)

        assertEquals(
            PlaybackLifecycleAction.RestorePosition(40_000L),
            policy.onEnterForeground(kernelPositionMs = 43_500L, playing = false),
        )
    }

    @Test
    fun `drift equal to tolerance counts as intact and auto resume skips the seek`() {
        val policy = PlaybackLifecyclePolicy(
            PlaybackLifecycleConfig(
                autoResumeAfterBackground = true,
                positionDriftToleranceMs = 1_000L,
            ),
        )
        policy.onLeaveForeground(true, 10_000L, inPip = false, screenOff = true)

        assertEquals(
            PlaybackLifecycleAction.Resume(10_000L, seekRequired = false),
            policy.onEnterForeground(kernelPositionMs = 11_000L, playing = false),
        )
    }

    @Test
    fun `auto resume seeks back when the kernel drifted during background`() {
        val policy = PlaybackLifecyclePolicy(
            PlaybackLifecycleConfig(
                autoResumeAfterBackground = true,
                positionDriftToleranceMs = 1_000L,
            ),
        )
        policy.onLeaveForeground(true, 40_000L, inPip = false, screenOff = true)

        assertEquals(
            PlaybackLifecycleAction.Resume(40_000L, seekRequired = true),
            policy.onEnterForeground(kernelPositionMs = 42_000L, playing = false),
        )
    }

    @Test
    fun `returning while playback already resumed does nothing`() {
        val policy = PlaybackLifecyclePolicy(
            PlaybackLifecycleConfig(autoResumeAfterBackground = true),
        )
        policy.onLeaveForeground(true, 20_000L, inPip = false, screenOff = true)

        assertEquals(
            PlaybackLifecycleAction.None,
            policy.onEnterForeground(kernelPositionMs = 21_000L, playing = true),
        )
        assertFalse(policy.pausedByLifecycle)
    }

    @Test
    fun `negative position is clamped to zero`() {
        val policy = PlaybackLifecyclePolicy()

        assertEquals(
            PlaybackLifecycleAction.Pause(0L),
            policy.onLeaveForeground(true, -5L, inPip = false, screenOff = true),
        )
    }
}
