// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.logic.player

/**
 * 播放与图片解码的内存护栏（纯计算，无 Android 依赖，可离线单测）。
 *
 * 统一按 ActivityManager.memoryClass（Java 堆上限）分三档：低档 ≤256MB、
 * 中档 257..384MB、高档 >384MB。未知或非法值一律落到低档——宁可少缓冲，
 * 也不要在大图/大缓冲上 OOM。
 *
 * 分档值本身是经验值：低档设备常见的 256MB 堆里，图片缓存 + 视频缓冲 +
 * 解码器工作区同时存在，任何一项按默认值（Media3 默认 125MB 视频缓冲）都会爆。
 */
object MediaMemoryBudget {

    private const val MIB = 1024 * 1024

    private const val LOW_TIER_MAX_MB = 256
    private const val MID_TIER_MAX_MB = 384

    /** ExoPlayer targetBufferBytes：视频/音频/字幕所有轨道的合计缓冲上限。 */
    fun videoBufferBudgetBytes(memoryClassMb: Int): Int = when {
        memoryClassMb <= LOW_TIER_MAX_MB -> 48 * MIB
        memoryClassMb <= MID_TIER_MAX_MB -> 64 * MIB
        else -> 96 * MIB
    }

    /** ExoPlayer 缓冲区间（minBufferMs to maxBufferMs）。 */
    fun videoBufferRangeMs(memoryClassMb: Int): Pair<Int, Int> = when {
        memoryClassMb <= LOW_TIER_MAX_MB -> 10_000 to 20_000
        memoryClassMb <= MID_TIER_MAX_MB -> 15_000 to 30_000
        else -> 20_000 to 40_000
    }

    /** 图片内存缓存上限（Coil MemoryCache）。 */
    fun imageMemoryCacheBytes(memoryClassMb: Int): Long = when {
        memoryClassMb <= LOW_TIER_MAX_MB -> 32L * MIB
        memoryClassMb <= MID_TIER_MAX_MB -> 48L * MIB
        else -> 64L * MIB
    }

    /**
     * 图片并发解码上限。
     *
     * 低内存机型固定 2，避免多张大图同时解码把堆打满；高档机型跟随 CPU，
     * 但不超过 6（再高的并发对滚动列表没有收益，只会互相抢 CPU）。
     */
    fun maxConcurrentImageDecodes(memoryClassMb: Int, cpuCount: Int): Int = when {
        memoryClassMb <= LOW_TIER_MAX_MB -> 2
        memoryClassMb <= MID_TIER_MAX_MB -> 3
        else -> cpuCount.coerceIn(1, 6)
    }

    /** mpv 解码线程数：低档机型把线程压到 2，避免多线程解码各自持有参考帧。 */
    fun mpvDecodeThreads(cpuCount: Int, memoryClassMb: Int): Int = when {
        memoryClassMb <= LOW_TIER_MAX_MB -> cpuCount.coerceIn(1, 2)
        memoryClassMb <= MID_TIER_MAX_MB -> cpuCount.coerceIn(1, 3)
        else -> cpuCount.coerceAtLeast(1)
    }

    /** mpv 预缓存秒数：按档位裁切用户设置，不会被放大。 */
    fun mpvCacheSecs(requested: Int, memoryClassMb: Int): Int =
        requested.coerceIn(1, mpvCacheSecsLimit(memoryClassMb))

    /** mpv 预缓存秒数上限。 */
    fun mpvCacheSecsLimit(memoryClassMb: Int): Int = when {
        memoryClassMb <= LOW_TIER_MAX_MB -> 30
        memoryClassMb <= MID_TIER_MAX_MB -> 45
        else -> 300
    }

    /** mpv demuxer-max-bytes：解复用缓存上限（mpv 默认 150MB，低档机型不能沿用）。 */
    fun mpvDemuxerMaxBytes(memoryClassMb: Int): Int = when {
        memoryClassMb <= LOW_TIER_MAX_MB -> 64 * MIB
        memoryClassMb <= MID_TIER_MAX_MB -> 96 * MIB
        else -> 150 * MIB
    }

    /** 卡顿降级时把解复用缓存压到该值（比所有正常档位都紧）。 */
    fun mpvDegradedDemuxerMaxBytes(): Int = 48 * MIB

    /**
     * 图片解码降采样倍数（Android inSampleSize 语义：解码器按该倍数抽点，
     * 结果边长不小于目标边长）。
     *
     * 当源尺寸或目标尺寸未知（≤0）时返回 1：不猜，交给解码器全尺寸解码，
     * 避免因为一次没测到布局就把图糊掉。
     */
    fun imageDecodeSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        targetWidth: Int,
        targetHeight: Int,
    ): Int {
        if (srcWidth <= 0 || srcHeight <= 0) return 1
        if (targetWidth <= 0 || targetHeight <= 0) return 1
        var sample = 1
        while (srcWidth / (sample * 2) >= targetWidth && srcHeight / (sample * 2) >= targetHeight) {
            sample *= 2
        }
        return sample
    }
}
