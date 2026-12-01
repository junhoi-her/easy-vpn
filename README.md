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
