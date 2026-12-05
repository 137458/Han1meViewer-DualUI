package com.yenaly.han1meviewer.logic.state

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [DownloadState] 掩码映射与序列化往返测试。
 */
class DownloadStateTest {

    @Test
    fun `from maps every known mask to its enum entry`() {
        val expected = mapOf(
            DownloadState.Mask.UNKNOWN to DownloadState.Unknown,
            DownloadState.Mask.QUEUED to DownloadState.Queued,
            DownloadState.Mask.DOWNLOADING to DownloadState.Downloading,
            DownloadState.Mask.PAUSED to DownloadState.Paused,
            DownloadState.Mask.FINISHED to DownloadState.Finished,
            DownloadState.Mask.FAILED to DownloadState.Failed,
        )

        expected.forEach { (mask, state) ->
            assertEquals(state, DownloadState.from(mask))
            assertEquals(mask, state.mask)
        }
    }

    @Test
    fun `from falls back to Unknown for invalid or out-of-range masks`() {
        assertEquals(DownloadState.Unknown, DownloadState.from(-1))
        assertEquals(DownloadState.Unknown, DownloadState.from(6))
        assertEquals(DownloadState.Unknown, DownloadState.from(999))
    }

    @Test
    fun `kotlinx serialization round-trips all enum values`() {
        DownloadState.entries.forEach { state ->
            val encoded = Json.encodeToString(DownloadState.serializer(), state)
            val decoded = Json.decodeFromString(DownloadState.serializer(), encoded)
            assertEquals(state, decoded)
        }
    }
}
