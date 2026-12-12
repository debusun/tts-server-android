package com.github.jing332.tts

import com.github.jing332.tts.speech.plugin.engine.JsBridgeInputStream
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mozilla.javascript.Context

/**
 * 试听时插件报错常常表现为弹窗只显示 null，原因是 close() 覆盖了插件给出的错误。
 * 这些用例锁住“真实原因不被吞掉”的行为。
 */
class JsBridgeInputStreamTest {

    private fun inRhinoContext(block: () -> Unit) {
        val cx = Context.enter()
        try {
            block()
        } finally {
            Context.exit()
        }
    }

    @Test
    fun pluginErrorSurvivesClose() = inRhinoContext {
        runBlocking {
            val stream = JsBridgeInputStream()
            val callback = stream.getCallback(Mutex())
            callback.error("未收到音频数据，请检查音色与文本语言是否匹配")

            val thrown = runCatching { stream.readBytes() }.exceptionOrNull()
            assertTrue(
                "抛出的是: ${thrown?.message}",
                thrown?.message?.contains("未收到音频数据") == true
            )
        }
    }

    @Test
    fun closeWithoutDataStillReportsNoDataWritten() = inRhinoContext {
        runBlocking {
            val stream = JsBridgeInputStream()
            stream.getCallback(Mutex()).close()

            val thrown = runCatching { stream.readBytes() }.exceptionOrNull()
            assertTrue("抛出的是: ${thrown?.message}", thrown?.message?.contains("No data written") == true)
        }
    }
}
