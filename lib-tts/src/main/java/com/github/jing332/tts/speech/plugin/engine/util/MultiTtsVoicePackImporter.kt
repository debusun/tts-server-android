package com.github.jing332.tts.speech.plugin.engine.util

import com.github.jing332.database.entities.systts.SystemTtsGroup
import com.github.jing332.database.entities.systts.SystemTtsV2
import com.github.jing332.database.entities.systts.TtsConfigurationDTO
import com.github.jing332.database.entities.systts.source.PluginTtsSource

/**
 * 把旧版 MultiTTS 语音包导入为本项目的朗读配置。
 *
 * MultiTTS 的语音包只包含发音人清单，接口由其内置引擎（微软朗读/翻译）提供。
 * 本项目对应的是 Edge 朗读插件，因此导入时统一绑定到 Edge 插件，
 * 并把音色代号作为音色标识。
 */
object MultiTtsVoicePackImporter {

    /** 导入结果。 */
    data class Result(
        val group: SystemTtsGroup,
        val ttsList: List<SystemTtsV2>,
    )

    /**
     * 解析并转换语音包。
     *
     * @param zipBytes 语音包 ZIP 内容
     * @param pluginId 目标插件 id（默认 Edge 朗读插件）
     * @param groupName 分组名称
     * @return 导入结果；不是合法的语音包时返回 null
     */
    fun convert(
        zipBytes: ByteArray,
        pluginId: String = DEFAULT_PLUGIN_ID,
        groupName: String = "MultiTTS 语音包",
    ): Result? {
        val voices = MultiTtsVoicePack.parse(zipBytes.inputStream()) ?: return null
        if (voices.isEmpty()) return null

        val group = SystemTtsGroup(
            id = System.currentTimeMillis(),
            name = groupName,
            order = 0
        )

        val ttsList = voices.mapIndexed { index, voice ->
            SystemTtsV2(
                // id 需全局唯一：分组 id 递增，避免与后续新建的配置冲突
                id = group.id + index + 1,
                displayName = voice.name.ifBlank { voice.code },
                groupId = group.id,
                isEnabled = true,
                order = index,
                config = TtsConfigurationDTO(
                    source = PluginTtsSource(
                        locale = voice.locale,
                        voice = voice.code,
                        pluginId = pluginId,
                        speed = 1f,
                        volume = 1f,
                        pitch = 1f,
                        // 记录音色来源，便于排查
                        data = mapOf("voiceSource" to "multitts-pack"),
                    )
                )
            )
        }
        return Result(group, ttsList)
    }

    /** Edge 朗读插件 id，与 plugin-edge.js 中的 "id" 保持一致。 */
    const val DEFAULT_PLUGIN_ID = "com.microsoft.edge.tts"
}
