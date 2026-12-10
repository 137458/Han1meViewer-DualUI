package com.yenaly.han1meviewer.ui.preview

import androidx.compose.ui.geometry.Offset
import com.yenaly.han1meviewer.ui.preview.screen.clampZoomPan
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [clampZoomPan]：图片查看器放大后拖动位移的边界。
 *
 * 数据分两组：常规（2x / 1.5x 的容器与越界位移）与边界（未放大、恰好到限位、
 * 多帧累积拖动）。
 */
class PreviewImageViewerZoomTest {

    @Test
    fun `pan is clamped to the enlarged half of the container`() {
        // 2x + 1080x1920：单轴最多移动容器的一半
        assertEquals(
            Offset(540f, -960f),
            clampZoomPan(Offset(5000f, -5000f), 2f, 1080f, 1920f),
        )
        // 1.5x + 1000x800：允许位移 = (scale - 1) * 边长 / 2 = 250 / 200
        assertEquals(
            Offset(-250f, 200f),
            clampZoomPan(Offset(-9999f, 9999f), 1.5f, 1000f, 800f),
        )
    }

    @Test
    fun `pan already inside the bounds is preserved`() {
        assertEquals(
            Offset(120f, -80f),
            clampZoomPan(Offset(120f, -80f), 2f, 1080f, 1920f),
        )
    }

    @Test
    fun `pan resets to zero when the image is not enlarged`() {
        assertEquals(Offset.Zero, clampZoomPan(Offset(300f, 300f), 1f, 1080f, 1920f))
        assertEquals(Offset.Zero, clampZoomPan(Offset(300f, 300f), 0.5f, 1080f, 1920f))
    }

    @Test
    fun `offsets exactly on the limit are kept`() {
        assertEquals(Offset(540f, 960f), clampZoomPan(Offset(540f, 960f), 2f, 1080f, 1920f))
        assertEquals(
            Offset(-540f, -960f),
            clampZoomPan(Offset(-540f, -960f), 2f, 1080f, 1920f),
        )
    }

    @Test
    fun `accumulated drags never leave the bounds`() {
        var offset = Offset.Zero
        repeat(20) {
            offset = clampZoomPan(offset + Offset(-400f, 400f), 2f, 1080f, 1920f)
        }
        assertEquals(Offset(-540f, 960f), offset)
    }
}
