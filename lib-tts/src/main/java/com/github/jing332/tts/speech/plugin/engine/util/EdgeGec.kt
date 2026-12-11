package com.github.jing332.tts.speech.plugin.engine.util

/**
 * 微软 Edge "Read Aloud" 在线语音服务的 Sec-MS-GEC 令牌生成器。
 *
 * 该令牌是 2023 年后 Edge 朗读接口新增的校验项，缺失或格式不对服务端会返回 HTTP 403。
 * 令牌格式为 `<CS64, 16 hex>-<SHA-256, 64 hex>`，其中 CS64 是基于 SHA-256 摘要的
 * 自定义校验和（并非标准算法），SHA-256 也使用了被改写的首块。
 *
 * 本实现移植自 edge-tts (Python) / edge-tts-java，对应 edge-tts 的 token version 2。
 *
 * 参考：
 * - https://github.com/rany2/edge-tts (src/edge_tts/drm.py)
 * - https://github.com/thanhbestdict/edge-tts-java (SecMsGec.java)
 */
object EdgeGec {
    const val TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"

    /**
     * Chromium 主版本号。只要前缀是 `2-` 即可，具体版本号服务端不校验，
     * 但 User-Agent 里的版本需与之大致对应。
     */
    const val CHROMIUM_FULL_VERSION = "143.0.3650.75"

    /** Sec-MS-GEC-Version 头的值，前缀 `2-` 是服务端硬性要求。 */
    const val VERSION = "2-$CHROMIUM_FULL_VERSION"

    /** 微软朗读接口要求的浏览器 UA，缺失或过旧会被拒绝。 */
    const val CHROMIUM_MAJOR_VERSION = "143"

    const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/$CHROMIUM_MAJOR_VERSION.0.0.0 " +
            "Safari/537.36 Edg/$CHROMIUM_MAJOR_VERSION.0.0.0"

    /** 朗读接口域名。 */
    const val HOST = "speech.platform.bing.com"

    /** 朗读接口路径（不含域名）。 */
    const val PATH = "/consumer/speech/synthesize/readaloud/edge/v1"

    /** 音色列表接口地址。 */
    const val VOICE_LIST_URL =
        "https://$HOST/consumer/speech/synthesize/readaloud/voices/list?trustedclienttoken=$TRUSTED_CLIENT_TOKEN"

    /** 输出音频格式：24kHz 单声道 48kbps MP3。 */
    const val OUTPUT_FORMAT = "audio-24khz-48kbitrate-mono-mp3"

    /** 单次请求文本最大字节数（UTF-8），超出需要自行分片。 */
    const val MAX_TEXT_BYTES = 4096

    // 1601-01-01 (Windows file time) 与 1970-01-01 之间的秒数
    private const val WIN_EPOCH = 11644473600L

    // FIPS 180-4 初始散列值与轮常量
    private val SHA256_INITIAL = intArrayOf(
        0x6A09E667.toInt(), 0xBB67AE85.toInt(), 0x3C6EF372.toInt(), 0xA54FF53A.toInt(),
        0x510E527F.toInt(), 0x9B05688C.toInt(), 0x1F83D9AB.toInt(), 0x5BE0CD19.toInt(),
    )

    private val K = intArrayOf(
        0x428A2F98.toInt(), 0x71374491.toInt(), 0xB5C0FBCF.toInt(), 0xE9B5DBA5.toInt(), 0x3956C25B.toInt(), 0x59F111F1.toInt(), 0x923F82A4.toInt(), 0xAB1C5ED5.toInt(),
        0xD807AA98.toInt(), 0x12835B01.toInt(), 0x243185BE.toInt(), 0x550C7DC3.toInt(), 0x72BE5D74.toInt(), 0x80DEB1FE.toInt(), 0x9BDC06A7.toInt(), 0xC19BF174.toInt(),
        0xE49B69C1.toInt(), 0xEFBE4786.toInt(), 0x0FC19DC6.toInt(), 0x240CA1CC.toInt(), 0x2DE92C6F.toInt(), 0x4A7484AA.toInt(), 0x5CB0A9DC.toInt(), 0x76F988DA.toInt(),
        0x983E5152.toInt(), 0xA831C66D.toInt(), 0xB00327C8.toInt(), 0xBF597FC7.toInt(), 0xC6E00BF3.toInt(), 0xD5A79147.toInt(), 0x06CA6351.toInt(), 0x14292967.toInt(),
        0x27B70A85.toInt(), 0x2E1B2138.toInt(), 0x4D2C6DFC.toInt(), 0x53380D13.toInt(), 0x650A7354.toInt(), 0x766A0ABB.toInt(), 0x81C2C92E.toInt(), 0x92722C85.toInt(),
        0xA2BFE8A1.toInt(), 0xA81A664B.toInt(), 0xC24B8B70.toInt(), 0xC76C51A3.toInt(), 0xD192E819.toInt(), 0xD6990624.toInt(), 0xF40E3585.toInt(), 0x106AA070.toInt(),
        0x19A4C116.toInt(), 0x1E376C08.toInt(), 0x2748774C.toInt(), 0x34B0BCB5.toInt(), 0x391C0CB3.toInt(), 0x4ED8AA4A.toInt(), 0x5B9CCA4F.toInt(), 0x682E6FF3.toInt(),
        0x748F82EE.toInt(), 0x78A5636F.toInt(), 0x84C87814.toInt(), 0x8CC70208.toInt(), 0x90BEFFFA.toInt(), 0xA4506CEB.toInt(), 0xBEF9A3F7.toInt(), 0xC67178F2.toInt(),
    )

    // 被改写的首块：其工作状态与预计算的调度字
    private val SHA256_STATE = intArrayOf(
        0xFD9FBEA2.toInt(), 0x91243CE7.toInt(), 0xBE499094.toInt(), 0xCD2E1E0A.toInt(),
        0x6C006F49.toInt(), 0x04BD35AB.toInt(), 0xFEB0A7E4.toInt(), 0x03EFFBD2.toInt(),
    )

    private val SHA256_SCHEDULE = intArrayOf(
        0xEB24BF9E.toInt(), 0x1558691F.toInt(), 0xA0C09EE2.toInt(), 0x0CFA32BA.toInt(), 0xA622EE8C.toInt(), 0xD1DD9491.toInt(), 0xC0DD25A0.toInt(), 0xF9E70AB6.toInt(),
        0xF0C31573.toInt(), 0x7058CE4E.toInt(), 0x7188E606.toInt(), 0x00E5AB33.toInt(), 0xD258B060.toInt(), 0x72766564.toInt(),
    )

    private const val SHA256_ADJUSTMENT = 0xC9DC06A7.toInt()
    private const val SIGMA0_ADJUSTMENT = 0x059C0B80.toInt()
    private const val SIGMA1_ADJUSTMENT = 0x000B92C0.toInt()

    private val K_FIRST_BLOCK = K.copyOf().also { it[14] = SHA256_ADJUSTMENT }

    private val CS64_COEFFICIENTS = arrayOf(
        intArrayOf(0xE82E91B1.toInt(), 0xB32700D0.toInt()),
        intArrayOf(0x44DE24C6.toInt(), 0x88DFF51D.toInt()),
        intArrayOf(0x3BEB65BC.toInt(), 0x29514038.toInt()),
        intArrayOf(0xC89C5933.toInt(), 0xB328CBDF.toInt()),
        intArrayOf(0x8D1EC211.toInt(), 0xD405B4D5.toInt()),
        intArrayOf(0x314EF5D5.toInt(), 0x26E55F3C.toInt()),
        intArrayOf(0xE92491B1.toInt(), 0x607801C6.toInt()),
        intArrayOf(0xF0A5B9D5.toInt(), 0x82B2C1FB.toInt()),
        intArrayOf(0x06064CF3.toInt(), 0xFA51A3DA.toInt()),
        intArrayOf(0xDA79FA60.toInt(), 0x207CC464.toInt()),
        intArrayOf(0xBED20560.toInt(), 0x3C3C74F3.toInt()),
        intArrayOf(0x89F9C9F8.toInt(), 0xD2D14B61.toInt()),
        intArrayOf(0x35FA38C6.toInt(), 0xBB04A2C1.toInt()),
        intArrayOf(0xCB49E3C6.toInt(), 0xC5626167.toInt()),
    )

    private const val CS64_FACTOR = 0x82893933.toInt()
    private const val CS64_ADJUSTMENT0 = 0xF2F90B1A.toInt()
    private const val CS64_ADJUSTMENT1 = 0x0B1A0000.toInt()

    /** 设备与服务器的时钟偏差（毫秒），服务端返回 403 时可据此校正。 */
    @Volatile
    private var clockSkewMillis = 0L

    /**
     * 生成当前时刻的令牌。
     */
    @JvmStatic
    fun generate(): String = generate(System.currentTimeMillis() + clockSkewMillis)

    /**
     * 生成指定时刻（Unix 毫秒）的令牌，便于测试。
     */
    @JvmStatic
    fun generate(unixMillis: Long): String {
        var seconds = unixMillis / 1000L + WIN_EPOCH
        seconds -= seconds % 300
        val data = ((seconds * 10_000_000L).toString() + TRUSTED_CLIENT_TOKEN)
            .toByteArray(Charsets.US_ASCII)
        val digest = sha256(data)
        val cs64 = cs64(data, digest)
        val cs64Bytes = ByteArray(8)
        putIntLe(cs64Bytes, 0, cs64[0])
        putIntLe(cs64Bytes, 4, cs64[1])
        return hex(cs64Bytes) + "-" + hex(digest)
    }

    /**
     * 使用服务端返回的 Date 头校正本地时钟偏差。
     * @param serverDate RFC 1123 格式的日期字符串
     */
    @JvmStatic
    fun adjustClockSkew(serverDate: String?): Boolean {
        if (serverDate.isNullOrBlank()) return false
        return try {
            val format = java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", java.util.Locale.US)
            format.timeZone = java.util.TimeZone.getTimeZone("UTC")
            val date = format.parse(serverDate.trim()) ?: return false
            clockSkewMillis += date.time - (System.currentTimeMillis() + clockSkewMillis)
            true
        } catch (e: Exception) {
            false
        }
    }

    @JvmStatic
    fun clockSkewMillis(): Long = clockSkewMillis

    // ------------------------------------------------------------------ SHA-256（改写首块）

    private fun sha256(data: ByteArray): ByteArray {
        require(data.size >= 7) { "Token salt must contain at least seven bytes" }
        val length = 57L + data.size
        // 非负的 (55 - length) mod 64
        val zeros = (((55L - length) % 64L + 64L) % 64L).toInt()
        val padded = ByteArray(data.size - 7 + 1 + zeros + 8)
        System.arraycopy(data, 7, padded, 0, data.size - 7)
        padded[data.size - 7] = 0x80.toByte()
        val bits = length * 8
        for (i in 0 until 8) {
            padded[padded.size - 1 - i] = (bits ushr (8 * i)).toByte()
        }

        var state = initialState(data)
        val w = IntArray(64)
        var offset = 0
        while (offset < padded.size) {
            for (i in 0 until 16) {
                w[i] = getIntBe(padded, offset + 4 * i)
            }
            expand(w, 16)
            val working = rounds(state, w, 0, K)
            for (i in 0 until 8) {
                state[i] += working[i]
            }
            offset += 64
        }
        val out = ByteArray(32)
        for (i in 0 until 8) {
            putIntBe(out, 4 * i, state[i])
        }
        return out
    }

    /** 改写首块后的初始状态，用于隐藏数据的前 7 字节。 */
    private fun initialState(data: ByteArray): IntArray {
        val w = IntArray(64)
        w[14] = ((data[0].toInt() and 0xFF) shl 16) or
            ((data[1].toInt() and 0xFF) shl 8) or
            (data[2].toInt() and 0xFF)
        w[15] = getIntBe(data, 3)
        for (i in 16 until 30) {
            var value = SHA256_SCHEDULE[i - 16]
            if (i - 2 >= 14) {
                value += if (i == 16) (sigma1(w[i - 2]) xor SIGMA1_ADJUSTMENT) else sigma1(w[i - 2])
            }
            if (i - 7 >= 14) {
                value += w[i - 7]
            }
            if (i - 15 >= 14) {
                value += if (i == 29) (sigma0(w[i - 15]) xor SIGMA0_ADJUSTMENT) else sigma0(w[i - 15])
            }
            w[i] = value
        }
        w[30] = sigma1(w[28]) + w[23] + sigma0(w[15]) + w[14] + SHA256_ADJUSTMENT - K[14]
        expand(w, 31)
        val working = rounds(SHA256_STATE, w, 14, K_FIRST_BLOCK)
        val state = IntArray(8)
        for (i in 0 until 8) {
            state[i] = SHA256_INITIAL[i] + working[i]
        }
        return state
    }

    private fun expand(w: IntArray, first: Int) {
        for (i in first until 64) {
            w[i] = sigma1(w[i - 2]) + w[i - 7] + sigma0(w[i - 15]) + w[i - 16]
        }
    }

    private fun rounds(state: IntArray, w: IntArray, first: Int, k: IntArray): IntArray {
        var a = state[0]; var b = state[1]; var c = state[2]; var d = state[3]
        var e = state[4]; var f = state[5]; var g = state[6]; var h = state[7]
        for (i in first until 64) {
            val t1 = h + (e.rotateRight(6) xor e.rotateRight(11) xor e.rotateRight(25)) +
                (g xor (e and (f xor g))) + k[i] + w[i]
            val t2 = (a.rotateRight(2) xor a.rotateRight(13) xor a.rotateRight(22)) +
                ((a and b) or (c and (a or b)))
            h = g; g = f; f = e; e = d + t1; d = c; c = b; b = a; a = t1 + t2
        }
        return intArrayOf(a, b, c, d, e, f, g, h)
    }

    private fun sigma0(x: Int): Int = x.rotateRight(7) xor x.rotateRight(18) xor (x ushr 3)

    private fun sigma1(x: Int): Int = x.rotateRight(17) xor x.rotateRight(19) xor (x ushr 10)

    // ------------------------------------------------------------------ CS64 校验和

    private fun cs64(data: ByteArray, digest: ByteArray): IntArray {
        val keyA = getIntLe(digest, 0) or 1
        val keyB = getIntLe(digest, 4) or 1
        val factors = intArrayOf(keyA * CS64_FACTOR, keyB * CS64_FACTOR)

        val words = wordsLe4Even(data)
        val count = CS64_COEFFICIENTS.size + words.size
        val terms = IntArray(count)
        val offsets = IntArray(count)
        for (i in CS64_COEFFICIENTS.indices) {
            terms[i] = CS64_COEFFICIENTS[i][0] * factors[i % 2]
            offsets[i] = CS64_COEFFICIENTS[i][1]
        }
        for (i in words.indices) {
            val word = words[i]
            var term = word * (if (i % 2 == 0) keyA else keyB)
            var offset = rol16(word) * (if (i % 2 == 0) 0xEF0569FB.toInt() else 0xC31713DB.toInt())
            if (i == 0) {
                term += CS64_ADJUSTMENT0 * factors[0]
                offset += CS64_ADJUSTMENT1
            }
            terms[CS64_COEFFICIENTS.size + i] = term
            offsets[CS64_COEFFICIENTS.size + i] = offset
        }

        var swapAcc = 0; var swapLast = 0; var state = 0; var acc = 0
        var i = 0
        while (i < count) {
            val x = terms[i]
            val y = terms[i + 1]
            var t = rol16(offsets[i] + x)
            var q = t * 0x76F50F34.toInt()
            swapAcc += rol16(q) * 0xC3EFEA97.toInt() + q
            t = rol16(offsets[i + 1] + y)
            q = t * 0x1881CE3C.toInt()
            swapLast = rol16(q) * 0x35BD1EC9.toInt() + q
            swapAcc += swapLast

            state = state * keyA + x
            state = rol16(state) * 0xCF98B111.toInt()
            state = rol16(state) * 0x87085B9F.toInt()
            state = rol16(state) * 0x12CEB96D.toInt()
            state = rol16(state) * 0x257E1D83.toInt()
            acc += state
            t = state * keyB + y
            t = rol16(t) * 0xA27416F5.toInt()
            t = rol16(t) * 0xD38396FF.toInt()
            state = rol16(rol16(t) * 0x7C932B89.toInt()) * 0xBFA49F69.toInt()
            acc += state
            i += 2
        }
        return intArrayOf(swapLast xor state, swapAcc xor acc)
    }

    /** 0x00 + data 的小端 32 位字，零填充到偶数个字。 */
    private fun wordsLe4Even(data: ByteArray): IntArray {
        val prefixed = ByteArray(data.size + 1)
        System.arraycopy(data, 0, prefixed, 1, data.size)
        var count = (prefixed.size + 3) / 4
        if (count % 2 != 0) count++
        val padded = ByteArray(count * 4)
        System.arraycopy(prefixed, 0, padded, 0, prefixed.size)
        val words = IntArray(count)
        for (i in 0 until count) {
            words[i] = getIntLe(padded, 4 * i)
        }
        return words
    }

    private fun rol16(value: Int): Int = value.rotateLeft(16)

    // ------------------------------------------------------------------ 辅助方法

    private fun getIntBe(b: ByteArray, i: Int): Int =
        ((b[i].toInt() and 0xFF) shl 24) or ((b[i + 1].toInt() and 0xFF) shl 16) or
            ((b[i + 2].toInt() and 0xFF) shl 8) or (b[i + 3].toInt() and 0xFF)

    private fun getIntLe(b: ByteArray, i: Int): Int =
        (b[i].toInt() and 0xFF) or ((b[i + 1].toInt() and 0xFF) shl 8) or
            ((b[i + 2].toInt() and 0xFF) shl 16) or ((b[i + 3].toInt() and 0xFF) shl 24)

    private fun putIntBe(b: ByteArray, i: Int, v: Int) {
        b[i] = (v ushr 24).toByte()
        b[i + 1] = (v ushr 16).toByte()
        b[i + 2] = (v ushr 8).toByte()
        b[i + 3] = v.toByte()
    }

    private fun putIntLe(b: ByteArray, i: Int, v: Int) {
        b[i] = v.toByte()
        b[i + 1] = (v ushr 8).toByte()
        b[i + 2] = (v ushr 16).toByte()
        b[i + 3] = (v ushr 24).toByte()
    }

    private fun hex(b: ByteArray): String {
        val sb = StringBuilder(b.size * 2)
        for (x in b) {
            val v = x.toInt() and 0xFF
            sb.append(HEX[v ushr 4])
            sb.append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    private val HEX = "0123456789ABCDEF".toCharArray()
}
