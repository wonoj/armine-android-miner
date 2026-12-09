#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work_dir=$(mktemp -d)
trap 'rm -f "$work_dir/native-test"; rmdir "$work_dir"' EXIT
sources=app/src/main/cpp
"${CXX:-clang++}" -std=c++17 -O2 -Wall -Wextra -Werror -fno-omit-frame-pointer \
    -fsanitize=address,undefined -I "$sources" "$sources/sha256.cpp" "$sources/scrypt.cpp" tests/native.cpp -o "$work_dir/native-test"
"${PYTHON_BIN:-python3}" tests/vectors.py | "$work_dir/native-test"
