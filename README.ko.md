# ARMine v0.2.0

> Experimental software. Tested in an Android ARM64 emulator only. Physical smartphone compatibility, sustained hashrate, live mining share acceptance, and actual payouts have not been verified. Cryptocurrency mining may cause excessive heat, battery degradation, and financial loss.

[English](README.md) · [모바일 사용 설명서](docs/USER_GUIDE.ko.md) · [릴리스 노트](RELEASE_NOTES.md) · [테스트 보고서](docs/TEST_REPORT.md) · [공개 체크리스트](docs/RELEASE_CHECKLIST.md)

ARMine은 루팅 없이 실행하는 Android ARM64 CPU 채굴 앱과 오프라인 진단 CLI다. `v0.2.0`은 최종 기능 버전이며 GitHub에 Experimental Pre-release로 공개됐다.

커밋 `6a1af4d3163f2296ea2fd91833fd6029961255f5`에서 빌드한 유지관리자 서명 APK가 Android ARM64 에뮬레이터 시험과 로컬 보안 검사를 통과했다. 대응 소스 압축본은 이 빌드의 소스 스냅샷을 담는다. [릴리스 파일 식별 및 검증](RELEASE_NOTES.md)

## 기기 사양

| 항목 | 최소 목표 | 권장 시험 기기 |
|---|---|---|
| Android | Android 10 / API 29, 64비트 사용자 공간 | Android 12 / API 31 이상 |
| CPU | ARMv8-A `arm64-v8a`, 논리 CPU 4개 | 논리 CPU 8개 및 ARMv8 SHA2 명령어 |
| RAM | 4 GB급, OS 보고 총 3.5 GB 이상(십진 단위) | 6 GB 이상 |
| 여유 저장 공간 | 32 MiB | 64 MiB 이상 |
| 센서 | Android 열 상태, 배터리 온도와 잔량 | 동일 센서 |

APK의 target SDK는 API 36이다. Android 15 / API 35 ARM64 에뮬레이터에서 검증했다. SHA-256d는 실행 시 범용 경로, NEON(Advanced SIMD), 또는 ARM SHA2와 NEON 경로를 선택한다. Scrypt는 ARM64 NEON BlockMix 커널과 범용 참조 경로를 사용한다. **Device Check**는 `COMPATIBLE_UNTESTED`, `UNKNOWN`, `UNSUPPORTED`를 표시할 수 있다. **모든 스마트폰 모델의 실기기 호환성 및 ARMine 해시레이트는 NOT TESTED**다.

## 코인별 구현 및 검증

다섯 프로필 모두 구현됐다. 표의 PASS는 루프백 TLS 모의 풀에서 작업자 인증, 작업 수신, share 제출 메시지와 응답 처리를 검증했다는 뜻이다. [테스트 증거](docs/TEST_REPORT.md)

| 코인 | 엔진 | 공개 메인넷 지갑 형식 | 모의 풀 | 실제 수락 share | 실제 지급 |
|---|---|---|---|---|---|
| BTC | SHA-256d | Base58Check / 메인넷 SegWit | PASS | NOT TESTED | NOT TESTED |
| BCH | SHA-256d | BCH CashAddr | PASS | NOT TESTED | NOT TESTED |
| BSV | SHA-256d | BSV Base58Check | PASS | NOT TESTED | NOT TESTED |
| XEC | SHA-256d | eCash CashAddr | PASS | NOT TESTED | NOT TESTED |
| DOGE | Scrypt 1024,1,1 | DOGE + LTC Base58Check | PASS | NOT TESTED | NOT TESTED |

DOGE는 Litecoin 부모 작업의 Scrypt 증명을 Dogecoin AuxPoW에 사용한다. DOGE 보조 작업의 실제 적립은 NOT TESTED다.

### 국내 거래소 상장

**2026-12-09 14:22 KST**에 업비트와 빗썸의 공식 마켓 API로 원화 마켓을 확인했다. 입금 네트워크와 계정별 이용 조건은 미검증이다. [거래소 조회 스냅샷](docs/research/korean-krw-final-2026-12-09.json)

| 코인 | 업비트 | 빗썸 |
|---|---|---|
| BTC | `KRW-BTC` | `KRW-BTC` |
| BCH | `KRW-BCH` | `KRW-BCH` |
| BSV | `KRW-BSV` | `KRW-BSV` |
| XEC | `KRW-XEC` | `KRW-XEC` |
| DOGE | `KRW-DOGE` | `KRW-DOGE` |

## APK 설치 및 실행

[ARMine v0.2.0 Experimental Pre-release](https://github.com/wonoj/armine-android-miner/releases/tag/v0.2.0)의 **Assets**에서 `armine-v0.2.0-release.apk`와 `SHA256SUMS`를 내려받는다. 체크섬과 서명자를 검증한 뒤 Android에서 APK를 연다. ADB로 설치할 경우 `emulator-5554`를 사용 권한이 있는 ARM64 에뮬레이터의 일련번호로 바꾼다. [서명 및 체크섬](docs/RELEASE_CHECKLIST.md)

```sh
awk '$2 == "armine-v0.2.0-release.apk"' SHA256SUMS | shasum -a 256 -c -
apksigner verify --min-sdk-version 29 --print-certs armine-v0.2.0-release.apk
```

체크섬이 통과하고 인증서 지문이 아래 값과 일치하면 설치하고 실행한다.

```sh
adb -s emulator-5554 install -r armine-v0.2.0-release.apk
adb -s emulator-5554 shell am start -n dev.armine/.MainActivity
```

**Device Check**에서 기기 상태를 읽고 **Settings**에서 코인을 선택한다. 동의 후 **Benchmark → Smoke**를 실행한다. 오프라인 벤치마크의 지갑 입력란은 비워도 된다. **Stop**은 실행을 종료하고 **Export JSON**은 Android 파일 선택기를 통해 보고서를 저장한다.

### 채굴 풀 설정

**Settings**에서 코인, 직접 접속할 TLS 주소, 본인 소유 공개 지갑 및 스레드 수를 설정하고 **Save**를 누른다. 동의한 후 **Start**를 누르면 연결한다. 아래는 기본값이며 풀 운영사의 지원 조건과 수수료는 바뀔 수 있다. [풀 프로토콜 및 과거 응답 기록](docs/FEASIBILITY.md)

| 코인 | 기본 TLS 주소 |
|---|---|
| BTC | `stratum+ssl://btc.solopool.eu:3338` |
| BCH | `stratum+ssl://eu.powerhash.org:13337` |
| BSV | `stratum+ssl://pool.kardanpool.com:5334` |
| XEC | `stratum+ssl://xec.solopool.eu:3340` |
| DOGE | `stratum+ssl://ltc.solopool.eu:3348` |

BSV 기본 풀 운영사는 P2PKH 주소를 안내한다. DOGE는 고정 Litecoin 부모 TLS 풀과 별도의 DOGE 및 LTC 지갑 주소를 사용한다. ARMine은 LTC 작업자 이름과 풀 옵션 `doge=ADDRESS,d=1`을 보낸다. 보상은 본인 소유 지갑을 사용한다.

### 오프라인 Android ARM64 CLI

CLI는 제한된 자체시험과 단일 헤더 해시를 실행한다. `sha256d` 또는 `scrypt`를 지정하고 80바이트 헤더를 16진수 160자로 입력한다. 출력은 해시 바이트를 순서대로 표시한다.

```sh
adb -s emulator-5554 push armine-v0.2.0-cli-android-arm64 /data/local/tmp/armine-cli
adb -s emulator-5554 shell chmod 755 /data/local/tmp/armine-cli
adb -s emulator-5554 shell /data/local/tmp/armine-cli --self-test
header=$(python3 -c 'print("00"*80)')
adb -s emulator-5554 shell /data/local/tmp/armine-cli --hash scrypt "$header"
```

## 벤치마크

2026-12-30 KST에 유지관리자 서명 APK로 15초 오프라인 Smoke를 실행했다. Apple M4 Pro 호스트의 Android 15 / API 35 ARM64 에뮬레이터에 가상 CPU 4개와 메모리 4096 MiB를 사용했다. 평균은 BCH **24.922 MH/s**, DOGE **7.987 kH/s**였다. [서명 APK 시험 결과](docs/security/SECURITY_TEST_REPORT.md)

2026-12-09 KST에 Apple M4 Pro 호스트의 Android 15 / API 35 ARM64 에뮬레이터에서 ARMine의 오프라인 Smoke를 실행했다. 가상 CPU 4개, 설정 메모리 4096 MiB, 활성 스레드 1개, 모의 센서를 사용했다. 실제 스마트폰의 지속 해시레이트와 벽면 전력은 NOT TESTED다. [원본 JSON 및 출처](benchmarks/) · [에뮬레이터 화면](docs/armine-v020-emulator.png)

| 프로필 | 알고리즘 | 평균 | 최고 | 실행 시간 |
|---|---|---:|---:|---:|
| BCH | SHA-256d | 25.535 MH/s | 26.761 MH/s | 15.000 s |
| BSV | SHA-256d | 25.990 MH/s | 26.709 MH/s | 15.000 s |
| DOGE | Scrypt | 7.874 kH/s | 8.137 kH/s | 15.001 s |

### 외부 스마트폰 참고 자료

다음 값은 **Primo ARM Miner v1.1.1의 외부 측정값(EXTERNAL_REFERENCE)**이다. 2026-11-24에 모든 코어를 사용하는 오프라인 벤치마크를 수행했다. 전원을 연결하고 지속 클럭을 제한한 상태에서 워밍업 후 5분씩 세 번 측정한 중앙값이다. 각 모델의 **ARMine 자체 해시레이트는 NOT TESTED**다. [PrimoLab 원본 성능 보고서](https://github.com/PrimoLab/primo-arm-miner/blob/a099bea0461395fc5439b68a0e4bf234686e2a83/docs/PERFORMANCE.md)

| 스마트폰 | SoC | Primo SHA-256d | Primo Scrypt |
|---|---|---:|---:|
| Galaxy S9+ | Exynos 9810 | 87.1 MH/s | 20.7 kH/s |
| Galaxy S9 | Snapdragon 845 | ≈64 MH/s | 15.2 kH/s |
| Galaxy S8 | Exynos 8895 | 78.0 MH/s | 19.2 kH/s |
| Galaxy S10+ | Exynos 9820 | 70.5 MH/s | 17.3 kH/s |
| Galaxy A21s | Exynos 850 | 64.3 MH/s | 13.9 kH/s |

## 발열, 배터리 및 경제성

기본 스레드는 1개이며 논리 CPU의 절반, 최대 4개로 제한한다. 정지 임계점 아래에서 Android MODERATE 또는 배터리 39 °C부터 최대 1개로 낮춘다. Android SEVERE, 배터리 42 °C 이상, 잔량 20% 미만, 절전 모드 또는 센서값 누락·범위 이탈 시 정지한다. 포그라운드나 포커스를 잃어도 멈춘다. 실시간 세션 제한은 10분이며 매번 실행 동의가 필요하다.

센서값보다 국부 발열이 먼저 높아질 수 있다. CPU 부하는 발열, 배터리 열화와 전기 비용을 늘릴 수 있다. 수익은 난이도, 풀 조건과 실제 수락 작업에 좌우된다. ARMine의 실기기 소비전력과 수익은 측정하지 않았다. [타당성 조사](docs/FEASIBILITY.md)

## 소스 빌드 및 테스트

JDK 17, Android SDK 36, Build Tools 36.0.0, NDK 27.3.13750724, CMake 3.22.1을 사용한다. 래퍼는 검증한 Gradle 배포판 9.9.3에 고정했다. `ANDROID_HOME`과 `JAVA_HOME`을 지정하고 `sdkmanager`를 PATH에 추가한다. `hashlib.scrypt`를 제공하는 CPython 3.12가 필요하다. 호스트 JNI 테스트에는 C++ 컴파일러와 CMake가 필요하다. Gradle 검증 메타데이터로 게시자와 대조한 SHA-256을 적용한다.

```sh
sdkmanager 'platforms;android-36' 'build-tools;36.0.0' 'ndk;27.3.13750724' 'cmake;3.22.1'
scripts/test-native.sh
cmake -S app/src/main/cpp -B build/host-native -DCMAKE_BUILD_TYPE=Release
cmake --build build/host-native
./gradlew --dependency-verification strict :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease \
  :app:inventory -ParmineHostLibrary="$PWD/build/host-native"
scripts/build-cli.sh
scripts/verify-apks.sh
python3 scripts/package-local.py
(cd out/v0.2.0 && shasum -a 256 -c SHA256SUMS)
```

[아키텍처](docs/ARCHITECTURE.md) · [보안](SECURITY.md) · [기여 및 실기기 벤치마크 제출](CONTRIBUTING.md)

## 보안 및 개인정보

포그라운드 실행 동의, 가려진 화면의 터치 차단, Stratum 및 JNI 입력 제한, 센서 누락 시 중단, 공개 소스 허용 목록을 적용한다. 실시간 연결은 선택한 TLS 풀로 향하며 풀은 공개 작업자 주소와 접속 정보를 받을 수 있다. DOGE는 공개 보상 주소도 보낸다. 앱은 최신 결과를 전용 저장소에 보관하고 사용자가 요청할 때 Android 파일 선택기로 내보낸다. 보고서에는 기기 모델과 측정값이 포함된다.

유지관리자 인증서 SHA-256 지문은 `efcf8369727ab840342c25d13df170442a69f78b13f47cb81630473086b640c3`이다. 설치 전에 `apksigner`가 표시하는 인증서 지문과 비교한다. 배포 파일 전체를 같은 디렉터리에 두고 `shasum -a 256 -c SHA256SUMS`를 실행하면 전체 파일을 검증할 수 있다. [서명 및 검증](docs/RELEASE_CHECKLIST.md) · [취약점 신고](SECURITY.md)

## 라이선스 및 출처

ARMine은 GPL-3.0-or-later로 배포하며 **Primo ARM Miner by PrimoLab (primolab.dev)**의 커밋 `a099bea0461395fc5439b68a0e4bf234686e2a83` 일부를 사용한다. 원저작권과 GPL §7 고지를 보존했다. 공개 바이너리에는 정확히 대응하는 소스를 함께 제공한다. [라이선스](LICENSE) · [NOTICE](NOTICE) · [서드파티 고지](THIRD_PARTY_NOTICES.md)
