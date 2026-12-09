// SPDX-License-Identifier: GPL-3.0-or-later
package dev.armine

import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.net.SocketTimeoutException
import kotlin.random.Random
import org.json.JSONArray
import org.json.JSONException
import org.junit.Assert.*
import org.junit.Test

class SecurityTest {
    private fun frame(bytes: ByteArray) =
        FrameReader(BufferedInputStream(ByteArrayInputStream(bytes))).poll()

    @Test fun frameRequiresUtf8AndOneObject() {
        assertEquals("value", frame("{\"field\":\"value\"}\r\n".toByteArray())!!.getString("field"))
        assertThrows(IOException::class.java) {
            frame("{\"field\":\"".toByteArray() + byteArrayOf(0xc3.toByte(), 0x28) + "\"}\n".toByteArray())
        }
        for (text in listOf("{} {}\n", "{}\u0000\n", "[]\n")) {
            assertThrows(IllegalArgumentException::class.java) { frame(text.toByteArray()) }
        }
    }

    @Test fun partialFrameBudgetSurvivesPollTimeouts() {
        var time = 0L
        val input = object : InputStream() {
            var first = true
            override fun read(): Int {
                if (!first) throw SocketTimeoutException()
                first = false
                return '{'.code
            }
        }
        val reader = FrameReader(BufferedInputStream(input)) { time }
        assertNull(reader.poll())
        time = 9_999_999_999L
        assertNull(reader.poll())
        time++
        assertThrows(IOException::class.java) { reader.poll() }
    }

    @Test fun seededParserBoundaryCorpus() {
        val seed = 2402
        val random = Random(seed)
        repeat(2_000) {
            val bytes = random.nextBytes(random.nextInt(257))
            try {
                frame(bytes + '\n'.code.toByte())
            } catch (_: IOException) {
            } catch (_: JSONException) {
            } catch (_: IllegalArgumentException) {
            }
            val text = bytes.joinToString("") { (32 + (it.toInt() and 255) % 95).toChar().toString() }
            runBoundary { text.unhex(0, 128) }
            runBoundary { Coin.BTC.wallet(text) }
            runBoundary { PoolConfig.validateEndpoint(text) }
            runBoundary { MiningJob(JSONArray().put(text), byteArrayOf(), 4, ByteArray(32)) }
        }
    }

    private fun runBoundary(test: () -> Unit) {
        try {
            test()
        } catch (_: IllegalArgumentException) {
        } catch (_: JSONException) {
        }
    }

    @Test fun jniRejectsInvalidSizesAndNonceBoundaries() {
        check(NativeMiner.selfTest())
        val method = NativeMiner::class.java.getDeclaredMethod(
            "scanNative", Int::class.javaPrimitiveType, ByteArray::class.java, Long::class.javaPrimitiveType,
            Int::class.javaPrimitiveType, ByteArray::class.java, IntArray::class.java
        )
        method.isAccessible = true
        val header = ByteArray(80)
        val target = ByteArray(32)
        val hits = IntArray(17)
        fun scan(algorithm: Int = 0, data: ByteArray? = header, start: Long = 0, count: Int = 1,
                 limit: ByteArray? = target, result: IntArray? = hits) =
            method.invoke(NativeMiner, algorithm, data, start, count, limit, result)
        for (rejected in listOf(scan(algorithm = 2), scan(data = null), scan(data = ByteArray(79)),
            scan(start = -1), scan(start = Long.MAX_VALUE), scan(start = 0xffffffffL, count = 2),
            scan(count = 0), scan(count = 8193), scan(algorithm = 1, count = 33), scan(limit = null),
            scan(limit = ByteArray(31)), scan(result = null), scan(result = IntArray(16)))) {
            assertEquals(-1, rejected)
        }
        assertEquals(1, scan(start = 0xffffffffL))
        assertEquals(1, scan(algorithm = 1, start = 0xffffffffL))
    }
}
