package com.github.jing332.tts.speech.plugin.engine

import android.R.attr.country
import android.content.Context
import android.widget.LinearLayout
import com.github.jing332.common.utils.dp
import com.github.jing332.common.utils.toCountryFlagEmoji
import com.github.jing332.database.entities.plugin.Plugin
import com.github.jing332.script.toMap
import io.github.oshai.kotlinlogging.KotlinLogging
import org.mozilla.javascript.ScriptRuntime
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.ScriptableObject
import java.util.Locale
import kotlin.to

class TtsPluginUiEngineV2(context: Context, plugin: Plugin) : TtsPluginEngineV2(context, plugin) {
    companion object {
        private val logger = KotlinLogging.logger("TtsPluginUiEngineV2")

        const val FUNC_SAMPLE_RATE = "getAudioSampleRate"
        const val FUNC_IS_NEED_DECODE = "isNeedDecode"

        const val FUNC_LOCALES = "getLocales"
        const val FUNC_VOICES = "getVoices"
        const val FUNC_VOICE_AVAILABILITY = "getVoiceAvailability"

        const val FUNC_ON_LOAD_UI = "onLoadUI"
        const val FUNC_ON_LOAD_DATA = "onLoadData"
        const val FUNC_ON_VOICE_CHANGED = "onVoiceChanged"

        const val OBJ_UI_JS = "EditorJS"

        /** 插件用它标记线上列表未提供的语言/音色，App 端据此标红并排在末尾 */
        const val UNAVAILABLE_MARK = "⛔ "
    }

    fun dp(px: Int): Int {
        return px.dp
    }

    private val editUiJsObject: ScriptableObject by lazy {
        engine.get(OBJ_UI_JS) as? ScriptableObject
            ?: throw IllegalStateException("$OBJ_UI_JS not found")
    }

    override fun execute(script: String): Any? {
        return super.execute(PackageImporter.default + script)
    }


    fun getSampleRate(locale: String, voice: String): Int? {
        runtime.console.debug("getSampleRate($locale, $voice)")

        return engine.invokeMethod(
            editUiJsObject,
            FUNC_SAMPLE_RATE,
            locale,
            voice
        )?.run {
            return if (this is Int) this
            else (this as Double).toInt()
        }
    }

    fun isNeedDecode(locale: String, voice: String): Boolean {
        runtime.console.debug("isNeedDecode($locale, $voice)")

        return try {
            engine.invokeMethod(editUiJsObject, FUNC_IS_NEED_DECODE, locale, voice)?.run {
                if (this is Boolean) this
                else (this as Double).toInt() == 1
            } ?: true
        } catch (_: NoSuchMethodException) {
            true
        }
    }

    fun getLocales(): List<LocaleItem> {
        return engine.invokeMethod(editUiJsObject, FUNC_LOCALES).run {
            when (this) {
                is List<*> -> this.mapNotNull {
                    val raw = it?.toString() ?: return@mapNotNull null
                    val available = !raw.startsWith(UNAVAILABLE_MARK)
                    val tag = raw.removePrefix(UNAVAILABLE_MARK)
                    val locale = Locale.forLanguageTag(tag)
                    LocaleItem(
                        id = tag,
                        name = locale.country.toCountryFlagEmoji() + " " + locale.displayName,
                        available = available
                    )
                }

                is Map<*, *> -> {
                    this.mapNotNull { (key, value) ->
                        val raw = key?.toString() ?: return@mapNotNull null
                        LocaleItem(
                            id = raw.removePrefix(UNAVAILABLE_MARK),
                            name = value?.toString() ?: "",
                            available = !raw.startsWith(UNAVAILABLE_MARK)
                        )
                    }
                }

                else -> emptyList()
            }
        }
    }

    fun getVoices(locale: String): List<Voice> {
        return engine.invokeMethod(editUiJsObject, FUNC_VOICES, locale).run {
            when (this) {
                is ScriptableObject -> {
                    toMap<Any, Any>().map { (key, value) ->
                        ScriptRuntime.toString(key) to value
                    }.map { (key, value) ->
                        var icon: String? = null
                        var name: String = if (value is CharSequence) value.toString() else ""

                        if (value is ScriptableObject) {
                            icon = value.get("iconUrl")?.toString()
                                ?: value.get("icon")?.toString()

                            name = value.get("name")?.toString() ?: name
                        }

                        val available = !name.startsWith(UNAVAILABLE_MARK)
                        Voice(
                            id = key.toString(),
                            name = name.removePrefix(UNAVAILABLE_MARK),
                            icon = icon,
                            available = available
                        )
                    }
                }

                else -> emptyList()
            }
        }
    }

    /** 各音色线上是否可用；插件未实现该函数时返回空表（视为未知，不做标记） */
    fun getVoiceAvailability(): Map<String, Boolean> {
        val raw = runCatching {
            engine.invokeMethod(editUiJsObject, FUNC_VOICE_AVAILABILITY)
        }.getOrElse { e ->
            logger.debug(e) { "getVoiceAvailability() failed" }
            return emptyMap()
        }

        val scriptable = raw as? Scriptable ?: return emptyMap()
        return scriptable.ids.associate { id ->
            val name = id.toString()
            name to (ScriptableObject.getProperty(scriptable, name)?.toString() != "false")
        }
    }

    fun onLoadData() {
        runtime.console.debug("onLoadData()...")

        try {
            engine.invokeMethod(editUiJsObject, FUNC_ON_LOAD_DATA)
        } catch (_: NoSuchMethodException) {
        }
    }

    fun onLoadUI(context: Context, container: LinearLayout) {
        runtime.console.debug("onLoadUI()...")
        try {
            engine.invokeMethod(
                editUiJsObject,
                FUNC_ON_LOAD_UI,
                context,
                container
            )
        } catch (_: NoSuchMethodException) {
        }
    }

    fun onVoiceChanged(locale: String, voice: String) {
        runtime.console.debug("onVoiceChanged($locale, $voice)")

        try {
            engine.invokeMethod(
                editUiJsObject,
                FUNC_ON_VOICE_CHANGED,
                locale,
                voice
            )
        } catch (_: NoSuchMethodException) {
        }
    }

    data class LocaleItem(val id: String, val name: String, val available: Boolean)

    data class Voice(
        val id: String,
        val name: String,
        val icon: String? = null,
        val available: Boolean = true,
    )
}