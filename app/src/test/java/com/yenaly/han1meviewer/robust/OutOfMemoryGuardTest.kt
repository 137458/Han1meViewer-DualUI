// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.robust

import com.yenaly.han1meviewer.logic.player.MediaMemoryBudget
import com.yenaly.han1meviewer.logic.player.PlaybackDegradeStep
import com.yenaly.han1meviewer.logic.player.PlaybackStallWatchdog
import com.yenaly.han1meviewer.logic.player.StallSignal
import com.yenaly.han1meviewer.logic.player.StallVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 场景五：OOM 护栏。
 *
 * 三档 heap（192/320/512 MB）的预算必须单调收紧（低档最紧）；降级用的解复用缓存
 * 必须小于任意正常档位；连续卡顿按阈值单调升级到关超分再收缩缓存且同一档不重复
 * 上报；图片降采样必须保证降采样后的边长不小于目标边长（不能把图糊掉）。
 */
class OutOfMemoryGuardTest {

    private companion object {
        const val MIB = 1024 * 1_024
        const val LOW_TIER_MB = 192
        const val MID_TIER_MB = 320
        const val HIGH_TIER_MB = 512
        val TIERS = listOf(LOW_TIER_MB, MID_TIER_MB, HIGH_TIER_MB)
    }

    @Test
    fun `三档内存预算随堆上限单调收紧`() {
        assertEquals(
            listOf(48 * MIB, 64 * MIB, 96 * MIB),
            TIERS.map { tier -> MediaMemoryBudget.videoBufferBudgetBytes(tier) },
        )
        assertEquals(
            listOf(32L * MIB, 48L * MIB, 64L * MIB),
            TIERS.map { tier -> MediaMemoryBudget.imageMemoryCacheBytes(tier) },
        )
        assertEquals(
            listOf(64 * MIB, 96 * MIB, 150 * MIB),
            TIERS.map { tier -> MediaMemoryBudget.mpvDemuxerMaxBytes(tier) },
        )
        assertEquals(
            listOf(30, 45, 300),
            TIERS.map { tier -> MediaMemoryBudget.mpvCacheSecsLimit(tier) },
        )

        // 低档必须不高于高档：低内存机器若放开缓冲就会直接 OOM
        assertTrue(
            MediaMemoryBudget.videoBufferBudgetBytes(LOW_TIER_MB) <
                MediaMemoryBudget.videoBufferBudgetBytes(HIGH_TIER_MB),
        )
        assertTrue(
            MediaMemoryBudget.imageMemoryCacheBytes(LOW_TIER_MB) <
                MediaMemoryBudget.imageMemoryCacheBytes(HIGH_TIER_MB),
        )
        assertTrue(
            MediaMemoryBudget.mpvDemuxerMaxBytes(LOW_TIER_MB) <
                MediaMemoryBudget.mpvDemuxerMaxBytes(HIGH_TIER_MB),
        )
        assertTrue(
            MediaMemoryBudget.mpvCacheSecsLimit(LOW_TIER_MB) <
                MediaMemoryBudget.mpvCacheSecsLimit(HIGH_TIER_MB),
        )

        // 逐档验证单调：低 ≤ 中 ≤ 高
        TIERS.zipWithNext().forEach { (lower, higher) ->
            assertTrue(
                MediaMemoryBudget.videoBufferBudgetBytes(lower) <=
                    MediaMemoryBudget.videoBufferBudgetBytes(higher),
            )
            assertTrue(
                MediaMemoryBudget.imageMemoryCacheBytes(lower) <=
                    MediaMemoryBudget.imageMemoryCacheBytes(higher),
            )
            assertTrue(
                MediaMemoryBudget.mpvDemuxerMaxBytes(lower) <=
                    MediaMemoryBudget.mpvDemuxerMaxBytes(higher),
            )
            assertTrue(
                MediaMemoryBudget.mpvCacheSecsLimit(lower) <=
                    MediaMemoryBudget.mpvCacheSecsLimit(higher),
            )
        }

        // 预缓存秒数只会被裁切收紧，不会被用户设置放大
        assertEquals(30, MediaMemoryBudget.mpvCacheSecs(requested = 600, memoryClassMb = LOW_TIER_MB))
        assertEquals(45, MediaMemoryBudget.mpvCacheSecs(requested = 600, memoryClassMb = MID_TIER_MB))
        assertEquals(300, MediaMemoryBudget.mpvCacheSecs(requested = 600, memoryClassMb = HIGH_TIER_MB))
        assertEquals(1, MediaMemoryBudget.mpvCacheSecs(requested = 0, memoryClassMb = LOW_TIER_MB))
    }

    @Test
    fun `降级时的解复用缓存小于任意正常档位`() {
        val degraded = MediaMemoryBudget.mpvDegradedDemuxerMaxBytes()
        assertEquals(48 * MIB, degraded)
        TIERS.forEach { tier ->
            assertTrue(
                "降级值必须小于全部正常档位",
                degraded < MediaMemoryBudget.mpvDemuxerMaxBytes(tier),
            )
        }
        assertTrue(
            degraded < TIERS.minOf { tier -> MediaMemoryBudget.mpvDemuxerMaxBytes(tier) },
        )
    }

    @Test
    fun `连续卡顿按阈值单调升级到关超分再收缩缓存且同一档不重复上报`() {
        val dog = PlaybackStallWatchdog()
        dog.reset(0L, 0L)

        // 第 1 段卡顿：还没到降级阈值，只报缓冲
        assertEquals(
            StallVerdict(StallSignal.BUFFERING, PlaybackDegradeStep.NONE),
            dog.sample(4_000L, 0L, cacheMs = 0L, paused = false, playing = true),
        )
        assertEquals(1, dog.stallEpisodes)
        assertEquals(PlaybackDegradeStep.NONE, dog.currentDegrade)

        // 缓存回填 → 恢复，卡顿段结束
        assertEquals(
            StallVerdict(StallSignal.RECOVERED, PlaybackDegradeStep.NONE),
            dog.sample(5_000L, 1_000L, cacheMs = 5_000L, paused = false, playing = true),
        )

        // 第 2 段卡顿：到阈值，关掉最贵的 GPU 超分
        assertEquals(
            StallVerdict(StallSignal.BUFFERING, PlaybackDegradeStep.DISABLE_SUPER_RESOLUTION),
            dog.sample(9_000L, 1_000L, cacheMs = 0L, paused = false, playing = true),
        )
        assertEquals(2, dog.stallEpisodes)
        assertEquals(PlaybackDegradeStep.DISABLE_SUPER_RESOLUTION, dog.currentDegrade)
        assertEquals(
            StallVerdict(StallSignal.RECOVERED, PlaybackDegradeStep.NONE),
            dog.sample(10_000L, 2_000L, cacheMs = 5_000L, paused = false, playing = true),
        )

        // 第 3 段卡顿：同一档不得重复上报
        assertEquals(
            StallVerdict(StallSignal.BUFFERING, PlaybackDegradeStep.NONE),
            dog.sample(14_000L, 2_000L, cacheMs = 0L, paused = false, playing = true),
        )
        assertEquals(3, dog.stallEpisodes)
        assertEquals(PlaybackDegradeStep.DISABLE_SUPER_RESOLUTION, dog.currentDegrade)
        assertEquals(
            StallVerdict(StallSignal.RECOVERED, PlaybackDegradeStep.NONE),
            dog.sample(15_000L, 3_000L, cacheMs = 5_000L, paused = false, playing = true),
        )

        // 第 4 段卡顿：升级到收缩解复用缓存（单调升级，不回退）
        assertEquals(
            StallVerdict(StallSignal.BUFFERING, PlaybackDegradeStep.SHRINK_CACHE),
            dog.sample(19_000L, 3_000L, cacheMs = 0L, paused = false, playing = true),
        )
        assertEquals(4, dog.stallEpisodes)
        assertEquals(PlaybackDegradeStep.SHRINK_CACHE, dog.currentDegrade)
        assertEquals(
            StallVerdict(StallSignal.RECOVERED, PlaybackDegradeStep.NONE),
            dog.sample(20_000L, 4_000L, cacheMs = 5_000L, paused = false, playing = true),
        )

        // 第 5 段卡顿：已到顶，既不升级也不回落
        assertEquals(
            StallVerdict(StallSignal.BUFFERING, PlaybackDegradeStep.NONE),
            dog.sample(24_000L, 4_000L, cacheMs = 0L, paused = false, playing = true),
        )
        assertEquals(5, dog.stallEpisodes)
        assertEquals(PlaybackDegradeStep.SHRINK_CACHE, dog.currentDegrade)
    }

    @Test
    fun `判死窗口内位置不前进报 STALLED_ERROR 而不是降级`() {
        val dog = PlaybackStallWatchdog()
        dog.reset(0L, 0L)
        assertEquals(
            StallVerdict(StallSignal.BUFFERING, PlaybackDegradeStep.NONE),
            dog.sample(4_000L, 0L, cacheMs = 0L, paused = false, playing = true),
        )
        assertEquals(1, dog.stallEpisodes)

        val verdict = dog.sample(21_000L, 0L, cacheMs = 0L, paused = false, playing = true)
        assertEquals(StallSignal.STALLED_ERROR, verdict.signal)
        assertEquals(PlaybackDegradeStep.NONE, verdict.degrade)
        assertEquals("判死不记卡顿段，不能因此降级", 1, dog.stallEpisodes)
        assertEquals(PlaybackDegradeStep.NONE, dog.currentDegrade)

        // 用户暂停不是卡顿：不记段、不降级
        val pausedDog = PlaybackStallWatchdog()
        pausedDog.reset(0L, 0L)
        assertEquals(
            StallVerdict(StallSignal.NONE, PlaybackDegradeStep.NONE),
            pausedDog.sample(30_000L, 0L, cacheMs = 0L, paused = true, playing = true),
        )
        assertEquals(0, pausedDog.stallEpisodes)
        assertEquals(PlaybackDegradeStep.NONE, pausedDog.currentDegrade)
    }

    @Test
    fun `图片降采样后边长不小于目标边长`() {
        assertEquals(2, MediaMemoryBudget.imageDecodeSampleSize(1_000, 1_000, 300, 300))
        // 正好整除的边界：4000x3000 → 1000x750 恰好等于目标边长，不能再降
        assertEquals(4, MediaMemoryBudget.imageDecodeSampleSize(4_000, 3_000, 1_000, 750))
        assertEquals(1, MediaMemoryBudget.imageDecodeSampleSize(800, 600, 800, 600))
        // 源尺寸或目标尺寸未知（≤0）时不猜，交给解码器全尺寸解码
        assertEquals(1, MediaMemoryBudget.imageDecodeSampleSize(0, 1_000, 300, 300))
        assertEquals(1, MediaMemoryBudget.imageDecodeSampleSize(1_000, 1_000, 0, 300))

        val cases = listOf(
            listOf(4_000, 3_000, 1_000, 750),
            listOf(1_000, 1_000, 300, 300),
            listOf(1_920, 1_080, 640, 360),
            listOf(2_560, 1_440, 1_280, 720),
            listOf(750, 1_334, 375, 667),
            listOf(3_840, 2_160, 120, 68),
        )
        cases.forEach { case ->
            val (srcWidth, srcHeight, targetWidth, targetHeight) = case
            val sample = MediaMemoryBudget.imageDecodeSampleSize(
                srcWidth,
                srcHeight,
                targetWidth,
                targetHeight,
            )
            assertTrue("降采样后宽度不得小于目标宽度", srcWidth / sample >= targetWidth)
            assertTrue("降采样后高度不得小于目标高度", srcHeight / sample >= targetHeight)
            if (sample > 1) {
                // 最小降采样：再翻一倍就会低于目标边长，否则就是把图糊掉
                assertTrue(
                    "已过度降采样",
                    srcWidth / (sample * 2) < targetWidth || srcHeight / (sample * 2) < targetHeight,
                )
            }
        }
    }
}
