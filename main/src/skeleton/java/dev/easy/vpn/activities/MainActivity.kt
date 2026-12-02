/*
 * 간편 VPN — 화면 전체(홈·서버 선택·설정·분할 터널링·첫 연결 안내).
 * 엔진의 알림이 "<패키지>.activities.MainActivity" 를 열기 때문에 클래스 이름·위치를 바꾸지 않는다.
 * Distributed under the GNU GPL v2 (ics-openvpn 과 같은 라이선스). doc/LICENSE.txt 참고.
 */
package dev.easy.vpn.activities

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.res.painterResource
import de.blinkt.openvpn.R
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextButton
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import de.blinkt.openvpn.BuildConfig
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.easy.vpn.data.IpCheck
import dev.easy.vpn.data.IpInfo
import dev.easy.vpn.data.Lang.t
import dev.easy.vpn.data.Prefs
import dev.easy.vpn.data.Server
import dev.easy.vpn.data.ServerRepository
import dev.easy.vpn.vpn.Phase
import dev.easy.vpn.vpn.VpnController
import dev.easy.vpn.vpn.VpnState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val Ground = Color(0xFF0F1722)
private val Surface = Color(0xFF18222F)
private val Chip = Color(0xFF233041)
private val Line = Color(0xFF2A3646)
private val Ink = Color(0xFFEEF2F6)
private val Muted = Color(0xFFA9B4C0)
private val Mint = Color(0xFF4FD1A1)
private val MintDeep = Color(0xFF15322D)
private val Amber = Color(0xFFF2B84B)

private enum class Screen { HOME, SERVERS, SETTINGS, SPLIT, NOTICE }

class MainActivity : ComponentActivity() {
    // 시스템 설정에서 돌아왔을 때 권한 상태를 다시 읽게 한다.
    private val resumed = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        VpnController.init(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Mint, background = Ground, surface = Surface, onSurface = Ink)) {
                App(resumed.intValue)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumed.intValue++
    }
}

@Composable
private fun App(resumed: Int) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val repo = remember { ServerRepository(context) }
    val scope = rememberCoroutineScope()
    val vpn by VpnController.state.collectAsState()
    val ipInfo by IpCheck.info.collectAsState()
    // 지금 보이는 IP 주소 — 연결 상태가 바뀔 때와 화면으로 돌아올 때 다시 확인한다
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    LaunchedEffect(vpn.phase, resumes) {
        when (vpn.phase) {
            Phase.CONNECTED -> IpCheck.refresh(viaVpn = true)
            Phase.CONNECTING -> IpCheck.clearVpn()
            Phase.DISCONNECTED, Phase.FAILED -> IpCheck.refresh(viaVpn = false)
        }
    }

    var screen by remember { mutableStateOf(Screen.HOME) }
    var servers by remember { mutableStateOf<List<Server>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var listError by remember { mutableStateOf<String?>(null) }
    var selectedIp by remember { mutableStateOf(prefs.selectedIp) }

    fun refresh(force: Boolean) {
        scope.launch {
            loading = true
            val r = repo.load(force)
            servers = r.servers
            listError = r.error
            loading = false
        }
    }

    fun connectNow() {
        // 서버를 직접 골랐으면 그 서버를 먼저, 안 되거나 도중에 끊기면 같은 나라의 다른 서버로 넘어간다.
        val picked = servers.firstOrNull { it.ip == selectedIp }
        val order = if (picked == null) servers
        else listOf(picked) + servers.filter { it.countryCode == picked.countryCode && it.ip != picked.ip }
        VpnController.connect(order, prefs.excludedApps)
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { connectNow() }
    fun afterVpnAllowed() {
        val needAsk = Build.VERSION.SDK_INT >= 33 && !prefs.askedNotification &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needAsk) {
            prefs.askedNotification = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            connectNow()
        }
    }

    val vpnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) afterVpnAllowed()
    }

    fun requestConnect() {
        if (!prefs.noticeAccepted) {
            screen = Screen.NOTICE
            return
        }
        // 시스템의 VPN 허용 창. 이미 허용했으면 null 이 온다.
        val ask = VpnService.prepare(context)
        if (ask != null) vpnLauncher.launch(ask) else afterVpnAllowed()
    }

    LaunchedEffect(Unit) {
        loading = true
        val r = repo.load(false)
        servers = r.servers
        listError = r.error
        loading = false
        if (prefs.autoConnect && prefs.noticeAccepted && VpnController.state.value.phase == Phase.DISCONNECTED &&
            VpnService.prepare(context) == null
        ) {
            connectNow()
        }
    }

    BackHandler(enabled = screen != Screen.HOME) {
        screen = if (screen == Screen.SPLIT) Screen.SETTINGS else Screen.HOME
    }

    Box(
        Modifier.fillMaxSize().background(Ground).windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (screen) {
            Screen.HOME -> HomeScreen(
                vpn = vpn, ip = ipInfo, loading = loading, listError = listError, hasServers = servers.isNotEmpty(),
                selected = servers.firstOrNull { it.ip == selectedIp },
                onToggle = { if (vpn.phase == Phase.CONNECTED || vpn.phase == Phase.CONNECTING) VpnController.disconnect() else requestConnect() },
                onServers = { screen = Screen.SERVERS },
                onSettings = { screen = Screen.SETTINGS },
            )

            Screen.SERVERS -> ServersScreen(
                servers = servers, loading = loading, listError = listError, selectedIp = selectedIp, prefs = prefs,
                onPick = { ip ->
                    selectedIp = ip
                    prefs.selectedIp = ip
                    screen = Screen.HOME
                },
                onRefresh = { refresh(true) },
                onBack = { screen = Screen.HOME },
            )

            Screen.SETTINGS -> SettingsScreen(prefs, resumed, onSplit = { screen = Screen.SPLIT }, onBack = { screen = Screen.HOME })
            Screen.SPLIT -> SplitScreen(prefs, onBack = { screen = Screen.SETTINGS })
            Screen.NOTICE -> NoticeScreen(
                onContinue = {
                    prefs.noticeAccepted = true
                    screen = Screen.HOME
                    requestConnect()
                },
                onBack = { screen = Screen.HOME },
            )
        }
    }
}

// ---------- 홈 ----------

@Composable
private fun HomeScreen(
    vpn: VpnState, ip: IpInfo, loading: Boolean, listError: String?, hasServers: Boolean, selected: Server?,
    onToggle: () -> Unit, onServers: () -> Unit, onSettings: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t("간편 VPN"), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, contentDescription = t("설정"), tint = Muted) }
        }

        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            val connected = vpn.phase == Phase.CONNECTED
            val connecting = vpn.phase == Phase.CONNECTING
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    when (vpn.phase) {
                        Phase.CONNECTED -> t("보호 중")
                        Phase.CONNECTING -> t("연결하는 중…")
                        Phase.FAILED -> t("연결 안 됨")
                        // 연결하지 않았을 때는 지금 보이는 내 IP 주소를 크게 보여 준다
                        Phase.DISCONNECTED -> ip.real?.text ?: if (ip.failed) t("확인하지 못했습니다") else t("확인 중…")
                    },
                    color = if (connected) Mint else if (connecting) Amber else Ink,
                    // IPv6 주소는 길어서 작게 쓴다
                    fontSize = if (vpn.phase == Phase.DISCONNECTED && (ip.real?.ip?.length ?: 0) > 20) 16.sp else 26.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Text(
                    when (vpn.phase) {
                        Phase.CONNECTED -> elapsedText(vpn.connectedAt)
                        Phase.CONNECTING ->
                            if (vpn.message.isNotEmpty()) t(vpn.message) + if (vpn.attempts > 1) " · ${vpn.server?.countryName ?: ""} ${vpn.attempt}/${vpn.attempts}" else ""
                            else if (vpn.attempts > 1) t("%s 서버 시도 %d/%d").format(vpn.server?.countryName ?: "", vpn.attempt, vpn.attempts)
                            else t("%s 서버에 연결합니다").format(vpn.server?.countryName ?: "")
                        Phase.FAILED -> vpn.message.split("|").let { p -> if (p.size == 2) "${t(p[0])} (${t(p[1])})" else t(vpn.message) }
                        Phase.DISCONNECTED -> t("내 IP 주소")
                    },
                    color = if (vpn.phase == Phase.FAILED) Amber else Muted, fontSize = 14.sp,
                )
                // 연결된 동안 : 원래 내 주소와 VPN 으로 바뀐 주소를 나란히
                if (connected) {
                    val changed = ip.vpn?.text ?: if (ip.failed) t("확인하지 못했습니다") else t("확인 중…")
                    Column(
                        Modifier.padding(top = 6.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        ip.real?.let { Text("${t("내 IP 주소")}  ${it.text}", color = Muted, fontSize = 13.sp) }
                        Text("${t("VPN IP 주소")}  $changed", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                } else if (vpn.phase == Phase.FAILED && ip.real != null) {
                    Text("${t("내 IP 주소")}  ${ip.real.text}", color = Muted, fontSize = 13.sp)
                }
            }

            val ring = if (connected) Mint else if (connecting) Amber else Color(0xFF3A4757)
            Box(
                Modifier.size(196.dp).clip(CircleShape).background(if (connected) MintDeep else Surface)
                    .border(2.dp, ring, CircleShape)
                    .clickable(enabled = hasServers || connected || connecting, role = Role.Button, onClickLabel = if (connected) t("VPN 연결 해제") else t("VPN 연결"), onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PowerIcon(if (connected) Mint else Ink)
                    Text(
                        when {
                            connected -> t("눌러서 해제")
                            connecting -> t("눌러서 취소")
                            else -> t("눌러서 연결")
                        },
                        color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                    )
                }
            }

            if (connected) {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SpeedBox(t("다운로드"), vpn.downBps, Modifier.weight(1f))
                    SpeedBox(t("업로드"), vpn.upBps, Modifier.weight(1f))
                }
            } else if (!hasServers) {
                Text(
                    if (loading) t("서버 목록을 받는 중…") else t("서버 목록을 받지 못했습니다") + (listError?.let { " (${t(it)})" } ?: ""),
                    color = if (loading) Muted else Amber, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        }

        // 현재(또는 고른) 서버 카드 — 누르면 서버 선택으로 간다
        val shown = if (vpn.phase == Phase.CONNECTED || vpn.phase == Phase.CONNECTING) vpn.server else selected
        Row(
            Modifier.padding(16.dp).fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(18.dp)).background(Surface)
                .clickable(onClick = onServers).padding(start = 16.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CountryChip(shown?.countryCode ?: "A")
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(shown?.countryName ?: t("자동 선택"), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(
                    shown?.let { "${it.ip} · ${it.endpoint}" } ?: t("점수가 가장 높은 서버부터 시도"),
                    color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted)
        }
    }
}

@Composable
private fun elapsedText(connectedAt: Long): String {
    val seconds by produceState(0L, connectedAt) {
        while (true) {
            value = (SystemClock.elapsedRealtime() - connectedAt) / 1000
            delay(1000)
        }
    }
    return String.format(Locale.US, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}

@Composable
private fun SpeedBox(label: String, bps: Long, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Surface).padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(
            if (bps >= 1_000_000) String.format(Locale.US, "%.1f Mbps", bps / 1_000_000.0) else String.format(Locale.US, "%d kbps", bps / 1000),
            color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun PowerIcon(color: Color) {
    Canvas(Modifier.size(52.dp)) {
        val w = size.minDimension
        val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        drawArc(color, startAngle = -60f, sweepAngle = 300f, useCenter = false, topLeft = Offset(w * 0.16f, w * 0.2f), size = Size(w * 0.68f, w * 0.68f), style = stroke)
        drawLine(color, Offset(w / 2, w * 0.1f), Offset(w / 2, w * 0.46f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
    }
}

@Composable
private fun CountryChip(code: String, active: Boolean = false) {
    // 국기(시스템 그림 글자) 아래에 나라 약어. 자동 선택("A")은 글자만 보인다.
    val flag = flagOf(code)
    Column(
        Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(if (active) Color(0xFF1F4A41) else Chip),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        if (flag != null) {
            Text(flag, fontSize = 18.sp, lineHeight = 22.sp)
            Text(code, color = if (active) Mint else Ink, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold)
        } else {
            Text(if (code == "A") t("자동") else code, color = if (active) Mint else Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** 두 글자 나라 코드 → 국기 그림 글자(지역 표시 기호 두 개). 두 글자 영문이 아니면 null. */
private fun flagOf(code: String): String? {
    if (code.length != 2 || !code.all { it in 'A'..'Z' }) return null
    return code.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

// ---------- 공통 ----------

@Composable
private fun TopBar(title: String, onBack: () -> Unit, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("뒤로"), tint = Ink) }
        Text(title, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 4.dp))
        action()
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp))
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Surface)) { content() }
}

@Composable
private fun SettingRow(title: String, summary: String? = null, summaryColor: Color = Muted, trailing: @Composable () -> Unit = {}, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (summary != null) Text(summary, color = summaryColor, fontSize = 13.sp, lineHeight = 19.sp)
        }
        trailing()
    }
}

@Composable
private fun RowDivider() = HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Line)

// ---------- 서버 선택 ----------

@Composable
private fun ServersScreen(
    servers: List<Server>, loading: Boolean, listError: String?, selectedIp: String, prefs: Prefs,
    onPick: (String) -> Unit, onRefresh: () -> Unit, onBack: () -> Unit,
) {
    // 정렬 : 끄면 점수순(받은 그대로), 켜면 속도순. 화면에 보이는 순서만 바꾸고 자동 선택은 늘 점수순이다.
    var bySpeed by remember { mutableStateOf(prefs.sortBySpeed) }
    val shown = remember(servers, bySpeed) { if (bySpeed) servers.sortedByDescending { it.speedBps } else servers }
    Column(Modifier.fillMaxSize()) {
        TopBar(t("서버 선택"), onBack) {
            IconButton(onClick = onRefresh, enabled = !loading) { Icon(Icons.Filled.Refresh, contentDescription = t("새로고침"), tint = if (loading) Muted else Ink) }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val auto = selectedIp.isEmpty() || servers.none { it.ip == selectedIp }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 68.dp).clip(RoundedCornerShape(18.dp))
                        .background(if (auto) MintDeep else Surface)
                        .then(if (auto) Modifier.border(2.dp, Mint, RoundedCornerShape(18.dp)) else Modifier)
                        .clickable { onPick("") }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CountryChip("A", active = auto)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(t("자동 선택"), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(t("점수 높은 순으로 시도, 안 되면 다음 서버"), color = Muted, fontSize = 13.sp)
                    }
                    if (auto) Icon(Icons.Filled.Check, contentDescription = t("선택됨"), tint = Mint)
                }
            }
            item {
                SectionLabel(
                    when {
                        loading -> t("서버 목록을 받는 중…")
                        listError != null && servers.isEmpty() -> t("서버 목록을 받지 못했습니다") + " (${t(listError)})"
                        listError != null -> t("새 목록을 받지 못해 보관해 둔 목록을 보여 줍니다 · %d대").format(servers.size)
                        else -> t("공개 서버 %d대 · VPN Gate 제공").format(servers.size)
                    },
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Surface)
                        .clickable { bySpeed = !bySpeed; prefs.sortBySpeed = bySpeed }.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(t("속도순으로 정렬"), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(if (bySpeed) t("지금 : 속도 빠른 순") else t("지금 : 점수 높은 순"), color = Muted, fontSize = 13.sp)
                    }
                    Switch(
                        checked = bySpeed,
                        onCheckedChange = { bySpeed = it; prefs.sortBySpeed = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = Mint, checkedThumbColor = Ground),
                    )
                }
            }
            items(shown, key = { it.ip }) { s ->
                val picked = s.ip == selectedIp
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp)).background(Surface)
                        .then(if (picked) Modifier.border(2.dp, Mint, RoundedCornerShape(16.dp)) else Modifier)
                        .clickable { onPick(s.ip) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CountryChip(s.countryCode, active = picked)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(s.countryName, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            String.format(Locale.US, t("%.0f Mbps · %s · 접속 %d명 · %s"), s.speedMbps, if (s.pingMs >= 0) "${s.pingMs}ms" else t("지연 ?"), s.sessions, s.endpoint),
                            color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (picked) Icon(Icons.Filled.Check, contentDescription = t("선택됨"), tint = Mint)
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

// ---------- 설정 ----------

@Composable
private fun SettingsScreen(prefs: Prefs, resumed: Int, onSplit: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val notificationsOn = remember(resumed) { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    var autoConnect by remember { mutableStateOf(prefs.autoConnect) }
    val excluded = remember(resumed) { prefs.excludedApps.size }
    var showAbout by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val version = BuildConfig.VERSION_NAME.removeSuffix("-o2")

    Column(Modifier.fillMaxSize()) {
        TopBar(t("설정"), onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            SectionLabel(t("보호"))
            Card {
                SettingRow(
                    t("알림 권한"),
                    if (notificationsOn) t("허용됨") else t("꺼져 있어 연결 상태를 볼 수 없습니다"),
                    summaryColor = if (notificationsOn) Muted else Amber,
                    trailing = { if (!notificationsOn) Text(t("설정 열기"), color = Mint, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                    onClick = if (notificationsOn) null else {
                        {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                            )
                        }
                    },
                )
                RowDivider()
                SettingRow(
                    t("킬 스위치 (연결이 끊기면 인터넷 차단)"),
                    t("시스템 설정에서 간편 VPN 의 \"연결 유지 VPN\"과 \"VPN 없이는 연결 차단\"을 켭니다"),
                    trailing = { Text(t("설정 열기"), color = Mint, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                    onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) } },
                )
                RowDivider()
                SettingRow(
                    t("분할 터널링"),
                    if (excluded == 0) t("VPN 을 거치지 않을 앱 고르기 · 제외한 앱 없음") else t("VPN 을 거치지 않는 앱 %d개 · 다음 연결부터 적용").format(excluded),
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted) },
                    onClick = onSplit,
                )
                RowDivider()
                SettingRow(
                    t("앱을 열면 바로 연결"), t("고른 서버(또는 자동 선택)로 연결합니다"),
                    trailing = {
                        Switch(
                            checked = autoConnect,
                            onCheckedChange = {
                                autoConnect = it
                                prefs.autoConnect = it
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Mint, checkedThumbColor = Ground),
                        )
                    },
                )
            }

            SectionLabel(t("연결"))
            Card {
                SettingRow(t("DNS 서버"), trailing = { Text("${VpnController.DNS1} · ${VpnController.DNS2}", color = Muted, fontSize = 13.sp) })
                RowDivider()
                SettingRow(t("프로토콜"), trailing = { Text("OpenVPN", color = Muted, fontSize = 13.sp) })
            }

            // 서버 제공·오픈소스 안내는 「버전」을 눌렀을 때 뜨는 창에 모았다.
            Spacer(Modifier.height(16.dp))
            Card {
                SettingRow(
                    t("버전"),
                    trailing = {
                        Text(version, color = Muted, fontSize = 13.sp)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted)
                    },
                    onClick = { showAbout = true },
                )
            }
        }
    }

    // 앱 정보 창 : HWP 간편 뷰어·Sense Clock 과 같은 구성(아이콘 → 이름 → 버전(빌드 날짜) → 구분선 → 항목 → 확인).
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = Surface,
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(88.dp).clip(RoundedCornerShape(22.dp)).background(Ground).border(1.dp, Line, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(painterResource(R.drawable.ev_icon_fg), contentDescription = null, modifier = Modifier.requiredSize(132.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(t("간편 VPN"), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("${t("버전")}: $version (${BuildConfig.BUILD_DATE})", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Line)
                    Spacer(Modifier.height(14.dp))
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AboutLine(t("서버 제공"), "VPN Gate")
                        AboutLine(t("프로토콜"), "OpenVPN")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            t("자원봉사자가 운영하는 공개 서버입니다. VPN Gate 는 접속 기록을 3개월 넘게 보관하고, 경찰이나 법원이 요청하면 넘겨줍니다. 속도와 안정성은 서버마다 다릅니다."),
                            color = Muted, fontSize = 13.sp, lineHeight = 19.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(t("오픈소스 고지"), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            t("이 앱은 OpenVPN for Android(ics-openvpn)를 바탕으로 하며 GNU GPL v2 로 소스를 공개합니다."),
                            color = Muted, fontSize = 13.sp, lineHeight = 19.sp,
                        )
                        // GPL v2 3조 : 소스를 받을 수 있는 곳
                        Text(
                            "${t("소스 코드")} : github.com/junhoi-her/easy-vpn",
                            color = Mint, fontSize = 13.sp,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { runCatching { uriHandler.openUri(SOURCE_URL) } }.padding(vertical = 4.dp),
                        )
                        LICENSES.forEach { LicenseRow(it) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text(t("확인"), color = Mint) } },
        )
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.width(88.dp))
        Text(value, color = Ink, fontSize = 13.sp)
    }
}

// ---------- 분할 터널링 ----------

private class AppEntry(val pkg: String, val label: String)

private suspend fun launcherApps(context: Context): List<AppEntry> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    pm.queryIntentActivities(intent, 0)
        .map { AppEntry(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .distinctBy { it.pkg }
        .filter { it.pkg != context.packageName }
        .sortedBy { it.label.lowercase(Locale.ROOT) }
}

@Composable
private fun SplitScreen(prefs: Prefs, onBack: () -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
    var excluded by remember { mutableStateOf(prefs.excludedApps) }
    LaunchedEffect(Unit) { apps = launcherApps(context) }

    Column(Modifier.fillMaxSize()) {
        TopBar(t("분할 터널링"), onBack)
        Text(
            t("체크한 앱은 VPN 을 거치지 않고 원래 인터넷으로 연결됩니다. 바꾼 내용은 다음 연결부터 적용됩니다."),
            color = Muted, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp),
        )
        val list = apps
        if (list == null) {
            Text(t("앱 목록을 읽는 중…"), color = Muted, fontSize = 13.sp, modifier = Modifier.padding(20.dp))
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.pkg }) { app ->
                    val on = app.pkg in excluded
                    val toggle = {
                        excluded = if (on) excluded - app.pkg else excluded + app.pkg
                        prefs.excludedApps = excluded
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Checkbox, onClick = toggle).padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(app.label, color = Ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.pkg, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Checkbox(checked = on, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = Mint, checkmarkColor = Ground, uncheckedColor = Muted))
                    }
                }
            }
        }
    }
}

// ---------- 첫 연결 안내 ----------

@Composable
private fun NoticeScreen(onContinue: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar("", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) {
            Text(t("연결하기 전에\n알아 두세요"), color = Ink, fontSize = 26.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold)
            Text(
                t("다음 화면에서 Android 가 VPN 연결을 허용할지 묻습니다. 허용하면 이 기기의 인터넷 연결이 암호화되어 공개 VPN 서버를 거쳐 나갑니다."),
                color = Color(0xFFC3CCD6), fontSize = 15.sp, lineHeight = 24.sp,
            )
            NoticeLine(t("서버는 VPN Gate 의 자원봉사자들이 운영합니다. 이 앱 개발자가 운영하는 서버가 아닙니다."))
            NoticeLine(t("VPN Gate 는 접속 기록(접속 시각, 내 IP 주소, 접속한 사이트 주소)을 3개월 넘게 보관하고, 경찰이나 법원이 요청하면 넘겨줍니다. 서버를 운영하는 자원봉사자도 통신 기록을 2주 넘게 보관합니다."))
            NoticeLine(t("서버는 수시로 꺼지거나 느려질 수 있어, 안 되면 다른 서버로 자동으로 넘어갑니다."))
            NoticeLine(t("가입이나 로그인 없이 씁니다. 이 앱은 개인 정보를 수집하지 않습니다."))
        }
        Box(
            Modifier.padding(24.dp).fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)).background(Mint).clickable(role = Role.Button, onClick = onContinue),
            contentAlignment = Alignment.Center,
        ) {
            Text(t("확인하고 계속"), color = Color(0xFF06231B), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NoticeLine(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.padding(top = 8.dp).size(8.dp).clip(CircleShape).background(Mint))
        Text(text, color = Ink, fontSize = 15.sp, lineHeight = 23.sp, modifier = Modifier.width(300.dp).weight(1f))
    }
}

// 오픈소스 고지 : 줄을 누르면 앱 안 파일(assets/licenses)에서 라이선스 전문을 읽어 펼친다.
// 파일은 엔진 소스의 원문을 그대로 복사한 것이다 — 엔진을 올리면 다시 복사한다(CLAUDE.md 참고).
private const val SOURCE_URL = "https://github.com/junhoi-her/easy-vpn"

private class LicenseItem(val name: String, val license: String, val files: List<String>)

private val LICENSES = listOf(
    LicenseItem("간편 VPN", "GPL v2", listOf("gpl-2.0.txt")),
    LicenseItem("OpenVPN for Android (ics-openvpn)", "GPL v2", listOf("ics-openvpn.txt", "gpl-2.0.txt")),
    LicenseItem("OpenVPN", "GPL v2", listOf("openvpn.txt", "gpl-2.0.txt")),
    LicenseItem("OpenSSL", "Apache 2.0", listOf("apache-2.0.txt")),
    LicenseItem("LZO", "GPL v2", listOf("gpl-2.0.txt")),
    LicenseItem("LZ4", "BSD 2-Clause", listOf("lz4.txt")),
    LicenseItem("Jetpack Compose · AndroidX · Kotlin", "Apache 2.0", listOf("apache-2.0.txt")),
)

@Composable
private fun LicenseRow(item: LicenseItem) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var body by remember { mutableStateOf("") }
    LaunchedEffect(open) {
        if (open && body.isEmpty()) {
            body = withContext(Dispatchers.IO) {
                item.files.joinToString("\n\n────────\n\n") { f ->
                    runCatching { context.assets.open("licenses/$f").bufferedReader().use { it.readText().trim() } }
                        .getOrElse { "($f ${t("를 읽지 못했습니다")})" }
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { open = !open }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(if (open) "▾" else "▸", color = Muted, fontSize = 13.sp)
            Text("${t(item.name)} — ${item.license}", color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
        }
        if (open) {
            Box(
                Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(8.dp)).background(Ground)
                    .verticalScroll(rememberScrollState()).padding(10.dp),
            ) {
                Text(body, color = Muted, fontSize = 10.sp, lineHeight = 14.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}
