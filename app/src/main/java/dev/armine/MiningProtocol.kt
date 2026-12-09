// SPDX-License-Identifier: GPL-3.0-or-later
package dev.armine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import org.json.JSONArray

private const val HEX = "0123456789abcdef"
private const val CASH_DIGITS = "qpzry9x8gf2tvdw0s3jn54khce6mua7l"
private val CASH_GENERATORS = longArrayOf(0x98f2bc8e61, 0x79b76d99e2, 0xf33e5fb3c4, 0xae2eabe2a8, 0x1e4f43e470)
private val DIFFICULTY_ONE = BigDecimal(BigInteger("ffff", 16).shiftLeft(208))
private val MAX_TARGET = BigInteger.ONE.shiftLeft(256).subtract(BigInteger.ONE)

internal fun ByteArray.hex(): String = buildString(size * 2) {
    for (byte in this@hex) {
        val value = byte.toInt() and 255
        append(HEX[value ushr 4])
        append(HEX[value and 15])
    }
}

internal fun String.unhex(min: Int, max: Int = min): ByteArray {
    require(length in (2 * min)..(2 * max) && length % 2 == 0) { "Invalid hex length" }
    return ByteArray(length / 2) { i ->
        val high = HEX.indexOf(this[2 * i].lowercaseChar())
        val low = HEX.indexOf(this[2 * i + 1].lowercaseChar())
        require(high >= 0 && low >= 0) { "Invalid hex" }
        ((high shl 4) or low).toByte()
    }
}

internal fun canonicalWallet(input: String, prefix: String = "bitcoincash"): String {
    val address = input.trim()
    require((address.length == 42 || address.length == prefix.length + 43) &&
        (address.none { it.isUpperCase() } || address.none { it.isLowerCase() })) {
        "Enter a 20-byte $prefix CashAddr using one letter case"
    }
    val normalized = address.lowercase(Locale.ROOT)
    val payload = normalized.removePrefix("$prefix:")
    require(payload.length == 42 && payload.all { it in CASH_DIGITS }) {
        "Enter a $prefix mainnet CashAddr (P2PKH or P2SH)"
    }
    val version = (CASH_DIGITS.indexOf(payload[0]) shl 3) or (CASH_DIGITS.indexOf(payload[1]) ushr 2)
    require(version == 0 || version == 8) { "Unsupported CashAddr version" }
    require(CASH_DIGITS.indexOf(payload[33]) and 3 == 0) { "Invalid CashAddr padding" }

    var checksum = 1L
    for (value in prefix.map { it.code and 31 } + 0 + payload.map { CASH_DIGITS.indexOf(it) }) {
        val top = checksum ushr 35
        checksum = ((checksum and 0x07ffffffff) shl 5) xor value.toLong()
        for (i in CASH_GENERATORS.indices) {
            if ((top and (1L shl i)) != 0L) checksum = checksum xor CASH_GENERATORS[i]
        }
    }
    require(checksum == 1L) { "CashAddr checksum failed" }
    return "$prefix:$payload"
}

internal data class PoolConfig(
    val host: String, val port: Int, val wallet: String, val coin: Coin, val parentWallet: String? = null
) {
    val worker: String get() = "${parentWallet ?: wallet}.armine"
    val password: String get() = if (coin == Coin.DOGE) "doge=$wallet,d=1" else "x"

    companion object {
        private val hostPattern = Regex(
            "(?=.{1,253}$)[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?" +
                "(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*"
        )

        fun parse(endpoint: String, wallet: String, coin: Coin = Coin.BCH, parent: String = ""): PoolConfig {
            val uri = validateEndpoint(endpoint)
            val host = uri.host.lowercase(Locale.ROOT)
            val otherPreset = Coin.entries.any {
                it != coin && it.endpoint.isNotEmpty() &&
                    URI(it.endpoint).let { preset -> preset.host == host && preset.port == uri.port }
            }
            require(!otherPreset) { "Pool endpoint is assigned to a different coin" }
            val parentWallet = if (coin == Coin.DOGE) {
                require(host == "ltc.solopool.eu" && uri.port == 3348) {
                    "DOGE requires the documented SoloPool.eu LTC AuxPoW TLS endpoint"
                }
                base58Wallet(parent, 48, 50)
            } else null
            val address = coin.wallet(wallet)
            if (coin == Coin.BSV && host == "pool.kardanpool.com" && uri.port == 5334) {
                require(address.startsWith('1')) { "Kardanpool's BSV endpoint requires a mainnet P2PKH address" }
            }
            return PoolConfig(host, uri.port, address, coin, parentWallet)
        }

        fun validateEndpoint(endpoint: String): URI {
            val value = endpoint.trim()
            require(value.length <= 280) { "Pool URL is too long" }
            val uri = runCatching { URI(value) }.getOrNull()
            val host = uri?.host
            require(uri?.scheme == "stratum+ssl" && host != null && hostPattern.matches(host) &&
                uri.port in 1..65535 && uri.rawUserInfo == null && uri.rawQuery == null &&
                uri.rawFragment == null && uri.rawPath.isNullOrEmpty()) {
                "Use stratum+ssl://hostname:port"
            }
            return uri
        }
    }
}

internal fun doubleHash(data: ByteArray): ByteArray {
    val hash = MessageDigest.getInstance("SHA-256")
    return hash.digest(hash.digest(data))
}

internal fun difficultyTarget(value: String, algorithm: Algorithm = Algorithm.SHA256D): ByteArray {
    require(value.length in 1..48) { "Invalid share difficulty" }
    val difficulty = value.toBigDecimalOrNull() ?: throw IllegalArgumentException("Invalid share difficulty")
    require(difficulty.scale() in -100..100 && difficulty.signum() > 0) { "Invalid share difficulty" }
    // Classic Scrypt Stratum difficulty uses a difficulty-one target 2^16 times bdiff.
    val diffOne = if (algorithm == Algorithm.SCRYPT) DIFFICULTY_ONE.multiply(BigDecimal(65536)) else DIFFICULTY_ONE
    val target = diffOne.divide(difficulty, 0, RoundingMode.DOWN).toBigIntegerExact().min(MAX_TARGET)
    require(target.signum() > 0) { "Unreachable share target" }
    val bytes = target.toByteArray().reversedArray()
    return bytes.copyOf(32)
}

internal class MiningJob(message: JSONArray, private val firstExtra: ByteArray, size: Int, val target: ByteArray) {
    val id = message.get(0) as String
    private val previous = (message.get(1) as String).unhex(32)
    private val coinbaseStart = (message.get(2) as String).unhex(0, 16_384)
    private val coinbaseEnd = (message.get(3) as String).unhex(0, 16_384)
    private val branches = message.getJSONArray(4).let { list ->
        require(list.length() <= 32) { "Too many merkle branches" }
        List(list.length()) { (list.get(it) as String).unhex(32) }
    }
    private val version = (message.get(5) as String).unhex(4)
    val time = (message.get(7) as String).unhex(4).hex()
    private val bits = (message.get(6) as String).unhex(4)

    init {
        require(id.isNotEmpty() && id.length <= 128 && id.all { it in '!'..'~' })
        require(message.get(8) is Boolean)
    }

    private val extra = ByteArray(size).also { SecureRandom().nextBytes(it) }
    private var nonce = 0L
    private var header = makeHeader()
    private val initialExtra = extra.clone()

    private fun makeHeader(): ByteArray {
        var root = doubleHash(coinbaseStart + firstExtra + extra + coinbaseEnd)
        for (branch in branches) root = doubleHash(root + branch)
        // Stratum prevhash is encoded as eight individually byte-swapped words.
        val prevBytes = ByteArray(32) { index -> previous[(index / 4) * 4 + 3 - index % 4] }
        return version.reversedArray() + prevBytes + root + time.unhex(4).reversedArray() +
            bits.reversedArray() + ByteArray(4)
    }

    @Synchronized
    fun takeBatch(max: Int): NonceBatch? {
        val space = 0x100000000L
        if (nonce == space) {
            for (index in extra.indices.reversed()) {
                extra[index]++
                if (extra[index] != 0.toByte()) break
            }
            if (extra.contentEquals(initialExtra)) {
                nonce++
                return null
            }
            header = makeHeader()
            nonce = 0
        }
        if (nonce > space) return null
        val start = nonce
        val count = minOf(max.toLong(), space - nonce).toInt()
        nonce += count
        return NonceBatch(this, header, extra.clone(), start, count)
    }
}

internal data class NonceBatch(
    val job: MiningJob,
    val header: ByteArray,
    val extra: ByteArray,
    val start: Long,
    val count: Int
)

internal data class Share(val batch: NonceBatch, val nonce: Int) {
    fun params(worker: String): List<String> = listOf(
        worker, batch.job.id, batch.extra.hex(), batch.job.time, nonce.toUInt().toString(16).padStart(8, '0')
    )
}
