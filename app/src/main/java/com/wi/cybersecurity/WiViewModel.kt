package com.wi.cybersecurity

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wi.cybersecurity.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException

class WiViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = EventsDatabase.get(application).events()
    val events = dao.observeRecent().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _snapshot = MutableStateFlow<DeviceSnapshot?>(null)
    val snapshot: StateFlow<DeviceSnapshot?> = _snapshot.asStateFlow()
    private val _dns = MutableStateFlow<DnsResult?>(null)
    val dns: StateFlow<DnsResult?> = _dns.asStateFlow()
    private val _ports = MutableStateFlow<List<PortResult>>(emptyList())
    val ports: StateFlow<List<PortResult>> = _ports.asStateFlow()
    private val _hosts = MutableStateFlow<List<HostResult>>(emptyList())
    val hosts: StateFlow<List<HostResult>> = _hosts.asStateFlow()
    private val _tls = MutableStateFlow<TlsResult?>(null)
    val tls: StateFlow<TlsResult?> = _tls.asStateFlow()
    private val _headers = MutableStateFlow<HeaderResult?>(null)
    val headers: StateFlow<HeaderResult?> = _headers.asStateFlow()
    private val _apps = MutableStateFlow<List<AppPermissionInfo>>(emptyList())
    val apps: StateFlow<List<AppPermissionInfo>> = _apps.asStateFlow()
    private val _busy = MutableStateFlow<String?>(null)
    val busy: StateFlow<String?> = _busy.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init { refresh() }

    fun refresh() = launchTask("dashboard") {
        _snapshot.value = NetworkTools.snapshot(getApplication())
        addEvent("NETWORK", "Network status refreshed")
    }

    fun lookupDns(host: String) = launchTask("dns") {
        _dns.value = NetworkTools.dnsLookup(host, getApplication())
        addEvent("DNS", "Resolved ${_dns.value?.host} in ${_dns.value?.elapsedMs} ms")
    }

    fun scanPorts(host: String, ports: String) = launchTask("ports") {
        _ports.value = NetworkTools.scanPorts(host, ports)
        addEvent("TCP", "Checked ${_ports.value.size} TCP ports on $host")
    }

    fun discoverHosts() = launchTask("discovery") {
        _hosts.value = NetworkTools.discoverLocalHosts(getApplication())
        addEvent("LAN", "Local discovery finished: ${_hosts.value.size} responsive hosts", "NOTICE")
    }

    fun inspectTls(host: String) = launchTask("tls") {
        _tls.value = NetworkTools.inspectTls(host)
        addEvent("TLS", "Certificate inspected for ${_tls.value?.host}")
    }

    fun inspectHeaders(url: String) = launchTask("headers") {
        _headers.value = NetworkTools.inspectHeaders(url)
        addEvent("HTTP", "HTTP headers inspected for ${_headers.value?.url}")
    }

    fun auditApps() = launchTask("apps") {
        _apps.value = NetworkTools.accessibleApps(getApplication())
        addEvent("APPS", "Audited ${_apps.value.size} visible launcher apps")
    }

    fun clearHistory() = viewModelScope.launch { dao.clear() }

    private var activeTask: Job? = null
    fun cancelTask() { activeTask?.cancel() }
    private fun launchTask(name: String, block: suspend () -> Unit) {
        if (activeTask?.isActive == true) return
        activeTask = viewModelScope.launch {
            _busy.value = name
            _error.value = null
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                _error.value = e.message ?: "Operation failed."
                addEvent(name.uppercase(), _error.value ?: "Operation failed.", "WARNING")
            } finally { _busy.value = null }
        }
    }

    private suspend fun addEvent(category: String, message: String, severity: String = "INFO") {
        dao.insert(SecurityEvent(timestamp = System.currentTimeMillis(), category = category, message = message, severity = severity))
    }
}
