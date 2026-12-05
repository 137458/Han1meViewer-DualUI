package com.yenaly.han1meviewer.logic.prefs

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P1-03：AppearanceSettings.uiSkin 的向后兼容契约。
 *
 * 断言目标是序列化后的 JSON 文本（业务输出），不是"能否构造对象"，
 * 因此旧档缺字段时必须回落 "hyperos"，显式值必须原样保留。
 */
class AppSettingsUiSkinTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    @Test
    fun `legacy settings without uiSkin fall back to hyperos`() {
        val legacyJson = """
            {
              "network": { "domainName": "https://example.com/" },
              "appearance": { "darkMode": "always_on", "pureBlack": true }
            }
        """.trimIndent()

        val settings = json.decodeFromString<AppSettings>(legacyJson)
        assertEquals("always_on", settings.appearance.darkMode)

        val reEncoded = json.encodeToString(AppSettings.serializer(), settings)
        assertTrue(
            "旧档解码后应写入默认皮肤 hyperos，实际：$reEncoded",
            reEncoded.contains("\"uiSkin\":\"hyperos\""),
        )
    }

    @Test
    fun `explicit coloros uiSkin survives round trip`() {
        val sourceJson = """
            {
              "appearance": { "darkMode": "always_off", "uiSkin": "coloros" }
            }
        """.trimIndent()

        val settings = json.decodeFromString<AppSettings>(sourceJson)

        val reEncoded = json.encodeToString(AppSettings.serializer(), settings)
        assertTrue(
            "显式皮肤 coloros 必须原样保留，实际：$reEncoded",
            reEncoded.contains("\"uiSkin\":\"coloros\""),
        )
        assertEquals("always_off", settings.appearance.darkMode)
    }
}
