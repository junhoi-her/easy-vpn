간편 VPN (Easy VPN) 개인정보처리방침
=====================================

시행일: 2026년 12월 1일 (초안)

간편 VPN(이하 "앱")은 VPN Gate 공개 서버에 연결해 주는 Android 앱입니다.
앱을 만든 사람(이하 "개발자")은 서버를 운영하지 않으며, 이용자의 정보를 수집하지 않습니다.

1. 개발자가 수집하는 정보
-------------------------
없습니다.

- 가입이나 로그인이 없습니다.
- 앱은 개발자에게 어떤 정보도 보내지 않습니다. 개발자가 운영하는 서버가 없습니다.
- 광고, 사용 통계, 오류 보고 도구가 들어 있지 않습니다.

2. 기기 안에만 저장되는 정보
----------------------------
아래 정보는 이용자의 기기 안에만 저장되고 밖으로 보내지 않습니다. 앱을 지우면 함께 지워집니다.

- 앱 설정: 고른 서버, 정렬 방식, 앱을 열면 바로 연결할지 여부, VPN을 거치지 않게 한 앱 목록
- VPN Gate에서 받은 서버 목록 (30분 동안 보관)
- 연결 과정 기록 (문제 확인용, 기기 밖으로 나가지 않음)

분할 터널링 화면은 기기에 설치된 앱의 이름을 읽어 목록으로 보여 줍니다. 이 목록은 화면에 표시하는 데만 쓰고 저장하거나 보내지 않습니다.

3. 앱이 접속하는 곳
-------------------
앱은 아래 네 곳에만 접속합니다. 모두 개발자가 운영하지 않습니다.

- **VPN Gate 서버 목록** (www.vpngate.net): 서버 목록을 받을 때 접속합니다. 이때 VPN Gate 쪽에 이용자의 IP 주소가 보입니다.
- **이용자가 연결한 VPN 서버**: VPN을 켜면 기기의 인터넷 통신이 이 서버를 거쳐 나갑니다.
- **DNS 서버** (Cloudflare 1.1.1.1, Quad9 9.9.9.9): VPN이 켜져 있는 동안 사이트 주소를 찾는 데 씁니다. 이 요청은 VPN 서버를 거쳐 나가므로 DNS 서버에는 이용자의 IP 주소 대신 VPN 서버의 주소가 보입니다.
- **IP 주소 확인** (www.cloudflare.com): 메인 화면에 지금 보이는 IP 주소를 표시하려고, 앱을 열 때와 VPN을 켜고 끌 때 Cloudflare에 주소를 묻습니다. 요청에 다른 정보는 싣지 않으며, Cloudflare 쪽에는 그때의 IP 주소(VPN이 꺼져 있으면 이용자의 주소, 켜져 있으면 VPN 서버의 주소)가 보입니다. 받은 주소는 화면에만 쓰고 저장하지 않습니다.

4. VPN Gate가 보관하는 기록
----------------------------
VPN 서버는 VPN Gate 프로젝트와 자원봉사자들이 운영합니다. VPN Gate가 밝힌 내용은 다음과 같습니다.

- VPN Gate는 접속 기록(접속 시각, 이용자의 IP 주소, 접속한 사이트 주소 등)을 3개월 넘게 보관합니다.
- 서버를 운영하는 자원봉사자도 통신 기록을 2주 넘게 보관합니다.
- 경찰이나 법원 등이 요청하면 이 기록을 넘겨줍니다.

이 기록은 개발자가 볼 수 없고 지울 수도 없습니다. 자세한 내용은 VPN Gate 사이트(https://www.vpngate.net)에서 확인할 수 있습니다.
VPN을 켜도 익명이 되는 것은 아닙니다.

5. 앱이 쓰는 권한
-----------------
- 인터넷, 네트워크 상태 확인: 서버 목록을 받고, VPN에 연결하고, 지금 IP 주소를 확인하는 데 씁니다.
- VPN 연결: 연결할 때 Android가 허용 여부를 묻습니다.
- 알림: 연결 상태를 알림으로 보여 줍니다. 허용하지 않아도 앱은 동작합니다.
- 기기 시작 시 실행: Android 설정에서 "연결 유지 VPN"을 켠 경우 기기를 켤 때 다시 연결하는 데 씁니다.
- 포그라운드 서비스: 앱 화면을 닫아도 VPN 연결을 유지하는 데 씁니다.

위치, 연락처, 사진, 저장소, 마이크, 카메라 권한은 쓰지 않습니다.

6. 어린이
---------
앱은 연령을 묻거나 확인하지 않으며, 누구의 정보도 수집하지 않습니다.

7. 방침의 변경
--------------
내용이 바뀌면 이 문서를 고치고 시행일을 바꿉니다. 바뀐 내역은 저장소의 변경 기록에서 볼 수 있습니다.

8. 문의
-------
https://github.com/junhoi-her/easy-vpn/issues


Easy VPN (간편 VPN) Privacy Policy
==================================

Effective date: December 1, 2026 (draft)

Easy VPN ("the app") is an Android app that connects to the public servers of VPN Gate.
The developer of the app does not run any server and does not collect any information about users.

1. Information collected by the developer
-----------------------------------------
None.

- There is no sign-up or login.
- The app sends nothing to the developer. The developer runs no server.
- The app contains no ads, analytics or crash reporting tools.

2. Information stored only on your device
-----------------------------------------
The following stays on your device and is never sent anywhere. It is removed when you uninstall the app.

- App settings: the chosen server, sort order, whether to connect when the app opens, and the list of apps that bypass the VPN
- The server list received from VPN Gate (kept for 30 minutes)
- A connection log (for troubleshooting; it does not leave the device)

The split tunneling screen reads the names of the apps installed on your device to show them in a list. The list is only displayed; it is not stored or sent.

3. Where the app connects
-------------------------
The app connects to these four places only. None of them is run by the developer.

- **The VPN Gate server list** (www.vpngate.net): contacted to download the server list. VPN Gate sees your IP address when this happens.
- **The VPN server you connect to**: while the VPN is on, your device's internet traffic goes through this server.
- **DNS servers** (Cloudflare 1.1.1.1, Quad9 9.9.9.9): used to look up site addresses while the VPN is on. These requests go through the VPN server, so the DNS servers see the VPN server's address instead of yours.
- **IP address check** (www.cloudflare.com): to show your current IP address on the main screen, the app asks Cloudflare for it when the app opens and when the VPN turns on or off. The request carries no other information. Cloudflare sees the IP address in use at that moment (yours when the VPN is off, the VPN server's when it is on). The address is only shown on screen and is not stored.

4. Logs kept by VPN Gate
------------------------
The VPN servers are run by the VPN Gate project and its volunteers. According to VPN Gate:

- VPN Gate keeps connection logs (time, your IP address, the sites you connect to, and so on) for at least three months.
- The volunteers who run the servers also keep traffic records for at least two weeks.
- These logs are handed over when police, a court or a similar authority asks for them.

The developer cannot see or delete these logs. See the VPN Gate site (https://www.vpngate.net) for details.
Turning the VPN on does not make you anonymous.

5. Permissions used by the app
------------------------------
- Internet and network state: to download the server list, connect to the VPN and check the current IP address.
- VPN connection: Android asks for your permission when you connect.
- Notifications: to show the connection status. The app works without it.
- Run at startup: used to reconnect when the device starts, if you turned on "Always-on VPN" in Android settings.
- Foreground service: to keep the VPN connected after you leave the app.

The app does not use location, contacts, photos, storage, microphone or camera permissions.

6. Children
-----------
The app does not ask for or check anyone's age, and collects no information from anyone.

7. Changes to this policy
-------------------------
When this policy changes, this document is updated with a new effective date. Past versions are in the history of the repository.

8. Contact
----------
https://github.com/junhoi-her/easy-vpn/issues
