# ARMine v0.2.0 모바일 사용 설명서

[English](USER_GUIDE.md) · [프로젝트 README](../README.ko.md) · [공식 v0.2.0 릴리스][release]

> **실험적 소프트웨어입니다.** ARMine은 Android ARM64 에뮬레이터에서 시험했습니다. 실제 스마트폰 호환성, 지속 성능, 실제 풀의 share 수락, 보상 지급, 빗썸 입금 및 수익성은 **NOT TESTED**입니다. CPU 채굴은 발열, 배터리 열화, 성능 저하 및 금전적 손실을 일으킬 수 있습니다. 오프라인 벤치마크부터 실행하고, 지갑 복구 정보를 비공개로 관리하며 Android 보안 보호 기능을 켜 두세요.

**공식 정보 확인일은 2027-01-01 KST입니다.** 지갑, 풀, Android 및 빗썸 정보는 이 날짜에 확인한 공식 자료와 공개 응답을 기준으로 합니다. 제공자 문서나 TLS 연결 확인만으로 ARMine 실제 연동이 검증되는 것은 아닙니다. 메뉴 이름은 앱 버전, 언어 및 지역에 따라 달라질 수 있습니다.

| 상태 | 의미 |
|---|---|
| DOCUMENTED | v0.2.0 소스 또는 공식 자료에서 확인 |
| EMULATOR_VERIFIED | 프로젝트의 기존 에뮬레이터 시험에서 확인 |
| EXTERNAL_REFERENCE | 외부 프로젝트가 보고한 결과 |
| NOT TESTED | 실제 동작을 시험하지 않음 |
| NOT VERIFIED | 확인할 근거가 충분하지 않음 |
| BLOCKED | 환경이나 권한 제한으로 검증할 수 없음 |
| PASS / FAIL | 이번 문서 변경에서 실행한 검사의 결과 |

## 목차

[1–4. 소개와 설치](#1-armine-소개) · [5–7. 지갑 선택과 설정](#5-개인-지갑-선택) · [8–11. ARMine 설정과 실행](#8-armine-기본-설정) · [12–14. 빗썸 입금과 원화 전환](#12-개인-지갑에서-빗썸으로-전송) · [15–17. 안전·비용·문제 해결](#15-하드웨어-안전-및-보안)

## 1. ARMine 소개

ARMine은 루팅 없이 실행되는 Android ARM64 CPU 채굴 앱입니다. GitHub에서 서명 APK를 내려받아 스마트폰 한 대로 설치, 설정, 실행할 수 있습니다. 실제 채굴을 시도하려면 인터넷과 호환 채굴 풀이 필요합니다. 일반 사용에는 컴퓨터, 별도 서버, Android Studio, ADB나 소스 빌드가 필요 없습니다.

**Experimental Pre-release**는 평가용으로 공개한 실험 버전이라는 뜻입니다. 서명 APK는 Android 15 / API 35 ARM64 에뮬레이터에서 실행했습니다. 이 시험에서 실제 채굴이나 지급은 확인하지 않았습니다. [릴리스 노트][release] · [서명 APK 시험 증거](security/SECURITY_TEST_REPORT.md)

## 2. 스마트폰 단독 사용 흐름

```mermaid
flowchart TD
    A["Android 스마트폰"] --> B["공식 GitHub 릴리스"]
    B --> C["APK와 SHA256SUMS 다운로드"]
    C --> D{"파일 해시와 서명자가 일치하는가?"}
    D -->|불일치 또는 불확실| E["설치 중단"]
    D -->|일치| F["APK 설치 후 Device Check"]
    F --> G["개인 지갑을 만들고 공개 주소 복사"]
    F --> H["오프라인 벤치마크"]
    G --> I["코인과 TLS 풀, 주소, CPU 스레드 설정"]
    I --> H
    H --> J{"호환성과 안전 조건 확인?"}
    J -->|아니요| K["오프라인 유지 또는 중단"]
    J -->|예| L["선택 사항인 Start로 실시간 CPU 채굴 시도"]
    L --> M["채굴 풀"]
    M --> N{"보상 조건 충족 및 지급 완료?"}
    N -->|아니요| O["보낼 자산 없음"]
    N -->|예| P["개인 지갑의 사용 가능 잔액 확인"]
    P --> Q["빗썸 입금 조건을 확인하고 지원 시 전송"]
    Q --> R{"입금 반영 완료?"}
    R -->|심사 필요| S["허용된 증빙 제출 후 심사 대기"]
    S -->|승인| T["원하는 경우 원화 마켓에서 매도"]
    S -->|반려| U["반환 문의 및 재전송 중단"]
    R -->|예| T
    T --> V["원화 잔액 확인 후 조건 충족 시 계좌 출금"]
```

기기 성능만 확인하려면 지갑, 풀, 거래소 계정 없이 **Benchmark**까지만 실행하면 됩니다.

## 3. 스마트폰 지원 환경

| 항목 | 최소 목표 | 권장 시험 환경 |
|---|---|---|
| Android | Android 10 / API 29, 64비트 Android | Android 12 / API 31 이상 |
| ABI와 CPU | `arm64-v8a`(ARMv8-A), 논리 CPU 4개 이상 | 논리 CPU 8개 |
| ARM SHA2 | 선택 사항. 엔진이 사용 가능한 경로를 선택 | ARMv8 SHA2 명령어 |
| 총 RAM | 4 GB급, 코드 기준 OS가 보고한 총 용량 3.5 GB 이상(십진 단위) | 6 GB 이상 |
| 여유 저장공간 | 32 MiB | 64 MiB 이상 |
| 연결 | 파일 다운로드에 인터넷, **Start**에 Android가 검증한 인터넷 연결 | 실시간 실행에는 안정적인 Wi-Fi 등 |
| 센서 | Android 열 상태, 배터리 온도와 잔량 | 동일. 유효한 센서 값 필요 |

**Device Check** 결과는 `COMPATIBLE_UNTESTED`, `UNKNOWN` 또는 `UNSUPPORTED`입니다. `COMPATIBLE_UNTESTED`는 앱 자체 점검을 통과했다는 뜻이며, 실기기 호환성은 **NOT TESTED**입니다. [10장](#10-오프라인-벤치마크)의 Galaxy 측정값은 외부 자료입니다. [실행 조건][session] · [Device Check 구현][activity]

## 4. APK 다운로드, 검증 및 설치

1. 스마트폰에서 `wonoj/armine-android-miner`의 [공식 GitHub 릴리스][release]를 엽니다. **Assets**를 펼쳐 [서명 APK][apk]와 [SHA256SUMS][sums]를 내려받고 둘 다 **다운로드** 폴더에 둡니다.
2. Android 설치 화면을 열기 **전에** 저장한 APK를 검증합니다. APK 파일에서 계산한 SHA-256을 `SHA256SUMS`의 APK 항목과 비교합니다. 릴리스 서명 검증 결과와 **인증서** SHA-256도 아래 값과 비교합니다.
3. 스마트폰에서 쓸 수 있는 방법은 개발자가 문서화한 오픈소스 **App Manager**의 APK 스캐너입니다. 공식 배포처에서 검증 도구를 설치합니다. 파일 관리자에서 저장한 APK의 **연결 프로그램 → App Manager**를 선택하고, 안내에 따라 **App info → Scanner**를 엽니다. APK 파일 SHA-256과 서명 인증서 SHA-256을 서로 다른 값으로 비교합니다. 선택 사항인 온라인 검사 기능은 끈 상태로 둡니다. 이 방법은 **DOCUMENTED**이며 이 APK로 스마트폰 화면과 출력까지 시험한 것은 **NOT TESTED**입니다. 서명 유효성을 확인할 수 없거나, 둘 중 하나를 표시하지 않거나, 값이 다르면 중단하고 아래 선택 절차를 이용합니다. [App Manager 스캐너][appmanager] · [App Manager 공식 배포][appmanagerdownload]
4. 검증 후 **파일 → 다운로드**, Galaxy에서는 **내 파일 → 다운로드**에서 APK를 엽니다. Android가 요청하면 이 APK를 여는 브라우저 또는 파일 관리자에만 **알 수 없는 앱 설치 → 이 출처 허용**을 잠시 켭니다. **설치**를 누른 뒤 **열기**를 선택합니다.
5. Android 설정에서 해당 앱의 **이 출처 허용**을 다시 끕니다. Galaxy에서는 설정에서 **알 수 없는 앱 설치**를 검색합니다. Play Protect, 자동 차단 기능(Auto Blocker), 관리자 정책을 켜 둡니다. 이러한 보호 기능에서 설치를 차단하면 중단합니다. [Google Android 설치 안내][android] · [삼성 설치 안내][samsung] · [삼성 자동 차단 안내][autoblocker]

| v0.2.0 검증 항목 | 기대 SHA-256 |
|---|---|
| 다운로드한 APK 파일 | `93e3fa8b945e8f4d2efa0cfd9be8a99e858727349ae568ae8c40ba4e1d7a7e7f` |
| 유지관리자 서명 인증서 | `efcf8369727ab840342c25d13df170442a69f78b13f47cb81630473086b640c3` |

GitHub에 표시된 해시를 보는 것은 게시된 값을 확인하는 일입니다. 다운로드 검증에는 저장한 파일에서 해시를 계산해야 합니다. Android는 설치 과정에서 APK 서명을 확인합니다. 공식 유지관리자의 인증서 지문은 별도로 비교해야 합니다.

**PC 선택 검증.** 다운로드 디렉터리에서 Android SDK Build Tools의 `apksigner`로 아래 명령을 실행합니다. `shasum`이 없으면 `sha256sum -c -`를 사용합니다. 서명 검증이 성공하고 출력된 인증서 지문도 기대 값과 일치해야 합니다. SDK 도구는 이 선택 검증에만 필요합니다. [Android apksigner][apksigner] · [릴리스 검증](RELEASE_CHECKLIST.md)

```sh
awk '$2 == "armine-v0.2.0-release.apk"' SHA256SUMS | shasum -a 256 -c -
apksigner verify --min-sdk-version 29 --verbose --print-certs armine-v0.2.0-release.apk
```

## 5. 개인 지갑 선택

**비수탁형 개인 지갑**은 자산을 받고 보낼 수 있는 키를 사용자가 직접 관리하는 지갑입니다. 백업도 사용자가 관리합니다.

- **공개 수령 주소**는 풀이 보상을 보낼 곳입니다. ARMine에 입력하는 지갑 정보는 공개 주소입니다.
- **개인키**는 지출을 승인합니다. **복구 문구**는 지갑을 복구하고 자산을 쓸 수 있게 하는 정보입니다.
- **암호화 백업 파일**은 대응하는 비밀번호로 지갑을 복구하는 데 사용합니다. 파일과 비밀번호는 안전한 곳에 따로 보관합니다.
- **거래소 입금 주소**는 거래소가 입금 건을 내 계정에 연결하는 데 쓰는 주소입니다. 개인 지갑의 수령 주소와 용도가 다릅니다.

2027-01-01 KST에 공식 자료로 네이티브 자산을 확인했습니다. **예**는 제공자가 네이티브 자산 지원을 문서화했거나 해당 체인 전용 지갑이라는 뜻입니다. **—**는 전용 체인 밖의 자산이거나 공개 지원 목록에 없는 경우입니다. **?**는 NOT VERIFIED입니다. 주소 열은 지갑의 **Receive** 화면에서 확인할 사항입니다. 여섯 지갑 모두 실제 Android 주소 출력, ARMine 연동, 풀 지급, 빗썸 입금은 **NOT TESTED**입니다.

| 비수탁 지갑 및 공식 Android 배포 | BTC | BCH | BSV | XEC | DOGE | LTC | ARMine 주소 확인 사항 | 빗썸 지갑 목록 |
|---|---|---|---|---|---|---|---|---|
| Guarda · [Android][guardaandroid] · [자산][guardaassets] · [DOGE][guardadoge] | 예 | 예 | 예 | 예 | 예 | 예 | 6종 통합 후보. 7장의 형식, 특히 BSV P2PKH와 LTC Base58Check를 확인합니다. | 확인한 목록에 없음 |
| Trust Wallet · [Android][trustdownload] · [BTC][trustbtc] · [BCH][trustbch] · [DOGE][trustdoge] · [LTC][trustltc] | 예 | 예 | ? | ? | 예 | 예 | 아래 네이티브 형식을 확인합니다. **Receive**에서 `ltc1…`만 제공하면 허용되는 LTC 주소를 발급하는 지갑이 필요합니다. | 지갑 본인 확인·주소 등록 목록에 있음 |
| Electrum · [Android 및 Bitcoin 문서][electrum] | 예 | — | — | — | — | — | Bitcoin 메인넷 수령 주소를 사용합니다. 표준 지갑은 보통 SegWit을 사용합니다. Electrum과 Electrum ABC는 다른 앱입니다. | 확인한 목록에 없음 |
| Paytaca · [Android 및 BCH 문서][paytaca] | — | 예 | — | — | — | — | Bitcoin Cash CashAddr를 사용합니다. CashToken과 구분해 BCH를 선택합니다. | 확인한 목록에 없음 |
| RockWallet · [현재 Android 앱][rockdownload] · [네이티브 자산][rockassets] | 예 | 예 | 예 | — | 예 | 예 | 설치한 버전과 지역을 확인합니다. BSV 기본 풀에는 네이티브 BSV P2PKH를 사용합니다. LTC는 7장의 형식을 확인합니다. | 확인한 목록에 없음 |
| Cashtab · [홈페이지][cashtab] · [공식 Android 목록][ecash] | — | — | — | 예 | — | — | eCash CashAddr를 사용합니다. eToken과 구분해 XEC를 선택합니다. | 확인한 목록에 없음 |

Guarda는 6종을 한곳에서 관리할 후보입니다. Trust Wallet의 공개 Wallet Core 목록에는 네이티브 eCash가 있으나 Android 앱의 **Receive** 화면에서 실제로 이용 가능한지는 **NOT VERIFIED**입니다. 확인한 목록에는 BSV 항목이 없었습니다. Trust Wallet은 필요한 네이티브 코인과 네트워크가 지원되고 빗썸이 해당 경로를 확인한 경우의 후보입니다. 지갑이 목록에 있어도 계정에 따라 심사가 필요할 수 있습니다. [Trust Wallet Core 목록][trustcore] · [빗썸 지갑 등록 목록][bithlist] · [Trust Wallet 추가 공지][bithtrust]

## 6. 개인 지갑 설치, 생성 및 백업

1. 위 표에서 제공자의 Android 배포 경로를 엽니다. 스토어에서 앱 이름과 게시자를 확인합니다. 광고, 미러, 낯선 사람이 보낸 링크를 피합니다.
2. 지갑을 열고 **Create new wallet**과 같은 새 지갑 만들기를 선택합니다. 비수탁형 지갑을 만들고, 앱이 지원하면 PIN, 비밀번호 또는 생체 인증을 설정합니다. 지갑을 만들고 수령 주소를 받는 데 코인을 먼저 구매할 필요는 없습니다.
3. 앱에 표시된 백업 방식을 따릅니다. Guarda는 암호화 파일과 비밀번호를 안내하며 지원하는 지갑은 복구 문구도 쓸 수 있습니다. Trust Wallet의 일반 문구 기반 지갑, Paytaca, Cashtab은 복구 단어를 사용합니다. Electrum은 자체 시드 형식을 사용합니다. RockWallet은 설치한 앱 세대의 복구 방식을 따릅니다. 복구 정보는 휴대전화와 분리해 오프라인에 보관하고 스크린샷, 메신저 및 암호화되지 않은 클라우드 메모에 남기지 않습니다. [Guarda 생성][guardacreate] · [Guarda 백업][guardabackup] · [Trust Wallet 복구 문구][trustseed] · [Electrum 복구][electrumfaq] · [Paytaca 백업][paytaca] · [Cashtab 문서][cashtabdocs] · [RockWallet 복구][rockrecovery]
4. 필요한 **네이티브** 코인을 활성화하거나 추가합니다. 해당 코인의 **Receive(받기)**에서 금액, URL 질의문, 작업자 접미사가 없는 공개 주소를 복사합니다. DOGE를 선택할 계획이라면 Dogecoin과 Litecoin 받기 주소를 따로 복사합니다. 화면 명칭은 앱마다 달라질 수 있습니다. [Trust Wallet 수령][trustreceive] · [RockWallet 수령][rockreceive] · [Cashtab Android][ecash]
5. 해당 ARMine 입력란에 공개 주소를 붙여넣고 원래 지갑 화면과 대조합니다. 개인키, 복구 단어, 지갑 비밀번호, 백업 파일은 ARMine이나 풀 설정, 웹 양식, 거래소 상담 채팅에 입력하지 않습니다.

## 7. 코인별 주소 형식

| 코인 | ARMine v0.2.0 허용 형식 |
|---|---|
| BTC | Bitcoin 메인넷 Base58Check 버전 **0**(P2PKH) 또는 **5**(P2SH), 또는 `bc1…`로 시작하는 유효한 메인넷 SegWit |
| BCH | `bitcoincash:` 접두사 또는 유효한 접두사 없는 형식의 Bitcoin Cash CashAddr. 코드는 20바이트 P2PKH/P2SH 페이로드를 허용합니다. |
| BSV | BSV 메인넷 Base58Check 버전 **0** 또는 **5**. 기본 Kardanpool 엔드포인트는 추가로 **P2PKH**(버전 **0**, 보통 `1…`)를 요구합니다. |
| XEC | `ecash:` 접두사 또는 유효한 접두사 없는 형식의 eCash CashAddr. 코드는 20바이트 P2PKH/P2SH 페이로드를 허용합니다. |
| DOGE | Dogecoin 메인넷 Base58Check 버전 **30**(P2PKH) 또는 **22**(P2SH) |
| LTC 부모 | Litecoin 메인넷 Base58Check 버전 **48**(P2PKH, 보통 `L…`) 또는 **50**(P2SH, 보통 `M…`). ARMine은 이 입력란에서 `ltc1…`이나 MWEB 주소를 받지 않습니다. |

접두사만으로 체크섬, 코인 또는 지갑 소유 여부를 확인할 수 없습니다. BTC와 BSV처럼 비슷한 인코딩을 쓰는 경우에도 각각의 메인넷에서 주소를 생성합니다. 다른 체인의 주소를 맞춰 쓰려고 접두사를 바꾸지 않습니다. 풀의 허용 형식은 ARMine 검증 규칙보다 좁을 수 있습니다. [코인 주소 검증][coin] · [CashAddr와 풀 검증][protocol]

## 8. ARMine 기본 설정

1. ARMine을 열고 **Device Check**를 누릅니다. API, 네이티브 자체 시험, RAM, 네트워크, 현재 허용 스레드를 확인한 뒤 **Done**을 누릅니다. 점검에 실패하거나 안전 센서 값을 얻을 수 없으면 중단합니다.
2. **Settings**에서 코인을 선택합니다. **TLS pool URL**을 9장과 제공자의 최신 공식 안내에 대조합니다. DOGE 기본 풀은 고정입니다.
3. 실시간 시도 시 코인의 **(public)** 필드에 공개 수령 주소를 넣습니다. DOGE에는 **LTC parent wallet (public Base58Check)**도 표시됩니다. 오프라인 실행에서는 지갑 입력란을 비워도 됩니다.
4. **CPU threads**는 처음에 **1**로 설정하고 **Save**를 누릅니다.
5. 앱이 화면에 보이는 상태에서 **I have permission to use this phone and will monitor its temperature.**(기기 사용 권한이 있고 온도를 확인한다는 동의)를 읽고 선택합니다. 오프라인 평가는 **Benchmark**, 풀에 접속하려면 **Start**를 누릅니다. **Stop**은 두 유형 모두 종료합니다. 벤치마크 보고서가 생성되면 **Export JSON**으로 저장할 수 있습니다. [UI와 설정][activity] · [세션 제어][session]

## 9. 코인별 실제 채굴 시도 설정

각 행에 8장의 절차를 적용합니다. 꺾쇠로 표시한 문자열은 자리표시자입니다. 해당 코인의 본인 공개 메인넷 주소로 바꿉니다. **Start** 전에 링크한 운영사 페이지에서 최신 수수료와 지급 조건을 읽습니다.

| 코인 / 알고리즘 | v0.2.0 기본 TLS 풀 | 입력할 공개 주소 | 제공자가 문서화한 방식과 보상 조건 |
|---|---|---|---|
| Bitcoin (BTC) / SHA-256d | `stratum+ssl://btc.solopool.eu:3338` | `<YOUR_BTC_ADDRESS>` · BTC Base58Check 또는 SegWit | SoloPool **SOLO**. 조건을 충족한 블록을 발견한 채굴자에게 지급합니다. [BTC 및 TLS][solobtc] · [수수료][solofees] |
| Bitcoin Cash (BCH) / SHA-256d | `stratum+ssl://eu.powerhash.org:13337` | `<YOUR_BCH_CASHADDR>` · BCH CashAddr | PowerHash **SOLO**. 조건을 충족한 블록의 보상에서 수수료를 빼고 코인베이스 거래로 지급합니다. 수수료와 최소 기준은 BCH 정책을 확인합니다. [BCH 풀][powerbch] |
| Bitcoin SV (BSV) / SHA-256d | `stratum+ssl://pool.kardanpool.com:5334` | `<YOUR_BSV_P2PKH_ADDRESS>` · BSV 메인넷 P2PKH | Kardanpool은 **SOLO**와 비례 배분 방식을 안내합니다. 이 기본값 세션의 정확한 모드, 수수료, 지급 조건은 **NOT VERIFIED**입니다. 실행 전 BSV 풀에서 확인합니다. [BSV 풀][kardan] |
| eCash (XEC) / SHA-256d | `stratum+ssl://xec.solopool.eu:3340` | `<YOUR_XEC_CASHADDR>` · eCash CashAddr | SoloPool **SOLO**. 조건을 충족한 블록을 발견한 채굴자에게 지급합니다. [XEC 및 TLS][soloxec] · [수수료][solofees] |
| Dogecoin (DOGE) / Scrypt | `stratum+ssl://ltc.solopool.eu:3348` | `<YOUR_DOGE_ADDRESS>`, `<YOUR_LTC_PARENT_ADDRESS>` · 둘 다 Base58Check | SoloPool **SOLO 병합 채굴**. DOGE 적립에는 조건을 충족한 DOGE 보조 블록이 필요합니다. LTC 부모 블록을 발견하면 LTC가 지급될 수 있습니다. [LTC 및 DOGE 풀][sololtc] · [수수료][solofees] |

2027-01-01 KST에 기본값 다섯 개를 소스와 운영사 페이지로 대조했습니다. 문서 작업 환경에서 다섯 엔드포인트의 TLS 1.2 연결과 인증서·호스트명 검증을 확인했고, Stratum 메시지는 보내지 않았습니다. ARMine의 실제 풀 이용 자격, 작업자 인증, share 수락 및 지급은 **NOT TESTED**입니다. 2026-12-07의 과거 점검은 구독 단계까지만 확인했으며, 프로젝트의 최종 루프백 시험에서는 다섯 프로필을 검증했습니다. SoloPool 수수료 변경 예정일인 **2027-01-02** 공지도 함께 확인합니다. [과거 점검](FEASIBILITY.md) · [시험 결과](TEST_REPORT.md) · [SoloPool 수수료 변경][solofeechange]

DOGE는 Litecoin 부모 작업과 Dogecoin 보조 작업 증명(AuxPoW)을 이용하며, Scrypt 설정은 **N=1024, r=1, p=1**입니다. ARMine은 LTC 작업자 주소를 사용하고, 별도 DOGE 주소로 제공자 매개변수를 구성합니다. LTC는 독립 채굴 선택 코인이 아닙니다. 부모 share가 수락되어도 DOGE 적립이 성립했다는 뜻은 아닙니다. 보조 작업 적립과 지급은 **NOT TESTED**입니다. 운영사가 프로토콜이나 TLS 엔드포인트를 바꾸면 실시간 시도를 중단합니다. [설정 코드][protocol] · [병합 채굴 조건][sololtc]

## 10. 오프라인 벤치마크

1. **Settings**에서 코인과 스레드 1개를 설정하고 **Save**를 누릅니다. 지갑 입력란은 비워도 됩니다. 동의를 체크한 뒤 **Benchmark**를 누릅니다.
2. 먼저 **Smoke · 15 seconds**를 선택합니다. 더 오래 관찰하는 **Sustained · 180 seconds**도 있습니다. 발열이나 성능 저하가 생기면 일찍 멈추고 안전 제어를 켜 둡니다.
3. **Current**는 최근 해시레이트, **Average**는 누적 해시 수를 경과 시간으로 나눈 값입니다. **Active threads**는 그 순간 실제 연산 중인 작업자 수, **Duration**은 실행 시간입니다. 최대 해시레이트는 내보낸 보고서의 `peak_hashrate`입니다. **Export JSON**은 보고서가 생성된 이후 Android 파일 선택기를 엽니다. 보고서에는 모델, 시간, 측정값이 있으므로 공유 전에 내용을 확인합니다. [벤치마크 UI와 JSON][activity] · [세션 시간][session]

`H/s`는 초당 해시 수, `kH/s`는 1,000 H/s, `MH/s`는 1,000,000 H/s입니다. 오프라인 모드는 풀에 연결하거나 share를 제출하지 않고 엔진 처리량을 측정합니다. SHA-256d와 Scrypt는 연산 방식이 달라 해시레이트 숫자만으로 수익성을 비교할 수 없습니다.

**ARMine, EMULATOR_VERIFIED.** 2026-12-30 KST에 서명 APK로 BCH **24.922 MH/s**, DOGE **7.987 kH/s**를 기록했습니다. Apple M4 Pro 호스트의 Android 15 / API 35 ARM64 에뮬레이터에서 가상 CPU 4개, RAM 4,096 MiB로 각 Smoke를 15초 실행했습니다. 2026-12-09의 과거 측정은 활성 작업자 1개와 모의 센서를 사용했습니다. BCH, BSV, DOGE 전체 결과와 JSON은 README에 있습니다. [서명 APK 증거](security/SECURITY_TEST_REPORT.md) · [기존 측정값](../README.ko.md#벤치마크)

**Primo ARM Miner v1.1.1, EXTERNAL_REFERENCE.** 외부 프로젝트는 2026-11-24에 전원을 연결하고 지속 클럭을 제한한 채 모든 코어를 사용했습니다. 워밍업 이후 5분씩 세 번 측정한 중앙값입니다. 아래 모든 모델에서 ARMine의 실제 해시레이트는 **NOT TESTED**입니다. [PrimoLab 원본 보고서][primo]

| Galaxy 모델 | SoC | Primo SHA-256d | Primo Scrypt |
|---|---|---:|---:|
| S9+ | Exynos 9810 | 87.1 MH/s | 20.7 kH/s |
| S9 | Snapdragon 845 | ≈64 MH/s | 15.2 kH/s |
| S8 | Exynos 8895 | 78.0 MH/s | 19.2 kH/s |
| S10+ | Exynos 9820 | 70.5 MH/s | 17.3 kH/s |
| A21s | Exynos 850 | 64.3 MH/s | 13.9 kH/s |

## 11. 실제 채굴 시작, 종료 및 보상 확인

1. 오프라인 확인 후 제공자의 TLS 포트, 지원 주소 형식 및 지급 규칙을 확인합니다. 코인과 공개 주소를 저장하고 새로 동의한 뒤 **Start**를 누릅니다.
2. **Connection**에서 **Connecting · TLS**, **Authorizing**, **Waiting for job**, **Receiving work**를 확인합니다. 해시레이트 변화와 **Accepted**, **Rejected** 수를 봅니다. 상태가 오래 멈추거나 **Retrying**이 계속되면 **Stop**을 누르고 17장을 확인합니다.
3. **Accepted**는 풀에서 제출한 작업을 수락했다는 뜻입니다. 블록이 되려면 해당 네트워크의 목표를 충족하고 네트워크에 수락되어야 합니다. **Rejected**는 풀에서 작업 제출을 거절했다는 뜻입니다. SOLO는 자격을 충족한 블록을 발견한 채굴자에게 지급하는 방식입니다. 수수료, 승인 또는 보상 사용 가능 조건은 운영사와 네트워크에 따라 다릅니다. 수락 수가 양수여도 실제 지급이 없을 수 있습니다.
4. **PPS**는 자격을 갖춘 share당 정해진 기준으로 지급합니다. **PPLNS**는 풀에서 블록이 발견됐을 때 최근의 자격 있는 share를 기준으로 배분합니다. 일반적인 풀 방식의 설명이며 위 기본 풀에서 두 방식이 지원된다는 뜻은 아닙니다.
5. **Stop**으로 시도를 끝냅니다. 공식 풀에서 주소 조회를 제공하면 본인 공개 주소로 확인합니다. 해당 네트워크의 블록 탐색기나 지갑 내역에서 **TXID**(거래 식별자), 예상 지급 주소, 필요한 승인 수 또는 보상 사용 가능 상태를 확인합니다. 개인 지갑에 실제로 사용할 수 있는 잔액이 생긴 경우에만 전송합니다. [SOLO 지급 안내][solofaq] · [작업과 share 처리][stratum]

## 12. 개인 지갑에서 빗썸으로 전송

아래는 스마트폰에서 따라갈 수 있는 문서화된 절차입니다. 실제 지갑의 보상 수령, 전송, 빗썸 입금 및 원화 전환은 **NOT TESTED**입니다. 보상이 사용 가능하고 계정 확인이 끝났으며 빗썸이 해당 송신 지갑, 코인 및 네트워크를 지원하는 경우에만 진행합니다.

| 자산 | 2027-01-01 KST 빗썸 공개 원화 마켓 / 네트워크 | 송금 전 주소와 정책 점검 |
|---|---|---|
| BTC | `KRW-BTC` / Bitcoin | 빗썸이 생성한 네이티브 Bitcoin 주소를 복사하고 송신 지갑의 주소 형식 지원을 확인합니다. |
| BCH | `KRW-BCH` / Bitcoin Cash | 생성된 BCH 주소를 화면 그대로 복사합니다. 송신 지갑의 네이티브 BCH와 CashAddr 지원을 확인합니다. |
| BSV | `KRW-BSV` / Bitcoin SV | 네이티브 BSV 입금 주소를 복사합니다. 비슷해 보이는 BTC와 BCH 주소는 다른 체인입니다. Kardanpool의 P2PKH 규칙은 채굴 주소에 적용됩니다. |
| XEC | `KRW-XEC` / eCash | 할당된 XEC 주소를 복사합니다. eCash CashAddr 지원과 수량 단위 XEC를 확인합니다. |
| DOGE | `KRW-DOGE` / Dogecoin | 할당된 네이티브 DOGE 주소를 복사합니다. LTC 부모 보상을 이 주소에 보낼 수 없습니다. |
| LTC 부모 | 공개 마켓에 `KRW-LTC`가 없고 수수료·네트워크 조회는 HTTP 400을 반환했습니다. | 이 빗썸 절차에 LTC를 포함하지 않고 LTC 지갑에 보관합니다. |

확인일의 공개 수수료 API는 위 5개 네트워크의 최소 입금 수량과 입금 수수료를 모두 0으로 반환했습니다. 공개 조회 시점의 값입니다. 송금 전에 앱의 현재 입금 가능 여부, 승인 수, 최소량, 수수료와 할당된 주소 형식을 확인합니다. 계정별 주소와 입금 승인은 **NOT VERIFIED**입니다. [공개 마켓 API][bithmarket] · [공개 수수료 API 문서][bithapi] · [입출금 수수료와 최소량][bithfees] · [입금 유의사항][bithcautions]

1. 스마트폰에서 빗썸 공식 앱을 열고 회원가입, 본인·고객확인 및 필요한 계정 확인을 마칩니다. 적용 여부가 불확실하면 송금 전 정확한 지갑과 네트워크를 빗썸에 문의합니다. [고객확인 안내][bithkyc]
2. **입출금**에서 코인을 고른 뒤 가상자산 입금 화면을 엽니다. 입금 가능 상태를 확인하고 지갑과 같은 **네이티브 네트워크**를 선택합니다. 최소량, 수수료, 승인 수를 읽고 코인별 입금 주소를 생성·복사합니다. 화면에서 요구하는 경우 메모나 태그도 포함합니다. 앱 버전에 따라 메뉴가 다를 수 있습니다. [빗썸 입금 방법][bithdeposit]
3. 개인 지갑에서 동일한 코인과 네트워크를 고르고 **Send(보내기)**를 누릅니다. 입금 주소를 붙여넣고 사용 가능 잔액 안에서 수량을 정한 뒤, 전송 수수료와 **실제 도착 수량**을 검토합니다. 빗썸 화면과 주소 앞뒤, 네트워크를 재확인합니다. 래핑된 토큰, 다른 체인, 출처 불명 채팅에서 받은 주소를 사용하지 않습니다.
4. 지원이 확인된 경로라면 최소 입금량과 수수료를 충족하는 소액 1건으로 첫 전송을 확인할 수 있습니다. 심사를 피하려고 분할 송금하지 않습니다. 전송 후 **TXID**를 보관하고 빗썸이 안내한 승인 수만큼 기다린 뒤 입출금 내역에서 입금 완료를 확인합니다. 심사 대기 또는 반려 상태이면 재송금하지 말고 고객센터에 문의합니다.

ARMine에는 본인 지갑 주소를 넣습니다. 풀에서 거래소로 직접 지급하려면 그 경로와 자금 출처에 대해 풀과 빗썸 양쪽의 지원을 모두 확인해야 합니다. [입금 유의사항][bithcautions] · [입금 반영 안내][bithreview]

## 13. 빗썸 개인 지갑 등록, 트래블룰 및 입금 심사

확인한 빗썸 **출금 주소 등록** 가이드는 개인 지갑으로 MetaMask, Klip, Trust Wallet, imToken, OKX Wallet을 열거합니다. 별도 공지에서는 **Trust Wallet**을 개인지갑 본인확인 서비스 대상으로 추가했습니다. **Guarda**는 확인한 목록에 없습니다. 지원되는 등록에서는 본인 지갑 소유 확인이 필요할 수 있습니다. 이는 Trust Wallet의 모든 코인 입금 또는 목록에 없는 지갑의 자동 입금 가능 여부를 확인한 결과가 아닙니다. 송금 전에 정확한 송신 지갑, 네이티브 네트워크, 수량, 계정 조건을 빗썸에 확인합니다. [주소 등록 안내][bithlist] · [Trust Wallet 공지][bithtrust] · [주소록 안내][bithaddressbook]

- 빗썸은 필요한 트래블룰과 자금세탁방지 심사를 적용합니다. 공식 입금 유의사항은 타인 명의 해외 거래소나 개인 지갑의 **100만원 이상** 입금에 대한 제한을 안내합니다. 최신 정책을 따릅니다. 기준 미만도 심사 대상이 될 수 있으며, 출금 등록 규정은 **빗썸에서 나가는** 전송 기준입니다. [입금 유의사항][bithcautions] · [입금 정책 공지][bithpolicy]
- 빗썸은 모바일에서 **입출금 → 내역 → 입금신청 대기 → 입금신청** 경로를 안내합니다. 공식 앱이나 고객센터 양식만 사용합니다. 송금 내역, 송신자 본인 확인, 지갑 주소나 QR의 증빙을 요청받을 수 있습니다. 본인 식별 화면이 없는 개인 지갑은 주소 또는 QR 화면으로 대체할 수 있다고 안내합니다. 공식 양식의 요구 범위만 제출하고 개인키, 복구 문구, 비밀번호, 백업 파일은 제출하지 않습니다. [입금 반영 안내][bithreview]
- 심사는 승인, 반려 또는 반환 신청으로 이어질 수 있습니다. 수수료, 반환 가능 여부 및 대기 시간은 사례별로 다릅니다. 네트워크나 주소를 잘못 선택하면 복구가 불가능할 수 있습니다. 전송 전에 최신 최소 입금량과 코인별 조건을 확인합니다. [입금 반영 및 반환 안내][bithreview] · [최소량·수수료][bithfees]

## 14. 빗썸 매도 및 원화 전환

1. 입금이 반영되어 거래 가능한지 확인하고, 빗썸에서 해당 코인의 **원화(KRW)** 마켓을 엽니다.
2. **매도** 화면을 열고 원하는 경우 주문 방식을 선택합니다. 지정가는 가격을 정해 기다리거나 일부만 체결될 수 있습니다. 시장가는 매수 호가 순서에 따라 여러 가격에서 체결될 수 있습니다. 제출 전 수량, 최소 주문 기준, 가격 정보 및 거래 수수료를 확인합니다.
3. **주문 내역**에서 체결을 보고 수수료 차감 후 **원화 잔액**을 확인합니다. 미체결 또는 일부 체결 주문에 수량이 남아 있을 수 있습니다.
4. 조건을 갖춘 경우 모바일에서 **입출금 → 원화 → 출금하기**를 엽니다. 금액, 한도, 수수료 및 본인 명의 연결 계좌를 확인하고 빗썸의 인증 절차를 따릅니다. 확인한 공식 문서는 KB국민은행 계좌 연결을 안내합니다. 계정 자격, 정책 변경 및 점검에 따라 이용 가능 여부가 다를 수 있습니다. [시장가 주문][bithorders] · [거래 수수료][bithtradefees] · [계좌 연결 및 원화 출금][bithkrw]

이 문서는 화면 사용법을 설명합니다. 특정 거래, 가격 또는 시점을 선택해 주는 안내는 아닙니다.

## 15. 하드웨어 안전 및 보안

| 조건 | v0.2.0 동작 |
|---|---|
| CPU 스레드 | 기본 1개. 논리 코어 수의 절반을 내림하고 1–4 범위로 제한합니다. |
| Android MODERATE 또는 배터리 39 °C 이상 | 정지 조건에 해당하지 않으면 스레드를 1개로 제한 |
| Android SEVERE 이상, 배터리 42 °C 이상, 잔량 20% 미만, 절전 모드 또는 센서 값 누락·범위 이탈 | 종료 또는 시작 차단 |
| 실행 중 포그라운드 이탈 또는 포커스 상실 | 세션 종료. 새 동의와 수동 시작이 필요합니다. |
| 실시간 세션 10분 도달 | 자동 종료. 자동 백그라운드 채굴은 지원하지 않습니다. |

안전 제어는 위험을 낮추는 장치입니다. 실제 스마트폰의 열 안전성은 **NOT TESTED**이며, 센서 값이 국부 발열보다 늦게 반응할 수 있습니다. 기기가 지나치게 뜨겁거나 느려지면 멈춥니다. 높은 CPU 부하는 배터리 열화를 앞당기고 보상보다 많은 전기 비용을 발생시킬 수 있습니다. [안전 정책][session] · [포그라운드 종료][activity]

APK와 지갑은 공식 경로만 사용합니다. 파일과 서명자를 검증하고, 예상치 않은 보안 창을 거절하며, 붙여넣은 주소를 확인하고, 백업을 오프라인에 보관하고, 운영사 사이트에서 풀 도메인을 대조합니다. 가짜 APK·지갑, 피싱, 클립보드 주소 바꿔치기, 비공식 풀, 복구 정보 탈취는 되돌리기 어려운 손실로 이어질 수 있습니다. TLS 검사와 Android 보호 기능 및 ARMine 제한은 켜 둡니다. [프로젝트 보안 정책](../SECURITY.md) · [Google 설치 안내][android]

## 16. 수익성 및 경제성

앱이 해시를 계산해도 풀이 share를 수락하지 않을 수 있습니다. 수락이 있어도 코인 지급이 없을 수 있고, 지급이 발생해도 비용을 회수하지 못할 수 있습니다. ARMine v0.2.0에는 실기기 전력과 실제 지급을 검증한 데이터가 없습니다. 10장의 에뮬레이터 및 외부 스마트폰 측정값으로 수익을 예측할 수 없습니다.

```text
순수익 =
  채굴 수익
  - 전기 비용
  - 채굴 풀 수수료
  - 네트워크 전송 수수료
  - 거래소 거래 수수료
  - 하드웨어 감가상각비
```

이미 풀 수수료가 빠진 지급액을 기준으로 계산한다면 같은 비용을 한 번만 반영합니다. SOLO는 수익 없이 세션이 끝날 수 있습니다. [프로젝트 타당성 검토](FEASIBILITY.md)

## 17. 문제 해결 및 FAQ

| 증상 | 확인 사항과 안전한 대응 |
|---|---|
| APK 다운로드 실패 | 공식 `v0.2.0` 릴리스의 **Assets**를 엽니다. 저장공간과 인터넷을 확인하고 해당 페이지에서 다시 받습니다. |
| APK 해시 불일치 | 진행을 중단합니다. 의심 파일을 버리고 GitHub에서 APK와 체크섬을 다시 받은 뒤 로컬 파일 해시를 다시 계산합니다. |
| 서명 또는 인증서 불일치 | 중단하고 공식 릴리스와 4장의 지문을 다시 확인합니다. 모바일 결과가 불명확하면 공식 `apksigner`를 이용합니다. |
| APK 설치 차단 | APK를 먼저 검증합니다. Android 버전, ABI, 저장공간, 해당 앱의 설치 출처 권한을 확인합니다. Play Protect, 삼성 자동 차단 및 관리 정책을 유지합니다. |
| ARM64 또는 Android 버전 미지원 | `arm64-v8a` 및 Android 10 이상인지 확인합니다. 64비트 CPU가 있어도 32비트 Android를 쓰는 기기가 있습니다. |
| **Device Check**가 `UNKNOWN` | 안전 값이 없을 수 있습니다. 잔량, 센서 상태, 현재 열 상태를 확인하고, 값을 읽을 수 없으면 기다리거나 중단합니다. |
| **Device Check**가 `UNSUPPORTED` | API, ABI, 코어, RAM, 저장공간 및 네이티브 자체 시험 결과를 확인합니다. 앱이 실행을 차단할 수 있습니다. |
| **Start** 비활성화 | 앱이 화면에 보이고 포커스가 있으며, 진행 중인 세션이 없고, 새 동의가 체크됐는지 확인합니다. 시작이 거절되면 상태 메시지와 안전 값을 봅니다. |
| 주소 오류 또는 **Wrong Base58Check network or address type** | 정확한 코인의 메인넷 받기 주소를 다시 복사합니다. BSV P2PKH와 LTC 부모 Base58Check 조건을 확인합니다. 접두사를 바꾸지 않습니다. |
| CashAddr 오류 | BCH 또는 XEC에 해당하는 네이티브 주소를 사용합니다. 결제 매개변수를 빼고 대소문자 혼용, 잘못된 문자, 다른 체인 주소를 확인합니다. |
| 인터넷 또는 풀 연결 실패 | 인터넷과 로그인 포털, 정확한 TLS 호스트·포트, 제공자 운영 상태를 확인합니다. 운영 중단이면 기다리고 TLS를 유지합니다. |
| TLS 인증서 오류 | 기기 시각과 운영사가 공지한 TLS 호스트명·포트를 확인합니다. 인증서 검증이 계속 실패하면 중단합니다. |
| 해시레이트 0 | 활성 작업자 및 안전 상태를 확인합니다. 실시간 모드는 인증된 작업을 기다립니다. **Smoke**로 오프라인 엔진을 따로 확인합니다. |
| **Accepted** 0 또는 **Rejected** 증가 | 인증, 작업 수신, 풀 난이도, 코인, 주소, TLS 엔드포인트, 오래된 share 가능성을 봅니다. 오류가 이어지면 중단합니다. |
| 자동 정지 | 포그라운드·포커스 이탈, 발열, 저전력, 절전 모드, 잘못된 센서 값 또는 실시간 10분 제한을 확인합니다. 식힌 뒤 안전할 때만 새로 동의합니다. |
| 보상 없음 또는 지갑 잔액 미표시 | share만으로 SOLO 지급이 생기지 않습니다. 풀의 블록·지급 기록, TXID와 네트워크, 지갑 동기화, 보상 사용 가능 상태를 확인합니다. |
| 빗썸 입금 지연 또는 증빙 요청 | TXID, 승인 수, 최신 최소량과 입금 상태를 확인합니다. **입출금 → 내역**에서 공식 입금 신청을 따릅니다. |
| 전송 후 네트워크나 주소 불일치 발견 | 추가 전송을 중단합니다. TXID와 관련 기록을 보관해 빗썸에 처리 가능 여부를 문의합니다. 복구는 보장되지 않습니다. |

## 공식 출처

이 문서의 제공자, 지갑, Android 및 거래소 공식 링크는 **2027-01-01 KST**에 확인했습니다. 프로젝트 코드 링크는 고정된 v0.2.0 태그를 가리킵니다. 기존 외부 측정값은 원래 측정 날짜를 표시합니다.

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
