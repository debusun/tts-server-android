package com.github.jing332.tts

import com.github.jing332.tts.speech.plugin.engine.TtsPluginUiEngineV2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mozilla.javascript.BaseFunction
import org.mozilla.javascript.Context
import org.mozilla.javascript.ImporterTopLevel
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.ScriptableObject
import org.mozilla.javascript.Undefined
import java.util.HashMap

/**
 * 插件 JS 的回归测试。
 *
 * 背景（真机实测）：
 * 插件收到的 text / voice 等参数是 Kotlin 传过来的 `java.lang.String`。
 * Rhino 在这种对象上调用 `text.replace(/正则/g, ...)` 时，会尝试匹配
 * `java.lang.String.replace` 的多个重载（CharSequence/CharSequence 与 char/char），
 * 从而抛出歧义异常：
 *
 * ```
 * 对应于 JavaScript 参数类型 (object,string) 的 Java 方法
 * java.lang.String.replace 的选择不明确
 * ```
 *
 * 该异常会中断合成流程，表现为「试听无声 + 错误提示为空」。
 *
 * 这里用真实的 Rhino 引擎与真实的 Java String 复现该场景，
 * 确保插件里的字符串处理不会退回到有歧义的写法。
 */
class PluginJsAmbiguityTest {

    /** 待检查的插件脚本（位于 app 模块的 assets）。 */
    private val pluginScripts = listOf(
        "plugin-edge.js",
        "plugin-azure.js",
    )

    /**
     * 读取插件脚本。
     *
     * 优先读 app 模块里的真实脚本（保证测的是最新版本），
     * 读不到时退回 test resources 中的副本。
     */
    private fun loadPlugin(name: String): String? {
        val paths = listOf(
            "app/src/main/assets/defaultData/$name",
            "../app/src/main/assets/defaultData/$name",
        )
        for (p in paths) {
            val f = java.io.File(p)
            if (f.exists()) return f.readText()
        }
        return javaClass.classLoader
            ?.getResourceAsStream("defaultData/$name")
            ?.use { it.readBytes().toString(Charsets.UTF_8) }
    }

    /**
     * 在真实 Rhino 中执行脚本，并暴露一个与真机一致的环境：
     * `request` 是 java.util.Map，取出的 text/voice 是 java.lang.String。
     */
    private fun withRhino(script: String, block: (Context, ScriptableObject) -> Unit) {
        val cx = Context.enter()
        try {
            cx.setOptimizationLevel(-1)
            val global = ImporterTopLevel(cx) as ScriptableObject
            ScriptableObject.putProperty(global, "print", object : BaseFunction() {
                override fun call(
                    c: Context, s: Scriptable, t: Scriptable, a: Array<out Any>?
                ): Any = Undefined.instance
            })

            // 与真机一致：request 是 java.util.Map，取出的值是 java.lang.String
            val request = HashMap<String, Any>()
            request["text"] = "如果喜欢这个项目的话请点个Star吧。 A&B <tag> \"引号\""
            request["locale"] = "zh-CN"
            request["voice"] = "zh-CN-XiaoxiaoNeural"
            request["rate"] = 50
            request["speed"] = 50
            request["volume"] = 50
            request["pitch"] = 50
            ScriptableObject.putProperty(global, "request", Context.javaToJS(request, global))

            // ttsrv（Azure 插件顶层会用到）
            val userVars = cx.newObject(global) as ScriptableObject
            ScriptableObject.putProperty(userVars, "key", "test-key")
            ScriptableObject.putProperty(userVars, "region", "eastus")
            val ttsData = cx.newObject(global) as ScriptableObject
            ScriptableObject.putProperty(ttsData, "data", cx.newObject(global))
            val ttsrv = cx.newObject(global) as ScriptableObject
            ScriptableObject.putProperty(ttsrv, "userVars", userVars)
            ScriptableObject.putProperty(ttsrv, "tts", ttsData)
            ScriptableObject.putProperty(global, "ttsrv", ttsrv)

            cx.evaluateString(global, script, "plugin.js", 1, null)
            block(cx, global)
        } finally {
            Context.exit()
        }
    }

    @Test
    fun pluginScriptsMustNotUseAmbiguousStringReplace() {
        val checked = mutableListOf<String>()
        for (name in pluginScripts) {
            val script = loadPlugin(name) ?: continue
            checked.add(name)

            // 正则字面量形式的 .replace( 在 Java String 上会触发重载歧义。
            // 逐行检查并跳过注释行（注释里会写到这种写法作为反例）。
            script.lines().forEachIndexed { index, line ->
                val code = line.trimStart()
                if (code.startsWith("//") || code.startsWith("*") || code.startsWith("/*")) return@forEachIndexed
                assertTrue(
                    "$name:${index + 1} 使用了 .replace(/正则/...) 形式，" +
                        "在 Java String 上会触发 Rhino 方法重载歧义，请改用 split/join",
                    !Regex("""\.replace\(\s*/""").containsMatchIn(code)
                )
            }
        }
        assertTrue("未找到任何插件脚本用于检查", checked.isNotEmpty())
    }

    @Test
    fun edgePluginEscapeXmlHandlesJavaString() {
        val script = loadPlugin("plugin-edge.js") ?: return
        withRhino(script) { cx, global ->
            // 直接用 request 里的 Java String 调用 escapeXml，不应抛歧义异常
            val result = cx.evaluateString(global, "escapeXml(request.get('text'))", "t.js", 1, null)
            assertNotNull(result)
            assertTrue("result=$result", result.toString().contains("&amp;"))
        }
    }

    @Test
    fun edgePluginBuildSsmlHandlesJavaString() {
        val script = loadPlugin("plugin-edge.js") ?: return
        withRhino(script) { cx, global ->
            val result = cx.evaluateString(
                global,
                "buildSsml(request.get('text'), request.get('voice'), '+0%', '+0%', '+0Hz')",
                "t.js", 1, null
            )
            assertNotNull(result)
            val ssml = result.toString()
            assertTrue(ssml.contains("<speak"))
            assertTrue(ssml.contains("&amp;"))
            assertTrue(ssml.contains("XiaoxiaoNeural"))
        }
    }

    @Test
    fun edgePluginFullVoiceNameHandlesJavaString() {
        val script = loadPlugin("plugin-edge.js") ?: return
        withRhino(script) { cx, global ->
            val result = cx.evaluateString(
                global, "fullVoiceName(request.get('voice'))", "t.js", 1, null
            )
            assertNotNull(result)
            assertEquals(
                "Microsoft Server Speech Text to Speech Voice (zh-CN, XiaoxiaoNeural)",
                result.toString()
            )
        }
    }

    @Test
    fun azurePluginEscapeXmlHandlesJavaString() {
        val script = loadPlugin("plugin-azure.js") ?: return
        withRhino(script) { cx, global ->
            val result = cx.evaluateString(global, "escapeXml(request.get('text'))", "t.js", 1, null)
            assertNotNull(result)
            assertTrue("result=$result", result.toString().contains("&amp;"))
        }
    }

    /**
     * request 是 java.util.Map，取值必须用 get()。
     * 直接写 request.text 会得到 undefined，导致合成出空 SSML。
     */
    @Test
    fun edgePluginMustReadRequestViaGet() {
        val script = loadPlugin("plugin-edge.js") ?: return
        withRhino(script) { cx, global ->
            // 模拟插件读取参数的写法
            val text = cx.evaluateString(global, "request.get('text')", "t.js", 1, null)
            assertNotNull(text)
            assertTrue("text=$text", Context.toString(text).contains("点个Star"))

            // 插件内部不得使用属性访问方式读 Map（跳过注释行）
            script.lines().forEachIndexed { index, line ->
                val code = line.trimStart()
                if (code.startsWith("//") || code.startsWith("*") || code.startsWith("/*")) return@forEachIndexed
                assertTrue(
                    "plugin-edge.js:${index + 1} 使用了 request.text 读取 Map，" +
                        "会得到 undefined，应改用 request.get('text')",
                    !Regex("""request\.(text|voice|speed|rate|volume|pitch)\b""").containsMatchIn(code)
                )
            }
        }
    }

    /**
     * 时间戳必须是 JS Date.toString 风格且为 UTC：
     * "Fri Dec 11 2026 17:14:53 GMT+0000 (Coordinated Universal Time)"
     * 格式不符时服务端只返回 turn.start，不返回音频。
     */
    @Test
    fun edgePluginTimestampFormatMatchesEdge() {
        val script = loadPlugin("plugin-edge.js") ?: return
        withRhino(script) { cx, global ->
            val ts = cx.evaluateString(global, "edgeTimestamp()", "t.js", 1, null)
            assertNotNull(ts)
            val s = ts.toString()
            // 形如 "Fri Dec 11 2026 17:14:53 GMT+0000 (Coordinated Universal Time)"
            assertTrue("timestamp=$s", s.matches(
                Regex("""^[A-Z][a-z]{2} [A-Z][a-z]{2} \d{2} \d{4} \d{2}:\d{2}:\d{2} GMT\+0000 \(Coordinated Universal Time\)$""")
            ))
        }
    }

    /**
     * 二进制回调是 NativeBuffer，JS 侧看不到 length / byteLength，
     * 必须用 new Uint8Array(buf) 包装后再读取。
     */
    @Test
    fun edgePluginConvertsBinaryBufferCorrectly() {
        val script = loadPlugin("plugin-edge.js") ?: return
        withRhino(script) { cx, global ->
            // 构造一个 NativeUint8Array（与真实 NativeBuffer 同源）
            val arr = cx.newArray(global, 5)
            for (i in 0 until 5) ScriptableObject.putProperty(arr, i, i + 1)
            val buf = cx.newObject(global, "Uint8Array", arrayOf(arr, 0, 5)) as Scriptable
            ScriptableObject.putProperty(global, "testBuf", buf)

            val bytes = cx.evaluateString(global, "toByteArray(testBuf)", "t.js", 1, null)
            assertNotNull(bytes)
            assertEquals(5, (ScriptableObject.getProperty(bytes as Scriptable, "length") as Number).toInt())
        }
    }

    /**
     * 帧解析：微软的二进制帧前 2 字节是 HTTP 风格头长度，
     * 之后是头，其后才是音频数据。
     */
    @Test
    fun edgePluginParsesAudioFrame() {
        val script = loadPlugin("plugin-edge.js") ?: return
        withRhino(script) { cx, global ->
            val header = "Path:audio\r\nContent-Type:audio/mpeg\r\n\r\n"
            val payload = byteArrayOf(1, 2, 3, 4)
            val frame = ByteArray(2 + header.length + payload.size)
            frame[0] = ((header.length shr 8) and 0xFF).toByte()
            frame[1] = (header.length and 0xFF).toByte()
            for (i in header.indices) frame[2 + i] = header[i].code.toByte()
            for (i in payload.indices) frame[2 + header.length + i] = payload[i]

            // 用 JS 数组传入
            val jsFrame = cx.newArray(global, frame.size)
            for (i in frame.indices) {
                ScriptableObject.putProperty(jsFrame, i, frame[i].toInt() and 0xFF)
            }
            ScriptableObject.putProperty(global, "testFrame", jsFrame)

            val result = cx.evaluateString(global, "parseAudioFrame(testFrame)", "t.js", 1, null)
            assertNotNull(result)
            val r = result as Scriptable
            fun prop(n: String) = ScriptableObject.getProperty(r, n)
            assertEquals(true, prop("isAudio"))
            assertEquals(payload.size, (prop("audioLength") as Number).toInt())
            assertEquals(2 + header.length, (prop("audioStart") as Number).toInt())
        }
    }

    /**
     * 线上列表未提供的语言/音色：加 ⛔ 前缀供 App 标红，并排在列表末尾。
     */
    @Test
    fun edgePluginMarksUnavailableEntriesLast() {
        val script = loadPlugin("plugin-edge.js") ?: return
        withRhino(script) { cx, global ->
            cx.evaluateString(
                global,
                "voices = [" +
                    "{ShortName:'zh-CN-AAA',Locale:'zh-CN',FriendlyName:'可用',Available:true}," +
                    "{ShortName:'zh-CN-ZZZ',Locale:'zh-CN',FriendlyName:'下线',Available:false}," +
                    "{ShortName:'yue-CN-Gone',Locale:'yue-CN',FriendlyName:'粤语下线',Available:false}" +
                    "];",
                "t.js", 1, null
            )

            val ordered = cx.evaluateString(
                global,
                "var out=[]; var m=EditorJS.getVoices('zh-CN'); for (var k in m) out.push(k); out.join(',')",
                "t.js", 1, null
            ).toString()
            assertEquals("zh-CN-AAA,zh-CN-ZZZ", ordered)

            val marked = cx.evaluateString(
                global,
                "var m2=EditorJS.getVoices('zh-CN'); m2['zh-CN-ZZZ'].indexOf(MARK_UNAVAILABLE_PREFIX) === 0",
                "t.js", 1, null
            )
            assertEquals(true, marked)

            val locales = cx.evaluateString(
                global, "EditorJS.getLocales().join(',')", "t.js", 1, null
            ).toString()
            assertEquals(
                "zh-CN,${TtsPluginUiEngineV2.UNAVAILABLE_MARK}yue-CN",
                locales
            )

            val availability = cx.evaluateString(
                global,
                "var a=EditorJS.getVoiceAvailability(); a['zh-CN-AAA'] + ',' + a['zh-CN-ZZZ'] + ',' + a['yue-CN-Gone']",
                "t.js", 1, null
            ).toString()
            assertEquals("true,false,false", availability)
        }
    }
}
