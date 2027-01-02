# ARMine v0.2.0 Mobile User Guide

[한국어](USER_GUIDE.ko.md) · [Project README](../README.md) · [Official v0.2.0 release][release]

> **Experimental software.** ARMine has been tested on an Android ARM64 emulator. Physical smartphone compatibility, sustained performance, live share acceptance, payouts, Bithumb deposits, and profitability are **NOT TESTED**. CPU mining can cause heat, battery wear, reduced performance, and financial loss. Start with the offline benchmark. Keep your recovery information private and leave Android security protections enabled.

**Reference check date: 2027-01-01 KST.** Wallet, pool, Android, and Bithumb information reflects the linked official materials and public endpoints checked on that date. A provider's documentation or TLS availability does not establish successful ARMine integration. Menu labels can vary with app version, language, and region.

| Status | Meaning |
|---|---|
| DOCUMENTED | Confirmed in the v0.2.0 source or official materials |
| EMULATOR_VERIFIED | Observed in the project's earlier emulator tests |
| EXTERNAL_REFERENCE | Reported by an external project |
| NOT TESTED | The actual operation was not performed |
| NOT VERIFIED | Available evidence is insufficient |
| BLOCKED | The environment or permissions prevented verification |
| PASS / FAIL | Result of a check executed for this documentation update |

## In this guide

[1–4. Get started and install](#1-what-armine-does) · [5–7. Choose and set up a wallet](#5-choose-a-personal-wallet) · [8–11. Set up and run ARMine](#8-set-up-armine) · [12–14. Bithumb and KRW](#12-send-from-your-wallet-to-bithumb) · [15–17. Safety, costs, and troubleshooting](#15-hardware-safety-and-security)

## 1. What ARMine does

ARMine is a rootless CPU miner for Android ARM64. The signed APK is ready to install from GitHub. You can install, configure, and run the app on one phone. A live attempt needs internet access and a compatible external pool. You do not need a computer, a separate server, Android Studio, ADB, or a source build for everyday app use.

The **Experimental Pre-release** designation means this is an early public release for evaluation. The signed build ran on Android 15 / API 35 ARM64 in an emulator. Live mining and payout were not established by that test. [Release notes][release] · [Signed APK test evidence](security/SECURITY_TEST_REPORT.md)

## 2. Phone-only workflow

```mermaid
flowchart TD
    A["Android phone"] --> B["Official GitHub release"]
    B --> C["Download APK and SHA256SUMS"]
    C --> D{"File hash and signer match?"}
    D -->|No or uncertain| E["Stop before installing"]
    D -->|Yes| F["Install APK and run Device Check"]
    F --> G["Create a personal wallet and copy its public address"]
    F --> H["Run an offline benchmark"]
    G --> I["Set coin, TLS pool, address and CPU threads"]
    I --> H
    H --> J{"Compatible, safe and ready?"}
    J -->|No| K["Stay offline or stop"]
    J -->|Yes| L["Optional Start: live CPU attempt"]
    L --> M["Mining pool"]
    M --> N{"Reward earned and paid?"}
    N -->|No| O["No funds to send"]
    N -->|Yes| P["Personal wallet: confirm spendable balance"]
    P --> Q["Check Bithumb eligibility, then send if supported"]
    Q --> R{"Deposit credited?"}
    R -->|Review required| S["Submit allowed evidence; wait for a decision"]
    S -->|Approved| T["KRW market: sell if desired"]
    S -->|Rejected| U["Ask about return; do not resend"]
    R -->|Yes| T
    T --> V["KRW balance and eligible bank withdrawal"]
```

The offline path can end at **Benchmark**, without a wallet, pool, or exchange account. Users who only want to evaluate the phone can start there.

## 3. Phone requirements

| Check | Minimum target | Recommended test setup |
|---|---|---|
| Android | Android 10 / API 29, 64-bit Android | Android 12 / API 31 or later |
| ABI and CPU | `arm64-v8a` (ARMv8-A), at least 4 logical CPUs | 8 logical CPUs |
| ARM SHA2 | Optional. The engine selects an available path | ARMv8 SHA2 instructions |
| Total RAM | 4 GB class, code requires at least 3.5 GB decimal reported total | 6 GB or more |
| Free storage | 32 MiB | 64 MiB or more |
| Connectivity | Download access; Android-validated internet for **Start** | Stable Wi-Fi or other reliable internet for live use |
| Sensors | Android thermal status, battery temperature and charge | Same. Readings must be available and valid |

**Device Check** can report `COMPATIBLE_UNTESTED`, `UNKNOWN`, or `UNSUPPORTED`. The first means the app's checks passed, with physical compatibility still **NOT TESTED**. Galaxy measurements in [Chapter 10](#10-run-an-offline-benchmark) are external. [Runtime requirements][session] · [Device Check implementation][activity]

## 4. Download, verify, and install the APK

1. On your phone, open the [official GitHub release][release] for `wonoj/armine-android-miner`. Expand **Assets**. Download [the signed APK][apk] and [SHA256SUMS][sums]. Keep both in **Downloads**.
2. Verify the actual saved APK **before** opening the Android installer. Compare the SHA-256 file digest to the APK row in `SHA256SUMS`. Verify the release signer and compare its **certificate** SHA-256 to the expected value below.
3. An Android-only option is the publisher-documented, open-source **App Manager** APK scanner. Install the verifier from its official distribution and, in your file manager, choose **Open with → App Manager** for the saved APK, then **App info → Scanner** if prompted. Check the APK file's SHA-256 and the signing certificate's SHA-256 as two separate values. Leave its optional online scanning off. This procedure is **DOCUMENTED**, with the phone UI and output for this APK **NOT TESTED**. If the verifier cannot validate the signature, cannot show either value, or reports a mismatch, stop and use the optional desktop verification below. [App Manager scanner][appmanager] · [Official App Manager distribution][appmanagerdownload]
4. Once verified, open the APK from **Files → Downloads**, or **My Files → Downloads** on Galaxy. If Android asks, allow **Install unknown apps → Allow from this source** only for the browser or file manager opening this APK. Tap **Install**, then **Open**.
5. Return to Android settings and switch off **Allow from this source** for that app. On Galaxy, search Settings for **Install unknown apps**. Keep Play Protect, Auto Blocker, and administrator policies enabled. If one of those protections blocks installation, stop. [Google Android installation help][android] · [Samsung installation help][samsung] · [Samsung Auto Blocker][autoblocker]

| v0.2.0 verification value | Expected SHA-256 |
|---|---|
| Downloaded APK file | `93e3fa8b945e8f4d2efa0cfd9be8a99e858727349ae568ae8c40ba4e1d7a7e7f` |
| Maintainer signing certificate | `efcf8369727ab840342c25d13df170442a69f78b13f47cb81630473086b640c3` |

Reading a digest on GitHub checks the published value. Verifying your download requires calculating the digest from the saved file. Android checks APK signatures during installation. Confirming the publisher's expected certificate fingerprint is a separate comparison.

**Optional desktop verification.** In the download directory, run these commands with Android SDK Build Tools' `apksigner`. If `shasum` is unavailable, use `sha256sum -c -` in its place. A successful signature check and the expected certificate digest are both required. Android SDK tools are optional for this verification path only. [Android apksigner][apksigner] · [Release verification](RELEASE_CHECKLIST.md)

```sh
awk '$2 == "armine-v0.2.0-release.apk"' SHA256SUMS | shasum -a 256 -c -
apksigner verify --min-sdk-version 29 --verbose --print-certs armine-v0.2.0-release.apk
```

## 5. Choose a personal wallet

A **self-custody wallet** lets you receive and spend funds using keys you control. The responsibility for backups is yours.

- **Public receiving address** is where the pool can send a reward. That is the wallet information ARMine needs.
- **Private key** authorizes spending. **Recovery phrase** can restore a wallet and allow spending.
- **Encrypted backup file** can restore a wallet with the matching password. Keep the file and password safe and separate.
- **Exchange deposit address** belongs to the exchange's deposit system and links a deposit to your account. It has a different purpose from your personal receive address.

The table records native asset support documented on 2027-01-01 KST. **Yes** means the publisher documents the native asset or the product is dedicated to that chain. **—** means outside the wallet's dedicated chain or absent from its published supported list. **?** means NOT VERIFIED. The receive format column gives the check to perform with the wallet's **Receive** screen. Actual Android address output, ARMine integration, pool payout, and Bithumb deposit were **NOT TESTED** for all six wallets.

| Self-custody option and Android distribution | BTC | BCH | BSV | XEC | DOGE | LTC | ARMine address check | Bithumb listed wallet |
|---|---|---|---|---|---|---|---|---|
| Guarda · [Android][guardaandroid] · [Assets][guardaassets] · [DOGE][guardadoge] | Yes | Yes | Yes | Yes | Yes | Yes | All-six candidate. Verify each receive format in Chapter 7, particularly BSV P2PKH and LTC Base58Check. | Not on the checked list |
| Trust Wallet · [Android][trustdownload] · [BTC][trustbtc] · [BCH][trustbch] · [DOGE][trustdoge] · [LTC][trustltc] | Yes | Yes | ? | ? | Yes | Yes | Match the native formats below. If **Receive** offers only `ltc1…`, use a wallet that produces the accepted LTC format. | Listed for wallet ownership/address registration |
| Electrum · [Android and Bitcoin documentation][electrum] | Yes | — | — | — | — | — | Use the Bitcoin mainnet receive address, typically SegWit with a standard wallet. Electrum is different from Electrum ABC. | Not on the checked list |
| Paytaca · [Android and BCH documentation][paytaca] | — | Yes | — | — | — | — | Use native Bitcoin Cash CashAddr. Select BCH, separate from a CashToken. | Not on the checked list |
| RockWallet · [Current Android app][rockdownload] · [Native assets][rockassets] | Yes | Yes | Yes | — | Yes | Yes | Check the installed version and region. For the BSV preset, use native BSV P2PKH. Check any LTC address against Chapter 7. | Not on the checked list |
| Cashtab · [Website][cashtab] · [Official Android listing][ecash] | — | — | — | Yes | — | — | Use native eCash CashAddr. Select XEC, separate from an eToken. | Not on the checked list |

Guarda is a candidate for keeping all six assets in one place. Trust Wallet's published Wallet Core registry lists native eCash, but availability in the Android app's **Receive** screen is **NOT VERIFIED** here. BSV was absent from the checked registry. Trust Wallet is a candidate only for the native coin you need and the Bithumb flows that support that wallet and network. A listed wallet can still require account-specific review. [Trust Wallet Core registry][trustcore] · [Bithumb wallet registration list][bithlist] · [Trust Wallet addition notice][bithtrust]

## 6. Install, create, and back up a wallet

1. Follow the Android link from the publisher above. Verify the app name and publisher in the store. Avoid ads, mirrors, and links sent by strangers.
2. Open the wallet and choose its new-wallet option, such as **Create new wallet**. Select a self-custody wallet and set its PIN, password, or biometric protection where available. Creating a wallet and getting a receive address does not require buying coins for those steps.
3. Use the backup method shown by that wallet. Guarda documents an encrypted backup file and password, with mnemonic recovery for supported wallets. Trust Wallet's standard phrase-based wallet, Paytaca, and Cashtab use recovery words. Electrum uses its own seed format. For RockWallet, follow the recovery flow for the app generation you installed. Save the backup offline, separately from the phone. Keep recovery words out of screenshots, messaging apps, and unencrypted cloud notes. [Guarda creation][guardacreate] · [Guarda backup][guardabackup] · [Trust Wallet seed guide][trustseed] · [Electrum recovery][electrumfaq] · [Paytaca backup][paytaca] · [Cashtab documentation][cashtabdocs] · [RockWallet recovery][rockrecovery]
4. Add or activate the required **native** asset. Open its **Receive** view and copy the plain public address, without a payment amount, URL query, or worker suffix. For DOGE, separately copy the Dogecoin and Litecoin receiving addresses. Exact UI labels can differ. [Trust Wallet receive guide][trustreceive] · [RockWallet receive guide][rockreceive] · [Cashtab Android][ecash]
5. Paste the public address into the matching ARMine field. Compare it with the original wallet screen after pasting. Never enter a private key, seed words, wallet password, or backup file into ARMine, pool settings, a website form, or an exchange support chat.

## 7. Match the coin's address format

| Coin | What ARMine v0.2.0 accepts |
|---|---|
| BTC | Bitcoin mainnet Base58Check version **0** (P2PKH) or **5** (P2SH), or a valid mainnet SegWit address starting `bc1…` |
| BCH | Bitcoin Cash CashAddr with `bitcoincash:`, or the valid prefixless form. The code accepts 20-byte P2PKH/P2SH payloads. |
| BSV | BSV mainnet Base58Check version **0** or **5**. The preset Kardanpool endpoint additionally requires **P2PKH** (version **0**, usually `1…`). |
| XEC | eCash CashAddr with `ecash:`, or the valid prefixless form. The code accepts 20-byte P2PKH/P2SH payloads. |
| DOGE | Dogecoin mainnet Base58Check version **30** (P2PKH) or **22** (P2SH) |
| LTC parent | Litecoin mainnet Base58Check version **48** (P2PKH, usually `L…`) or **50** (P2SH, usually `M…`). ARMine does not accept `ltc1…` or MWEB addresses here. |

These are format checks. A prefix alone does not verify the checksum, asset, or wallet ownership. BTC and BSV can use similar encodings. Generate each address on its own mainnet, and never make a different chain's address look compatible by changing its prefix. Pool rules can be narrower than ARMine's parser. [Coin validation][coin] · [CashAddr and pool validation][protocol]

## 8. Set up ARMine

1. Open ARMine. Tap **Device Check**, review the API, native self-test, RAM, network, and currently allowed threads, then tap **Done**. Stop if checks fail or safety sensors are unavailable.
2. Tap **Settings**. Choose the coin. Check **TLS pool URL** against Chapter 9 and the provider's current official page. The DOGE preset is fixed.
3. For a live attempt, enter your public receiving address in the coin's **(public)** field. DOGE also shows **LTC parent wallet (public Base58Check)**. For an offline run you can leave wallet fields blank.
4. Set **CPU threads** to **1** initially. Tap **Save**.
5. Read and check **I have permission to use this phone and will monitor its temperature.** while ARMine is visible. Tap **Benchmark** for offline evaluation or **Start** only if you intend to connect to the pool. Tap **Stop** to end either session. Review the report and use **Export JSON** when a finished benchmark is available. [UI and settings][activity] · [Session control][session]

## 9. Configure each coin for an optional live attempt

Use the same sequence in Chapter 8 for each row. The strings in angle brackets are placeholders and must be replaced with your own public mainnet addresses. Fees and payout terms should be checked on the linked provider page before **Start**.

| Coin / algorithm | TLS pool shipped in v0.2.0 | Public fields to supply | Provider's documented mode and reward condition |
|---|---|---|---|
| Bitcoin (BTC) / SHA-256d | `stratum+ssl://btc.solopool.eu:3338` | `<YOUR_BTC_ADDRESS>` · BTC Base58Check or SegWit | SoloPool **SOLO**, eligible block to the finder. [BTC and TLS][solobtc] · [Fees][solofees] |
| Bitcoin Cash (BCH) / SHA-256d | `stratum+ssl://eu.powerhash.org:13337` | `<YOUR_BCH_CASHADDR>` · BCH CashAddr | PowerHash **SOLO**, eligible block reward in the coinbase transaction after the provider fee. See BCH rules for fees and threshold. [BCH pool][powerbch] |
| Bitcoin SV (BSV) / SHA-256d | `stratum+ssl://pool.kardanpool.com:5334` | `<YOUR_BSV_P2PKH_ADDRESS>` · BSV mainnet P2PKH | Kardanpool advertises **SOLO** and proportional modes. The exact mode, fee, and payout terms for this preset session are **NOT VERIFIED**. Confirm on the BSV pool page before use. [BSV pool][kardan] |
| eCash (XEC) / SHA-256d | `stratum+ssl://xec.solopool.eu:3340` | `<YOUR_XEC_CASHADDR>` · eCash CashAddr | SoloPool **SOLO**, eligible block to the finder. [XEC and TLS][soloxec] · [Fees][solofees] |
| Dogecoin (DOGE) / Scrypt | `stratum+ssl://ltc.solopool.eu:3348` | `<YOUR_DOGE_ADDRESS>` and `<YOUR_LTC_PARENT_ADDRESS>` · both Base58Check | SoloPool **SOLO merged mining**. DOGE credit requires an eligible auxiliary DOGE block. LTC can be paid for an eligible LTC parent block. [LTC and DOGE pool][sololtc] · [Fees][solofees] |

All five presets and provider pages were cross-checked against code on 2027-01-01 KST. Direct TLS 1.2 connections to all five endpoints passed certificate and hostname verification from the documentation host, with no Stratum messages sent. Eligibility, authorization, accepted shares, and payouts from ARMine on a live pool remain **NOT TESTED**. Earlier 2026-12-07 probes reached subscription only, and all five profiles passed project loopback tests. See SoloPool's change dated **2027-01-02** for the scheduled fee update. [Historical evidence](FEASIBILITY.md) · [Test results](TEST_REPORT.md) · [SoloPool fee change][solofeechange]

DOGE uses Scrypt **N=1024, r=1, p=1** on Litecoin parent work with an AuxPoW commitment for Dogecoin. ARMine sends the LTC worker address and constructs the provider parameter from the separate DOGE address. LTC is not a selectable standalone coin. Parent share acceptance cannot establish DOGE credit. Auxiliary credit and payouts are **NOT TESTED**. If the provider changes its documented protocol or TLS endpoint, pause the live attempt. [Configuration code][protocol] · [Provider merged-mining rules][sololtc]

## 10. Run an offline benchmark

1. Select the coin in **Settings**, set one worker, and tap **Save**. Wallet fields can stay blank. Check consent and tap **Benchmark**.
2. Choose **Smoke · 15 seconds** first. **Sustained · 180 seconds** is available for longer observation. Stop early if the phone heats up or becomes sluggish. Keep safety controls active.
3. Read **Current** (recent hashrate), **Average** (hashes divided by elapsed time), **Active threads** (workers hashing at that moment), and **Duration**. **Peak Hashrate** is recorded as `peak_hashrate` in the exported report. **Export JSON** opens Android's file picker after a benchmark produces a report. It records the model, timings, and measured values. Review it before sharing. [Benchmark UI and JSON][activity] · [Session timing][session]

`H/s` means hashes per second, `kH/s` is 1,000 H/s, and `MH/s` is 1,000,000 H/s. Offline mode measures the engine without contacting a pool or sending shares. SHA-256d and Scrypt perform different computations. Their raw rates do not tell you which coin is more profitable.

**ARMine, EMULATOR_VERIFIED.** The signed APK averaged BCH **24.922 MH/s** and DOGE **7.987 kH/s** on 2026-12-30 KST. Each Smoke run lasted 15 seconds on Android 15 / API 35 ARM64, Apple M4 Pro host, four vCPUs and 4,096 MiB RAM. Earlier 2026-12-09 runs used one active worker and simulated sensors. The full BCH, BSV, and DOGE values and JSON are in the README. [Signed APK evidence](security/SECURITY_TEST_REPORT.md) · [Earlier measurements](../README.md#benchmarks)

**Primo ARM Miner v1.1.1, EXTERNAL_REFERENCE.** The external project reports 2026-11-24 results with all cores active, phones plugged in, sustained clocks limited, and a median of three five-minute runs after warm-up. Every model's actual ARMine hashrate is **NOT TESTED**. [Pinned PrimoLab report][primo]

| Galaxy model | SoC | Primo SHA-256d | Primo Scrypt |
|---|---|---:|---:|
| S9+ | Exynos 9810 | 87.1 MH/s | 20.7 kH/s |
| S9 | Snapdragon 845 | ≈64 MH/s | 15.2 kH/s |
| S8 | Exynos 8895 | 78.0 MH/s | 19.2 kH/s |
| S10+ | Exynos 9820 | 70.5 MH/s | 17.3 kH/s |
| A21s | Exynos 850 | 64.3 MH/s | 13.9 kH/s |

## 11. Start, stop, and check for a reward

1. After the offline check, confirm the provider's TLS port, supported addresses and payout rules. With the intended coin and public address saved, check fresh consent and tap **Start**.
2. Watch **Connection** for **Connecting · TLS**, **Authorizing**, **Waiting for job**, and **Receiving work**. Look for a changing hashrate and separate **Accepted** and **Rejected** counters. If the state stalls or keeps showing **Retrying**, tap **Stop** and see Chapter 17.
3. **Accepted** means the pool acknowledged submitted work. A block requires work meeting the applicable network target and network acceptance. **Rejected** means the pool rejected the submission. SOLO typically pays the qualifying block finder, subject to the pool's fee and confirmation or maturity rules. A positive share counter can still result in zero payout.
4. **PPS** pays for eligible shares at a scheduled rate. **PPLNS** allocates pool rewards based on recent eligible shares when blocks are found. These are general payout models, not claims about these presets.
5. Tap **Stop** to end the attempt. Look up your public address on the provider's official dashboard if supported. Check a chain explorer or your wallet history for the right network and **TXID** (transaction identifier). Confirm the expected output, confirmation or mining-reward maturity, and a spendable balance in your personal wallet before sending anything. [Solo payout rules][solofaq] · [Live job and share handling][stratum]

## 12. Send from your wallet to Bithumb

This is a documented phone workflow. Actual wallet funding, transfer, deposit, and fiat conversion are **NOT TESTED**. Proceed only after the reward is spendable, account verification is complete, and Bithumb confirms the sending method, coin, and network you plan to use.

| Asset | Bithumb public KRW market / network, 2027-01-01 KST | Address and policy check before sending |
|---|---|---|
| BTC | `KRW-BTC` / Bitcoin | Copy the address assigned by Bithumb for native Bitcoin. Compare its format with the wallet's native send support. |
| BCH | `KRW-BCH` / Bitcoin Cash | Copy the assigned BCH address as displayed. Check native BCH and CashAddr support in the sending wallet. |
| BSV | `KRW-BSV` / Bitcoin SV | Copy the assigned native BSV address. Similar-looking BTC or BCH addresses are for other chains. Kardanpool's P2PKH rule applies to the mining address. |
| XEC | `KRW-XEC` / eCash | Copy the assigned XEC address. Confirm eCash CashAddr support and that amounts use XEC. |
| DOGE | `KRW-DOGE` / Dogecoin | Copy the assigned native DOGE address. An LTC parent reward cannot go to this address. |
| LTC parent | No `KRW-LTC` in the public market response. Fee/network lookup returned HTTP 400. | Treat LTC as outside this Bithumb workflow. Keep it in the LTC wallet. |

The public fee API returned zero for both deposit minimum and deposit fee for the five listed networks on the check date. This is a public snapshot. Your app's current deposit availability, required confirmations, applicable minimum and fees, and assigned address format must be checked before every transfer. Account-specific addresses and approvals are **NOT VERIFIED**. [Public market API][bithmarket] · [Public fee API documentation][bithapi] · [In/out fees and minimums][bithfees] · [Deposit cautions][bithcautions]

1. On your phone, use the official Bithumb app. Complete registration, identity/customer verification, and any required account checks. Ask Bithumb about your personal wallet and network first if eligibility is unclear. [Customer verification][bithkyc]
2. Open **입출금 (Deposit/Withdrawal)**, select the asset, and open the crypto deposit screen. Confirm deposits are available, choose the same **native network** as your wallet, and read the minimum, fees, and confirmations. Generate the deposit address for that coin if needed. Copy it, and include a memo or tag only when the deposit screen requires one. Menus may vary by app version. [Bithumb deposit instructions][bithdeposit]
3. Open your personal wallet, select the same coin and network, and choose **Send**. Paste the address, set a quantity within the spendable balance, and review the network fee and **net amount delivered**. Compare the beginning and end of the address and the network with the Bithumb screen. Do not use a wrapped token, another chain, or an address from an unverified chat.
4. If the route is allowed, a single small first transfer that meets the exchange's minimum and fees can help detect an address or network error. Do not split transfers to avoid screening. After sending, save the **TXID**, wait for the confirmations specified by Bithumb, and check the Bithumb deposit history for credit. Stop and contact support if it is pending review or rejected. Do not resend in an attempt to clear a delay.

Use your own wallet as the ARMine reward address. A direct pool-to-exchange payout would require confirmation from both the pool and Bithumb about that exact deposit route and source of funds. [Deposit cautions][bithcautions] · [Deposit review guide][bithreview]

## 13. Bithumb wallet registration, Travel Rule, and review

Bithumb's checked **withdrawal address registration** guide names MetaMask, Klip, Trust Wallet, imToken, and OKX Wallet as personal wallets. A separate notice names **Trust Wallet** in the personal wallet ownership verification service. **Guarda** was not listed in the checked guide. Registration uses wallet ownership verification where offered. These sources do not confirm Trust Wallet deposits for every coin, nor do they establish automatic eligibility for unlisted wallets. Ask Bithumb about the exact sending wallet, native chain, amount, and account before transferring. [Registration list][bithlist] · [Trust Wallet notice][bithtrust] · [Address book guide][bithaddressbook]

- Bithumb applies Travel Rule and anti-money-laundering checks as required. Its deposit cautions describe restrictions on third-party overseas exchange or personal-wallet deposits at **KRW 1 million or more**. Follow the current policies. Amounts below a threshold can still be reviewed, and withdrawal registration rules describe transfers **out of** Bithumb. [Deposit cautions][bithcautions] · [Deposit policy notice][bithpolicy]
- For a deposit application, Bithumb documents **입출금 → 내역 → 입금신청 대기 → 입금신청** on mobile. Use only the official app or support channel. It may request a transfer record, sender ownership evidence, and wallet address or QR. For a personal wallet without an identity screen its guide describes an address/QR screenshot as alternative evidence. Share only what the official form requires and never submit private keys, recovery words, passwords, or backups. [Deposit review guide][bithreview]
- Review can end in approval, rejection, or a return request. Fees, feasibility, and waiting time depend on the case. A wrong network or address may be unrecoverable. Check the current minimum and coin-specific requirements before sending. [Deposit review and return][bithreview] · [Minimums and fees][bithfees]

## 14. Sell on a KRW market and check bank withdrawal

1. Confirm the deposit is credited and available for trading. Find the coin's **KRW** market in Bithumb.
2. Open **매도 (Sell)**. Review order types and choose only if you intend to sell. A limit order sets the price and may wait or fill partially. A market order executes against available bids and can fill at different prices. Check the quantity, minimum order, price information, and fees before submitting.
3. Check **order history** for fills and your **KRW balance** after fees. An open or partially filled order may still reserve coins.
4. If eligible, the official mobile path is **입출금 → 원화 → 출금하기**. Review the amount, withdrawal limits, fees, and the linked account in your own name, then use Bithumb's required authentication. The checked guide names KB Kookmin Bank for account linking. Account eligibility, changes, and maintenance can affect availability. [Market orders][bithorders] · [Trading fees][bithtradefees] · [Bank linking and KRW withdrawal][bithkrw]

These steps explain the interface. The guide does not select a trade, price, or time for you.

## 15. Hardware safety and security

| Condition | v0.2.0 behavior |
|---|---|
| CPU threads | Starts with a default of 1. The maximum is half the logical cores, rounded down, clamped to 1–4. |
| Android MODERATE thermal status or battery at least 39 °C | Limits work to 1 thread when no stop condition applies |
| Android SEVERE or worse, battery at least 42 °C, charge below 20%, battery saver, or missing/invalid safety reading | Stops work or blocks start |
| Leave foreground or lose focus during an active session | Stops the session. A fresh consent and manual start are needed. |
| Live session reaches 10 minutes | Stops automatically. Automatic background mining is unavailable. |

Controls reduce exposure. Practical thermal safety on a phone remains **NOT TESTED**, and sensor readings can lag local heating. Stop if the device becomes unusually hot or slow. High CPU use can accelerate battery wear and cost more in electricity than the reward is worth. [Safety policy][session] · [Foreground control][activity]

Use official APK and wallet sources. Verify file and signer, reject unexpected security prompts, compare pasted addresses, keep backups offline, and check pool domains on the operator's own pages. Fake APKs and wallets, phishing, clipboard substitution, unofficial pools, and recovery-information theft can cause irreversible loss. Keep TLS checks, Android protections, and ARMine limits active. [Project security policy](../SECURITY.md) · [Google installation help][android]

## 16. Profitability and costs

An app can calculate hashes without the pool accepting a share. Accepted shares can occur without a reward. A reward can occur without covering costs. ARMine v0.2.0 has no physical-device power data and no verified payout data. Its emulator numbers and the external phone results in Chapter 10 do not predict your returns.

```text
Net Profit =
  Mining Revenue
  - Electricity Cost
  - Mining Pool Fee
  - Network Transaction Fee
  - Exchange Trading Fee
  - Hardware Depreciation
```

If a recorded payout already has the pool fee deducted, count that deduction once. A SOLO attempt can run with zero revenue. [Project feasibility analysis](FEASIBILITY.md)

## 17. Troubleshooting and FAQ

| Symptom | Check and safe response |
|---|---|
| APK download fails | Open the official `v0.2.0` release and expand **Assets**. Check storage and network, then download again from that page. |
| APK hash does not match | Stop. Discard the suspect copy, download the APK and checksum again from GitHub, then recalculate the local file hash. |
| Signature or certificate does not match | Stop. Check the release and the fingerprint in Chapter 4. Use official `apksigner` if mobile output is inconclusive. |
| Installation blocked | Verify the APK first. Check Android version, ABI, storage and the install-source permission. Leave Play Protect, Samsung Auto Blocker, and management policies intact. |
| ARM64 or Android version unsupported | Check for `arm64-v8a` and Android 10 or later. A 64-bit CPU can still ship with 32-bit Android. |
| **Device Check** shows `UNKNOWN` | A safety reading may be unavailable. Check charge, sensor availability, and current thermal state. Wait or stop if readings are absent. |
| **Device Check** shows `UNSUPPORTED` | Review the API, ABI, cores, RAM, storage, and native self-test. The app may block execution. |
| **Start** is disabled | Ensure the app is visible and focused, no session is active, and fresh consent is checked. If start is refused, review the status message and safety readings. |
| Address error or **Wrong Base58Check network or address type** | Recopy the mainnet receive address for the correct coin. Check BSV P2PKH and the LTC parent Base58Check requirement. Never rewrite prefixes. |
| CashAddr error | Use a native BCH or XEC receive address as appropriate. Remove payment parameters and check for mixed case, bad characters, or the wrong chain. |
| Network or pool connection fails | Verify internet/captive portal, exact TLS host and port, and provider status. Wait if the service is down. Keep TLS enabled. |
| TLS certificate error | Check device time and the operator's current TLS hostname and port. Stop if trust validation still fails. |
| Hashrate is 0 | Check worker activity and safety status. Live mode waits for authorized work. Try offline **Smoke** to check whether the engine runs independently. |
| **Accepted** is 0 or **Rejected** increases | Check authorization, work arrival, provider difficulty, coin, address, TLS endpoint, and possible stale shares. Stop if errors persist. |
| Session stops automatically | Check for foreground or focus loss, heat, low charge, battery saver, invalid readings, or the 10-minute live limit. Let the phone cool. Use fresh consent only when safe. |
| No reward or missing wallet balance | A share alone does not earn a SOLO payout. Check pool block and payout records, the TXID and network, the wallet's sync, and reward maturity. |
| Bithumb deposit pending or proof required | Verify TXID, confirmations, current minimum and deposit status. Check **입출금 → 내역** and follow the official deposit application. |
| Network or address mismatch after transfer | Stop further sends. Keep TXID and relevant records and contact Bithumb for case-specific options. Recovery is not guaranteed. |

## Official references

Provider, wallet, Android, and exchange sources linked in this guide were checked on **2027-01-01 KST**. Project-code links use the frozen v0.2.0 tag. Recorded external measurements retain their original dates.

[release]: https://github.com/wonoj/armine-android-miner/releases/tag/v0.2.0
[apk]: https://github.com/wonoj/armine-android-miner/releases/download/v0.2.0/armine-v0.2.0-release.apk
[sums]: https://github.com/wonoj/armine-android-miner/releases/download/v0.2.0/SHA256SUMS
[activity]: https://github.com/wonoj/armine-android-miner/blob/v0.2.0/app/src/main/java/dev/armine/MainActivity.kt
[session]: https://github.com/wonoj/armine-android-miner/blob/v0.2.0/app/src/main/java/dev/armine/MiningSession.kt
[coin]: https://github.com/wonoj/armine-android-miner/blob/v0.2.0/app/src/main/java/dev/armine/Coin.kt
[protocol]: https://github.com/wonoj/armine-android-miner/blob/v0.2.0/app/src/main/java/dev/armine/MiningProtocol.kt
[stratum]: https://github.com/wonoj/armine-android-miner/blob/v0.2.0/app/src/main/java/dev/armine/StratumClient.kt
[android]: https://support.google.com/pixelphone/answer/7391672
[samsung]: https://www.samsung.com/us/support/troubleshoot/TSG10001913/
[autoblocker]: https://www.samsung.com/us/support/answer/ANS10003636/
[apksigner]: https://developer.android.com/tools/apksigner
[appmanager]: https://muntashir.dev/AppManager/en/
[appmanagerdownload]: https://f-droid.org/packages/io.github.muntashirakon.AppManager/
[guardaandroid]: https://guarda.com/mobile-wallet/
[guardaassets]: https://guarda.com/coins/sitemap/
[guardadoge]: https://guarda.com/
[guardacreate]: https://guarda.com/support/getting-started/how-to-create-a-multi-coin-wallet/
[guardabackup]: https://guarda.com/support/getting-started/how-to-recover-your-wallet-backup-recovery-phrase-and-private-keys/
[trustdownload]: https://trustwallet.com/download
[trustbtc]: https://trustwallet.com/bitcoin-wallet
[trustbch]: https://trustwallet.com/bitcoin-cash-wallet
[trustdoge]: https://trustwallet.com/dogecoin-wallet
[trustltc]: https://trustwallet.com/litecoin-wallet
[trustseed]: https://trustwallet.com/blog/cryptobasics/what-is-a-seed-phrase-and-why-is-it-important
[trustreceive]: https://trustwallet.com/blog/academy/how-to-safely-store-bitcoin-ethereum-and-other-cryptocurrencies
[trustcore]: https://github.com/trustwallet/wallet-core/blob/master/registry.json
[electrum]: https://electrum.org/
[electrumfaq]: https://electrum.readthedocs.io/en/latest/faq.html
[paytaca]: https://www.paytaca.com/applications/wallet
[rockdownload]: https://www.rockwallet.com/migrate
[rockassets]: https://help.rockwallet.com/what-crypto-assets-can-i-use
[rockrecovery]: https://help.rockwallet.com/app/what-is-a-recovery-phrase
[rockreceive]: https://help.rockwallet.com/app/how-do-i-activate-digital-assets-in-my-rockwallet
[cashtab]: https://cashtab.com/
[cashtabdocs]: https://github.com/Bitcoin-ABC/bitcoin-abc/tree/master/cashtab
[ecash]: https://www.e.cash/wallets
[solobtc]: https://solopool.eu/btc
[soloxec]: https://solopool.eu/xec
[sololtc]: https://solopool.eu/ltc
[solofees]: https://solopool.eu/fees
[solofeechange]: https://solopool.eu/updates/fee-change-2-january-2027
[solofaq]: https://solopool.eu/faq
[powerbch]: https://powerhash.org/bch
[kardan]: https://kardanpool.com/bsv
[primo]: https://github.com/PrimoLab/primo-arm-miner/blob/a099bea0461395fc5439b68a0e4bf234686e2a83/docs/PERFORMANCE.md
[bithmarket]: https://api.bithumb.com/v1/market/all
[bithapi]: https://apidocs.bithumb.com/reference/%EC%9E%85%EC%B6%9C%EA%B8%88-%EC%88%98%EC%88%98%EB%A3%8C-%EC%A1%B0%ED%9A%8C
[bithfees]: https://www.bithumb.com/react/info/fee/inout
[bithcautions]: https://support.bithumb.com/hc/ko/articles/51137992050329
[bithkyc]: https://support.bithumb.com/hc/ko/articles/51037099159321
[bithdeposit]: https://support.bithumb.com/hc/ko/articles/51037063645209
[bithreview]: https://support.bithumb.com/hc/ko/articles/51144362282649
[bithlist]: https://support.bithumb.com/hc/ko/articles/51144300935577
[bithtrust]: https://feed.bithumb.com/notice/1652875
[bithaddressbook]: https://support.bithumb.com/hc/ko/articles/51036418558489
[bithpolicy]: https://feed.bithumb.com/notice/1644262
[bithorders]: https://support.bithumb.com/hc/ko/articles/51131369709081
[bithtradefees]: https://support.bithumb.com/hc/ko/articles/55133079159449
[bithkrw]: https://support.bithumb.com/hc/ko/articles/51037047626649
