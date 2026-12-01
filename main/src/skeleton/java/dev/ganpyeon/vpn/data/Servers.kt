/*
 * 간편 VPN — VPN Gate 공개 서버 목록.
 * Distributed under the GNU GPL v2 (ics-openvpn 과 같은 라이선스). doc/LICENSE.txt 참고.
 */
package dev.ganpyeon.vpn.data

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** VPN Gate 공개 중계 서버 한 대. config 는 서버가 내려 주는 OpenVPN 설정 원문이다. */
data class Server(
    val host: String,
    val ip: String,
    val score: Long,
    val pingMs: Int,
    val speedBps: Long,
    val countryCode: String,
    val sessions: Int,
    val logPolicy: String,
    val operator: String,
    val config: String,
) {
    /** 설정의 proto·remote 줄에서 읽은 접속 방식(예: TCP 443) */
    val endpoint: String by lazy {
        val proto = Regex("(?m)^proto\\s+(\\S+)").find(config)?.groupValues?.get(1)?.uppercase(Locale.ROOT) ?: "?"
        val port = Regex("(?m)^remote\\s+\\S+\\s+(\\d+)").find(config)?.groupValues?.get(1) ?: "?"
        "$proto $port"
    }

    val countryName: String
        get() = Locale("", countryCode).getDisplayCountry(Lang.locale).ifBlank { countryCode }

    val speedMbps: Double get() = speedBps / 1_000_000.0
}

object ServerCsv {
    // 열 : HostName,IP,Score,Ping,Speed,CountryLong,CountryShort,NumVpnSessions,Uptime,TotalUsers,
    //      TotalTraffic,LogType,Operator,Message,OpenVPN_ConfigData_Base64
    fun parse(text: String): List<Server> = text.lineSequence()
        .filter { it.isNotBlank() && !it.startsWith("*") && !it.startsWith("#") }
        .mapNotNull { line ->
            val f = line.trim().split(',')
            if (f.size < 15) return@mapNotNull null
            val config = runCatching { String(Base64.decode(f[14], Base64.DEFAULT)) }.getOrNull()
                ?.replace("\r", "") ?: return@mapNotNull null
            if (!config.contains("remote ")) return@mapNotNull null
            Server(
                host = f[0], ip = f[1],
                score = f[2].toLongOrNull() ?: 0,
                pingMs = f[3].toIntOrNull() ?: -1,
                speedBps = f[4].toLongOrNull() ?: 0,
                countryCode = f[6].uppercase(Locale.ROOT),
                sessions = f[7].toIntOrNull() ?: 0,
                logPolicy = f[11], operator = f[12].replace('_', ','),
                config = config,
            )
        }
        .sortedByDescending { it.score }
        .toList()
}

/**
 * 서버 목록을 HTTPS 로 받아 앱 안에 보관한다. 받지 못하면 보관해 둔 목록을 쓴다
 * (VPN Gate 사이트가 막힌 망에서도 마지막 목록으로 연결을 시도할 수 있다).
 */
class ServerRepository(context: Context) {
    private val cache = File(context.filesDir, "vpngate_servers.csv")

    class Result(val servers: List<Server>, val fetchedAt: Long, val fromCache: Boolean, val error: String?)

    suspend fun load(force: Boolean): Result = withContext(Dispatchers.IO) {
        val fresh = cache.exists() && System.currentTimeMillis() - cache.lastModified() < MAX_AGE_MS
        if (!force && fresh) {
            return@withContext Result(ServerCsv.parse(cache.readText()), cache.lastModified(), true, null)
        }
        try {
            val text = download()
            val servers = ServerCsv.parse(text)
            if (servers.isEmpty()) error("서버 목록이 비어 있습니다")
            cache.writeText(text)
            Result(servers, System.currentTimeMillis(), false, null)
        } catch (e: Exception) {
            val old = if (cache.exists()) ServerCsv.parse(cache.readText()) else emptyList()
            Result(old, if (cache.exists()) cache.lastModified() else 0, true, e.message ?: e.javaClass.simpleName)
        }
    }

    private fun download(): String {
        val conn = URL(LIST_URL).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.setRequestProperty("User-Agent", "GanpyeonVPN/0.1")
        try {
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val LIST_URL = "https://www.vpngate.net/api/iphone/"
        private const val MAX_AGE_MS = 30 * 60 * 1000L
    }
}
