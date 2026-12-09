// SPDX-License-Identifier: GPL-3.0-or-later
// Fixed-parameter Scrypt, following RFC 7914. The optional ARM64 BlockMix
// kernel is from Primo ARM Miner by PrimoLab (primolab.dev).
#include "scrypt.h"

#include <cstring>

namespace armine {
#if defined(__ANDROID__) && defined(__aarch64__)
extern "C" void scrypt_blockmix_asm(uint32_t* block);
#endif

bool has_scrypt_asm(Path path) {
#if defined(__ANDROID__) && defined(__aarch64__)
    return path != Path::Portable;
#else
    (void)path;
    return false;
#endif
}

namespace {
constexpr size_t COST = 1024;
constexpr size_t WORDS = 32;

uint32_t load_le32(const uint8_t* source) {
    return uint32_t(source[0]) | uint32_t(source[1]) << 8 |
           uint32_t(source[2]) << 16 | uint32_t(source[3]) << 24;
}

void store_le32(uint8_t* output, uint32_t value) {
    for (size_t i = 0; i < 4; ++i) output[i] = uint8_t(value >> (i * 8));
}

uint32_t rotl(uint32_t value, int bits) {
    return (value << bits) | (value >> (32 - bits));
}

void quarter_round(uint32_t& a, uint32_t& b, uint32_t& c, uint32_t& d) {
    b ^= rotl(a + d, 7);
    c ^= rotl(b + a, 9);
    d ^= rotl(c + b, 13);
    a ^= rotl(d + c, 18);
}

void salsa8(uint32_t* block) {
    uint32_t x[16];
    std::memcpy(x, block, sizeof(x));
    for (int round = 0; round < 4; ++round) {
        quarter_round(x[0], x[4], x[8], x[12]);
        quarter_round(x[5], x[9], x[13], x[1]);
        quarter_round(x[10], x[14], x[2], x[6]);
        quarter_round(x[15], x[3], x[7], x[11]);
        quarter_round(x[0], x[1], x[2], x[3]);
        quarter_round(x[5], x[6], x[7], x[4]);
        quarter_round(x[10], x[11], x[8], x[9]);
        quarter_round(x[15], x[12], x[13], x[14]);
    }
    for (size_t i = 0; i < 16; ++i) block[i] += x[i];
}

// The first half has already been XORed with the second half.
void blockmix_portable(uint32_t* block) {
    salsa8(block);
    for (size_t i = 0; i < 16; ++i) block[16 + i] ^= block[i];
    salsa8(block + 16);
}

using BlockMix = void (*)(uint32_t*);
BlockMix blockmix_for(Path path) {
#if defined(__ANDROID__) && defined(__aarch64__)
    if (has_scrypt_asm(path)) return scrypt_blockmix_asm;
#else
    (void)path;
#endif
    return blockmix_portable;
}

// PBKDF2-HMAC-SHA256 with one iteration. Salt is one 80-byte header or
// the 128-byte ROMix output. Both iterations reuse the same HMAC key.
void pbkdf2(Path path, const uint8_t* inner, const uint8_t* outer,
            const uint8_t* salt, size_t salt_size, size_t blocks, uint8_t* output) {
    uint8_t input[64 + 128 + 4]{};
    uint8_t result[64 + 32];
    std::memcpy(input, inner, 64);
    std::memcpy(input + 64, salt, salt_size);
    std::memcpy(result, outer, 64);
    for (size_t i = 0; i < blocks; ++i) {
        input[64 + salt_size + 3] = uint8_t(i + 1);
        hash256(path, input, 64 + salt_size + 4, result + 64);
        hash256(path, result, sizeof(result), output + i * 32);
    }
}

void hash_header(Path path, BlockMix mix, const uint8_t* header, uint8_t* output, uint32_t* history) {
    uint8_t key[64]{}, inner[64], outer[64];
    hash256(path, header, 80, key); // The header is longer than an HMAC block.
    for (size_t i = 0; i < 64; ++i) {
        inner[i] = key[i] ^ 0x36;
        outer[i] = key[i] ^ 0x5c;
    }

    uint8_t bytes[WORDS * sizeof(uint32_t)];
    uint32_t block[WORDS];
    pbkdf2(path, inner, outer, header, 80, 4, bytes);
    for (size_t i = 0; i < WORDS; ++i) block[i] = load_le32(bytes + i * 4);
    for (size_t i = 0; i < COST; ++i) {
        std::memcpy(history + i * WORDS, block, sizeof(block));
        for (size_t j = 0; j < 16; ++j) block[j] ^= block[16 + j];
        mix(block);
    }
    for (size_t i = 0; i < COST; ++i) {
        const auto* prior = history + (block[16] & (COST - 1)) * WORDS;
        for (size_t j = 0; j < WORDS; ++j) block[j] ^= prior[j];
        for (size_t j = 0; j < 16; ++j) block[j] ^= block[16 + j];
        mix(block);
    }
    for (size_t i = 0; i < WORDS; ++i) store_le32(bytes + i * 4, block[i]);
    pbkdf2(path, inner, outer, bytes, sizeof(bytes), 1, output);
}
} // namespace

void scrypt_hash(Path path, const uint8_t header[80], uint8_t digest[32]) {
    alignas(64) uint32_t history[COST * WORDS];
    hash_header(path, blockmix_for(path), header, digest, history);
}

ScanResult scan_scrypt(Path path, const uint8_t* header, uint32_t start, int count,
                      const uint8_t* target, uint32_t* hits, int capacity) {
    alignas(64) uint32_t history[COST * WORDS];
    uint8_t candidate[80];
    std::memcpy(candidate, header, sizeof(candidate));
    const auto mix = blockmix_for(path);
    ScanResult result{};
    while (result.scanned < count && result.hits < capacity) {
        const uint32_t nonce = start + uint32_t(result.scanned);
        store_le32(candidate + 76, nonce);
        uint8_t digest[32];
        hash_header(path, mix, candidate, digest, history);
        if (hash_meets_target(digest, target)) hits[result.hits++] = nonce;
        ++result.scanned;
    }
    return result;
}

bool scrypt_self_test(Path path) {
    // Python hashlib.scrypt(bytes(80), salt=bytes(80), n=1024, r=1, p=1, dklen=32).
    constexpr uint8_t expected[32] = {0x16, 0x1d, 0x08, 0x76, 0xf3, 0xb9, 0x3b, 0x10,
        0x48, 0xcd, 0xa1, 0xbd, 0xea, 0xa7, 0x33, 0x2e,
        0xe2, 0x10, 0xf7, 0x13, 0x1b, 0x42, 0x01, 0x3c,
        0xb4, 0x39, 0x13, 0xa6, 0x55, 0x3a, 0x4b, 0x69};
    uint8_t header[80]{}, digest[32];
    scrypt_hash(path, header, digest);
    if (std::memcmp(expected, digest, sizeof(digest)) != 0) return false;
    uint32_t nonce = 1;
    const auto result = scan_scrypt(path, header, 0, 1, expected, &nonce, 1);
    return result.scanned == 1 && result.hits == 1 && nonce == 0;
}
} // namespace armine
