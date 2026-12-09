// SPDX-License-Identifier: GPL-3.0-or-later
#include "scrypt.h"

#include <cstdio>
#include <cstring>

namespace {
void help() {
    std::puts("ARMine 0.2.0 · owned or authorized ARM64 Android devices only\n"
              "Uses SHA-256 and Scrypt code from Primo ARM Miner by PrimoLab (primolab.dev).\n"
              "ARMine is a separate modified work under GPL-3.0-or-later. See NOTICE.\n"
              "armine-cli --self-test\n"
              "armine-cli --hash sha256d|scrypt HEADER_HEX\n"
              "Offline, bounded diagnostics. The Android app manages live foreground sessions.");
}

int nibble(char value) {
    if (value >= '0' && value <= '9') return value - '0';
    if (value >= 'a' && value <= 'f') return value - 'a' + 10;
    if (value >= 'A' && value <= 'F') return value - 'A' + 10;
    return -1;
}
} // namespace

int main(int argc, char** argv) {
    const auto path = armine::best_path();
    if (argc == 2 && std::strcmp(argv[1], "--self-test") == 0) {
        help();
        const bool okay = armine::self_test(armine::Path::Portable) && armine::self_test(path) &&
            armine::scrypt_self_test(armine::Path::Portable) && armine::scrypt_self_test(path);
        std::printf("%s SHA-256d and Scrypt (N=1024, r=1, p=1) · Scrypt BlockMix %s\n",
                    okay ? "PASS" : "FAIL", armine::has_scrypt_asm(path) ? "ARM64" : "portable");
        return okay ? 0 : 1;
    }
    if (argc == 4 && std::strcmp(argv[1], "--hash") == 0 && std::strlen(argv[3]) == 160) {
        uint8_t header[80], result[32];
        for (size_t i = 0; i < sizeof(header); ++i) {
            const int high = nibble(argv[3][i * 2]);
            const int low = nibble(argv[3][i * 2 + 1]);
            if (high < 0 || low < 0) return 2;
            header[i] = uint8_t(high * 16 + low);
        }
        if (std::strcmp(argv[2], "scrypt") == 0) armine::scrypt_hash(path, header, result);
        else if (std::strcmp(argv[2], "sha256d") == 0) armine::hash256d(path, header, sizeof(header), result);
        else return 2;
        for (uint8_t byte : result) std::printf("%02x", unsigned(byte));
        std::puts("");
        return 0;
    }
    help();
    return argc == 2 && (std::strcmp(argv[1], "--help") == 0 || std::strcmp(argv[1], "--version") == 0) ? 0 : 2;
}
