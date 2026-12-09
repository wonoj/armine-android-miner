// SPDX-License-Identifier: GPL-3.0-or-later
package dev.armine

import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManagerFactory
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class MiningTest {
    private val address = "bitcoincash:qpm2qsznhks23z7629mms6s4cwef74vcwvy22gdx6a"

    @Test fun cashAddrAndEndpoint() {
        assertEquals(address, canonicalWallet(address))
        assertEquals(address, canonicalWallet(address.substringAfter(':').uppercase()))
        for (invalid in listOf(address.dropLast(1) + "p", address.replace("bitcoincash", "bchtest"),
            address.replaceFirst("q", "Q"), "private-key", "")) {
            assertThrows(IllegalArgumentException::class.java) { canonicalWallet(invalid) }
        }
        assertEquals("$address.armine", PoolConfig.parse("stratum+ssl://localhost:9999", address).worker)
        for (invalid in listOf("stratum+tcp://localhost:1", "stratum+ssl://localhost",
            "stratum+ssl://user@localhost:9999", "stratum+ssl://localhost:0", "stratum+ssl://localhost:2/path")) {
            assertThrows(IllegalArgumentException::class.java) { PoolConfig.parse(invalid, address) }
        }
    }

    @Test fun boundedProtocol() {
        assertEquals("00000000ffff0000000000000000000000000000000000000000000000000000",
            difficultyTarget("1").reversedArray().hex())
        assertTrue(difficultyTarget("1e-25").all { it == (-1).toByte() })
        for (invalid in listOf("0", "-1", "Infinity", "1e-1000000", "1e100")) {
            assertThrows(IllegalArgumentException::class.java) { difficultyTarget(invalid) }
        }
        val bad = "{\"x\":" + "[".repeat(13) + "0" + "]".repeat(13) + "}\n"
        assertThrows(IllegalArgumentException::class.java) {
            FrameReader(BufferedInputStream(ByteArrayInputStream(bad.toByteArray()))).poll()
        }
        assertThrows(java.io.IOException::class.java) {
            FrameReader(BufferedInputStream(ByteArrayInputStream(ByteArray(65_537) { 'a'.code.toByte() }))).poll()
        }
    }

    @Test fun independentHeaderAssembly() {
        val prev = "0123456789abcdef".repeat(4)
        val branch = "a4".repeat(32)
        val job = MiningJob(JSONArray(listOf("valid", prev, "010203", "040506", JSONArray(listOf(branch)),
            "20000000", "1b0404cb", "5f5e1000", true)), byteArrayOf(1, 2, 3, 4), 4, difficultyTarget("1"))
        val first = job.takeBatch(2048)!!
        val second = job.takeBatch(2048)!!
        assertEquals(0L, first.start)
        assertEquals(2048L, second.start)
        assertArrayEquals(first.header, second.header)
        assertEquals("0000002067452301efcdab8967452301efcdab8967452301efcdab8967452301efcdab89",
            first.header.copyOfRange(0, 36).hex())
        assertEquals("00105e5fcb04041b00000000", first.header.copyOfRange(68, 80).hex())
        assertArrayEquals(
            doubleHash(doubleHash("01020301020304".unhex(7) + first.extra + "040506".unhex(3)) + branch.unhex(32)),
            first.header.copyOfRange(36, 68)
        )
        assertEquals(listOf("wallet", "valid", first.extra.hex(), "5f5e1000", "fedcba98"),
            Share(first, 0xfedcba98u.toInt()).params("wallet"))
    }

    @Test fun safetyAndCompatibility() {
        assertEquals(4, SafetySample(0, 360, false, 90).limit(4))
        assertEquals(1, SafetySample(2, 360, false, 90).limit(4))
        assertEquals(1, SafetySample(0, 390, false, 90).limit(4))
        for (sample in listOf(SafetySample(3, 360, false, 90), SafetySample(0, 420, false, 90),
            SafetySample(0, 360, false, 19), SafetySample(0, 360, true, 90),
            SafetySample(null, 360, false, 90), SafetySample(0, null, false, 90), SafetySample(0, 360, false, null))) {
            assertEquals(0, sample.limit(4))
        }
        assertTrue(runtimeSupported(29, listOf("arm64-v8a"), 4, 4L shl 30, 32L shl 20))
        assertFalse(runtimeSupported(28, listOf("arm64-v8a"), 4, 4L shl 30, 32L shl 20))
        assertFalse(runtimeSupported(35, listOf("x86_64"), 8, 8L shl 30, 64L shl 20))
        assertFalse(runtimeSupported(35, listOf("arm64-v8a"), 8, 2L shl 30, 64L shl 20))
        assertFalse(runtimeSupported(35, listOf("arm64-v8a"), 8, 8L shl 30, 16L shl 20))
        assertFalse(runtimeSupported(35, listOf("arm64-v8a"), 2, 8L shl 30, 64L shl 20))
    }

    @Test fun nativeSessionStartsAndStopsOnThermalEvent() {
        hostNative()
        assertTrue(NativeMiner.selfTest())
        val session = MiningSession(Mode.SMOKE, 2, 2, null, SessionLog())
        session.startWork()
        try {
            waitUntil { session.hashes.get() > 0 }
            session.applySafety(SafetySample(3, 380, false, 90))
            waitUntil { session.finished() }
            assertTrue(session.stopping())
            val last = session.hashes.get()
            session.applySafety(SafetySample(0, 300, false, 90))
            assertTrue(session.finished())
            assertEquals(last, session.hashes.get())
            assertTrue(session.reason.get().startsWith("Safety stop"))
        } finally {
            session.stop("Test cleanup")
        }
    }

    private val legacy = "1BoatSLRHtKNngkdXEeobR76b53LETtpyT"
    private val xec = "ecash:qpm2qsznhks23z7629mms6s4cwef74vcwva87rkuu2"
    private val doge = "D597kHXGdkwkryF9oGhz9Bp1ypTpD1u99Z"
    private val ltc = "LKDyUEtTR1HXamkiEphisSiBJu6o3ZPE34"

    @Test fun coinNetworkValidation() {
        assertEquals(legacy, Coin.BTC.wallet(legacy))
        assertEquals(legacy, Coin.BSV.wallet(legacy))
        assertEquals(xec, Coin.XEC.wallet(xec))
        assertEquals("bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4",
            Coin.BTC.wallet("BC1QW508D6QEJXTDG4Y5R3ZARVARY0C5XW7KV8F3T4"))
        assertThrows(IllegalArgumentException::class.java) { Coin.XEC.wallet(address) }
        assertThrows(IllegalArgumentException::class.java) { Coin.BTC.wallet(legacy.dropLast(1) + "X") }
        assertThrows(IllegalArgumentException::class.java) { Coin.BSV.wallet("bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4") }
        assertThrows(IllegalArgumentException::class.java) { PoolConfig.parse(Coin.BTC.endpoint, legacy, Coin.BSV) }
        assertEquals("pool.kardanpool.com", PoolConfig.parse(Coin.BSV.endpoint, legacy, Coin.BSV).host)
        assertThrows(IllegalArgumentException::class.java) {
            PoolConfig.parse(Coin.BSV.endpoint, "3J98t1WpEZ73CNmQviecrnyiWrnqRhWNLy", Coin.BSV)
        }
        val aux = PoolConfig.parse(Coin.DOGE.endpoint, doge, Coin.DOGE, ltc)
        assertEquals("$ltc.armine", aux.worker)
        assertEquals("doge=$doge,d=1", aux.password)
        assertThrows(IllegalArgumentException::class.java) { PoolConfig.parse(Coin.DOGE.endpoint, doge, Coin.DOGE, legacy) }
        assertThrows(IllegalArgumentException::class.java) { PoolConfig.parse(Coin.BCH.endpoint, doge, Coin.DOGE, ltc) }
        assertArrayEquals(difficultyTarget("1"), difficultyTarget("65536", Algorithm.SCRYPT))
    }

    @Test fun btcMockTls() = mockTls(Coin.BTC, legacy)
    @Test fun bchMockTls() = mockTls(Coin.BCH, address)
    @Test fun bsvMockTls() = mockTls(Coin.BSV, legacy)
    @Test fun xecMockTls() = mockTls(Coin.XEC, xec)

    @Test fun dogeAuxPowMockTls() = mockTls(Coin.DOGE, doge)

    private fun mockTls(coin: Coin, address: String) {
        hostNative()
        val tls = tlsContexts()
        tls.server().use { server ->
            val localEndpoint = "stratum+ssl://localhost:${server.localPort}"
            val config = if (coin == Coin.DOGE) {
                PoolConfig.parse(Coin.DOGE.endpoint, address, coin, ltc).copy(host = "localhost", port = server.localPort)
            } else PoolConfig.parse(localEndpoint, address, coin)
            val complete = CountDownLatch(2)
            val results = mutableListOf<Boolean>()
            val error = AtomicReference<Throwable>()
            val worker = Thread {
                try {
                    (server.accept() as SSLSocket).use { peer ->
                        peer.soTimeout = 5_000
                        val reader = peer.inputStream.bufferedReader()
                        fun read() = JSONObject(reader.readLine())
                        fun send(json: JSONObject) {
                            peer.outputStream.write((json.toString() + "\n").toByteArray())
                            peer.outputStream.flush()
                        }
                        assertEquals("mining.subscribe", read().getString("method"))
                        send(JSONObject().put("id", 1).put("result", JSONArray(listOf(JSONArray(), "abc123ef", 4))))
                        val auth = read()
                        assertEquals("mining.authorize", auth.getString("method"))
                        assertEquals(if (coin == Coin.DOGE) "$ltc.armine" else "$address.armine",
                            auth.getJSONArray("params").getString(0))
                        assertEquals(if (coin == Coin.DOGE) "doge=$doge,d=1" else "x",
                            auth.getJSONArray("params").getString(1))
                        send(JSONObject().put("method", "mining.set_difficulty").put("params", JSONArray(listOf(1e-25))))
                        send(JSONObject().put("method", "mining.notify").put("params",
                            JSONArray(listOf("job-a", "12".repeat(32), "0102", "0304", JSONArray(),
                                "20000000", "1d00ffff", "5f5e1000", true))))
                        send(JSONObject().put("id", 2).put("result", true))
                        repeat(2) { index ->
                            val req = read()
                            assertEquals("mining.submit", req.getString("method"))
                            val args = req.getJSONArray("params")
                            assertEquals(config.worker, args.getString(0))
                            assertEquals("job-a", args.getString(1))
                            assertEquals("5f5e1000", args.getString(3))
                            assertEquals("0000000$index", args.getString(4))
                            send(JSONObject().put("id", req.getLong("id")).put("result", index == 0))
                        }
                    }
                } catch (failure: Throwable) {
                    error.set(failure)
                }
            }.apply { isDaemon = true }
            val running = AtomicBoolean(true)
            val client = StratumClient(config, running,
                { ok -> results += ok; complete.countDown() }, {}, tls.trusted.socketFactory)
            val network = Thread(client::run).apply { isDaemon = true }
            worker.start()
            network.start()
            try {
                waitUntil { client.work.get() != null }
                val batch = client.work.get()!!.takeBatch(32)!!
                val found = IntArray(17)
                assertEquals(16, NativeMiner.scan(batch.header, batch.start, batch.count, batch.job.target, found, coin.algorithm))
                assertEquals(16, found[0])
                client.shares.add(Share(batch, found[1]))
                client.shares.add(Share(batch, found[2]))
                assertTrue("Pool did not respond to both submissions", complete.await(8, TimeUnit.SECONDS))
                assertEquals(listOf(true, false), results)
                error.get()?.let { throw it }
            } finally {
                running.set(false)
                client.close()
                network.interrupt()
                network.join(6_000)
            }
            assertFalse(network.isAlive)
        }
    }

    @Test fun reconnectsAfterTransportFailureAndStops() {
        val tls = tlsContexts()
        tls.server().use { server ->
            server.soTimeout = 8_000
            val subscribed = CountDownLatch(1)
            val peer = Thread {
                runCatching {
                    server.accept().use { } // End the first connection before handshake.
                    (server.accept() as SSLSocket).use {
                        it.soTimeout = 5_000
                        val request = JSONObject(it.inputStream.bufferedReader().readLine())
                        if (request.getString("method") == "mining.subscribe") subscribed.countDown()
                    }
                }
            }.apply { isDaemon = true; start() }
            val running = AtomicBoolean(true)
            val retry = CountDownLatch(1)
            val config = PoolConfig.parse("stratum+ssl://localhost:${server.localPort}", address)
            val client = StratumClient(config, running, {}, { if (it.startsWith("Retry in")) retry.countDown() },
                tls.trusted.socketFactory)
            val network = Thread(client::run).apply { isDaemon = true; start() }
            try {
                assertTrue(retry.await(6, TimeUnit.SECONDS))
                assertTrue(subscribed.await(8, TimeUnit.SECONDS))
                assertNull(client.work.get())
            } finally {
                running.set(false)
                client.close()
                network.interrupt()
                network.join(6_000)
            }
            assertFalse(network.isAlive)
            peer.join(6_000)
        }
    }

    @Test fun tlsRejectsUnknownIssuerAndWrongHost() {
        val tls = tlsContexts()
        for ((host, trust) in listOf("localhost" to SSLContext.getDefault(), "127.0.0.1" to tls.trusted)) {
            tls.server().use { server ->
                val unauthorized = AtomicBoolean(false)
                Thread {
                    runCatching {
                        (server.accept() as SSLSocket).use {
                            it.soTimeout = 4_000
                            unauthorized.set(it.inputStream.read() >= 0)
                        }
                    }
                }.apply { isDaemon = true; start() }
                val failed = CountDownLatch(1)
                val running = AtomicBoolean(true)
                val client = StratumClient(PoolConfig.parse("stratum+ssl://$host:${server.localPort}", address),
                    running, {}, { if (it.contains("handshake")) failed.countDown() }, trust.socketFactory)
                val network = Thread(client::run).apply { isDaemon = true; start() }
                try {
                    assertTrue(failed.await(6, TimeUnit.SECONDS))
                    assertFalse(unauthorized.get())
                } finally {
                    running.set(false)
                    client.close()
                    network.interrupt()
                    network.join(6_000)
                }
            }
        }
    }

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8)
        while (!condition() && System.nanoTime() < deadline) Thread.sleep(10)
        assertTrue(condition())
    }

    private fun hostNative() {
        val dir = System.getProperty("armine.hostLibrary").orEmpty()
        assumeTrue("Run with -ParmineHostLibrary=/path/to/host-cmake-build", dir.isNotEmpty())
    }

    private data class TestTls(val context: SSLContext, val trusted: SSLContext) {
        fun server(): SSLServerSocket = context.serverSocketFactory.createServerSocket(
            0, 8, java.net.InetAddress.getByName("127.0.0.1")
        ) as SSLServerSocket
    }

    companion object {
        private var cachedTls: TestTls? = null

        @Synchronized
        private fun tlsContexts(): TestTls {
            cachedTls?.let { return it }
            val temp = Files.createTempDirectory("armine-mock-tls")
            val file = temp.resolve("test.p12")
            val password = "local-test".toCharArray()
            try {
                val tool = java.nio.file.Path.of(System.getProperty("java.home"), "bin", "keytool")
                val keytool = ProcessBuilder(tool.toString(), "-genkeypair", "-alias", "loopback", "-keyalg",
                    "RSA", "-keysize", "2048", "-storetype", "PKCS12", "-keystore", file.toString(), "-storepass",
                    String(password), "-dname", "CN=localhost", "-ext", "SAN=dns:localhost", "-validity", "2",
                    "-noprompt").redirectErrorStream(true).start()
                val output = keytool.inputStream.bufferedReader().readText()
                assertEquals(output, 0, keytool.waitFor())
                val keys = KeyStore.getInstance("PKCS12")
                Files.newInputStream(file).use { keys.load(it, password) }
                val keyManager = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
                keyManager.init(keys, password)
                val context = SSLContext.getInstance("TLS").apply { init(keyManager.keyManagers, null, null) }

                val certs = KeyStore.getInstance("PKCS12").apply { load(null, null) }
                certs.setCertificateEntry("loopback", keys.getCertificate("loopback") as X509Certificate)
                val trustManager = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
                trustManager.init(certs)
                val trusted = SSLContext.getInstance("TLS").apply { init(null, trustManager.trustManagers, null) }
                return TestTls(context, trusted).also { cachedTls = it }
            } finally {
                Files.deleteIfExists(file)
                Files.deleteIfExists(temp)
            }
        }
    }
}
