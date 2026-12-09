// SPDX-License-Identifier: GPL-3.0-or-later
package dev.armine

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.SSLException
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

internal enum class PoolState(val label: String) {
    IDLE("Idle"), CONNECTING("Connecting · TLS"), AUTHORIZING("Authorizing"),
    AUTHORIZED("Waiting for job"), WORKING("Receiving work"), RETRYING("Retrying"), STOPPED("Stopped")
}

internal class StratumClient(
    private val config: PoolConfig,
    private val active: AtomicBoolean,
    private val onShare: (Boolean) -> Unit,
    private val log: (String) -> Unit,
    private val tlsFactory: SSLSocketFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
) {
    val state = AtomicReference(PoolState.IDLE)
    val work = AtomicReference<MiningJob?>()
    val shares = ArrayBlockingQueue<Share>(64)
    private val socket = AtomicReference<Socket?>()

    fun close() {
        work.set(null)
        shares.clear()
        socket.getAndSet(null)?.let { runCatching { it.close() } }
    }

    // The caller runs this loop on its own thread.
    fun run() {
        var backoff = 1L
        while (active.get()) {
            val started = System.nanoTime()
            try {
                state.set(PoolState.CONNECTING)
                log("Connecting to pool over TLS")
                connect()
            } catch (_: SSLException) {
                if (active.get()) log("Pool TLS handshake or channel failed")
            } catch (_: Exception) {
                if (active.get()) log("Pool connection or protocol failed")
            } finally {
                close()
            }
            if (!active.get()) return
            if (secondsSince(started) >= 30) backoff = 1
            state.set(PoolState.RETRYING)
            log("Retry in ${backoff}s")
            try {
                Thread.sleep(backoff * 1000)
            } catch (_: InterruptedException) {
                return
            }
            backoff = minOf(30, backoff * 2)
        }
    }

    private fun connect() {
        val raw = Socket()
        socket.set(raw)
        if (!active.get()) return
        raw.connect(InetSocketAddress(config.host, config.port), 5_000)
        raw.soTimeout = 5_000
        val tls = tlsFactory.createSocket(raw, config.host, config.port, true) as SSLSocket
        tls.use {
            tls.sslParameters = tls.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
            tls.enabledProtocols = tls.supportedProtocols.filter { it == "TLSv1.2" || it == "TLSv1.3" }.toTypedArray()
            tls.startHandshake()
            if (!active.get()) return
            tls.soTimeout = 250
            state.set(PoolState.AUTHORIZING)
            exchange(tls)
        }
    }

    private fun exchange(tls: SSLSocket) {
        val reader = FrameReader(BufferedInputStream(tls.inputStream))
        val out = tls.outputStream
        fun send(id: Long, method: String, args: List<String>) {
            if (!active.get()) throw IOException("Stopped")
            val msg = JSONObject().put("id", id).put("method", method).put("params", JSONArray(args))
            out.write((msg.toString() + "\n").toByteArray(Charsets.UTF_8))
            out.flush()
        }

        var extra1: ByteArray? = null
        var extraSize = 0
        var target: ByteArray? = null
        var subscribed = false
        var authorized = false
        val started = System.nanoTime()
        var lastJob = started
        var lastFrame = started
        var seq = 2L
        val pending = mutableMapOf<Long, Long>()
        var deferredJob: JSONArray? = null
        fun acceptJob(args: JSONArray) {
            val extra = extra1
            val limit = target
            if (extra == null || limit == null || !authorized) {
                deferredJob = args
                return
            }
            work.set(MiningJob(args, extra, extraSize, limit))
            deferredJob = null
            lastJob = System.nanoTime()
            state.set(PoolState.WORKING)
        }

        send(1, "mining.subscribe", listOf("ARMine/${BuildConfig.VERSION_NAME}"))
        while (active.get()) {
            if ((!authorized && secondsSince(started) > 12) || secondsSince(lastFrame) > 120 ||
                secondsSince(lastJob) > 120 || pending.values.any { secondsSince(it) > 30 }) {
                throw SocketTimeoutException("Stratum timeout")
            }
            val msg = reader.poll()
            if (msg != null) {
                lastFrame = System.nanoTime()
                if (msg.has("method")) {
                    val method = msg.get("method") as? String ?: throw IOException("Invalid Stratum method")
                    when (method) {
                        "mining.set_difficulty" -> {
                            target = difficultyTarget(msg.getJSONArray("params").get(0).toString(), config.coin.algorithm)
                            deferredJob?.let { acceptJob(it) }
                        }
                        "mining.set_extranonce" -> {
                            if (!subscribed) throw IOException("Extranonce update before subscription")
                            deferredJob = null
                            work.set(null)
                            extra1 = (msg.getJSONArray("params").get(0) as String).unhex(0, 32)
                            extraSize = extraSize(msg.getJSONArray("params").get(1))
                        }
                        "mining.notify" -> acceptJob(msg.getJSONArray("params"))
                    }
                } else {
                    when (val id = (msg.opt("id") as? Number)?.toString()?.toLongOrNull()) {
                        1L -> {
                            check(!subscribed && msg.isNull("error"))
                            val result = msg.getJSONArray("result")
                            extra1 = (result.get(1) as String).unhex(0, 32)
                            extraSize = extraSize(result.get(2))
                            send(2, "mining.authorize", listOf(config.worker, config.password))
                            subscribed = true
                        }
                        2L -> {
                            check(subscribed && !authorized && msg.opt("result") == true && msg.isNull("error"))
                            authorized = true
                            state.set(PoolState.AUTHORIZED)
                            log("Pool authorized worker")
                            deferredJob?.let { acceptJob(it) }
                        }
                        else -> if (id != null && pending.remove(id) != null) {
                            onShare(msg.opt("result") == true && msg.isNull("error"))
                        }
                    }
                }
            }

            for (i in 0 until minOf(8, 64 - pending.size)) {
                val share = shares.poll() ?: break
                if (authorized && share.batch.job === work.get()) {
                    pending[++seq] = System.nanoTime()
                    send(seq, "mining.submit", share.params(config.worker))
                }
            }
        }
    }

    private fun extraSize(value: Any): Int {
        val size = (value as? Number)?.toString()?.toIntOrNull()
        require(size != null && size in 1..16) { "Invalid extranonce2 size" }
        return size
    }

    private fun secondsSince(start: Long): Long = (System.nanoTime() - start) / 1_000_000_000L
}

internal class FrameReader(
    private val input: BufferedInputStream,
    private val now: () -> Long = System::nanoTime
) {
    private val frame = ByteArrayOutputStream()
    private var frameStart = 0L

    // Retain partial lines when a read times out so submission polling cannot corrupt a frame.
    fun poll(): JSONObject? {
        val start = now()
        try {
            while (true) {
                val time = now()
                if (frame.size() > 0 && time - frameStart >= 10_000_000_000L) {
                    throw IOException("Incomplete Stratum frame deadline expired")
                }
                if (time - start > 1_000_000_000L) return null
                val byte = input.read()
                if (byte == -1) throw EOFException()
                if (byte == '\n'.code) break
                if (frame.size() >= 65_536) throw IOException("Oversized Stratum frame")
                if (frame.size() == 0) frameStart = now()
                frame.write(byte)
            }
        } catch (_: SocketTimeoutException) {
            return null
        }
        val bytes = frame.toByteArray()
        frame.reset()
        val line = Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
        require(line.none { it < ' ' && it != '\t' && it != '\r' }) { "Invalid Stratum control character" }
        var depth = 0
        var quoted = false
        var escaped = false
        for (ch in line) {
            if (quoted) {
                if (escaped) escaped = false
                else if (ch == '\\') escaped = true
                else if (ch == '"') quoted = false
            } else {
                when (ch) {
                    '"' -> quoted = true
                    '{', '[' -> require(++depth <= 12) { "Nested Stratum frame" }
                    '}', ']' -> require(--depth >= 0) { "Unbalanced Stratum frame" }
                }
            }
        }
        require(!quoted && depth == 0 && line.trimStart().startsWith('{')) { "Invalid Stratum frame" }
        val tokens = JSONTokener(line)
        val message = tokens.nextValue()
        require(message is JSONObject && tokens.nextClean() == '\u0000') { "Expected one Stratum object" }
        return message
    }
}
