package com.wi.cybersecurity

import android.os.Bundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import android.net.TrafficStats
import android.graphics.pdf.PdfDocument
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.delay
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

private val Bg = Color(0xFFF4EFE5)
private val Panel = Color(0xFFFFFAF0)
private val Cyan = Color(0xFF385447)
private val Green = Color(0xFF52765B)
private val Purple = Color(0xFF784C47)
private val Amber = Color(0xFF856438)
private val Red = Color(0xFFA33E39)
private val Ink = Color(0xFF302C27)
private val Muted = Color(0xFF696057)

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

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Cyan, onPrimary = Color.White, secondary = Green, tertiary = Purple,
        primaryContainer = Color(0xFFDCE6D9), onPrimaryContainer = Ink, surfaceVariant = Color(0xFFECE4D5), onSurfaceVariant = Muted, outline = Color(0xFF9C8054),
        background = Bg, surface = Panel, onBackground = Ink, onSurface = Ink
    )) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Scaffold(
                containerColor = Bg,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text("wi", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Cyan)
                                Text(tr(language, "Security & privacy", "الأمان والخصوصية"), style = MaterialTheme.typography.labelSmall, color = Muted)
                            }
                        },
                        actions = {
                            if (busy != null) { CircularProgressIndicator(Modifier.size(22.dp).padding(end = 4.dp), color = Cyan, strokeWidth = 2.dp); TextButton(onClick = { vm.cancelTask() }) { Text(tr(language, "Stop", "إيقاف")) } }
                            IconButton(onClick = { vm.refresh() }, enabled = busy == null) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Cyan) }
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
        HeritageBanner(lang)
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
            MetricCard(tr(lang, "MONITORING", "المراقبة"), tr(lang, "ON DEMAND", "عند الطلب"), Icons.Filled.VisibilityOff, Modifier.weight(1f))
            MetricCard(tr(lang, "ROOT", "روت"), tr(lang, "NOT REQUIRED", "غير مطلوب"), Icons.Filled.VerifiedUser, Modifier.weight(1f))
        }
        TrafficPanel(lang)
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
        ToolCard(tr(lang, "DNS ANALYZER", "محلل DNS"), tr(lang, "A/AAAA lookup with measured resolver time and CNAME on Android 10+.", "بحث A/AAAA مع قياس زمن الاستجابة وCNAME على أندرويد 10 فأحدث."), Icons.Filled.Dns) {
            OutlinedTextField(dnsHost, { dnsHost = it }, Modifier.fillMaxWidth(), label = { Text(tr(lang, "Hostname", "اسم المضيف")) }, singleLine = true)
            Button(onClick = { vm.lookupDns(dnsHost) }, enabled = busy == null, modifier = Modifier.fillMaxWidth()) { Text(tr(lang, "Run DNS lookup", "تنفيذ بحث DNS")) }
            if (dns != null) {
                DataLine("Host", dns!!.host)
                DataLine("Response", "${dns!!.elapsedMs} ms")
                dns!!.addresses.forEach { DataLine(if (it.contains(":")) "AAAA" else "A", it) }
                val aliases = dns!!.aliases
                if (aliases == null) DataLine("CNAME", tr(lang,"Unavailable","غير متاح")) else if (aliases.isEmpty()) DataLine("CNAME",tr(lang,"No alias returned","لم يرجع اسم مستعار")) else aliases.forEach { DataLine("CNAME",it) }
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
                DataLine("Valid from", tls!!.validFrom)
                DataLine("Valid until", tls!!.validUntil)
                DataLine("Trust / hostname", tr(lang,"Validated","تم التحقق"))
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
    var query by rememberSaveable { mutableStateOf("") }
    var severity by rememberSaveable { mutableStateOf("ALL") }
    val filtered = events.filter { (severity == "ALL" || it.severity == severity) && (it.message.contains(query, true) || it.category.contains(query, true)) }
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
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text(tr(lang, "Search events", "بحث الأحداث")) }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("ALL", "INFO", "NOTICE", "WARNING").forEach { level -> FilterChip(selected = severity == level, onClick = { severity = level }, label = { Text(level, style = MaterialTheme.typography.labelSmall) }) }
            }
            if (filtered.isEmpty()) MutedText(tr(lang, "No matching events.", "لا توجد أحداث مطابقة."))
            filtered.forEach { EventRow(it, lang) }
            Button(onClick = { exportEventsCsv(context, filtered) }, enabled = filtered.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "Export event history as CSV", "تصدير سجل الأحداث بصيغة CSV"))
            }
        }
        Button(onClick = { exportPdf(context, filtered) }, enabled = filtered.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text(tr(lang, "Export PDF", "تصدير PDF")) }
        Text(tr(lang, "LEARNING LAB", "مختبر التعلم"), color = Cyan, fontWeight = FontWeight.Bold)
        LocalQuiz(lang)
        lessons.forEach { (title, body) ->
            PanelCard {
                Text(title, color = Green, fontWeight = FontWeight.Bold)
                Text(body, color = Ink)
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
        MutedText(tr(lang, "Lists launcher apps visible to this app and highlights declared sensitive permissions and current grant status. Android package visibility may hide other installed apps.", "يعرض تطبيقات المشغّل المرئية لهذا التطبيق ويبرز الصلاحيات الحساسة المعلنة وحالة منحها. قد تخفي قيود رؤية الحزم في أندرويد تطبيقات أخرى مثبتة."))
        Button(onClick = { vm.auditApps() }, enabled = busy == null, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Icon(Icons.Filled.Security, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(tr(lang, "Audit visible applications", "تدقيق التطبيقات المرئية"))
        }
        if (busy == "apps") LinearProgressIndicator(Modifier.fillMaxWidth(), color = Cyan)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(apps, key = { it.packageName }) { app ->
                PanelCard {
                    Text(app.name, color = Ink, fontWeight = FontWeight.Bold)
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
            MutedText("Android 8.0+ · Rootless · Heritage")
            MutedText(tr(lang, "Live aggregate traffic is available on the dashboard. No VPN or packet inspection is used. Per-app traffic is not available.", "تتوفر إحصاءات حركة المرور الإجمالية في الرئيسية. لا يُستخدم VPN أو فحص الحزم. إحصاءات كل تطبيق غير متاحة."))
        }
    }
}

@Composable
private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Amber.copy(alpha = .35f)),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }
}

@Composable
private fun ToolCard(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    PanelCard {
        Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Cyan)
            Spacer(Modifier.width(12.dp))
            Text(title, color = Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = Cyan)
        }
        MutedText(description)
        if (expanded) content()
    }
}

@Composable
private fun MetricCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Amber.copy(alpha = .35f)), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = Cyan)
            Text(label, color = Muted, style = MaterialTheme.typography.labelSmall)
            Text(value, color = Ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun DataLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Text(label, color = Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(.36f))
        Text(value, color = Ink, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(.64f))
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
            Text(event.message, color = Ink, style = MaterialTheme.typography.bodySmall)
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

@Composable
private fun TrafficPanel(lang: String) {
    var running by remember { mutableStateOf(false) }
    var samples by remember { mutableStateOf(emptyList<Pair<Long, Long>>()) }
    var unavailable by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        if (running) {
            var rx = TrafficStats.getTotalRxBytes()
            var tx = TrafficStats.getTotalTxBytes()
            var time = android.os.SystemClock.elapsedRealtime()
            unavailable = rx < 0 || tx < 0
            while (!unavailable) {
                delay(1000)
                val nextRx = TrafficStats.getTotalRxBytes()
                val nextTx = TrafficStats.getTotalTxBytes()
                val nextTime = android.os.SystemClock.elapsedRealtime()
                if (nextRx < 0 || nextTx < 0) { unavailable = true; break }
                val elapsed = (nextTime - time).coerceAtLeast(1)
                if (nextRx >= rx && nextTx >= tx) samples = (samples + ((nextRx-rx)*1000/elapsed to (nextTx-tx)*1000/elapsed)).takeLast(60)
                rx = nextRx; tx = nextTx; time = nextTime
            }
        }
    }
    PanelCard {
        Text(tr(lang, "LIVE TRAFFIC", "حركة المرور المباشرة"), color = Cyan, fontWeight = FontWeight.Bold)
        MutedText(tr(lang, "Device-wide byte counters; foreground only. No packet contents or app identities.", "عدادات البايتات الإجمالية للجهاز أثناء عرض الشاشة فقط، دون محتوى الحزم أو هوية التطبيقات."))
        Button(onClick = { running = !running; if (running) { samples = emptyList(); unavailable = false } }, modifier = Modifier.fillMaxWidth()) { Text(if (running) tr(lang,"Stop monitoring","إيقاف المراقبة") else tr(lang,"Start monitoring","بدء المراقبة")) }
        if (unavailable) MutedText(tr(lang,"Counters unavailable on this device","العدادات غير متاحة على هذا الجهاز"))
        val latest = samples.lastOrNull()
        DataLine(tr(lang,"Download","تنزيل"), latest?.let { "${it.first / 1024} KiB/s" } ?: "—")
        DataLine(tr(lang,"Upload","رفع"), latest?.let { "${it.second / 1024} KiB/s" } ?: "—")
        if (samples.size > 1) Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val max = samples.maxOf { maxOf(it.first,it.second) }.coerceAtLeast(1).toFloat()
            for (i in 1 until samples.size) {
                val x1 = size.width * (i-1)/(samples.size-1)
                val x2 = size.width * i/(samples.size-1)
                drawLine(Cyan, Offset(x1,size.height*(1-samples[i-1].first/max)), Offset(x2,size.height*(1-samples[i].first/max)), 3f)
                drawLine(Amber, Offset(x1,size.height*(1-samples[i-1].second/max)), Offset(x2,size.height*(1-samples[i].second/max)), 3f)
            }
        }
        MutedText(tr(lang,"Forest: download · Brass: upload · Last 60 samples","أخضر داكن: تنزيل · نحاسي: رفع · آخر 60 قراءة"))
    }
}

@Composable
private fun LocalQuiz(lang: String) {
    val questions = listOf(
        Triple(tr(lang,"Which record stores an IPv6 address?","أي سجل يخزن عنوان IPv6؟"), listOf("A","AAAA","CNAME"),1),
        Triple(tr(lang,"Which header restricts content sources?","أي ترويسة تقيد مصادر المحتوى؟"), listOf("CSP","HSTS","ETag"),0),
        Triple(tr(lang,"Does an open port prove a vulnerability?","هل المنفذ المفتوح دليل على ثغرة؟"), listOf(tr(lang,"Yes","نعم"),tr(lang,"No","لا")),1),
        Triple(tr(lang,"What should happen if a TLS certificate is untrusted?","ماذا نفعل إذا كانت شهادة TLS غير موثوقة؟"), listOf(tr(lang,"Ignore","تجاهل"),tr(lang,"Reject connection","رفض الاتصال")),1)
    )
    var index by rememberSaveable { mutableStateOf(0) }
    var answer by rememberSaveable { mutableStateOf(-1) }
    var score by rememberSaveable { mutableStateOf(0) }
    PanelCard {
        Text(tr(lang,"LOCAL PRACTICE · NO NETWORK","تدريب محلي دون شبكة"), color = Green, fontWeight = FontWeight.Bold)
        if (index >= questions.size) {
            Text("${score}/${questions.size}")
            Button(onClick = { index=0; answer=-1; score=0 }) { Text(tr(lang,"Restart","إعادة")) }
        } else {
            val q = questions[index]
            Text("${index+1}/${questions.size} · ${q.first}")
            q.second.forEachIndexed { i, option -> OutlinedButton(onClick = { answer=i; if(i==q.third) score++ }, enabled=answer==-1, modifier=Modifier.fillMaxWidth()) { Text(option) } }
            if(answer!=-1) {
                Text(if(answer==q.third) tr(lang,"Correct","صحيح") else tr(lang,"Correct answer: ","الإجابة الصحيحة: ")+q.second[q.third])
                Button(onClick = { index++; answer=-1 }) { Text(tr(lang,"Next","التالي")) }
            }
        }
    }
}

private fun exportPdf(context: android.content.Context, events: List<com.wi.cybersecurity.data.SecurityEvent>) {
    try {
        val dir = File(context.cacheDir,"exports").apply { mkdirs() }
        val file = File(dir,"wi-security-events.pdf")
        val pdf = PdfDocument()
        try {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=11f }
            events.chunked(12).forEachIndexed { index, chunk ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(595,842,index+1).create())
                paint.textSize=18f
                page.canvas.drawText("wi - Security event report",36f,42f,paint)
                paint.textSize=11f
                var y=72f
                chunk.forEach { e ->
                    page.canvas.drawText("${Date(e.timestamp)} | ${e.category} | ${e.severity}",36f,y,paint)
                    y+=15f
                    val clean=e.message.replace("\n"," ")
                    val lines=clean.chunked(85).take(2)
                    lines.forEach { line -> page.canvas.drawText(line,36f,y,paint); y+=14f }
                    y+=10f
                }
                pdf.finishPage(page)
            }
            file.outputStream().use { pdf.writeTo(it) }
        } finally { pdf.close() }
        val uri=FileProvider.getUriForFile(context,"com.wi.cybersecurity.fileprovider",file)
        val send=Intent(Intent.ACTION_SEND).apply {
            type="application/pdf"; putExtra(Intent.EXTRA_STREAM,uri)
            clipData=ClipData.newUri(context.contentResolver,"wi PDF",uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send,"Export wi PDF"))
    } catch(e: Exception) { android.widget.Toast.makeText(context,"PDF export failed",android.widget.Toast.LENGTH_LONG).show() }
}

@Composable
private fun HeritageBanner(lang: String) {
    val context = LocalContext.current
    val imageId = remember(context) { context.resources.getIdentifier("heritage_globe", "drawable", context.packageName) }
    var tilted by remember { mutableStateOf(false) }
    val angle by animateFloatAsState(if (tilted) 12f else 0f, label = "artwork tilt")
    PanelCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr(lang,"Your digital atlas","أطلسك الرقمي"), fontFamily = FontFamily.Serif, style = MaterialTheme.typography.headlineSmall, color = Cyan)
                MutedText(tr(lang,"Explore your network with clarity.","استكشف شبكتك بوضوح وهدوء."))
            }
            if (imageId != 0) {
                Image(painterResource(imageId), contentDescription = tr(lang,"Historic celestial globe, The Met","كرة سماوية تاريخية، متحف المتروبوليتان"), modifier = Modifier.size(112.dp).graphicsLayer { rotationY = angle; cameraDistance = 12f * density }.clickable { tilted = !tilted }, contentScale = ContentScale.Fit)
            } else {
                Icon(Icons.Filled.Public, contentDescription = null, tint = Amber, modifier = Modifier.size(64.dp))
            }
        }
        if (imageId != 0) Text("The Met · 1695 · Public Domain", style = MaterialTheme.typography.labelSmall, color = Muted)
    }
}
