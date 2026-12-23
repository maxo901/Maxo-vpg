package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ConfigParseResult
import com.example.data.VpnRepository
import com.example.data.WireGuardConfigParser
import com.example.data.local.MaxoPreferences
import com.example.data.local.MozillaAccountEntity
import com.example.data.local.VpnServerEntity
import com.example.network.MozillaPkceSession
import com.example.network.MozillaSyncResult
import com.example.network.MozillaVpnApiClient
import com.example.network.PingTester
import com.example.vpn.ConnectionState
import com.example.vpn.TunnelTelemetry
import com.example.vpn.VpnTunnelController
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppDestination {
    HOME,
    SERVERS,
    ACCOUNT,
    SETTINGS
}

sealed class UiEvent {
    data class ShowMessage(val text: String, val isError: Boolean = false) : UiEvent()
    data object RequestVpnPermission : UiEvent()
}

class MaxoVpnViewModel(
    private val repository: VpnRepository,
    private val mozillaApiClient: MozillaVpnApiClient,
    private val tunnelController: VpnTunnelController
) : ViewModel() {

    val servers: StateFlow<List<VpnServerEntity>> = repository.servers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedServer: StateFlow<VpnServerEntity?> = repository.selectedServer
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val mozillaAccount: StateFlow<MozillaAccountEntity?> = repository.mozillaAccount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val preferences: StateFlow<MaxoPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MaxoPreferences())

    val telemetry: StateFlow<TunnelTelemetry> = tunnelController.telemetry

    private val _currentDestination = MutableStateFlow(AppDestination.HOME)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _isTestingPings = MutableStateFlow(false)
    val isTestingPings: StateFlow<Boolean> = _isTestingPings.asStateFlow()

    private val _isMozillaBusy = MutableStateFlow(false)
    val isMozillaBusy: StateFlow<Boolean> = _isMozillaBusy.asStateFlow()

    private val _activePkceSession = MutableStateFlow<MozillaPkceSession?>(null)
    val activePkceSession: StateFlow<MozillaPkceSession?> = _activePkceSession.asStateFlow()

    private val _pendingPortalUrl = MutableStateFlow<String?>(null)
    val pendingPortalUrl: StateFlow<String?> = _pendingPortalUrl.asStateFlow()

    private val _accountAddedBanner = MutableStateFlow<Pair<String, Int>?>(null)
    val accountAddedBanner: StateFlow<Pair<String, Int>?> = _accountAddedBanner.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private var pendingConnectServer: VpnServerEntity? = null

    fun navigateTo(destination: AppDestination) {
        _currentDestination.value = destination
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun onToggleConnection() {
        val currentState = telemetry.value.state
        if (currentState == ConnectionState.CONNECTED || currentState == ConnectionState.CONNECTING) {
            tunnelController.disconnect()
            return
        }
        val target = selectedServer.value ?: servers.value.firstOrNull()
        if (target == null) {
            _events.tryEmit(UiEvent.ShowMessage("ابتدا حساب موزیلا را متصل کنید یا یک کانفیگ WireGuard اضافه نمایید.", isError = true))
            _currentDestination.value = AppDestination.ACCOUNT
            return
        }
        if (tunnelController.isVpnPermissionNeeded(target)) {
            pendingConnectServer = target
            _events.tryEmit(UiEvent.RequestVpnPermission)
        } else {
            tunnelController.connect(target)
        }
    }

    fun onVpnPermissionResult(granted: Boolean) {
        val target = pendingConnectServer
        pendingConnectServer = null
        if (granted && target != null) {
            tunnelController.connect(target)
        } else if (!granted) {
            _events.tryEmit(UiEvent.ShowMessage("مجوز اتصال VPN لغو شد.", isError = true))
        }
    }

    fun selectServer(server: VpnServerEntity) {
        viewModelScope.launch {
            repository.selectServer(server.id)
            if (telemetry.value.state == ConnectionState.CONNECTED) {
                tunnelController.disconnect()
            }
            _events.tryEmit(UiEvent.ShowMessage("${server.countryName} · ${server.name} انتخاب شد."))
        }
    }

    fun deleteServer(server: VpnServerEntity) {
        viewModelScope.launch {
            if (telemetry.value.activeServerId == server.id &&
                telemetry.value.state == ConnectionState.CONNECTED
            ) {
                tunnelController.disconnect()
            }
            repository.deleteServer(server.id)
            _events.tryEmit(UiEvent.ShowMessage("سرور ${server.name} حذف شد."))
        }
    }

    fun testAllPings() {
        if (_isTestingPings.value) return
        viewModelScope.launch {
            val list = repository.getAllServersOnce()
            if (list.isEmpty()) {
                _events.tryEmit(UiEvent.ShowMessage("سروری برای تست پینگ وجود ندارد.", isError = true))
                return@launch
            }
            _isTestingPings.value = true
            try {
                list.map { server ->
                    async {
                        val ms = PingTester.measureLatencyMs(server.endpointHost, server.endpointPort)
                        repository.updatePing(server.id, ms)
                        server.id to ms
                    }
                }.awaitAll()
                _events.tryEmit(UiEvent.ShowMessage("تست پینگ واقعی برای ${list.size} سرور انجام شد."))
            } finally {
                _isTestingPings.value = false
            }
        }
    }

    fun selectBestServer() {
        viewModelScope.launch {
            var list = repository.getAllServersOnce()
            if (list.isEmpty()) {
                _events.tryEmit(UiEvent.ShowMessage("هنوز سروری در لیست نیست.", isError = true))
                return@launch
            }
            val needsTest = list.none { it.lastPingMs > 0 }
            if (needsTest) {
                _isTestingPings.value = true
                try {
                    list.map { server ->
                        async {
                            val ms = PingTester.measureLatencyMs(server.endpointHost, server.endpointPort)
                            repository.updatePing(server.id, ms)
                        }
                    }.awaitAll()
                    list = repository.getAllServersOnce()
                } finally {
                    _isTestingPings.value = false
                }
            }
            val best = list.filter { it.lastPingMs > 0 }.minByOrNull { it.lastPingMs }
            if (best != null) {
                repository.selectServer(best.id)
                _events.tryEmit(
                    UiEvent.ShowMessage("بهترین سرور انتخاب شد: ${best.countryName} (${best.lastPingMs} ms)")
                )
            } else {
                _events.tryEmit(UiEvent.ShowMessage("هیچ سروری به تست پینگ پاسخ نداد.", isError = true))
            }
        }
    }

    fun startMozillaLoginFlow() {
        val session = mozillaApiClient.createPkceSession()
        _activePkceSession.value = session
        _pendingPortalUrl.value = session.loginUrl
    }

    fun openFirefoxAccountsPortal() {
        _activePkceSession.value = null
        _pendingPortalUrl.value = MozillaVpnApiClient.FIREFOX_ACCOUNTS_PORTAL
    }

    fun dismissMozillaPortal() {
        _pendingPortalUrl.value = null
        _activePkceSession.value = null
    }

    fun dismissAccountAddedBanner() {
        _accountAddedBanner.value = null
    }

    fun syncFreeMozillaServers() {
        if (_isMozillaBusy.value) return
        _isMozillaBusy.value = true
        viewModelScope.launch {
            try {
                val fpnServers = mozillaApiClient.fetchRemoteSettingsServers()
                if (fpnServers.isNotEmpty()) {
                    repository.replaceMozillaServers(fpnServers, VpnServerEntity.SOURCE_MOZILLA_FREE)
                    _events.tryEmit(UiEvent.ShowMessage("${fpnServers.size} سرور رسمی رایگان موزیلا دریافت شد و در حال تست پینگ است."))
                    _currentDestination.value = AppDestination.SERVERS
                    testAllPings()
                } else {
                    _events.tryEmit(UiEvent.ShowMessage("لیست سرورهای عمومی موزیلا در دسترس نبود. اتصال اینترنت را بررسی کنید.", isError = true))
                }
            } finally {
                _isMozillaBusy.value = false
            }
        }
    }

    fun onMozillaAuthCodeReceived(code: String) {
        val session = _activePkceSession.value ?: return
        _pendingPortalUrl.value = null
        _isMozillaBusy.value = true
        viewModelScope.launch {
            try {
                when (val res = mozillaApiClient.completeLoginAndFetchServers(code, session.codeVerifier)) {
                    is MozillaSyncResult.Success -> {
                        repository.saveMozillaAccount(res.account)
                        if (res.wireGuardServers.isNotEmpty()) {
                            repository.replaceMozillaServers(res.wireGuardServers, VpnServerEntity.SOURCE_MOZILLA)
                        }
                        if (res.fpnServers.isNotEmpty()) {
                            repository.replaceMozillaServers(res.fpnServers, VpnServerEntity.SOURCE_MOZILLA_FREE)
                        }
                        val total = res.wireGuardServers.size + res.fpnServers.size
                        _activePkceSession.value = null
                        _accountAddedBanner.value = res.account.email to total
                        if (total > 0) {
                            _events.tryEmit(
                                UiEvent.ShowMessage("حساب ${res.account.email} اضافه شد و $total سرور دریافت گردید.")
                            )
                            _currentDestination.value = AppDestination.SERVERS
                            testAllPings()
                        } else {
                            _events.tryEmit(
                                UiEvent.ShowMessage(res.infoMessageFa ?: "حساب ${res.account.email} اضافه شد.")
                            )
                            _currentDestination.value = AppDestination.ACCOUNT
                        }
                    }
                    is MozillaSyncResult.Error -> {
                        _events.tryEmit(UiEvent.ShowMessage(res.messageFa, isError = true))
                    }
                }
            } finally {
                _isMozillaBusy.value = false
            }
        }
    }

    fun refreshMozillaServers() {
        val account = mozillaAccount.value ?: run {
            syncFreeMozillaServers()
            return
        }
        if (_isMozillaBusy.value) return
        _isMozillaBusy.value = true
        viewModelScope.launch {
            try {
                when (val res = mozillaApiClient.refreshServers(account)) {
                    is MozillaSyncResult.Success -> {
                        repository.saveMozillaAccount(res.account)
                        if (res.wireGuardServers.isNotEmpty()) {
                            repository.replaceMozillaServers(res.wireGuardServers, VpnServerEntity.SOURCE_MOZILLA)
                        }
                        if (res.fpnServers.isNotEmpty()) {
                            repository.replaceMozillaServers(res.fpnServers, VpnServerEntity.SOURCE_MOZILLA_FREE)
                        }
                        val total = res.wireGuardServers.size + res.fpnServers.size
                        _events.tryEmit(UiEvent.ShowMessage("$total سرور موزیلا بروزرسانی شد."))
                        if (total > 0) testAllPings()
                    }
                    is MozillaSyncResult.Error -> {
                        _events.tryEmit(UiEvent.ShowMessage(res.messageFa, isError = true))
                    }
                }
            } finally {
                _isMozillaBusy.value = false
            }
        }
    }

    fun signOutMozilla() {
        viewModelScope.launch {
            if (telemetry.value.state == ConnectionState.CONNECTED) {
                tunnelController.disconnect()
            }
            repository.signOutMozilla()
            _events.tryEmit(UiEvent.ShowMessage("خروج از حساب موزیلا انجام شد."))
        }
    }

    fun importWireGuardConfig(rawText: String, displayName: String = "", countryCode: String = "") {
        viewModelScope.launch {
            when (val parsed = WireGuardConfigParser.parse(rawText, displayName, countryCode)) {
                is ConfigParseResult.Success -> {
                    val newId = repository.addServer(parsed.server, selectImmediately = true)
                    _events.tryEmit(UiEvent.ShowMessage("کانفیگ «${parsed.server.name}» با موفقیت افزوده شد."))
                    val ping = PingTester.measureLatencyMs(parsed.server.endpointHost, parsed.server.endpointPort)
                    repository.updatePing(newId, ping)
                    _currentDestination.value = AppDestination.HOME
                }
                is ConfigParseResult.Error -> {
                    _events.tryEmit(UiEvent.ShowMessage(parsed.messageFa, isError = true))
                }
            }
        }
    }

    fun importManualServer(
        name: String,
        countryCode: String,
        endpoint: String,
        clientAddress: String,
        privateKey: String,
        serverPublicKey: String,
        dns: String,
        presharedKey: String
    ) {
        val raw = WireGuardConfigParser.buildManualConfig(
            privateKey = privateKey,
            clientAddress = clientAddress,
            dns = dns,
            serverPublicKey = serverPublicKey,
            endpoint = endpoint,
            presharedKey = presharedKey
        )
        importWireGuardConfig(raw, displayName = name, countryCode = countryCode)
    }

    fun setMonthlyQuotaGb(gb: Int) = viewModelScope.launch { repository.setMonthlyQuotaGb(gb) }
    fun resetUsage() = viewModelScope.launch {
        repository.resetUsage()
        _events.tryEmit(UiEvent.ShowMessage("آمار مصرف ماهانه بازنشانی شد."))
    }
    fun setShowLiveNotification(enabled: Boolean) = viewModelScope.launch { repository.setShowLiveNotification(enabled) }
    fun setParticlesEnabled(enabled: Boolean) = viewModelScope.launch { repository.setParticlesEnabled(enabled) }
    fun setBypassLan(enabled: Boolean) = viewModelScope.launch { repository.setBypassLan(enabled) }
    fun setCustomDns(dns: String) = viewModelScope.launch {
        repository.setCustomDns(dns)
        _events.tryEmit(UiEvent.ShowMessage("DNS روی $dns تنظیم شد."))
    }

    class Factory(
        private val repository: VpnRepository,
        private val mozillaApiClient: MozillaVpnApiClient,
        private val tunnelController: VpnTunnelController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MaxoVpnViewModel(repository, mozillaApiClient, tunnelController) as T
        }
    }
}
