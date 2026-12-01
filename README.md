간편 VPN (Easy VPN)
=============
[English](#easy-vpn-간편-vpn)

**간편 VPN** 은 [VPN Gate](https://www.vpngate.net/) 학술 프로젝트의 공개 서버(자원봉사자 운영)에 연결하는
Android 앱입니다(`dev.ganpyeon.vpn`). 이 저장소는 그 앱의 전체 소스입니다.

Arne Schwabe 의 [OpenVPN for Android (ics-openvpn)](https://github.com/schwabe/ics-openvpn) 를 고쳐 만들었고,
원본과 같은 GNU GPL v2 로 배포합니다(`doc/LICENSE.txt`).

ics-openvpn 에서 바꾼 곳(2026-12-01 부터):

* `main/src/skeleton/` — 앱 본체(Jetpack Compose 화면, VPN Gate 서버 목록, 연결 제어).
  ics-openvpn 의 `skeleton` 변형을 앱으로 씁니다.
* `build.gradle.kts`, `gradle.properties`, `main/build.gradle.kts` — Compose, 앱 ID 와 버전, ABI 2종,
  SWIG 는 OpenVPN 3 변형에만.
* `main/src/main/cpp/CMakeLists.txt` — OpenVPN 3 없이 빌드하는 `GANPYEON_OVPN2_ONLY` 옵션.

엔진 파일 안에서 고친 곳에는 `간편 VPN:` 주석을 달았습니다.

빌드: `./gradlew :main:assembleSkeletonOvpn2Debug` (JDK 17, NDK 와 CMake 가 있는 Android SDK. `--recurse-submodules` 로 받습니다.)

앱에는 자체 서버, 계정, 광고, 정보 수집이 없습니다. VPN Gate 는 접속 기록을 보관하며,
앱은 처음 연결하기 전에 이 사실을 알립니다.

ics-openvpn 의 원래 README(개발자 안내, FAQ, 빌드 설명)는
<https://github.com/schwabe/ics-openvpn/blob/master/README.md> 에 있습니다.

----

Easy VPN (간편 VPN)
=============
This repository is the complete source code of **Easy VPN (간편 VPN)**, an Android app
(`dev.ganpyeon.vpn`) that connects to the public volunteer servers of the
[VPN Gate](https://www.vpngate.net/) academic project.

It is a modified version of [OpenVPN for Android (ics-openvpn)](https://github.com/schwabe/ics-openvpn)
by Arne Schwabe and is distributed under the same license, the GNU GPL v2 (see `doc/LICENSE.txt`).

What was changed from ics-openvpn (changes started 2026-12-01):

* `main/src/skeleton/` — the app itself (Jetpack Compose UI, VPN Gate server list, connection control).
  The `skeleton` flavor of ics-openvpn is used as the app.
* `build.gradle.kts`, `gradle.properties`, `main/build.gradle.kts` — Compose, application id and version,
  two ABIs, SWIG only for the OpenVPN 3 flavor.
* `main/src/main/cpp/CMakeLists.txt` — `GANPYEON_OVPN2_ONLY` option to build without OpenVPN 3.

Changes inside the engine files are marked with a `간편 VPN:` comment.

Build: `./gradlew :main:assembleSkeletonOvpn2Debug` (JDK 17, Android SDK with NDK and CMake; clone with `--recurse-submodules`).

The app has no server, account, ads or data collection of its own. VPN Gate keeps connection logs;
the app tells the user so before the first connection.

The original README of ics-openvpn (developer notes, FAQ, build details) is at
<https://github.com/schwabe/ics-openvpn/blob/master/README.md>.
