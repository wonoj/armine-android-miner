// SPDX-License-Identifier: GPL-3.0-or-later
#include "scrypt.h"

#include <algorithm>
#include <array>
#include <cassert>

#ifdef ARMINE_STANDALONE_FUZZ
#include <cstdio>
#include <random>
#endif

extern "C" int LLVMFuzzerTestOneInput(const uint8_t* input, size_t size) {
    std::array<uint8_t, 80> header{};
    std::array<uint8_t, 32> target{};
    std::copy_n(input, std::min(size, header.size()), header.begin());
    if (size > header.size()) {
        std::copy_n(input + header.size(), std::min(size - header.size(), target.size()), target.begin());
    }
    const uint32_t start = size < 2 ? 0 : input[0] | (uint32_t(input[1]) << 24);
    const int count = size < 3 ? 1 : 1 + (input[2] & 3);
    uint32_t hits[4]{};
    const auto path = armine::best_path();
    const auto result = size % 2 == 0
        ? armine::scan(path, header.data(), start, count, target.data(), hits, 4)
        : armine::scan_scrypt(path, header.data(), start, count, target.data(), hits, 4);
    assert(result.scanned == count && result.hits >= 0 && result.hits <= count);
    for (int hit = 0; hit < result.hits; ++hit) {
        assert((hits[hit] - start) < static_cast<uint32_t>(count));
    }
    return 0;
}

#ifdef ARMINE_STANDALONE_FUZZ
int main() {
    constexpr unsigned seed = 2402;
    constexpr unsigned runs = 8000;
    constexpr size_t boundaries[] = {0, 1, 2, 3, 79, 80, 81, 111, 112, 113};
    std::mt19937 random(seed);
    std::array<uint8_t, 114> input{};
    for (unsigned iteration = 0; iteration < runs; ++iteration) {
        for (auto& byte : input) byte = static_cast<uint8_t>(random());
        const size_t length = iteration % 2 == 0
            ? boundaries[(iteration / 2) % std::size(boundaries)] : random() % input.size();
        LLVMFuzzerTestOneInput(input.data(), length);
    }
    std::printf("PASS %u native boundary cases, seed %u, max input 113 bytes\n", runs, seed);
}
#endif
