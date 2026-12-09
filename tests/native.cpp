// SPDX-License-Identifier: GPL-3.0-or-later
#include "scrypt.h"
#include <array>
#include <cassert>
#include <cstdlib>
#include <iostream>
#include <string>
#include <vector>

std::vector<uint8_t> decode(const std::string& hex) {
    std::vector<uint8_t> out;
    for (size_t i = 0; i < hex.size(); i += 2) {
        out.push_back(uint8_t(std::stoul(hex.substr(i, 2), nullptr, 16)));
    }
    return out;
}

int main() {
    using namespace armine;
    std::vector<Path> paths{Path::Portable};
    const auto best = best_path();
    if (best != Path::Portable) paths.push_back(Path::Neon);
    if (best == Path::Sha2) paths.push_back(Path::Sha2);
    for (auto path : paths) {
        assert(self_test(path));
        assert(scrypt_self_test(path));
    }

    int checked = 0;
    int scrypt_checked = 0;
    std::string mode, data, expected;
    while (std::cin >> mode >> data >> expected) {
        const bool scrypt = mode == "scrypt" || mode == "scrypt-scan";
        auto input = decode(data == "-" ? "" : data);
        auto digest = decode(expected);
        for (auto path : paths) {
            std::array<uint8_t, 32> out{};
            if (mode == "digest" || mode == "scrypt") {
                if (scrypt) {
                    assert(input.size() == 80);
                    scrypt_hash(path, input.data(), out.data());
                } else hash256d(path, input.data(), input.size(), out.data());
                assert(std::equal(out.begin(), out.end(), digest.begin(), digest.end()));
            } else {
                assert((mode == "scan" || scrypt) && input.size() == 80);
                const auto scan_header = scrypt ? scan_scrypt : scan;
                const uint32_t nonce = uint32_t(input[76]) | (uint32_t(input[77]) << 8) |
                    (uint32_t(input[78]) << 16) | (uint32_t(input[79]) << 24);
                uint32_t hit{};
                const auto result = scan_header(path, input.data(), nonce, 1, digest.data(), &hit, 1);
                assert(result.scanned == 1 && result.hits == 1 && hit == nonce);
                auto lower = digest;
                for (auto& byte : lower) {
                    if (byte-- != 0) break;
                }
                assert(scan_header(path, input.data(), nonce, 1, lower.data(), &hit, 1).hits == 0);
            }
        }
        if (scrypt) ++scrypt_checked;
        else ++checked;
    }
    assert(checked > 100 && scrypt_checked > 10);
    std::cout << checked << " SHA-256d and scanner vectors passed on " << paths.size() << " path(s)\n";
    std::cout << scrypt_checked << " Scrypt hash and scanner vectors passed\n";
}
