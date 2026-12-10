package com.yenaly.han1meviewer.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 分享串解析的负载提取与长度上限（T-e-35）。
 *
 * 分享串来自剪贴板，长度由外部决定；超长内容必须在解码前被拒绝，
 * 避免 base64 解码 / JSON 反序列化 与正则回溯的开销。
 */
class SharedHKeyframePayloadTest {

    @Test
    fun `常规分享串能取出中间负载`() {
        assertEquals(
            ">>> 与 <<< 之间的负载",
            "QUJD",
            extractSharedHKeyframePayload(">>>QUJD<<<"),
        )
        assertEquals(
            "前后带说明文字时仍只取包裹内的负载",
            "QUJD",
            extractSharedHKeyframePayload("把这段发给我：>>>QUJD<<< 谢谢"),
        )
    }

    @Test
    fun `边界缺失标记的文本返回 null`() {
        assertNull("没有包裹标记", extractSharedHKeyframePayload("QUJD"))
        assertNull("空串", extractSharedHKeyframePayload(""))
        assertNull("只有开头标记", extractSharedHKeyframePayload(">>>QUJD"))
    }

    @Test
    fun `边界超长内容在解码前被拒绝`() {
        val maxChars = 64
        val oversized = ">>>" + "A".repeat(maxChars) + "<<<"
        assertNull(
            "总长度超过上限时必须直接判为非法",
            extractSharedHKeyframePayload(oversized, maxChars = maxChars),
        )
        assertNull(
            "默认上限同样生效",
            extractSharedHKeyframePayload(
                ">>>" + "A".repeat(MAX_SHARED_H_KEYFRAME_CHARS) + "<<<",
            ),
        )
    }

    @Test
    fun `边界长度恰好等于上限时仍然接受`() {
        val payload = "A".repeat(4)
        val content = ">>>" + payload + "<<<"
        assertEquals(
            "长度等于上限不算超长",
            payload,
            extractSharedHKeyframePayload(content, maxChars = content.length),
        )
    }
}
