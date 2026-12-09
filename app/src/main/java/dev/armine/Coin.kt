// SPDX-License-Identifier: GPL-3.0-or-later
package dev.armine

import java.math.BigInteger
import java.security.MessageDigest

internal enum class Algorithm(val label: String, val batchSize: Int, val nativeId: Int) {
    SHA256D("SHA-256d", 2048, 0), SCRYPT("Scrypt", 16, 1)
}

internal enum class Coin(val label: String, val endpoint: String, val walletLabel: String,
                        val algorithm: Algorithm = Algorithm.SHA256D) {
    BTC("Bitcoin", "stratum+ssl://btc.solopool.eu:3338", "BTC Base58Check or SegWit"),
    BCH("Bitcoin Cash", "stratum+ssl://eu.powerhash.org:13337", "BCH CashAddr"),
    BSV("Bitcoin SV", "stratum+ssl://pool.kardanpool.com:5334", "BSV Base58Check"),
    XEC("eCash", "stratum+ssl://xec.solopool.eu:3340", "XEC CashAddr"),
    DOGE("Dogecoin", "stratum+ssl://ltc.solopool.eu:3348", "DOGE Base58Check", Algorithm.SCRYPT);

    fun wallet(address: String): String = when (this) {
        BCH -> canonicalWallet(address)
        XEC -> canonicalWallet(address, "ecash")
        BTC -> if (address.trim().startsWith("bc1", ignoreCase = true)) segwitAddress(address)
            else base58Wallet(address, 0, 5)
        BSV -> base58Wallet(address, 0, 5)
        DOGE -> base58Wallet(address, 30, 22)
    }
}

private const val BASE58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
private const val BECH32 = "qpzry9x8gf2tvdw0s3jn54khce6mua7l"
private val BECH32_GENERATORS = intArrayOf(0x3b6a57b2, 0x26508e6d, 0x1ea119fa, 0x3d4233dd, 0x2a1462b3)

internal fun base58Wallet(input: String, vararg versions: Int): String {
    val address = input.trim()
    require(address.length in 25..35 && address.all { it in BASE58 }) { "Enter a public mainnet Base58Check address" }
    val radix = BigInteger.valueOf(58)
    val integer = address.fold(BigInteger.ZERO) { value, ch ->
        value.multiply(radix).add(BigInteger.valueOf(BASE58.indexOf(ch).toLong()))
    }
    val decoded = ByteArray(address.takeWhile { it == '1' }.length) +
        integer.toByteArray().dropWhile { it == 0.toByte() }.toByteArray()
    require(decoded.size == 25 && decoded[0].toInt() and 255 in versions) { "Wrong Base58Check network or address type" }
    val checksum = doubleHash(decoded.copyOf(21)).copyOf(4)
    require(MessageDigest.isEqual(checksum, decoded.copyOfRange(21, 25))) { "Base58Check checksum failed" }
    return address
}

private fun segwitAddress(input: String): String {
    val address = input.trim()
    require(address.length in 14..90 &&
        (address.none { it.isUpperCase() } || address.none { it.isLowerCase() })) { "Invalid BTC SegWit address" }
    val normalized = address.lowercase(java.util.Locale.ROOT)
    val payload = normalized.removePrefix("bc1")
    require(normalized.startsWith("bc1") && payload.all { it in BECH32 }) { "Enter a BTC mainnet SegWit address" }
    val words = payload.map(BECH32::indexOf)
    val version = words.first()
    require(version <= 16) { "Unsupported witness version" }
    var checksum = 1
    for (value in listOf(3, 3, 0, 2, 3) + words) { // HRP expansion of "bc"
        val top = checksum ushr 25
        checksum = ((checksum and 0x1ffffff) shl 5) xor value
        for (i in BECH32_GENERATORS.indices) {
            if (top and (1 shl i) != 0) checksum = checksum xor BECH32_GENERATORS[i]
        }
    }
    require(checksum == if (version == 0) 1 else 0x2bc830a3) { "SegWit checksum failed" }
    val program = words.subList(1, words.size - 6)
    val length = program.size * 5 / 8
    val padding = program.size * 5 % 8
    require(length in 2..40 && padding < 5 && program.last() and ((1 shl padding) - 1) == 0) {
        "Invalid SegWit program length or padding"
    }
    require(version != 0 || length == 20 || length == 32) { "Invalid SegWit v0 program length" }
    return normalized
}
