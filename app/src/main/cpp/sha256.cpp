/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (C) 2026 PrimoLab (primolab.dev)
 * Part of Primo ARM Miner. Additional terms under section 7 of the GNU GPL
 * version 3 apply to this file: see the NOTICE file.
 */
// Modified for ARMine from Primo ARM Miner by PrimoLab (primolab.dev).
// ARMv8 SHA-256 transforms are based on Jeffrey Walton's public-domain
// SHA-Intrinsics. Colin Percival's BSD-2-Clause scrypt was a reference.
#include "sha256.h"

#include <cstring>
#if defined(__aarch64__)
#include <arm_neon.h>
#if defined(__linux__)
#include <asm/hwcap.h>
#include <sys/auxv.h>
#elif defined(__APPLE__)
#include <sys/sysctl.h>
#endif
#endif

namespace armine {
namespace {
uint32_t be32dec(const uint8_t* p) {
    return (uint32_t(p[0]) << 24) | (uint32_t(p[1]) << 16) |
           (uint32_t(p[2]) << 8) | p[3];
}
static const uint32_t K256[64] = {
    0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5,
    0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
    0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3,
    0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
    0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc,
    0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
    0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7,
    0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
    0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13,
    0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
    0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3,
    0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
    0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5,
    0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
    0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208,
    0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
};

static const uint32_t H256_INIT[8] = {
    0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
    0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
};

#define ROR32(x, n) (((x) >> (n)) | ((x) << (32 - (n))))
#define CH(x, y, z)  (((x) & (y)) ^ (~(x) & (z)))
#define MAJ(x, y, z) (((x) & (y)) ^ ((x) & (z)) ^ ((y) & (z)))
#define EP0(x)       (ROR32(x, 2) ^ ROR32(x, 13) ^ ROR32(x, 22))
#define EP1(x)       (ROR32(x, 6) ^ ROR32(x, 11) ^ ROR32(x, 25))
#define SIG0(x)      (ROR32(x, 7) ^ ROR32(x, 18) ^ ((x) >> 3))
#define SIG1(x)      (ROR32(x, 17) ^ ROR32(x, 19) ^ ((x) >> 10))

/* Software SHA256 transform - processes one 64-byte block */
static void transform_scalar(uint32_t state[8], const uint8_t block[64], bool neon)
{
    uint32_t W[64];
    uint32_t a, b, c, d, e, f, g, h;
    uint32_t t1, t2;
    int i;

    /* Prepare message schedule */
#if defined(__aarch64__)
    if (neon) {
        for (i = 0; i < 16; i += 4) {
            const auto bytes = vld1q_u8(block + i * 4);
            vst1q_u32(W + i, vreinterpretq_u32_u8(vrev32q_u8(bytes)));
        }
    } else
#else
    (void)neon;
#endif
    {
        for (i = 0; i < 16; i++) {
            W[i] = be32dec(block + i * 4);
        }
    }
    for (i = 16; i < 64; i++) {
        W[i] = SIG1(W[i-2]) + W[i-7] + SIG0(W[i-15]) + W[i-16];
    }

    /* Initialize working variables */
    a = state[0]; b = state[1]; c = state[2]; d = state[3];
    e = state[4]; f = state[5]; g = state[6]; h = state[7];

    /* Main loop */
    for (i = 0; i < 64; i++) {
        t1 = h + EP1(e) + CH(e, f, g) + K256[i] + W[i];
        t2 = EP0(a) + MAJ(a, b, c);
        h = g; g = f; f = e; e = d + t1;
        d = c; c = b; b = a; a = t1 + t2;
    }

    /* Add to state */
    state[0] += a; state[1] += b; state[2] += c; state[3] += d;
    state[4] += e; state[5] += f; state[6] += g; state[7] += h;
}


#if defined(__aarch64__)
/* ARMv8 hardware-accelerated SHA256 transform */
__attribute__((target("sha2")))
static void sha256_transform_arm(uint32_t state[8], const uint8_t block[64])
{
    uint32x4_t STATE0, STATE1;
    uint32x4_t MSG0, MSG1, MSG2, MSG3;
    uint32x4_t TMP0, TMP1, TMP2;
    uint32x4_t ABEF_SAVE, CDGH_SAVE;

    /* Load state */
    STATE0 = vld1q_u32(&state[0]);
    STATE1 = vld1q_u32(&state[4]);

    /* Save state for final addition */
    ABEF_SAVE = STATE0;
    CDGH_SAVE = STATE1;

    /* Load and reverse message bytes for big-endian */
    MSG0 = vreinterpretq_u32_u8(vrev32q_u8(vld1q_u8(block + 0)));
    MSG1 = vreinterpretq_u32_u8(vrev32q_u8(vld1q_u8(block + 16)));
    MSG2 = vreinterpretq_u32_u8(vrev32q_u8(vld1q_u8(block + 32)));
    MSG3 = vreinterpretq_u32_u8(vrev32q_u8(vld1q_u8(block + 48)));

    /* Rounds 0-3 */
    TMP0 = vaddq_u32(MSG0, vld1q_u32(&K256[0]));
    MSG0 = vsha256su0q_u32(MSG0, MSG1);
    TMP2 = STATE0;
    TMP1 = vaddq_u32(MSG1, vld1q_u32(&K256[4]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP0);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP0);
    MSG0 = vsha256su1q_u32(MSG0, MSG2, MSG3);

    /* Rounds 4-7 */
    MSG1 = vsha256su0q_u32(MSG1, MSG2);
    TMP2 = STATE0;
    TMP0 = vaddq_u32(MSG2, vld1q_u32(&K256[8]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP1);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP1);
    MSG1 = vsha256su1q_u32(MSG1, MSG3, MSG0);

    /* Rounds 8-11 */
    MSG2 = vsha256su0q_u32(MSG2, MSG3);
    TMP2 = STATE0;
    TMP1 = vaddq_u32(MSG3, vld1q_u32(&K256[12]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP0);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP0);
    MSG2 = vsha256su1q_u32(MSG2, MSG0, MSG1);

    /* Rounds 12-15 */
    MSG3 = vsha256su0q_u32(MSG3, MSG0);
    TMP2 = STATE0;
    TMP0 = vaddq_u32(MSG0, vld1q_u32(&K256[16]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP1);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP1);
    MSG3 = vsha256su1q_u32(MSG3, MSG1, MSG2);

    /* Rounds 16-19 */
    MSG0 = vsha256su0q_u32(MSG0, MSG1);
    TMP2 = STATE0;
    TMP1 = vaddq_u32(MSG1, vld1q_u32(&K256[20]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP0);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP0);
    MSG0 = vsha256su1q_u32(MSG0, MSG2, MSG3);

    /* Rounds 20-23 */
    MSG1 = vsha256su0q_u32(MSG1, MSG2);
    TMP2 = STATE0;
    TMP0 = vaddq_u32(MSG2, vld1q_u32(&K256[24]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP1);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP1);
    MSG1 = vsha256su1q_u32(MSG1, MSG3, MSG0);

    /* Rounds 24-27 */
    MSG2 = vsha256su0q_u32(MSG2, MSG3);
    TMP2 = STATE0;
    TMP1 = vaddq_u32(MSG3, vld1q_u32(&K256[28]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP0);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP0);
    MSG2 = vsha256su1q_u32(MSG2, MSG0, MSG1);

    /* Rounds 28-31 */
    MSG3 = vsha256su0q_u32(MSG3, MSG0);
    TMP2 = STATE0;
    TMP0 = vaddq_u32(MSG0, vld1q_u32(&K256[32]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP1);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP1);
    MSG3 = vsha256su1q_u32(MSG3, MSG1, MSG2);

    /* Rounds 32-35 */
    MSG0 = vsha256su0q_u32(MSG0, MSG1);
    TMP2 = STATE0;
    TMP1 = vaddq_u32(MSG1, vld1q_u32(&K256[36]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP0);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP0);
    MSG0 = vsha256su1q_u32(MSG0, MSG2, MSG3);

    /* Rounds 36-39 */
    MSG1 = vsha256su0q_u32(MSG1, MSG2);
    TMP2 = STATE0;
    TMP0 = vaddq_u32(MSG2, vld1q_u32(&K256[40]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP1);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP1);
    MSG1 = vsha256su1q_u32(MSG1, MSG3, MSG0);

    /* Rounds 40-43 */
    MSG2 = vsha256su0q_u32(MSG2, MSG3);
    TMP2 = STATE0;
    TMP1 = vaddq_u32(MSG3, vld1q_u32(&K256[44]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP0);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP0);
    MSG2 = vsha256su1q_u32(MSG2, MSG0, MSG1);

    /* Rounds 44-47 */
    MSG3 = vsha256su0q_u32(MSG3, MSG0);
    TMP2 = STATE0;
    TMP0 = vaddq_u32(MSG0, vld1q_u32(&K256[48]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP1);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP1);
    MSG3 = vsha256su1q_u32(MSG3, MSG1, MSG2);

    /* Rounds 48-51 */
    TMP2 = STATE0;
    TMP1 = vaddq_u32(MSG1, vld1q_u32(&K256[52]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP0);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP0);

    /* Rounds 52-55 */
    TMP2 = STATE0;
    TMP0 = vaddq_u32(MSG2, vld1q_u32(&K256[56]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP1);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP1);

    /* Rounds 56-59 */
    TMP2 = STATE0;
    TMP1 = vaddq_u32(MSG3, vld1q_u32(&K256[60]));
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP0);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP0);

    /* Rounds 60-63 */
    TMP2 = STATE0;
    STATE0 = vsha256hq_u32(STATE0, STATE1, TMP1);
    STATE1 = vsha256h2q_u32(STATE1, TMP2, TMP1);

    /* Add saved state */
    STATE0 = vaddq_u32(STATE0, ABEF_SAVE);
    STATE1 = vaddq_u32(STATE1, CDGH_SAVE);

    /* Store state */
    vst1q_u32(&state[0], STATE0);
    vst1q_u32(&state[4], STATE1);
}

#endif

using Compress = void (*)(uint32_t*, const uint8_t*);
void portable(uint32_t* state, const uint8_t* data) {
    transform_scalar(state, data, false);
}
#if defined(__aarch64__)
void neon(uint32_t* state, const uint8_t* data) {
    transform_scalar(state, data, true);
}
#endif

Compress compressor(Path path) {
#if defined(__aarch64__)
    if (path == Path::Sha2) return sha256_transform_arm;
    if (path == Path::Neon) return neon;
#else
    (void)path;
#endif
    return portable;
}

void digest(Compress transform, const uint8_t* input, size_t length, uint8_t* out) {
    uint32_t state[8];
    std::memcpy(state, H256_INIT, sizeof(state));
    size_t remaining = length;
    while (remaining >= 64) {
        transform(state, input);
        input += 64;
        remaining -= 64;
    }
    uint8_t tail[128]{};
    if (remaining != 0) std::memcpy(tail, input, remaining);
    tail[remaining] = 0x80;
    const size_t end = remaining < 56 ? 64 : 128;
    const uint64_t bits = uint64_t(length) * 8;
    for (size_t i = 0; i < 8; ++i) tail[end - 1 - i] = uint8_t(bits >> (8 * i));
    transform(state, tail);
    if (end == 128) transform(state, tail + 64);
    for (size_t i = 0; i < 32; ++i) out[i] = uint8_t(state[i / 4] >> (24 - 8 * (i % 4)));
}

}  // namespace

bool hash_meets_target(const uint8_t* hash, const uint8_t* target) {
    // A Bitcoin-family hash is a little-endian integer.
    for (int i = 31; i >= 0; --i) {
        if (hash[i] != target[i]) return hash[i] < target[i];
    }
    return true;
}

Path best_path() {
#if defined(__aarch64__) && defined(__linux__)
    const auto caps = getauxval(AT_HWCAP);
    if ((caps & HWCAP_ASIMD) && (caps & HWCAP_SHA2)) return Path::Sha2;
    if (caps & HWCAP_ASIMD) return Path::Neon;
#elif defined(__aarch64__) && defined(__APPLE__)
    int supported = 0;
    size_t size = sizeof(supported);
    if (sysctlbyname("hw.optional.arm.FEAT_SHA256", &supported, &size, nullptr, 0) == 0 &&
        supported != 0) return Path::Sha2;
    return Path::Neon;
#endif
    return Path::Portable;
}

void hash256(Path path, const uint8_t* data, size_t len, uint8_t* out) {
    digest(compressor(path), data, len, out);
}

void hash256d(Path path, const uint8_t* data, size_t len, uint8_t* out) {
    const auto transform = compressor(path);
    uint8_t first[32];
    digest(transform, data, len, first);
    digest(transform, first, sizeof(first), out);
}

ScanResult scan(Path path, const uint8_t* header, uint32_t start, int count,
                const uint8_t* target, uint32_t* hits, int capacity) {
    const auto transform = compressor(path);
    uint32_t midstate[8];
    std::memcpy(midstate, H256_INIT, sizeof(midstate));
    transform(midstate, header);

    uint8_t tail[64]{};
    std::memcpy(tail, header + 64, 12);
    tail[16] = 0x80;
    tail[62] = 0x02;
    tail[63] = 0x80;

    ScanResult result{};
    while (result.scanned < count && result.hits < capacity) {
        const uint32_t nonce = start + uint32_t(result.scanned);
        for (size_t i = 0; i < 4; ++i) tail[12 + i] = uint8_t(nonce >> (i * 8));
        uint32_t state[8];
        std::memcpy(state, midstate, sizeof(state));
        transform(state, tail);
        uint8_t first[32];
        for (size_t i = 0; i < 32; ++i) first[i] = uint8_t(state[i / 4] >> (24 - 8 * (i % 4)));

        uint8_t hash[32];
        digest(transform, first, sizeof(first), hash);
        if (hash_meets_target(hash, target)) hits[result.hits++] = nonce;
        ++result.scanned;
    }
    return result;
}

bool self_test(Path path) {
    constexpr uint8_t expected[] = {
        0xba, 0x78, 0x16, 0xbf, 0x8f, 0x01, 0xcf, 0xea, 0x41, 0x41, 0x40,
        0xde, 0x5d, 0xae, 0x22, 0x23, 0xb0, 0x03, 0x61, 0xa3, 0x96, 0x17,
        0x7a, 0x9c, 0xb4, 0x10, 0xff, 0x61, 0xf2, 0x00, 0x15, 0xad
    };
    uint8_t out[32];
    hash256(path, reinterpret_cast<const uint8_t*>("abc"), 3, out);
    if (std::memcmp(expected, out, sizeof(out)) != 0) return false;

    uint8_t header[80]{};
    // Compare the optimized scanner to a full digest around a chosen nonce.
    constexpr uint32_t nonce = 0x89abcdefu;
    for (size_t i = 0; i < 4; ++i) header[76 + i] = uint8_t(nonce >> (8 * i));
    uint8_t target[32];
    hash256d(Path::Portable, header, sizeof(header), target);
    uint32_t hit{};
    const auto found = scan(path, header, nonce, 1, target, &hit, 1);
    if (found.scanned != 1 || found.hits != 1 || hit != nonce) return false;
    for (auto& b : target) {
        if (b-- != 0) break;
    }
    return scan(path, header, nonce, 1, target, &hit, 1).hits == 0;
}
}  // namespace armine
