// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui.c1

import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.ui.coui.page.settings.component.snapToStep
import com.yenaly.han1meviewer.ui.coui.page.settings.couiEncodeShareContent
import com.yenaly.han1meviewer.ui.coui.page.settings.couiParseSharedHKeyframe
import com.yenaly.han1meviewer.ui.coui.page.settings.couiSettingsCategoryOf
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * P4-C1 纯函数测试：滑块档位吸附、分类 key 映射、关键帧分享码编解码。
 *
 * 这三处是设置页里唯一脱离组合环境也能验证的业务计算，其余为纯排版。
 */
class CouSettingsPureFunctionsTest {

    @Test
    fun `slider snaps to step and clamps to range`() {
        // 每档 1：四舍五入后夹在 1..9
        assertEquals(5, snapToStep(5.4f, 1..9, 1))
        assertEquals(9, snapToStep(9.6f, 1..9, 1))
        assertEquals(1, snapToStep(0.2f, 1..9, 1))
    }

    @Test
    fun `slider snaps to coarse step for cache seconds`() {
        // MPV 缓存秒数：10..120、步长 5
        assertEquals(65, snapToStep(63f, 10..120, 5))
        assertEquals(120, snapToStep(119f, 10..120, 5))
        assertEquals(10, snapToStep(9f, 10..120, 5))
    }

    @Test
    fun `slider handles degenerate step and empty range`() {
        // 步长非法时按 1 处理，不抛异常
        assertEquals(7, snapToStep(7f, 1..9, 0))
        assertEquals(7, snapToStep(7f, 7..7, 5))
    }

    @Test
    fun `category key maps to enum and falls back to appearance`() {
        assertEquals(SettingsCategory.Network, couiSettingsCategoryOf("network"))
        assertEquals(SettingsCategory.Keyframes, couiSettingsCategoryOf("keyframes"))
        assertEquals(SettingsCategory.Appearance, couiSettingsCategoryOf("unknown-key"))
        assertEquals(SettingsCategory.Appearance, couiSettingsCategoryOf(null))
    }

    @Test
    fun `share content round trips for two entities`() {
        val local = HKeyframeEntity(
            videoCode = "123456",
            title = "図書室ノ彼女 THE ANIMATION",
            keyframes = mutableListOf(
                HKeyframeEntity.Keyframe(12_000L, "进入正题"),
                HKeyframeEntity.Keyframe(36_000L, "高能部分"),
            ),
            createdTime = 1_700_000_000_000L,
        )
        val shared = HKeyframeEntity(
            videoCode = "abcdef",
            title = "图书室の彼女",
            keyframes = mutableListOf(HKeyframeEntity.Keyframe(1_000L, "")),
            author = "tester",
            lastModifiedTime = 42L,
        )
        listOf(local, shared).forEach { entity ->
            val encoded = couiEncodeShareContent(entity)
            assertEquals(entity, couiParseSharedHKeyframe(encoded))
        }
    }

    @Test
    fun `share parse rejects malformed payloads`() {
        assertNull(couiParseSharedHKeyframe(""))
        assertNull(couiParseSharedHKeyframe(">>>not-base64!<<<"))
        assertNull(couiParseSharedHKeyframe("no markers here"))
    }
}
