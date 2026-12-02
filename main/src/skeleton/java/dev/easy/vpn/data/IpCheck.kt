/*
 * 간편 VPN — 지금 인터넷에 보이는 내 IP 주소 확인.
 * Cloudflare 의 주소 확인 응답(cdn-cgi/trace)을 읽는다. 요청에는 아무 정보도 싣지 않는다.
 * VPN 이 꺼져 있을 때 받은 주소는 "내 IP", 켜져 있을 때 받은 주소는 "VPN IP" 로 기억한다(앱을 닫으면 사라진다).
 */
package dev.easy.vpn.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** 주소와 나라 코드(모르면 빈 문자열) */
data class IpAddress(val ip: String, val country: String) {
    val text: String get() = if (country.isEmpty()) ip else "$ip ($country)"
}

data class IpInfo(
    /** VPN 없이 보이는 주소. 아직 모르면 null. */
    val real: IpAddress? = null,
    /** VPN 으로 바뀐 주소. 연결 중이 아니거나 아직 모르면 null. */
    val vpn: IpAddress? = null,
    val checking: Boolean = false,
    val failed: Boolean = false,
)

object IpCheck {
    private const val TRACE_URL = "https://www.cloudflare.com/cdn-cgi/trace"
    private const val TRIES = 4

    private val _info = MutableStateFlow(IpInfo())
    val info: StateFlow<IpInfo> = _info

    /** VPN 이 끊겼다 — 바뀐 주소는 더 이상 맞지 않는다. */
    fun clearVpn() = _info.update { it.copy(vpn = null) }

    /** 주소를 다시 확인한다. [viaVpn] 이 참이면 VPN 으로 바뀐 주소로, 아니면 내 주소로 기억한다. */
    suspend fun refresh(viaVpn: Boolean) {
        _info.update { it.copy(checking = true, failed = false) }
        var found: IpAddress? = null
        for (i in 1..TRIES) {
            // 연결·해제 직후에는 통로가 바뀌는 중이라 잠깐 기다렸다가 묻는다
            delay(if (i == 1) 800 else 2000)
            found = runCatching { withContext(Dispatchers.IO) { fetch() } }.getOrNull()
            if (found != null) break
        }
        _info.update {
            when {
                found == null -> it.copy(checking = false, failed = true)
                viaVpn -> it.copy(vpn = found, checking = false)
                else -> it.copy(real = found, vpn = null, checking = false)
            }
        }
    }

    private fun fetch(): IpAddress? {
        val conn = URL(TRACE_URL).openConnection() as HttpURLConnection
        conn.connectTimeout = 5_000
        conn.readTimeout = 5_000
        conn.useCaches = false
        // 연결을 재사용하지 않는다 — VPN 이 켜지거나 꺼지면 앞서 쓰던 연결은 죽은 통로에 묶여 있다
        conn.setRequestProperty("Connection", "close")
        conn.setRequestProperty("User-Agent", "EasyVPN/0.1")
        try {
            if (conn.responseCode != 200) return null
            val lines = conn.inputStream.bufferedReader().use { it.readLines() }
            val value = { key: String -> lines.firstOrNull { it.startsWith("$key=") }?.substringAfter('=')?.trim().orEmpty() }
            val ip = value("ip")
            return if (ip.isEmpty()) null else IpAddress(ip, value("loc").takeIf { it.length == 2 && it != "XX" }.orEmpty())
        } finally {
            conn.disconnect()
        }
    }
}
