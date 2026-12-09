// SPDX-License-Identifier: GPL-3.0-or-later
package dev.armine

internal object NativeMiner {
    init { System.loadLibrary("armine") }

    external fun path(): Int
    external fun selfTest(): Boolean
    private external fun scryptAsm(): Boolean
    private external fun scanNative(algorithm: Int, header: ByteArray, start: Long,
                                    count: Int, target: ByteArray, hits: IntArray): Int

    fun scan(header: ByteArray, start: Long, count: Int, target: ByteArray, hits: IntArray,
             algorithm: Algorithm = Algorithm.SHA256D): Int =
        scanNative(algorithm.nativeId, header, start, count, target, hits)

    fun algorithmPath(algorithm: Algorithm): String = if (algorithm == Algorithm.SCRYPT) {
        "${pathName()} SHA-256 / ${if (scryptAsm()) "ARM64" else "portable"} BlockMix"
    } else pathName()


    fun pathName(): String = when (path()) {
        2 -> "ARM SHA2 + NEON"
        1 -> "ARM NEON"
        else -> "Portable"
    }
}
