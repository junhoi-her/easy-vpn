/*
 * 간편 VPN — 연결 제어. 실제 터널은 ics-openvpn(OpenVPNService)이 만든다.
 * Distributed under the GNU GPL v2 (ics-openvpn 과 같은 라이선스). doc/LICENSE.txt 참고.
 */
package dev.ganpyeon.vpn.vpn

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.SystemClock
import de.blinkt.openvpn.VpnProfile
import de.blinkt.openvpn.core.ConfigParser
import de.blinkt.openvpn.core.ConnectionStatus
import de.blinkt.openvpn.core.IOpenVPNServiceInternal
import de.blinkt.openvpn.core.OpenVPNService
import de.blinkt.openvpn.core.ProfileManager
import de.blinkt.openvpn.core.VPNLaunchHelper
import de.blinkt.openvpn.core.VpnStatus
import dev.ganpyeon.vpn.data.Server
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.StringReader

enum class Phase { DISCONNECTED, CONNECTING, CONNECTED, FAILED }

data class VpnState(
    val phase: Phase = Phase.DISCONNECTED,
    val server: Server? = null,
    /** 연결된 시각(SystemClock.elapsedRealtime 기준). 연결 전에는 0. */
    val connectedAt: Long = 0,
    val downBps: Long = 0,
    val upBps: Long = 0,
    /** 자동 선택일 때 몇 번째 서버를 시도 중인가(1부터) */
    val attempt: Int = 0,
    val attempts: Int = 0,
    val message: String = "",
)

/**
 * 공개 서버는 수시로 꺼지므로, 한 서버가 제한 시간 안에 붙지 않으면 다음 후보로 넘어간다.
 * 누출 방지 : 모든 IPv4·IPv6 경로를 터널로 보내고 DNS 를 고정한다(아래 buildProfile).
 */
object VpnController : VpnStatus.StateListener, VpnStatus.ByteCountListener {
    private const val CONNECT_TIMEOUT_MS = 20_000L
    private const val MAX_ATTEMPTS = 5
    const val DNS1 = "1.1.1.1"
    const val DNS2 = "9.9.9.9"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(VpnState())
    val state: StateFlow<VpnState> = _state

    /** 사용자가 넘긴 전체 후보(다시 연결할 때 여기서 다음 서버를 고른다) */
    private var pool: List<Server> = emptyList()
    private var candidates: List<Server> = emptyList()
    private var index = 0
    /** 기기의 네트워크가 끊겨 엔진이 기다리는 중인가(이때는 서버 탓이 아니므로 넘기지 않는다) */
    private var waitingNetwork = false
    private var excluded: Set<String> = emptySet()
    private var watchdog: Job? = null
    private var appContext: Context? = null
    /** 사용자가 연결을 요청한 상태인가. 엔진이 보내는 "연결 안 됨" 신호를 실패로 볼지 가른다. */
    private var wanted = false

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        VpnStatus.addStateListener(this)
        VpnStatus.addByteCountListener(this)
    }

    /** @param servers 시도할 순서대로. 서버를 직접 고른 경우 한 대만 넘긴다. */
    fun connect(servers: List<Server>, excludedApps: Set<String>) {
        if (servers.isEmpty()) {
            _state.value = VpnState(Phase.FAILED, message = "연결할 서버가 없습니다")
            return
        }
        pool = servers
        candidates = servers.take(MAX_ATTEMPTS)
        excluded = excludedApps
        index = 0
        wanted = true
        waitingNetwork = false
        startCurrent()
    }

    fun disconnect() {
        wanted = false
        waitingNetwork = false
        watchdog?.cancel()
        _state.value = VpnState(Phase.DISCONNECTED)
        stopEngine()
    }

    /**
     * 연결돼 있다가 끊겼을 때. 쓰던 서버를 먼저 다시 시도하고, 안 되면 다른 서버로 넘어간다.
     * 엔진이 스스로 재접속 중(engineAlive)이면 터널을 유지한 채 기다리고, 엔진이 끝났으면 새로 시작한다.
     * 터널이 유지되는 동안에는 트래픽이 밖으로 새지 않는다.
     */
    private fun beginReconnect(engineAlive: Boolean) {
        val current = _state.value.server
        candidates = (listOfNotNull(current) + pool.filter { it.ip != current?.ip }).take(MAX_ATTEMPTS)
        index = 0
        if (candidates.isEmpty()) {
            wanted = false
            _state.value = VpnState(Phase.FAILED, message = "연결이 끊어졌습니다")
            return
        }
        if (engineAlive) {
            _state.value = VpnState(Phase.CONNECTING, current, attempt = 1, attempts = candidates.size, message = RECONNECTING)
            armWatchdog()
        } else {
            startCurrent(RECONNECTING)
        }
    }

    private fun armWatchdog() {
        watchdog?.cancel()
        watchdog = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            if (_state.value.phase == Phase.CONNECTING && !waitingNetwork) tryNext("응답이 없습니다")
        }
    }

    // 상태 문구는 한글 원문(번역 키)으로 보관하고 화면에서 번역한다.
    private const val RECONNECTING = "다시 연결하는 중"
    private const val WAITING_NETWORK = "네트워크 연결을 기다리는 중"

    private fun startCurrent(message: String = _state.value.message.takeIf { it == RECONNECTING } ?: "") {
        val context = appContext ?: return
        val server = candidates[index]
        _state.value = VpnState(Phase.CONNECTING, server, attempt = index + 1, attempts = candidates.size, message = message)
        try {
            val profile = buildProfile(server, excluded)
            ProfileManager.setTemporaryProfile(context, profile)
            VPNLaunchHelper.startOpenVpn(profile, context, "Easy VPN", true)
        } catch (e: Exception) {
            tryNext("설정을 읽지 못했습니다")
            return
        }
        armWatchdog()
    }

    private fun tryNext(reason: String) {
        watchdog?.cancel()
        if (!wanted) return
        if (index + 1 < candidates.size) {
            index++
            startCurrent()
        } else {
            wanted = false
            stopEngine()
            _state.value = VpnState(Phase.FAILED, candidates.getOrNull(index), message = "연결하지 못했습니다|" + reason)
        }
    }

    private fun buildProfile(server: Server, excludedApps: Set<String>): VpnProfile {
        val parser = ConfigParser()
        parser.parseConfig(StringReader(server.config))
        return parser.convertProfile().apply {
            mName = "${server.countryName} · ${server.host}"
            // 누출 차단 : IPv4·IPv6 전체를 터널로, 쓰지 않는 주소 체계는 막는다.
            mUseDefaultRoute = true
            mUseDefaultRoutev6 = true
            mBlockUnusedAddressFamilies = true
            // DNS 누출 차단 : 통신사 DNS 대신 고정 DNS 를 쓴다.
            mOverrideDNS = true
            mDNS1 = DNS1
            mDNS2 = DNS2
            mSearchDomain = ""
            // 분할 터널링 : 고른 앱만 VPN 밖으로 보낸다.
            mAllowedAppsVpn = HashSet(excludedApps)
            mAllowedAppsVpnAreDisallowed = true
            // 죽은 서버에 매달리지 않게 엔진 자체 재시도는 짧게 둔다(다음 서버로 넘기는 것은 이 클래스가 한다).
            mConnectRetryMax = "2"
            mConnectRetry = "2"
        }
    }

    private fun stopEngine() {
        val context = appContext ?: return
        val intent = Intent(context, OpenVPNService::class.java).setAction(OpenVPNService.START_SERVICE)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                runCatching { IOpenVPNServiceInternal.Stub.asInterface(binder).stopVPN(false) }
                runCatching { context.unbindService(this) }
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        runCatching { context.bindService(intent, connection, Context.BIND_AUTO_CREATE) }
        ProfileManager.setConnectedVpnProfileDisconnected(context)
    }

    // ---- 엔진 상태(다른 프로세스에서 StatusListener 가 넘겨 준다) ----

    override fun updateState(state: String?, logmessage: String?, localizedResId: Int, level: ConnectionStatus?, intent: Intent?) {
        scope.launch {
            when (level) {
                ConnectionStatus.LEVEL_CONNECTED -> {
                    watchdog?.cancel()
                    val now = _state.value
                    if (now.phase != Phase.CONNECTED) {
                        // 앱을 다시 열었을 때 이미 연결돼 있던 경우도 여기로 온다.
                        wanted = true
                        _state.value = now.copy(phase = Phase.CONNECTED, connectedAt = SystemClock.elapsedRealtime(), message = "")
                    }
                }

                ConnectionStatus.LEVEL_AUTH_FAILED -> if (_state.value.phase == Phase.CONNECTING) tryNext("서버가 거부했습니다")

                // 엔진이 서버 응답을 잃고 스스로 재접속에 들어갔다(터널은 유지된다).
                ConnectionStatus.LEVEL_CONNECTING_NO_SERVER_REPLY_YET, ConnectionStatus.LEVEL_CONNECTING_SERVER_REPLIED -> when {
                    !wanted -> Unit
                    _state.value.phase == Phase.CONNECTED -> beginReconnect(engineAlive = true)
                    waitingNetwork -> {
                        // 네트워크가 돌아왔다 — 이제부터 제한 시간을 잰다.
                        waitingNetwork = false
                        _state.update { it.copy(message = RECONNECTING) }
                        armWatchdog()
                    }

                    else -> Unit
                }

                // 기기의 네트워크(Wi-Fi·데이터)가 끊겼다. 서버 탓이 아니므로 다른 서버로 넘기지 않고 기다린다.
                ConnectionStatus.LEVEL_NONETWORK -> if (wanted && _state.value.phase != Phase.DISCONNECTED) {
                    waitingNetwork = true
                    watchdog?.cancel()
                    _state.update { it.copy(phase = Phase.CONNECTING, connectedAt = 0, message = WAITING_NETWORK) }
                }

                ConnectionStatus.LEVEL_NOTCONNECTED -> when (_state.value.phase) {
                    // 시작 직후에도 "연결 안 됨"이 한 번 오므로, 연결 중에는 제한 시간(watchdog)에 맡긴다.
                    // 연결돼 있다가 엔진이 끝난 경우에는 다시 연결을 시도한다.
                    Phase.CONNECTED -> if (wanted) beginReconnect(engineAlive = false)

                    else -> Unit
                }

                else -> Unit
            }
        }
    }

    override fun setConnectedVPN(uuid: String?) = Unit

    override fun updateByteCount(inBytes: Long, outBytes: Long, diffIn: Long, diffOut: Long) {
        // 엔진은 2초마다 누적값과 그 사이 증가분을 준다.
        _state.update {
            if (it.phase == Phase.CONNECTED) it.copy(downBps = diffIn * 8 / 2, upBps = diffOut * 8 / 2) else it
        }
    }
}
