// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.player

import android.app.Application
import com.yenaly.han1meviewer.logic.player.PlaybackDegradeStep
import com.yenaly.han1meviewer.ui.player.HanimePlayerController
import com.yenaly.han1meviewer.ui.player.kernel.KernelType
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 验证播放降级回调闭环：内核触发 [PlaybackDegradeStep.DISABLE_SUPER_RESOLUTION] 时，
 * 控制器同步将 UI 状态中的 superResolutionIndex 重置为 0。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class PlaybackDegradeControllerTest {

    @Test
    fun `DISABLE_SUPER_RESOLUTION 降级同步重置 superResolutionIndex 为 0`() {
        val controller = HanimePlayerController(
            context = RuntimeEnvironment.getApplication(),
            kernelType = KernelType.ExoPlayer,
        )
        try {
            controller.setSuperResolution(2)
            assertEquals(2, controller.uiState.value.superResolutionIndex)

            // 非超分降级档位不应误改超分索引
            controller.onPlaybackDegraded(PlaybackDegradeStep.NONE)
            assertEquals(2, controller.uiState.value.superResolutionIndex)

            controller.onPlaybackDegraded(PlaybackDegradeStep.SHRINK_CACHE)
            assertEquals(2, controller.uiState.value.superResolutionIndex)

            // 触发关闭超分降级后必须同步归零，确保界面状态与内核一致
            controller.onPlaybackDegraded(PlaybackDegradeStep.DISABLE_SUPER_RESOLUTION)
            assertEquals(0, controller.uiState.value.superResolutionIndex)
        } finally {
            controller.release()
        }
    }
}
