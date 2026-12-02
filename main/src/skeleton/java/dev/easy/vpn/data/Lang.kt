/*
 * 간편 VPN — 한글/영어 문구.
 * 코드에는 한글 원문을 쓰고(t("…")), 기기 언어가 한국어가 아니면 아래 표의 영어로 바꾼다.
 * 표에 없는 문구는 원문 그대로 나온다 — 문구를 추가하면 여기에도 추가한다.
 * Distributed under the GNU GPL v2 (ics-openvpn 과 같은 라이선스). doc/LICENSE.txt 참고.
 */
package dev.easy.vpn.data

import java.util.Locale

object Lang {
    val korean: Boolean get() = Locale.getDefault().language == "ko"

    /** 나라 이름 등 시스템이 만들어 주는 글자에 쓸 언어 */
    val locale: Locale get() = if (korean) Locale.KOREAN else Locale.ENGLISH

    fun t(ko: String): String = if (korean) ko else EN[ko] ?: ko

    private val EN = mapOf(
        "간편 VPN" to "Easy VPN",
        "설정" to "Settings",
        "뒤로" to "Back",
        // 홈
        "보호 중" to "Protected",
        "연결하는 중…" to "Connecting…",
        "연결 안 됨" to "Not connected",
        "내 IP 주소" to "My IP address",
        "VPN IP 주소" to "VPN IP address",
        "확인 중…" to "Checking…",
        "확인하지 못했습니다" to "Could not check",
        "VPN 연결 해제" to "Disconnect VPN",
        "VPN 연결" to "Connect VPN",
        "눌러서 해제" to "Tap to disconnect",
        "눌러서 취소" to "Tap to cancel",
        "눌러서 연결" to "Tap to connect",
        "다운로드" to "Download",
        "업로드" to "Upload",
        "서버 목록을 받는 중…" to "Loading server list…",
        "서버 목록을 받지 못했습니다" to "Couldn't load the server list",
        "서버 목록이 비어 있습니다" to "The server list is empty",
        "자동 선택" to "Auto select",
        "자동" to "Auto",
        "점수가 가장 높은 서버부터 시도" to "Tries the highest-scored server first",
        "%s 서버 시도 %d/%d" to "Trying %s server %d/%d",
        "%s 서버에 연결합니다" to "Connecting to %s",
        // 연결 상태(VpnController 가 한글 원문으로 넘긴다)
        "연결할 서버가 없습니다" to "No server to connect to",
        "연결이 끊어졌습니다" to "Connection lost",
        "연결하지 못했습니다" to "Couldn't connect",
        "응답이 없습니다" to "no response",
        "설정을 읽지 못했습니다" to "invalid server config",
        "서버가 거부했습니다" to "rejected by server",
        "다시 연결하는 중" to "Reconnecting",
        "네트워크 연결을 기다리는 중" to "Waiting for network",
        // 서버 선택
        "서버 선택" to "Servers",
        "새로고침" to "Refresh",
        "선택됨" to "Selected",
        "점수 높은 순으로 시도, 안 되면 다음 서버" to "Highest score first, next server on failure",
        "%.0f Mbps · %s · 접속 %d명 · %s" to "%.0f Mbps · %s · %d users · %s",
        "지연 ?" to "ping ?",
        "새 목록을 받지 못해 보관해 둔 목록을 보여 줍니다 · %d대" to "Couldn't refresh; showing the saved list · %d servers",
        "공개 서버 %d대 · VPN Gate 제공" to "%d public servers · provided by VPN Gate",
        "속도순으로 정렬" to "Sort by speed",
        "지금 : 속도 빠른 순" to "Now: fastest first",
        "지금 : 점수 높은 순" to "Now: highest score first",
        // 설정
        "보호" to "Protection",
        "알림 권한" to "Notifications",
        "허용됨" to "Allowed",
        "꺼져 있어 연결 상태를 볼 수 없습니다" to "Off — connection status can't be shown",
        "설정 열기" to "Open settings",
        "킬 스위치 (연결이 끊기면 인터넷 차단)" to "Kill switch (block internet if the VPN drops)",
        "시스템 설정에서 간편 VPN 의 \"연결 유지 VPN\"과 \"VPN 없이는 연결 차단\"을 켭니다" to
            "In system settings, turn on \"Always-on VPN\" and \"Block connections without VPN\" for Easy VPN",
        "분할 터널링" to "Split tunneling",
        "VPN 을 거치지 않을 앱 고르기 · 제외한 앱 없음" to "Choose apps that bypass the VPN · none excluded",
        "VPN 을 거치지 않는 앱 %d개 · 다음 연결부터 적용" to "%d apps bypass the VPN · applies from the next connection",
        "앱을 열면 바로 연결" to "Connect when the app opens",
        "고른 서버(또는 자동 선택)로 연결합니다" to "Connects to the chosen server (or auto select)",
        "연결" to "Connection",
        "DNS 서버" to "DNS servers",
        "프로토콜" to "Protocol",
        "확인" to "OK",
        "자원봉사자가 운영하는 공개 서버입니다. VPN Gate 는 접속 기록을 3개월 넘게 보관하고, 경찰이나 법원이 요청하면 넘겨줍니다. 속도와 안정성은 서버마다 다릅니다." to
            "Public servers run by volunteers. VPN Gate keeps connection logs for at least three months and hands them over when police or a court asks. Speed and reliability vary by server.",
        "오픈소스 고지" to "Open source notice",
        "소스 코드" to "Source code",
        "를 읽지 못했습니다" to "could not be read",
        "서버 제공" to "Servers by",
        "이 앱은 OpenVPN for Android(ics-openvpn)를 바탕으로 하며 GNU GPL v2 로 소스를 공개합니다." to
            "This app is based on OpenVPN for Android (ics-openvpn) and its source is released under the GNU GPL v2.",
        "버전" to "Version",
        // 분할 터널링
        "체크한 앱은 VPN 을 거치지 않고 원래 인터넷으로 연결됩니다. 바꾼 내용은 다음 연결부터 적용됩니다." to
            "Checked apps bypass the VPN and use your normal connection. Changes apply from the next connection.",
        "앱 목록을 읽는 중…" to "Loading apps…",
        // 첫 연결 안내
        "연결하기 전에\n알아 두세요" to "Before you\nconnect",
        "다음 화면에서 Android 가 VPN 연결을 허용할지 묻습니다. 허용하면 이 기기의 인터넷 연결이 암호화되어 공개 VPN 서버를 거쳐 나갑니다." to
            "Next, Android will ask whether to allow a VPN connection. If you allow it, this device's internet traffic is encrypted and sent through a public VPN server.",
        "서버는 VPN Gate 의 자원봉사자들이 운영합니다. 이 앱 개발자가 운영하는 서버가 아닙니다." to
            "Servers are run by VPN Gate volunteers, not by the developer of this app.",
        "VPN Gate 는 접속 기록(접속 시각, 내 IP 주소, 접속한 사이트 주소)을 3개월 넘게 보관하고, 경찰이나 법원이 요청하면 넘겨줍니다. 서버를 운영하는 자원봉사자도 통신 기록을 2주 넘게 보관합니다." to
            "VPN Gate keeps connection logs (time, your IP address, sites you connect to) for at least three months and hands them over when police or a court asks. The volunteers who run the servers also keep traffic records for at least two weeks.",
        "서버는 수시로 꺼지거나 느려질 수 있어, 안 되면 다른 서버로 자동으로 넘어갑니다." to
            "Servers can go offline or slow down at any time; the app switches to another server automatically.",
        "가입이나 로그인 없이 씁니다. 이 앱은 개인 정보를 수집하지 않습니다." to
            "No sign-up or login. This app collects no personal data.",
        "확인하고 계속" to "Got it, continue",
    )
}
