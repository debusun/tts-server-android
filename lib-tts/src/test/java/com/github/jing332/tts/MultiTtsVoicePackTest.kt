package com.github.jing332.tts

import com.github.jing332.database.entities.systts.source.PluginTtsSource
import com.github.jing332.tts.speech.plugin.engine.util.EdgeGec
import com.github.jing332.tts.speech.plugin.engine.util.MultiTtsVoicePack
import com.github.jing332.tts.speech.plugin.engine.util.MultiTtsVoicePackImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Edge 朗读与 MultiTTS 语音包的单元测试。
 */
class MultiTtsVoicePackTest {

    /** 内置语音包资源（随 APK 分发）。 */
    private fun builtInPackBytes(): ByteArray {
        val stream = javaClass.classLoader?.getResourceAsStream("microsoft_voice.zip")
        assertNotNull("内置语音包未打包进测试资源", stream)
        return stream!!.use { it.readBytes() }
    }

    @Test
    fun edgeGecTokenHasExpectedFormat() {
        val token = EdgeGec.generate(1_700_000_000_000L)
        // 格式：<CS64, 16 hex>-<SHA-256, 64 hex>
        assertEquals(81, token.length)
        assertTrue("token=$token", token.matches(Regex("^[0-9A-F]{16}-[0-9A-F]{64}$")))
    }

    @Test
    fun edgeGecVersionStartsWithTwo() {
        // 服务端硬性要求版本前缀为 "2-"
        assertTrue(EdgeGec.VERSION.startsWith("2-"))
    }

    @Test
    fun edgeGecTokenIsDeterministicForSameTime() {
        val a = EdgeGec.generate(1_700_000_000_000L)
        val b = EdgeGec.generate(1_700_000_000_000L)
        assertEquals(a, b)
    }

    @Test
    fun parseBuiltInVoicePack() {
        val bytes = builtInPackBytes()
        val voices = MultiTtsVoicePack.parse(bytes.inputStream())
        assertNotNull(voices)
        assertTrue("voices=${voices?.size}", voices!!.size >= 500)

        // 每个音色都应有代号与语言
        voices.forEach {
            assertTrue("blank code", it.code.isNotBlank())
            assertTrue("blank locale", it.locale.isNotBlank())
        }
        // 应包含中文音色
        assertTrue(voices.any { it.locale == "zh-CN" })
    }

    @Test
    fun convertVoicePackToConfigs() {
        val bytes = builtInPackBytes()
        val result = MultiTtsVoicePackImporter.convert(bytes, groupName = "测试分组")
        assertNotNull(result)
        val r = result!!

        assertEquals("测试分组", r.group.name)
        assertTrue(r.ttsList.size >= 500)

        // id 必须唯一
        val ids = r.ttsList.map { it.id }
        assertEquals(ids.size, ids.toSet().size)

        // 分组归属正确
        assertTrue(r.ttsList.all { it.groupId == r.group.id })

        // 绑定到 Edge 插件
        val sources = r.ttsList.map { it.ttsConfig.source as PluginTtsSource }
        assertTrue(sources.all { it.pluginId == MultiTtsVoicePackImporter.DEFAULT_PLUGIN_ID })

        // 音色与语言有效
        assertTrue(sources.all { it.voice.isNotBlank() })
        assertTrue(sources.any { it.locale == "zh-CN" })
    }

    @Test
    fun parseRejectsInvalidPack() {
        // 不是 zip 的内容应返回 null
        assertEquals(null, MultiTtsVoicePack.parse(byteArrayOf(1, 2, 3).inputStream()))
    }
}
