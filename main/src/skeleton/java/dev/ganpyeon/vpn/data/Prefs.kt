/*
 * 간편 VPN — 앱 설정 보관.
 * Distributed under the GNU GPL v2 (ics-openvpn 과 같은 라이선스). doc/LICENSE.txt 참고.
 */
package dev.ganpyeon.vpn.data

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("ganpyeon", Context.MODE_PRIVATE)

    /** 고른 서버의 IP. 비어 있으면 자동 선택. */
    var selectedIp: String
        get() = sp.getString("selected_ip", "") ?: ""
        set(v) = sp.edit().putString("selected_ip", v).apply()

    /** 첫 연결 안내(공개 서버·기록 안내)를 읽었는가 */
    var noticeAccepted: Boolean
        get() = sp.getBoolean("notice_accepted", false)
        set(v) = sp.edit().putBoolean("notice_accepted", v).apply()

    var autoConnect: Boolean
        get() = sp.getBoolean("auto_connect", false)
        set(v) = sp.edit().putBoolean("auto_connect", v).apply()

    /** 서버 목록 정렬 : false 점수순, true 속도순(화면 표시만 — 자동 선택은 늘 점수순) */
    var sortBySpeed: Boolean
        get() = sp.getBoolean("sort_by_speed", false)
        set(v) = sp.edit().putBoolean("sort_by_speed", v).apply()

    /** 알림 권한을 이미 한 번 물었는가(거부하면 다시 묻지 않고 설정 화면에서 안내한다) */
    var askedNotification: Boolean
        get() = sp.getBoolean("asked_notification", false)
        set(v) = sp.edit().putBoolean("asked_notification", v).apply()

    /** 분할 터널링 : VPN 을 거치지 않을 앱의 패키지 이름 */
    var excludedApps: Set<String>
        get() = sp.getStringSet("excluded_apps", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("excluded_apps", v).apply()
}
