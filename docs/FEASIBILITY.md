# ARMine v0.2.0 feasibility

## Market and deposit evidence

At 2026-12-09 14:22 KST, Upbit returned 304 KRW markets and Bithumb returned 487. BTC, BCH, BSV, XEC and DOGE were present in both responses. Deposit availability, supported networks, confirmations and account conditions were not tested. Upbit documents restrictions on direct deposits from mining pools. Use an owned mainnet wallet for mining rewards. [Snapshot](research/korean-krw-final-2026-12-09.json) · [Upbit API](https://api.upbit.com/v1/market/all) · [Bithumb API](https://api.bithumb.com/v1/market/all) · [Upbit deposit instructions](https://support.upbit.com/hc/ko/articles/34752775385369) · [Bithumb wallet status](https://apidocs.bithumb.com/reference/%EC%9E%85%EC%B6%9C%EA%B8%88-%ED%98%84%ED%99%A9)

| Coin | Network and proof | Public wallet format accepted by ARMine |
|---|---|---|
| BTC | Bitcoin mainnet, SHA-256d PoW | Base58Check 0/5 and mainnet SegWit |
| BCH | Bitcoin Cash mainnet, SHA-256d PoW | 20-byte P2PKH/P2SH CashAddr with the `bitcoincash` prefix or its valid prefixless form |
| BSV | Bitcoin SV mainnet, SHA-256d PoW | Base58Check 0/5. Shared BTC/BSV versions cannot independently prove the chain |
| XEC | eCash mainnet, SHA-256d PoW plus Avalanche finality | 20-byte P2PKH/P2SH CashAddr with the `ecash` prefix or its valid prefixless form |
| DOGE | Dogecoin mainnet, Scrypt PoW through AuxPoW | DOGE Base58Check 30/22 and an LTC parent address in Base58Check 48/50 |

Network references. [Bitcoin Core](https://github.com/bitcoin/bitcoin/blob/master/src/kernel/chainparams.cpp) · [BCH block header](https://reference.cash/protocol/blockchain/block/block-header) · [BSV network code](https://github.com/bitcoin-sv/bitcoin-sv/blob/master/src/chainparams.cpp) · [eCash mining](https://e.cash/mining) · [Dogecoin consensus code](https://github.com/dogecoin/dogecoin/blob/v1.14.9/src/chainparams.cpp) · [Dogecoin Scrypt](https://github.com/dogecoin/dogecoin/blob/v1.14.9/src/crypto/scrypt.cpp)

## Pool and payout policies

Provider documentation reviewed on 2026-12-07 KST. The package uses TLS Stratum V1 and owned wallet worker names. Difficulty values are the pool's advertised share units, with no end-to-end acceptance measured.

| Coin | Candidate and model | Documented share difficulty | Pool fee and payout threshold |
|---|---|---|---|
| BTC | SoloPool.eu BTC, solo native BTC | Standard TLS start 512, adjustable with provider options | 0% published on the coin page. No balance threshold, reward on block win |
| BCH | PowerHash BCH, solo native BCH | Home TLS Vardiff from 2,048 | 1%, no balance threshold, reward on block win |
| BSV | Kardanpool BSV, TLS, advertises solo and proportional modes | Advertised TCP small-miner range 1,024–131,072. TLS starting difficulty and live reward mode unverified | BSV fee and threshold unverified. Operator advertises direct coinbase rewards |
| XEC | SoloPool.eu XEC, solo native XEC | Standard TLS start 512, Vardiff down to 1 per documentation | 0% published, no balance threshold, reward on block win |
| DOGE | SoloPool.eu LTC parent, solo DOGE AuxPoW | Parent TLS start 65,536. ARMine requests fixed difficulty 1 using the documented password option | 0% DOGE fee published, DOGE coinbase reward on a DOGE block win |

DOGE proof is derived from pool-built LTC parent work that commits to the Dogecoin auxiliary block. The pool uses the separate DOGE payout address passed in `doge=`. It can also pay LTC if a parent block wins. ARMine has no standalone LTC mode and does not convert payouts. A parent share acknowledgement cannot establish a DOGE block, a DOGE accepted share on-chain or a payout. [SoloPool BTC](https://solopool.eu/btc) · [PowerHash BCH](https://powerhash.org/bch) · [Kardanpool BSV](https://kardanpool.com/bsv) · [SoloPool XEC](https://solopool.eu/xec) · [SoloPool DOGE](https://solopool.eu/doge) · [SoloPool difficulty and payout policies](https://solopool.eu/faq)

Historical host probes on 2026-12-07 checked certificate trust, hostname and Stratum subscription. The additional BSV probe passed at Kardanpool and timed out at the alternate GorillaPool address. DOGE's probe reached the LTC parent endpoint. The probes ended before authorization and submission. The final release review used loopback TLS for all five profiles. Live authorization, accepted shares and payout are NOT TESTED. [BTC/BCH/XEC/DOGE parent probes](research/pool-probes-v020.json) · [BSV probes](research/bsv-pool-probes-v020.json)

## Upstream and reuse

The source pin is Primo ARM Miner v1.1.1, `a099bea0461395fc5439b68a0e4bf234686e2a83` (2026-11-24). Inspected Android Java sources and Termux APK/native build scripts, CMake, version history, NOTICE and PROVENANCE. Primo's full Android integration pulls in native transports and more engines than the final scope, including components for fee mining. ARMine reuses its SHA-256 transforms and ARM64 Scrypt BlockMix, and keeps the tested ARMine foreground lifecycle and Android TLS stack. Dependencies, fee code, wallets, unrelated algorithms and network routing from the upstream application were omitted from the distributed source path. [Upstream pin and release tree](https://github.com/PrimoLab/primo-arm-miner/tree/a099bea0461395fc5439b68a0e4bf234686e2a83) · [NOTICE](https://github.com/PrimoLab/primo-arm-miner/blob/a099bea0461395fc5439b68a0e4bf234686e2a83/NOTICE) · [PROVENANCE](https://github.com/PrimoLab/primo-arm-miner/blob/a099bea0461395fc5439b68a0e4bf234686e2a83/PROVENANCE.md)

cpuminer-opt documents AArch64 with NEON, SHA-256d/Scrypt and GPL lineage, and excludes Android as a supported OS. It was evaluated as fallback and no code was imported. pooler/cpuminer at `5f02105940edb61144c09a7eb960bba04a10d5b7` provided Stratum byte order and Scrypt share difficulty reference. The Scrypt wrapper uses 80-byte headers, PBKDF2-HMAC-SHA256 and ROMix `N=1024, r=1, p=1`. Reference vectors are generated with Python hashlib and the known-answer zero-header digest was cross-checked with OpenSSL. [cpuminer-opt](https://github.com/JayDDee/cpuminer-opt) · [cpuminer reference](https://github.com/pooler/cpuminer/tree/5f02105940edb61144c09a7eb960bba04a10d5b7) · [RFC 7914](https://www.rfc-editor.org/rfc/rfc7914)

## Economics and unresolved work

ASIC specifications illustrate the scale difference. A phone has no verified sustained hashrate during this work and wall power is unavailable. Spot revenue and minimum-payout timing are N/A. Solo payouts require a block and relevant confirmations. The Kardanpool preset requires an owned BSV P2PKH address. Its worker authorization, exact payout terms and share acceptance remain unverified. All five live share paths and actual payouts await authorized physical-device testing. [SHA-256 ASIC reference](https://support.bitmain.com/hc/en-us/articles/23794895251609-S21-Specification) · [Scrypt ASIC reference](https://support.bitmain.com/hc/en-us/articles/33850555425305-L9-Specifications)
