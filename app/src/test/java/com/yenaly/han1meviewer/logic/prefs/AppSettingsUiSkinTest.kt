package com.yenaly.han1meviewer.logic.prefs

import com.yenaly.han1meviewer.ui.skin.UiSkin
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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

    @Test
    fun `null uiSkin coerces to default hyperos`() {
        val nullSkinJson = """
            {
              "appearance": { "darkMode": "follow_system", "uiSkin": null }
            }
        """.trimIndent()

        val settings = json.decodeFromString<AppSettings>(nullSkinJson)
        assertEquals("hyperos", settings.appearance.uiSkin)
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey(settings.appearance.uiSkin))

        val reEncoded = json.encodeToString(AppSettings.serializer(), settings)
        assertTrue(
            "null uiSkin 应被 coerceInputValues 回落为 hyperos，实际：$reEncoded",
            reEncoded.contains("\"uiSkin\":\"hyperos\""),
        )
    }

    @Test
    fun `uppercase COLOROS and unknown uiSkin fall back to HYPEROS in UiSkin fromKey`() {
        val uppercaseJson = """
            {
              "appearance": { "uiSkin": "COLOROS" }
            }
        """.trimIndent()
        val uppercaseSettings = json.decodeFromString<AppSettings>(uppercaseJson)
        assertEquals("COLOROS", uppercaseSettings.appearance.uiSkin)
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey(uppercaseSettings.appearance.uiSkin))

        val unknownJson = """
            {
              "appearance": { "uiSkin": "unknown" }
            }
        """.trimIndent()
        val unknownSettings = json.decodeFromString<AppSettings>(unknownJson)
        assertEquals("unknown", unknownSettings.appearance.uiSkin)
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey(unknownSettings.appearance.uiSkin))
    }

    @Test
    fun `malformed json throws SerializationException so AppDataStore falls back to defaults`() {
        assertThrows(SerializationException::class.java) {
            json.decodeFromString<AppSettings>("{broken json")
        }
        assertThrows(SerializationException::class.java) {
            json.decodeFromString<AppSettings>("""{"appearance": "not_an_object"}""")
        }
        // 验证 DataStore ReplaceFileCorruptionHandler 使用的默认实例保持 hyperos
        assertEquals("hyperos", AppSettings().appearance.uiSkin)
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey(AppSettings().appearance.uiSkin))
    }
}
