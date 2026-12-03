package com.wi.cybersecurity

import android.os.Bundle
import android.content.Intent
import android.content.ClipData
import androidx.core.content.FileProvider
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

private val Bg = Color(0xFF080D16)
private val Panel = Color(0xFF111B2A)
private val Cyan = Color(0xFF00E5FF)
private val Green = Color(0xFF00E58A)
private val Purple = Color(0xFF8057FF)
private val Amber = Color(0xFFFFB547)
private val Red = Color(0xFFFF5964)
private val Muted = Color(0xFF9AA9BC)

class MainActivity : ComponentActivity() {
    private val vm: WiViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WiApp(vm) }
    }
}

private enum class Tab { DASHBOARD, NETWORK, SECURITY, APPS, SETTINGS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WiApp(vm: WiViewModel) {
    val context = LocalContext.current
    var language by rememberSaveable { mutableStateOf(context.getSharedPreferences("wi", 0).getString("language", "en") ?: "en") }
    var tab by rememberSaveable { mutableStateOf(Tab.DASHBOARD) }
    val busy by vm.busy.collectAsState()
    val error by vm.error.collectAsState()
    val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Cyan, secondary = Green, tertiary = Purple,
        background = Bg, surface = Panel, onBackground = Color.White, onSurface = Color.White
    )) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Scaffold(
                containerColor = Bg,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text("wi", fontWeight = FontWeight.Black, color = Cyan)
                                Text(tr(language, "CYBERSECURITY TOOLKIT", "عدة الأمن السيبراني"), style = MaterialTheme.typography.labelSmall, color = Muted)
                            }
                        },
                        actions = {
                            if (busy != null) CircularProgressIndicator(Modifier.size(22.dp).padding(end = 4.dp), color = Cyan, strokeWidth = 2.dp)
                            IconButton(onClick = { vm.refresh() }) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Cyan) }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg)
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = Panel) {
                        val items = listOf(
                            Triple(Tab.DASHBOARD, Icons.Filled.Home, tr(language, "Home", "الرئيسية")),
                            Triple(Tab.NETWORK, Icons.Filled.Wifi, tr(language, "Network", "الشبكة")),
                            Triple(Tab.SECURITY, Icons.Filled.Security, tr(language, "Security", "الأمان")),
                            Triple(Tab.APPS, Icons.Filled.Apps, tr(language, "Apps", "التطبيقات")),
                            Triple(Tab.SETTINGS, Icons.Filled.Settings, tr(language, "Settings", "الإعدادات"))
                        )
                        items.forEach { (target, icon, label) ->
                            NavigationBarItem(
                                selected = tab == target,
                                onClick = { tab = target },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = Cyan, selectedTextColor = Cyan, indicatorColor = Cyan.copy(alpha = .12f), unselectedIconColor = Muted, unselectedTextColor = Muted)
                            )
                        }
                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding).background(Bg)) {
                    if (error != null) {
                        Card(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = Red.copy(alpha = .13f))) {
                            Text(error ?: "", Modifier.padding(12.dp), color = Red)
                        }
                    }
                    when (tab) {
                        Tab.DASHBOARD -> DashboardScreen(vm, language)
                        Tab.NETWORK -> NetworkScreen(vm, language, busy)
                        Tab.SECURITY -> SecurityScreen(vm, language)
                        Tab.APPS -> AppsScreen(vm, language, busy)
                        Tab.SETTINGS -> SettingsScreen(vm, language, onLanguage = {
                            language = it
                            context.getSharedPreferences("wi", 0).edit().putString("language", it).apply()
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(vm: WiViewModel, lang: String) {
    val snap by vm.snapshot.collectAsState()
    val dns by vm.dns.collectAsState()
    val events by vm.events.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr(lang, "DEVICE OVERVIEW", "ملخص الجهاز"), color = Cyan, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(tr(lang, "Live values from Android APIs", "بيانات فعلية من واجهات أندرويد"), color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            StatusPill(if (snap?.connected == true) tr(lang, "CONNECTED", "متصل") else tr(lang, "UNKNOWN", "غير معروف"), snap?.connected == true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(tr(lang, "NETWORK", "الشبكة"), snap?.transport ?: "—", Icons.Filled.Wifi, Modifier.weight(1f))
            MetricCard(tr(lang, "INTERNET", "الإنترنت"), if (snap?.internetValidated == true) tr(lang, "VALIDATED", "متاح") else "—", Icons.Filled.Public, Modifier.weight(1f))
        }
        PanelCard {
            Text(tr(lang, "LOCAL ADDRESSES", "عناوين الجهاز"), color = Cyan, fontWeight = FontWeight.Bold)
            if (snap == null || snap?.localAddresses.isNullOrEmpty()) MutedText(tr(lang, "Not available yet. Refresh to read device interfaces.", "غير متاح حاليًا. حدّث لقراءة واجهات الجهاز."))
            else snap!!.localAddresses.forEach { DataLine("IP", it) }
            DataLine("Wi-Fi", snap?.wifiName ?: tr(lang, "SSID hidden by Android", "اسم الشبكة محجوب من أندرويد"))
        }
        PanelCard {
            Text(tr(lang, "DNS RESOLVERS", "خوادم DNS"), color = Cyan, fontWeight = FontWeight.Bold)
            if (snap?.dnsServers.isNullOrEmpty()) MutedText(tr(lang, "Resolver details unavailable", "تفاصيل DNS غير متاحة"))
            else snap!!.dnsServers.forEach { DataLine("DNS", it) }
            Button(onClick = { vm.lookupDns("example.com") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Speed, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "Measure DNS response", "قياس زمن استجابة DNS"))
            }
            if (dns != null) DataLine(tr(lang, "DNS response", "استجابة DNS"), "${dns!!.elapsedMs} ms · ${dns!!.addresses.firstOrNull() ?: "—"}")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(tr(lang, "MONITORING", "المراقبة"), tr(lang, "OFF", "متوقفة"), Icons.Filled.VisibilityOff, Modifier.weight(1f))
            MetricCard(tr(lang, "ROOT", "روت"), tr(lang, "NOT REQUIRED", "غير مطلوب"), Icons.Filled.VerifiedUser, Modifier.weight(1f))
        }
        Text(tr(lang, "RECENT SECURITY EVENTS", "أحدث الأحداث الأمنية"), color = Cyan, fontWeight = FontWeight.Bold)
        if (events.isEmpty()) MutedText(tr(lang, "No events recorded yet.", "لا توجد أحداث مسجلة بعد."))
        events.take(5).forEach { EventRow(it, lang) }
        MutedText(tr(lang, "Network and Wi-Fi fields depend on Android/MagicOS privacy restrictions.", "تعتمد بيانات الشبكة والواي فاي على قيود الخصوصية في أندرويد وMagicOS."))
    }
}

@Composable
private fun NetworkScreen(vm: WiViewModel, lang: String, busy: String?) {
    var host by rememberSaveable { mutableStateOf("192.168.1.1") }
    var ports by rememberSaveable { mutableStateOf("22,53,80,443,8080") }
    var dnsHost by rememberSaveable { mutableStateOf("example.com") }
    var tlsHost by rememberSaveable { mutableStateOf("example.com") }
    var httpUrl by rememberSaveable { mutableStateOf("https://example.com") }
    val dns by vm.dns.collectAsState()
    val portResults by vm.ports.collectAsState()
    val hosts by vm.hosts.collectAsState()
    val tls by vm.tls.collectAsState()
    val headers by vm.headers.collectAsState()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(lang, "NETWORK DIAGNOSTICS", "تشخيص الشبكة"), color = Cyan, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ToolCard(tr(lang, "DNS ANALYZER", "محلل DNS"), tr(lang, "A/AAAA address lookup with measured resolver time. Android's standard resolver does not expose raw CNAME answers.", "بحث عناوين A/AAAA مع قياس زمن الاستجابة. محلل أندرويد القياسي لا يعرض سجلات CNAME الخام."), Icons.Filled.Dns) {
            OutlinedTextField(dnsHost, { dnsHost = it }, Modifier.fillMaxWidth(), label = { Text(tr(lang, "Hostname", "اسم المضيف")) }, singleLine = true)
            Button(onClick = { vm.lookupDns(dnsHost) }, enabled = busy == null, modifier = Modifier.fillMaxWidth()) { Text(tr(lang, "Run DNS lookup", "تنفيذ بحث DNS")) }
            if (dns != null) {
                DataLine("Host", dns!!.host)
                DataLine("Response", "${dns!!.elapsedMs} ms")
                dns!!.addresses.forEach { DataLine("IP", it) }
            }
        }
        ToolCard(tr(lang, "TCP PORT CHECK", "فحص منافذ TCP"), tr(lang, "Connection-based checks only. Private IPv4 targets, maximum 8 ports, 900 ms timeout. Use only on your own LAN.", "فحص اتصالات فقط. عناوين IPv4 الخاصة، وبحد أقصى 8 منافذ، ومهلة 900 مللي ثانية. استخدمه على شبكتك المصرح بها فقط."), Icons.Filled.Router) {
            OutlinedTextField(host, { host = it }, Modifier.fillMaxWidth(), label = { Text(tr(lang, "Private LAN IPv4", "عنوان IPv4 خاص بالشبكة")) }, singleLine = true)
            OutlinedTextField(ports, { ports = it }, Modifier.fillMaxWidth(), label = { Text(tr(lang, "Ports (max 8)", "المنافذ (8 كحد أقصى)")) }, singleLine = true)
            Button(onClick = { vm.scanPorts(host, ports) }, enabled = busy == null, modifier = Modifier.fillMaxWidth()) { Text(tr(lang, "Check TCP ports", "فحص منافذ TCP")) }
            portResults.forEach { DataLine("TCP ${it.port}", "${it.status} · ${it.elapsedMs} ms") }
        }
        ToolCard(tr(lang, "LOCAL NETWORK DISCOVERY", "اكتشاف أجهزة الشبكة المحلية"), tr(lang, "Checks reachability on the current private IPv4 /24 only. ICMP may be blocked, so an empty list does not prove no devices exist.", "يفحص إمكانية الوصول ضمن نطاق /24 الخاص الحالي فقط. قد يمنع النظام ICMP؛ لذلك القائمة الفارغة لا تعني عدم وجود أجهزة."), Icons.Filled.Lan) {
            Button(onClick = { vm.discoverHosts() }, enabled = busy == null, modifier = Modifier.fillMaxWidth()) { Text(tr(lang, "Discover reachable hosts", "اكتشاف الأجهزة المستجيبة")) }
            if (hosts.isNotEmpty()) hosts.forEach { DataLine("HOST", it.address) }
            else MutedText(tr(lang, "No responsive hosts in the latest run.", "لا توجد أجهزة مستجيبة في آخر فحص."))
        }
        ToolCard(tr(lang, "TLS CERTIFICATE CHECK", "فحص شهادة TLS"), tr(lang, "Uses the Android trust store and hostname verification. Invalid certificates are rejected.", "يستخدم مخزن الثقة والتحقق من اسم المضيف في أندرويد. تُرفض الشهادات غير الصالحة."), Icons.Filled.Lock) {
            OutlinedTextField(tlsHost, { tlsHost = it }, Modifier.fillMaxWidth(), label = { Text(tr(lang, "HTTPS host", "مضيف HTTPS")) }, singleLine = true)
            Button(onClick = { vm.inspectTls(tlsHost) }, enabled = busy == null, modifier = Modifier.fillMaxWidth()) { Text(tr(lang, "Inspect certificate", "فحص الشهادة")) }
            if (tls != null) {
                DataLine("Subject", tls!!.subject)
                DataLine("Issuer", tls!!.issuer)
                DataLine("Valid until", tls!!.validUntil)
                DataLine("Days remaining", tls!!.daysRemaining.toString())
                DataLine("Cipher", tls!!.cipher)
            }
        }
        ToolCard(tr(lang, "HTTP SECURITY HEADERS", "ترويسات أمان HTTP"), tr(lang, "Sends a non-mutating HEAD request and checks common browser security headers.", "يرسل طلب HEAD لا يغير حالة الموقع ويفحص ترويسات أمان المتصفح الشائعة."), Icons.Filled.Http) {
            OutlinedTextField(httpUrl, { httpUrl = it }, Modifier.fillMaxWidth(), label = { Text("URL") }, singleLine = true)
            Button(onClick = { vm.inspectHeaders(httpUrl) }, enabled = busy == null, modifier = Modifier.fillMaxWidth()) { Text(tr(lang, "Analyze headers", "تحليل الترويسات")) }
            if (headers != null) {
                DataLine("HTTP", headers!!.statusCode.toString())
                headers!!.headers.forEach { (k, v) -> DataLine(k, v) }
                Text(tr(lang, "Missing headers", "الترويسات غير الموجودة"), color = Amber, fontWeight = FontWeight.Bold)
                headers!!.missing.forEach { MutedText("• $it") }
            }
        }
        if (busy != null) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Cyan)
    }
}

@Composable
private fun SecurityScreen(vm: WiViewModel, lang: String) {
    val context = LocalContext.current
    val events by vm.events.collectAsState()
    val lessons = listOf(
        "TCP/IP" to tr(lang, "Layers, addressing, routing, and transport protocols.", "الطبقات والعنونة والتوجيه وبروتوكولات النقل."),
        "DNS" to tr(lang, "How hostnames resolve to IP addresses; A, AAAA, and CNAME concepts.", "كيف تتحول أسماء النطاقات إلى عناوين IP؛ مفاهيم A وAAAA وCNAME."),
        "TCP ports" to tr(lang, "A port identifies an application endpoint. Open does not mean vulnerable.", "المنفذ يحدد نقطة اتصال للتطبيق. المنفذ المفتوح لا يعني وجود ثغرة."),
        "HTTP headers" to tr(lang, "CSP limits content sources; HSTS enforces HTTPS; nosniff reduces MIME confusion.", "تقيّد CSP مصادر المحتوى؛ ويفرض HSTS استخدام HTTPS؛ وتقلل nosniff التباس أنواع الملفات."),
        "TLS" to tr(lang, "Certificates bind identities to public keys. Validate chain, dates, and hostname.", "تربط الشهادات الهوية بالمفاتيح العامة. تحقّق من السلسلة والتواريخ واسم المضيف."),
        "Android permissions" to tr(lang, "Requested permissions describe declared capabilities, not proof of active use.", "الصلاحيات المطلوبة تصف القدرات المعلنة ولا تثبت الاستخدام الفعلي.")
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(lang, "DEFENSIVE SECURITY", "الأمن الدفاعي"), color = Cyan, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        PanelCard {
            Text(tr(lang, "SECURITY EVENT LOG", "سجل الأحداث الأمنية"), color = Cyan, fontWeight = FontWeight.Bold)
            if (events.isEmpty()) MutedText(tr(lang, "No events yet.", "لا توجد أحداث بعد."))
            events.forEach { EventRow(it, lang) }
            Button(onClick = { exportEventsCsv(context, events) }, enabled = events.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "Export event history as CSV", "تصدير سجل الأحداث بصيغة CSV"))
            }
        }
        Text(tr(lang, "LEARNING LAB", "مختبر التعلم"), color = Cyan, fontWeight = FontWeight.Bold)
        lessons.forEach { (title, body) ->
            PanelCard {
                Text(title, color = Green, fontWeight = FontWeight.Bold)
                Text(body, color = Color.White)
            }
        }
        PanelCard {
            Text(tr(lang, "SAFE PRACTICE", "تدريب آمن"), color = Amber, fontWeight = FontWeight.Bold)
            MutedText(tr(lang, "Practice by inspecting your own router, a localhost service, or a deliberately installed training app. This toolkit does not attack or exploit targets.", "تدرّب بفحص جهاز التوجيه الخاص بك أو خدمة محلية أو تطبيق تدريبي تثبته عمدًا. لا تنفذ هذه الأداة هجمات أو استغلالًا للأهداف."))
        }
    }
}

@Composable
private fun AppsScreen(vm: WiViewModel, lang: String, busy: String?) {
    val apps by vm.apps.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tr(lang, "APPLICATION PERMISSION AUDIT", "تدقيق صلاحيات التطبيقات"), color = Cyan, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        MutedText(tr(lang, "Lists launcher apps visible to this app and highlights declared sensitive permissions. Android package visibility may hide other installed apps.", "يعرض تطبيقات المشغّل المرئية لهذا التطبيق ويبرز الصلاحيات الحساسة المعلنة. قد تخفي قيود رؤية الحزم في أندرويد تطبيقات أخرى مثبتة."))
        Button(onClick = { vm.auditApps() }, enabled = busy == null, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Icon(Icons.Filled.Security, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(tr(lang, "Audit visible applications", "تدقيق التطبيقات المرئية"))
        }
        if (busy == "apps") LinearProgressIndicator(Modifier.fillMaxWidth(), color = Cyan)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(apps, key = { it.packageName }) { app ->
                PanelCard {
                    Text(app.name, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(app.packageName, color = Muted, style = MaterialTheme.typography.labelSmall)
                    if (app.permissions.isEmpty()) MutedText(tr(lang, "No highlighted sensitive permissions declared.", "لا توجد صلاحيات حساسة بارزة معلنة."))
                    else app.permissions.forEach { permission ->
                        Text("• ${permission.substringAfterLast(".")}", color = Amber, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(vm: WiViewModel, lang: String, onLanguage: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(lang, "PREFERENCES", "التفضيلات"), color = Cyan, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        PanelCard {
            Text(tr(lang, "LANGUAGE", "اللغة"), color = Cyan, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onLanguage("en") }, modifier = Modifier.weight(1f)) { Text("English") }
                OutlinedButton(onClick = { onLanguage("ar") }, modifier = Modifier.weight(1f)) { Text("العربية") }
            }
        }
        PanelCard {
            Text(tr(lang, "PRIVACY", "الخصوصية"), color = Cyan, fontWeight = FontWeight.Bold)
            MutedText(tr(lang, "No account, analytics, telemetry, or remote backend. Scan history is stored locally in Room. Network requests occur only when you start a tool.", "لا توجد حسابات أو تحليلات أو تتبع أو خادم خارجي. يُخزّن سجل الفحوص محليًا باستخدام Room. لا تُرسل طلبات الشبكة إلا عند تشغيل أداة."))
            MutedText(tr(lang, "The app does not collect credentials, decrypt HTTPS, inspect message contents, or run hidden monitoring.", "لا يجمع التطبيق بيانات الدخول ولا يفك تشفير HTTPS ولا يقرأ محتوى الرسائل ولا ينفذ مراقبة خفية."))
        }
        PanelCard {
            Text(tr(lang, "LOCAL DATA", "البيانات المحلية"), color = Cyan, fontWeight = FontWeight.Bold)
            Button(onClick = { vm.clearHistory() }, colors = ButtonDefaults.buttonColors(containerColor = Red.copy(alpha = .18f), contentColor = Red), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "Delete event history", "حذف سجل الأحداث"))
            }
        }
        PanelCard {
            Text("wi · 1.0.0", color = Green, fontWeight = FontWeight.Bold)
            MutedText("Android 8.0+ · Rootless · Cyberpunk Neon")
            MutedText(tr(lang, "Traffic statistics and per-app usage are not enabled in this build. Android requires special usage access or an explicit local VPN consent flow for deeper monitoring.", "إحصاءات حركة المرور واستخدام التطبيقات غير مفعّلة في هذا الإصدار. يتطلب أندرويد صلاحية خاصة أو موافقة صريحة على VPN محلي للمراقبة المتقدمة."))
        }
    }
}

@Composable
private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Cyan.copy(alpha = .22f)),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }
}

@Composable
private fun ToolCard(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable ColumnScope.() -> Unit) {
    PanelCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Cyan)
            Spacer(Modifier.width(8.dp))
            Text(title, color = Cyan, fontWeight = FontWeight.Bold)
        }
        MutedText(description)
        content()
    }
}

@Composable
private fun MetricCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Cyan.copy(alpha = .25f)), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = Cyan)
            Text(label, color = Muted, style = MaterialTheme.typography.labelSmall)
            Text(value, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun DataLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Text(label, color = Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(.36f))
        Text(value, color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(.64f))
    }
}

@Composable
private fun StatusPill(text: String, good: Boolean) {
    Surface(color = (if (good) Green else Amber).copy(alpha = .14f), shape = RoundedCornerShape(30.dp)) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = if (good) Green else Amber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EventRow(event: com.wi.cybersecurity.data.SecurityEvent, lang: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        val color = when (event.severity) { "WARNING" -> Amber; "CRITICAL" -> Red; else -> Green }
        Surface(color = color.copy(alpha = .15f), shape = RoundedCornerShape(6.dp)) {
            Text(event.category, Modifier.padding(6.dp), color = color, style = MaterialTheme.typography.labelSmall)
        }
        Column(Modifier.weight(1f)) {
            Text(event.message, color = Color.White, style = MaterialTheme.typography.bodySmall)
            Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(event.timestamp)), color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun MutedText(text: String) { Text(text, color = Muted, style = MaterialTheme.typography.bodySmall) }

private fun exportEventsCsv(context: android.content.Context, events: List<com.wi.cybersecurity.data.SecurityEvent>) {
    runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "wi-security-events.csv")
        val csv = buildString {
            appendLine("timestamp,category,severity,message")
            events.forEach { event ->
                fun quote(value: String): String {
                    val q = 34.toChar()
                    return q + value.replace(q.toString(), q.toString() + q).replace("\n", " ") + q
                }
                appendLine(listOf(quote(Date(event.timestamp).toInstant().toString()), quote(event.category), quote(event.severity), quote(event.message)).joinToString(","))
            }
        }
        file.writeText(csv)
        val uri = FileProvider.getUriForFile(context, "com.wi.cybersecurity.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "wi CSV export", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Export wi event history"))
    }
}

private fun tr(lang: String, en: String, ar: String): String = if (lang == "ar") ar else en
