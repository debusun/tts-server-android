package com.github.jing332.tts.speech.plugin.engine.util

import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * 旧版 MultiTTS 语音包（ZIP）的解析与导入。
 *
 * MultiTTS 的语音包是一个 ZIP，第一层目录里包含：
 * - `config.yaml`：发音人列表（SnakeYAML 序列化后的 Speaker 列表）
 * - `engines.yaml`：引擎定义（`type: inner` 表示使用 MultiTTS 内置引擎）
 *
 * 由于 MultiTTS 的 YAML 结构固定且不含嵌套集合，这里实现了针对性的轻量解析，
 * 避免引入额外的 YAML 依赖。
 *
 * 解析出的发音人可导入为插件 TTS 配置，从而兼容旧版语音包。
 */
object MultiTtsVoicePack {

    /** 解析结果。 */
    data class Voice(
        /** 音色代号，如 zh-CN-XiaoxiaoNeural */
        val code: String,
        /** 语言，如 zh-CN */
        val locale: String,
        /** 中文名，如 晓晓 */
        val name: String,
        /** 描述，如 zh-CN, Xiaoxiao */
        val desc: String = "",
        /** 采样率 */
        val sampleRate: Int = 24000,
    )

    /**
     * 解析语音包 ZIP。
     *
     * @param inputStream ZIP 输入流（由调用方关闭）
     * @return 解析出的发音人列表；不是合法的 MultiTTS 语音包时返回 null
     */
    fun parse(inputStream: InputStream): List<Voice>? {
        var configYaml: String? = null
        var enginesYaml: String? = null

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                // 只取第一层目录下的文件
                if (!entry.isDirectory && !name.contains("/")) {
                    when {
                        name.equals("config.yaml", true) -> configYaml = zip.readBytes().toString(Charsets.UTF_8)
                        name.equals("engines.yaml", true) -> enginesYaml = zip.readBytes().toString(Charsets.UTF_8)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val config = configYaml ?: return null
        // engines.yaml 可选：有则校验引擎类型
        enginesYaml?.let { checkEngineType(it) }

        return parseSpeakers(config)
    }

    /**
     * 校验引擎类型。目前只支持 `inner`（MultiTTS 内置引擎，对应微软朗读/翻译接口）。
     */
    private fun checkEngineType(enginesYaml: String) {
        val type = enginesYaml.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("type:") }
            ?.substringAfter("type:")
            ?.trim()
            ?.trim('"', '\'')
        // type 为 http 的引擎需要自定义 URL 与请求头，无法直接迁移
        if (type != null && type != "inner") {
            throw UnsupportedOperationException(
                "暂不支持 type=$type 的引擎，仅支持 MultiTTS 内置引擎(inner)"
            )
        }
    }

    /**
     * 解析 config.yaml 中的 Speaker 列表。
     *
     * 结构（每项以 `- !!org.nobody.multitts.tts.speaker.Speaker` 开头）：
     * ```
     * - !!org.nobody.multitts.tts.speaker.Speaker
     *   avatar: null
     *   code: zh-CN-XiaoxiaoNeural
     *   desc: zh-CN, Xiaoxiao
     *   ...
     *   locale: zh-CN
     *   name: 晓晓
     *   ...
     * ```
     */
    fun parseSpeakers(configYaml: String): List<Voice> {
        val voices = mutableListOf<Voice>()
        var code: String? = null
        var locale: String? = null
        var name: String? = null
        var desc: String? = null
        var sampleRate: Int? = null

        fun flush() {
            val c = code
            if (!c.isNullOrBlank()) {
                voices.add(
                    Voice(
                        code = c.trim(),
                        locale = locale?.trim()?.ifEmpty { "" } ?: inferLocale(c),
                        name = name?.trim()?.ifEmpty { c.trim() } ?: c.trim(),
                        desc = desc?.trim() ?: "",
                        sampleRate = sampleRate ?: 24000,
                    )
                )
            }
            code = null; locale = null; name = null; desc = null; sampleRate = null
        }

        for (rawLine in configYaml.lines()) {
            val line = rawLine.trimEnd()
            when {
                // 新的 Speaker 块
                line.trimStart().startsWith("- !!org.nobody.multitts.tts.speaker.Speaker") -> {
                    flush()
                }
                line.startsWith("  code:") -> code = line.substringAfter(":").trim()
                line.startsWith("  locale:") -> locale = line.substringAfter(":").trim()
                line.startsWith("  name:") -> name = line.substringAfter(":").trim()
                line.startsWith("  desc:") -> desc = line.substringAfter(":").trim()
                line.startsWith("  sampleRate:") ->
                    sampleRate = line.substringAfter(":").trim().toIntOrNull()
            }
        }
        flush()
        return voices
    }

    /** 从音色代号推断语言，如 zh-CN-XiaoxiaoNeural -> zh-CN */
    private fun inferLocale(code: String): String {
        val parts = code.split("-")
        return if (parts.size >= 2) "${parts[0]}-${parts[1]}" else ""
    }
}
