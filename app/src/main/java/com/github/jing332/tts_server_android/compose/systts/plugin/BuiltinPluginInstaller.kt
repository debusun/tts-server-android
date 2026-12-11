package com.github.jing332.tts_server_android.compose.systts.plugin

import android.content.Context
import android.util.Log
import com.github.jing332.common.utils.FileUtils.readAllText
import com.github.jing332.database.dbm
import com.github.jing332.database.entities.plugin.Plugin
import com.github.jing332.tts.speech.plugin.engine.util.MultiTtsVoicePackImporter
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 内置资源的自动安装。
 *
 * 应用首次启动时自动完成：
 * 1. 安装 Edge 朗读插件（微软 Edge Read Aloud 在线语音，无需密钥）；
 * 2. 导入内置语音包（MultiTTS 的 microsoft_voice.zip），生成一组发音人配置。
 *
 * 这样用户无需任何手动操作即可直接使用在线朗读。
 */
object BuiltinPluginInstaller {

    private const val TAG = "BuiltinPluginInstaller"
    private val logger = KotlinLogging.logger(TAG)

    /** Edge 朗读插件的 id，与 plugin-edge.js 中的 "id" 保持一致。 */
    const val EDGE_PLUGIN_ID = "com.microsoft.edge.tts"

    /** 内置语音包资源名。 */
    const val BUILT_IN_VOICE_PACK = "microsoft_voice.zip"

    /** 内置语音包导入后的分组名。 */
    const val BUILT_IN_GROUP_NAME = "微软语音包"

    /**
     * 执行自动安装。已安装过的部分会跳过，重复调用安全。
     *
     * @return true 表示本次有实际安装内容
     */
    suspend fun install(context: Context): Boolean = withContext(Dispatchers.IO) {
        var changed = false
        try {
            if (installEdgePlugin(context)) changed = true
        } catch (t: Throwable) {
            Log.e(TAG, "安装 Edge 插件失败", t)
        }
        try {
            if (importBuiltInVoicePack(context)) changed = true
        } catch (t: Throwable) {
            Log.e(TAG, "导入内置语音包失败", t)
        }
        changed
    }

    /**
     * 安装 Edge 朗读插件。
     *
     * 若已安装但脚本内容与内置版本不同（应用升级带来新脚本），则更新脚本，
     * 但保留用户自己的变量设置。
     */
    private fun installEdgePlugin(context: Context): Boolean {
        val code = context.assets.open("defaultData/plugin-edge.js").readAllText()
        val exist = dbm.pluginDao.getByPluginId(EDGE_PLUGIN_ID)
        if (exist != null) {
            // 脚本有更新则覆盖，但保留用户填写的变量
            if (exist.code != code) {
                dbm.pluginDao.update(exist.copy(code = code))
                Log.i(TAG, "Edge plugin script updated")
                return true
            }
            return false
        }

        dbm.pluginDao.insert(
            Plugin(
                isEnabled = true,
                code = code,
                pluginId = EDGE_PLUGIN_ID,
                name = "Edge",
                author = "TTS Server",
            )
        )
        Log.i(TAG, "Edge plugin installed")
        return true
    }

    /**
     * 导入内置语音包。若已存在同名分组则跳过，避免重复导入。
     */
    private fun importBuiltInVoicePack(context: Context): Boolean {
        val groupName = BUILT_IN_GROUP_NAME
        val exist = dbm.systemTtsV2.allGroup().firstOrNull { it.group.name == groupName }
        if (exist != null && exist.list.isNotEmpty()) return false

        val bytes = context.assets.open(BUILT_IN_VOICE_PACK).use { it.readBytes() }
        val result = MultiTtsVoicePackImporter.convert(
            zipBytes = bytes,
            pluginId = EDGE_PLUGIN_ID,
            groupName = groupName,
        ) ?: run {
            Log.e(TAG, "Failed to parse built-in voice pack")
            return false
        }

        dbm.systemTtsV2.insertGroup(result.group)
        result.ttsList.forEach { dbm.systemTtsV2.insert(it) }
        Log.i(TAG, "Built-in voice pack imported, ${result.ttsList.size} voices")
        return true
    }
}
