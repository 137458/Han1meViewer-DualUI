// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.player

import com.yenaly.han1meviewer.logic.player.MediaMemoryBudget
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [MediaMemoryBudget] 内存分档表测试：视频缓冲、图片缓存、解码并发与降采样。
 *
 * 三档分别取常规值，另验证档位边界（256/257/384）与未知 memoryClass 的兜底。
 */
class MediaMemoryBudgetTest {

    private companion object {
        const val MIB = 1024 * 1024
    }

    @Test
    fun `low memory tier caps video buffer image cache and decode concurrency`() {
        assertEquals(48 * MIB, MediaMemoryBudget.videoBufferBudgetBytes(256))
        assertEquals(10_000 to 20_000, MediaMemoryBudget.videoBufferRangeMs(192))
        assertEquals(32L * MIB, MediaMemoryBudget.imageMemoryCacheBytes(256))
        assertEquals(2, MediaMemoryBudget.maxConcurrentImageDecodes(256, cpuCount = 8))
        assertEquals(2, MediaMemoryBudget.mpvDecodeThreads(cpuCount = 8, memoryClassMb = 256))
        assertEquals(64 * MIB, MediaMemoryBudget.mpvDemuxerMaxBytes(256))
        assertEquals(30, MediaMemoryBudget.mpvCacheSecs(requested = 120, memoryClassMb = 256))
    }

    @Test
    fun `medium memory tier sits between low and high`() {
        assertEquals(64 * MIB, MediaMemoryBudget.videoBufferBudgetBytes(384))
        // 257 已越过低档，应落到中档
        assertEquals(15_000 to 30_000, MediaMemoryBudget.videoBufferRangeMs(257))
        assertEquals(48L * MIB, MediaMemoryBudget.imageMemoryCacheBytes(384))
        assertEquals(3, MediaMemoryBudget.maxConcurrentImageDecodes(384, cpuCount = 8))
        assertEquals(3, MediaMemoryBudget.mpvDecodeThreads(cpuCount = 8, memoryClassMb = 384))
        assertEquals(96 * MIB, MediaMemoryBudget.mpvDemuxerMaxBytes(384))
        assertEquals(45, MediaMemoryBudget.mpvCacheSecs(requested = 120, memoryClassMb = 384))
    }

    @Test
    fun `high memory tier follows cpu count and keeps the configured cache`() {
        assertEquals(96 * MIB, MediaMemoryBudget.videoBufferBudgetBytes(512))
        assertEquals(20_000 to 40_000, MediaMemoryBudget.videoBufferRangeMs(512))
        assertEquals(64L * MIB, MediaMemoryBudget.imageMemoryCacheBytes(512))
        assertEquals(6, MediaMemoryBudget.maxConcurrentImageDecodes(512, cpuCount = 12))
        assertEquals(1, MediaMemoryBudget.maxConcurrentImageDecodes(512, cpuCount = 1))
        assertEquals(8, MediaMemoryBudget.mpvDecodeThreads(cpuCount = 8, memoryClassMb = 512))
        assertEquals(150 * MIB, MediaMemoryBudget.mpvDemuxerMaxBytes(512))
        assertEquals(60, MediaMemoryBudget.mpvCacheSecs(requested = 60, memoryClassMb = 512))
    }

    @Test
    fun `unknown memory class falls back to the low tier`() {
        assertEquals(48 * MIB, MediaMemoryBudget.videoBufferBudgetBytes(0))
        assertEquals(32L * MIB, MediaMemoryBudget.imageMemoryCacheBytes(-1))
        assertEquals(30, MediaMemoryBudget.mpvCacheSecs(requested = 300, memoryClassMb = 0))
        // 请求值小于上限时不被放大
        assertEquals(10, MediaMemoryBudget.mpvCacheSecs(requested = 10, memoryClassMb = 0))
        // 请求值非法时收敛到 1 秒
        assertEquals(1, MediaMemoryBudget.mpvCacheSecs(requested = 0, memoryClassMb = 512))
    }

    @Test
    fun `degraded demuxer budget is tighter than every normal tier`() {
        assertEquals(48 * MIB, MediaMemoryBudget.mpvDegradedDemuxerMaxBytes())
    }

    @Test
    fun `decode sample size halves source edges while staying above the target`() {
        assertEquals(16, MediaMemoryBudget.imageDecodeSampleSize(4000, 3000, 200, 150))
        assertEquals(2, MediaMemoryBudget.imageDecodeSampleSize(1920, 1080, 640, 360))
        assertEquals(1, MediaMemoryBudget.imageDecodeSampleSize(1280, 720, 1280, 720))
        // 源尺寸非法：不降采样，交给解码器自己报错
        assertEquals(1, MediaMemoryBudget.imageDecodeSampleSize(0, 720, 640, 360))
        // 目标尺寸为 0（未测量）：不降采样
        assertEquals(1, MediaMemoryBudget.imageDecodeSampleSize(640, 480, 0, 0))
        // 极端细长图：高度先到底，即使宽度还够也不再翻倍
        assertEquals(1, MediaMemoryBudget.imageDecodeSampleSize(1000, 10, 10, 10))
    }
}
