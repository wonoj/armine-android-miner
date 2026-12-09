// SPDX-License-Identifier: GPL-3.0-or-later
package dev.armine

import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

internal data class SafetySample(val thermal: Int?, val batteryTenths: Int?, val saver: Boolean, val percent: Int?) {
    fun limit(requested: Int): Int = when {
        thermal == null || thermal !in 0..6 || batteryTenths == null || batteryTenths !in -100..800 ||
            percent == null || percent !in 0..100 -> 0
        saver || thermal >= 3 || batteryTenths >= 420 || percent < 20 -> 0
        thermal >= 2 || batteryTenths >= 390 -> 1
        else -> requested
    }
}

internal fun threadLimit(cores: Int): Int = (cores / 2).coerceIn(1, 4)
internal fun runtimeSupported(api: Int, abis: List<String>, cores: Int, ram: Long, storage: Long): Boolean =
    api >= 29 && "arm64-v8a" in abis && cores >= 4 && ram >= 3_500_000_000L && storage >= 32L * 1024 * 1024

internal enum class Mode(val seconds: Int) { LIVE(600), SMOKE(15), SUSTAINED(180) }

internal class SessionLog {
    private val lines = ArrayDeque<String>()
    @Synchronized fun add(line: String) {
        if (lines.size == 40) lines.removeFirst()
        lines.addLast("${java.time.Instant.now()}  $line")
    }
    @Synchronized fun text(): String = lines.joinToString("\n")
}

internal class MiningSession(
    val mode: Mode,
    val requested: Int,
    initialLimit: Int,
    config: PoolConfig?,
    private val log: SessionLog,
    val coin: Coin = config?.coin ?: Coin.BCH
) {
    init {
        require(requested in 1..4 && initialLimit in 1..requested)
        require((config != null) == (mode == Mode.LIVE) && (config == null || config.coin == coin))
    }
    val start = System.nanoTime()
    private val active = AtomicBoolean(true)
    private val end = AtomicLong(0)
    private val allowed = AtomicInteger(initialLimit)
    val hashes = AtomicLong()
    val accepted = AtomicLong()
    val rejected = AtomicLong()
    val workers = AtomicInteger()
    val peakWorkers = AtomicInteger()
    val reason = java.util.concurrent.atomic.AtomicReference("")
    private val pool = config?.let {
        StratumClient(it, active, { ok -> (if (ok) accepted else rejected).incrementAndGet() }, log::add)
    }
    private val network = pool?.let { daemon("ARMine pool", it::run) }
    private val threads = List(requested) { index -> daemon("ARMine CPU ${index + 1}") { work(index) } }

    fun startWork() {
        log.add("Started ${mode.name.lowercase()} for ${coin.name} with $requested requested CPU thread(s)")
        network?.start()
        threads.forEach { it.start() }
    }

    fun seconds(): Double {
        val endTime = end.get().takeIf { it != 0L } ?: System.nanoTime()
        return (endTime - start) / 1e9
    }
    fun stopping(): Boolean = !active.get()
    fun connectionState(): String = if (stopping()) PoolState.STOPPED.label else pool?.state?.get()?.label ?: "Offline"
    fun finished(): Boolean = stopping() && threads.none { it.isAlive } && network?.isAlive != true

    fun applySafety(sample: SafetySample) {
        val limit = sample.limit(requested)
        if (limit == 0) {
            stop("Safety stop · temperature, battery saver, charge or sensor")
        } else if (active.get() && allowed.getAndSet(limit) != limit) {
            log.add("Safety limited CPU threads to $limit")
        }
    }

    fun stop(message: String) {
        if (active.compareAndSet(true, false)) {
            end.set(System.nanoTime())
            reason.set(message)
            log.add(message)
            pool?.close()
            network?.interrupt()
        }
    }

    private fun daemon(name: String, block: () -> Unit): Thread = Thread(block, name).apply {
        isDaemon = true
        priority = Thread.MIN_PRIORITY
    }

    private fun work(index: Int) {
        val hits = IntArray(17)
        val emptyTarget = ByteArray(32)
        val benchmarkHeader = GENESIS_HEADER.unhex(80)
        val algorithm = coin.algorithm
        var offlineNonce = index.toLong() shl 30
        try {
            while (active.get()) {
                if (seconds() >= mode.seconds) {
                    stop("Time limit reached")
                    return
                }
                if (index >= allowed.get()) {
                    Thread.sleep(40)
                    continue
                }
                val batch = pool?.work?.get()?.takeBatch(algorithm.batchSize)
                if (pool != null && batch == null) {
                    Thread.sleep(40)
                    continue
                }
                val running = workers.incrementAndGet()
                peakWorkers.updateAndGet { maxOf(it, running) }
                try {
                    if (batch == null) {
                        // Offline hashrate measures the same scan, without publishing any shares.
                        val base = index.toLong() shl 30
                        val count = minOf(algorithm.batchSize.toLong(), base + 0x40000000L - offlineNonce).toInt()
                        val scanned = NativeMiner.scan(benchmarkHeader, offlineNonce, count, emptyTarget, hits, algorithm)
                        check(scanned > 0)
                        hashes.addAndGet(scanned.toLong())
                        // Separate threads occupy disjoint 2^30-nonce ranges.
                        offlineNonce = base + ((offlineNonce - base + scanned) and 0x3fffffffL)
                    } else {
                        val client = checkNotNull(pool)
                        var scanned = 0
                        while (active.get() && index < allowed.get() && client.work.get() === batch.job &&
                            scanned < batch.count) {
                            val done = NativeMiner.scan(batch.header, batch.start + scanned,
                                batch.count - scanned, batch.job.target, hits, algorithm)
                            check(done > 0)
                            scanned += done
                            hashes.addAndGet(done.toLong())
                            for (i in 1..hits[0]) {
                                if (active.get()) client.shares.offer(Share(batch, hits[i]))
                            }
                        }
                    }
                } finally {
                    workers.decrementAndGet()
                }
            }
        } catch (_: InterruptedException) {
            stop("CPU worker interrupted")
        } catch (_: Exception) {
            stop("CPU worker error")
        } catch (_: LinkageError) {
            stop("Native engine unavailable")
        }
    }

    companion object {
        internal const val GENESIS_HEADER =
            "0100000000000000000000000000000000000000000000000000000000000000" +
                "000000003ba3edfd7a7b12b27ac72c3e67768f617fc81bc3888a51323a9fb8aa" +
                "4b1e5e4a29ab5f49ffff001d1dac2b7c"
    }
}
