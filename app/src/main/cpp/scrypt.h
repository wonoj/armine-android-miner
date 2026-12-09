// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include "sha256.h"

namespace armine {
bool has_scrypt_asm(Path path);
void scrypt_hash(Path path, const uint8_t header[80], uint8_t digest[32]);
ScanResult scan_scrypt(Path path, const uint8_t* header, uint32_t start, int count,
                      const uint8_t* target, uint32_t* hits, int capacity);
bool scrypt_self_test(Path path);
}
