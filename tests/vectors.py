"""Emit independent SHA-256d vectors for the native test binary."""
import hashlib
import random

rng = random.Random(20261207)


def sha256d(data):
    return hashlib.sha256(hashlib.sha256(data).digest()).hexdigest()


genesis = bytes.fromhex(
    "0100000000000000000000000000000000000000000000000000000000000000"
    "000000003ba3edfd7a7b12b27ac72c3e67768f617fc81bc3888a51323a9fb8aa"
    "4b1e5e4a29ab5f49ffff001d1dac2b7c"
)
expected = "6fe28c0ab6f1b372c1a6a246ae63f74f931e8365e15a089c68d6190000000000"
assert sha256d(genesis) == expected
print("digest", genesis.hex(), expected)
print("scan", genesis.hex(), expected)

for size in (0, 1, 3, 55, 56, 63, 64, 65, 80, 119, 120, 127, 128, 129, 512, 4096):
    for _ in range(4):
        data = bytes(rng.randrange(256) for _ in range(size))
        print("digest", data.hex() or "-", sha256d(data))
for index in range(128):
    nonce = [0, 0xffffffff, 0x80000000][index] if index < 3 else rng.randrange(2**32)
    header = bytes(rng.randrange(256) for _ in range(76)) + nonce.to_bytes(4, "little")
    print("scan", header.hex(), sha256d(header))

# Independent OpenSSL/CPython Scrypt reference, including nonces at word boundaries.
for index in range(16):
    nonce = [0, 0xffffffff, 0x80000000][index] if index < 3 else rng.randrange(2**32)
    data = bytes(rng.randrange(256) for _ in range(76)) + nonce.to_bytes(4, "little")
    expected = hashlib.scrypt(data, salt=data, n=1024, r=1, p=1, dklen=32).hex()
    print("scrypt", data.hex(), expected)
    print("scrypt-scan", data.hex(), expected)
