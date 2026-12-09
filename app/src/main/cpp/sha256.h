// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <cstddef>
#include <cstdint>

namespace armine {
enum class Path { Portable, Neon, Sha2 };
struct ScanResult { int scanned; int hits; };
Path best_path();
bool hash_meets_target(const uint8_t*, const uint8_t*);
void hash256(Path, const uint8_t*, size_t, uint8_t*);
void hash256d(Path, const uint8_t*, size_t, uint8_t*);
ScanResult scan(Path, const uint8_t*, uint32_t, int, const uint8_t*, uint32_t*, int);
bool self_test(Path);
}
