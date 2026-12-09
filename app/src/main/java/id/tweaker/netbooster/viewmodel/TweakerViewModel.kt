package id.tweaker.netbooster.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.tweaker.netbooster.engine.NetworkAnalyzerEngine
import id.tweaker.netbooster.i18n.AppLanguage
import id.tweaker.netbooster.i18n.AppStrings
import id.tweaker.netbooster.i18n.Translations
import id.tweaker.netbooster.model.DnsProvider
import id.tweaker.netbooster.model.NetworkSignalSnapshot
import id.tweaker.netbooster.model.OptimizationProfile
import id.tweaker.netbooster.model.PingSample
import id.tweaker.netbooster.model.PresetDnsCatalog
import id.tweaker.netbooster.model.SpeedTestResult
import id.tweaker.netbooster.model.SpeedTestStage
import id.tweaker.netbooster.net.AdBlockEngine
import id.tweaker.netbooster.service.PingStabilizerService
import id.tweaker.netbooster.service.TurboDownloadPhase
import id.tweaker.netbooster.service.TurboDownloadService
import id.tweaker.netbooster.service.TurboDownloadState
import id.tweaker.netbooster.service.TweakerDnsVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

data class TweakerUiState(
    val language: AppLanguage = AppLanguage.fromLocale(Locale.ENGLISH),
    val selectedProfile: OptimizationProfile = OptimizationProfile.GAMING,
    val dnsProviders: List<DnsProvider> = PresetDnsCatalog.providers,
    val selectedDns: DnsProvider = PresetDnsCatalog.providers.first(),
    val customMtu: Int = OptimizationProfile.GAMING.recommendedMtu,
    val keepAliveIntervalMs: Long = OptimizationProfile.GAMING.keepAliveIntervalMs,
    val isDnsVpnActive: Boolean = false,
    val isAdBlockEnabled: Boolean = true,
    val isShopeeRedirectLockEnabled: Boolean = false,
    val adsBlockedCount: Long = 0L,
    val loadedBlockRuleCount: Int = 62530,
    val customBlockedDomains: List<String> = emptyList(),
    val customDomainInput: String = "",
    val isStabilizerActive: Boolean = false,
    val isBenchmarkingDns: Boolean = false,
    val pingHistory: List<PingSample> = emptyList(),
    val currentPingMs: Long? = null,
    val jitterMs: Double = 0.0,
    val packetLossPercent: Double = 0.0,
    val signalSnapshot: NetworkSignalSnapshot = NetworkSignalSnapshot(),
    val speedTest: SpeedTestResult = SpeedTestResult(),
    val acceleratedQueries: Long = 0L,
    val stabilizerHeartbeats: Long = 0L,
    val downloadUrlInput: String = "",
    val downloadStreamCount: Int = 8,
    val turboDownload: TurboDownloadState = TurboDownloadState(),
    val statusBanner: String = Translations.forLanguage(AppLanguage.fromLocale(Locale.ENGLISH)).statusReady
) {
    val strings: AppStrings
        get() = Translations.forLanguage(language)
}

class TweakerViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val PREFS_NAME = "tweaker_prefs"
        private const val KEY_LANGUAGE = "pref_app_lang"
        private const val KEY_ADBLOCK = "pref_adblock_enabled"
        private const val KEY_SHOPEE_LOCK = "pref_shopee_redirect_lock"
        private const val KEY_CUSTOM_DOMAINS = "pref_custom_blocked_domains"
    }

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val engine = NetworkAnalyzerEngine(application.applicationContext)

    private val initialLang = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null))
    private val initialAdBlock = prefs.getBoolean(KEY_ADBLOCK, true)
    private val initialShopeeLock = prefs.getBoolean(KEY_SHOPEE_LOCK, false)
    private val initialCustomDomains = (prefs.getStringSet(KEY_CUSTOM_DOMAINS, emptySet()) ?: emptySet())
        .sorted()
    private val defaultAdGuardDns = PresetDnsCatalog.providers.find { it.id == "adguard" }
        ?: PresetDnsCatalog.providers.first()

    private val _uiState = MutableStateFlow(
        TweakerUiState(
            language = initialLang,
            selectedProfile = OptimizationProfile.FAST_BROWSING,
            selectedDns = defaultAdGuardDns,
            customMtu = OptimizationProfile.FAST_BROWSING.recommendedMtu,
            keepAliveIntervalMs = OptimizationProfile.FAST_BROWSING.keepAliveIntervalMs,
            isAdBlockEnabled = initialAdBlock,
            isShopeeRedirectLockEnabled = initialShopeeLock,
            customBlockedDomains = initialCustomDomains,
            statusBanner = Translations.forLanguage(initialLang).statusReady
        )
    )
    val uiState: StateFlow<TweakerUiState> = _uiState.asStateFlow()

    private var monitorJob: Job? = null

    init {
        AdBlockEngine.setCustomBlockedDomains(initialCustomDomains)
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = AdBlockEngine.ensureUniversalBlocklistLoaded(application.applicationContext)
            _uiState.update { it.copy(loadedBlockRuleCount = loaded) }
        }
        observeServiceStates()
        startLiveTelemetryLoop()
        benchmarkAllDns()
    }

    fun toggleLanguage() {
        val nextLang = if (_uiState.value.language == AppLanguage.ID) AppLanguage.EN else AppLanguage.ID
        setLanguage(nextLang)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        val nextStrings = Translations.forLanguage(language)
        _uiState.update {
            it.copy(
                language = language,
                statusBanner = nextStrings.bannerLangSwitched
            )
        }
    }

    private fun observeServiceStates() {
        viewModelScope.launch {
            TweakerDnsVpnService.isRunning.collect { active ->
                _uiState.update { it.copy(isDnsVpnActive = active) }
            }
        }
        viewModelScope.launch {
            TweakerDnsVpnService.queriesAccelerated.collect { count ->
                _uiState.update { it.copy(acceleratedQueries = count) }
            }
        }
        viewModelScope.launch {
            TweakerDnsVpnService.adsBlockedCount.collect { count ->
                _uiState.update { it.copy(adsBlockedCount = count) }
            }
        }
        viewModelScope.launch {
            TweakerDnsVpnService.loadedBlockRules.collect { rules ->
                if (rules > 0) {
                    _uiState.update { it.copy(loadedBlockRuleCount = rules) }
                }
            }
        }
        viewModelScope.launch {
            PingStabilizerService.isRunning.collect { active ->
                _uiState.update { it.copy(isStabilizerActive = active) }
            }
        }
        viewModelScope.launch {
            PingStabilizerService.heartbeatCount.collect { count ->
                _uiState.update { it.copy(stabilizerHeartbeats = count) }
            }
        }
        viewModelScope.launch {
            TurboDownloadService.state.collect { dlState ->
                _uiState.update { it.copy(turboDownload = dlState) }
            }
        }
    }

    private fun startLiveTelemetryLoop() {
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            while (isActive) {
                val snapshot = engine.readSignalSnapshot()
                val targetDns = _uiState.value.selectedDns.primaryDns
                val rtt = engine.measureTcpLatencyMs(targetDns, 53, 1500)
                val sample = PingSample(
                    timestamp = System.currentTimeMillis(),
                    latencyMs = rtt ?: 0L,
                    success = rtt != null
                )

                _uiState.update { prev ->
                    val updatedHistory = (prev.pingHistory + sample).takeLast(180)
                    val validPings = updatedHistory.filter { it.success }.map { it.latencyMs }
                    val lossCount = updatedHistory.count { !it.success }
                    val lossPct = if (updatedHistory.isNotEmpty()) {
                        (lossCount.toDouble() / updatedHistory.size.toDouble()) * 100.0
                    } else 0.0

                    prev.copy(
                        signalSnapshot = snapshot,
                        pingHistory = updatedHistory,
                        currentPingMs = rtt,
                        jitterMs = engine.calculateJitter(validPings),
                        packetLossPercent = lossPct
                    )
                }
                delay(2000L)
            }
        }
    }

    fun selectProfile(profile: OptimizationProfile) {
        val matchingDns = _uiState.value.dnsProviders.find { it.id == profile.preferredDnsId }
            ?: _uiState.value.selectedDns
        _uiState.update { state ->
            state.copy(
                selectedProfile = profile,
                selectedDns = matchingDns,
                customMtu = profile.recommendedMtu,
                keepAliveIntervalMs = profile.keepAliveIntervalMs,
                statusBanner = state.strings.bannerProfileApplied(
                    profile.localizedTitle(state.language),
                    profile.recommendedMtu
                )
            )
        }
        if (_uiState.value.isDnsVpnActive) {
            startDnsOptimizerService()
        }
        if (_uiState.value.isStabilizerActive) {
            startPingStabilizer()
        }
    }

    fun selectDnsProvider(provider: DnsProvider) {
        _uiState.update { state ->
            state.copy(
                selectedDns = provider,
                statusBanner = state.strings.bannerDnsSelected(provider.name, provider.primaryDns)
            )
        }
        if (_uiState.value.isDnsVpnActive) {
            startDnsOptimizerService()
        }
    }

    fun updateMtu(mtu: Int) {
        _uiState.update { it.copy(customMtu = mtu.coerceIn(1280, 1500)) }
    }

    fun commitMtuToRunningService() {
        if (_uiState.value.isDnsVpnActive) {
            startDnsOptimizerService()
        }
    }

    fun updateKeepAliveInterval(intervalMs: Long) {
        _uiState.update { it.copy(keepAliveIntervalMs = intervalMs.coerceIn(800L, 6000L)) }
    }

    fun commitKeepAliveIntervalToRunningService() {
        if (_uiState.value.isStabilizerActive) {
            startPingStabilizer()
        }
    }

    fun updateDownloadUrl(url: String) {
        _uiState.update { it.copy(downloadUrlInput = url) }
    }

    fun updateDownloadStreams(streams: Int) {
        val allowed = when {
            streams <= 4 -> 4
            streams <= 8 -> 8
            else -> 16
        }
        _uiState.update { it.copy(downloadStreamCount = allowed) }
    }

    fun startTurboDownload() {
        val state = _uiState.value
        val cleanUrl = state.downloadUrlInput.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return
        }
        val ctx = getApplication<Application>().applicationContext
        val intent = Intent(ctx, TurboDownloadService::class.java).apply {
            action = TurboDownloadService.ACTION_START_DOWNLOAD
            putExtra(TurboDownloadService.EXTRA_URL, cleanUrl)
            putExtra(TurboDownloadService.EXTRA_STREAM_COUNT, state.downloadStreamCount)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(intent)
        } else {
            ctx.startService(intent)
        }
    }

    fun cancelTurboDownload() {
        val ctx = getApplication<Application>().applicationContext
        val intent = Intent(ctx, TurboDownloadService::class.java).apply {
            action = TurboDownloadService.ACTION_CANCEL_DOWNLOAD
        }
        ctx.startService(intent)
    }

    fun isDownloadActive(): Boolean {
        val phase = _uiState.value.turboDownload.phase
        return phase == TurboDownloadPhase.PROBING || phase == TurboDownloadPhase.DOWNLOADING
    }

    fun benchmarkAllDns(autoSelectFastest: Boolean = false) {
        if (_uiState.value.isBenchmarkingDns) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isBenchmarkingDns = true,
                    statusBanner = state.strings.bannerBenchmarking
                )
            }
            val ranked = engine.benchmarkDnsProviders(_uiState.value.dnsProviders)
            val fastest = ranked.firstOrNull()
            _uiState.update { prev ->
                val chosen = if (autoSelectFastest && fastest != null) {
                    fastest
                } else {
                    ranked.find { it.id == prev.selectedDns.id } ?: prev.selectedDns
                }
                prev.copy(
                    isBenchmarkingDns = false,
                    dnsProviders = ranked,
                    selectedDns = chosen,
                    statusBanner = if (fastest?.lastLatencyMs != null) {
                        prev.strings.bannerFastestFound(fastest.name, fastest.lastLatencyMs)
                    } else {
                        prev.strings.bannerBenchmarkDone
                    }
                )
            }
            if (autoSelectFastest && _uiState.value.isDnsVpnActive) {
                startDnsOptimizerService()
            }
        }
    }

    fun toggleAdBlock() {
        val next = !_uiState.value.isAdBlockEnabled
        prefs.edit().putBoolean(KEY_ADBLOCK, next).apply()
        _uiState.update { state ->
            val msg = if (state.language == AppLanguage.ID) {
                if (next) "AdShield Aktif: Blokir iklan aplikasi & Shopee Ads di semua DNS"
                else "AdShield Dinonaktifkan"
            } else {
                if (next) "AdShield ON: In-app & Shopee ad sinkhole enabled across IPv4/IPv6"
                else "AdShield disabled"
            }
            state.copy(isAdBlockEnabled = next, statusBanner = msg)
        }
        if (_uiState.value.isDnsVpnActive) {
            startDnsOptimizerService()
        }
    }

    fun updateCustomDomainInput(value: String) {
        _uiState.update { it.copy(customDomainInput = value) }
    }

    fun addCustomBlockedDomain() {
        val raw = _uiState.value.customDomainInput
        val normalized = AdBlockEngine.normalizeCustomDomain(raw) ?: return
        val updated = (_uiState.value.customBlockedDomains + normalized).distinct().sorted()
        prefs.edit().putStringSet(KEY_CUSTOM_DOMAINS, updated.toSet()).apply()
        AdBlockEngine.setCustomBlockedDomains(updated)
        _uiState.update { state ->
            val msg = if (state.language == AppLanguage.ID) {
                "Domain ditambahkan ke daftar blokir: $normalized"
            } else {
                "Added domain to custom blocklist: $normalized"
            }
            state.copy(
                customBlockedDomains = updated,
                customDomainInput = "",
                loadedBlockRuleCount = AdBlockEngine.activeRuleCount(),
                statusBanner = msg
            )
        }
    }

    fun removeCustomBlockedDomain(domain: String) {
        val updated = _uiState.value.customBlockedDomains.filterNot { it == domain }
        prefs.edit().putStringSet(KEY_CUSTOM_DOMAINS, updated.toSet()).apply()
        AdBlockEngine.setCustomBlockedDomains(updated)
        _uiState.update {
            it.copy(
                customBlockedDomains = updated,
                loadedBlockRuleCount = AdBlockEngine.activeRuleCount()
            )
        }
    }

    fun toggleShopeeRedirectLock() {
        val next = !_uiState.value.isShopeeRedirectLockEnabled
        prefs.edit().putBoolean(KEY_SHOPEE_LOCK, next).apply()
        _uiState.update { state ->
            val msg = if (state.language == AppLanguage.ID) {
                if (next) "Anti-Redirect Shopee Ketat ON: Pop-up & paksa buka Shopee diblokir penuh"
                else "Anti-Redirect Shopee Ketat OFF (Mode Belanja Shopee Normal)"
            } else {
                if (next) "Strict Shopee Anti-Redirect ON: Full Shopee domain & IP lockdown active"
                else "Strict Shopee Anti-Redirect OFF (Shopee app shopping allowed)"
            }
            state.copy(
                isAdBlockEnabled = if (next) true else state.isAdBlockEnabled,
                isShopeeRedirectLockEnabled = next,
                statusBanner = msg
            )
        }
        if (_uiState.value.isDnsVpnActive) {
            startDnsOptimizerService()
        }
    }

    fun startDnsOptimizerService() {
        val ctx = getApplication<Application>().applicationContext
        val state = _uiState.value
        val intent = Intent(ctx, TweakerDnsVpnService::class.java).apply {
            action = TweakerDnsVpnService.ACTION_START
            putExtra(TweakerDnsVpnService.EXTRA_PRIMARY_DNS, state.selectedDns.primaryDns)
            putExtra(TweakerDnsVpnService.EXTRA_SECONDARY_DNS, state.selectedDns.secondaryDns)
            putExtra(TweakerDnsVpnService.EXTRA_PROVIDER_NAME, state.selectedDns.name)
            putExtra(TweakerDnsVpnService.EXTRA_MTU, state.customMtu)
            putExtra(TweakerDnsVpnService.EXTRA_ADBLOCK_ENABLED, state.isAdBlockEnabled)
            putExtra(TweakerDnsVpnService.EXTRA_SHOPEE_REDIRECT_LOCK, state.isShopeeRedirectLockEnabled)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(intent)
        } else {
            ctx.startService(intent)
        }
        _uiState.update {
            it.copy(statusBanner = it.strings.bannerDnsVpnStarted(state.customMtu))
        }
    }

    fun stopDnsOptimizerService() {
        val ctx = getApplication<Application>().applicationContext
        val intent = Intent(ctx, TweakerDnsVpnService::class.java).apply {
            action = TweakerDnsVpnService.ACTION_STOP
        }
        ctx.startService(intent)
        _uiState.update {
            it.copy(statusBanner = it.strings.bannerDnsVpnStopped)
        }
    }

    fun togglePingStabilizer() {
        if (_uiState.value.isStabilizerActive) {
            stopPingStabilizer()
        } else {
            startPingStabilizer()
        }
    }

    fun startPingStabilizer() {
        val ctx = getApplication<Application>().applicationContext
        val state = _uiState.value
        val intent = Intent(ctx, PingStabilizerService::class.java).apply {
            action = PingStabilizerService.ACTION_START
            putExtra(PingStabilizerService.EXTRA_TARGET_HOST, state.selectedDns.primaryDns)
            putExtra(PingStabilizerService.EXTRA_INTERVAL_MS, state.keepAliveIntervalMs)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(intent)
        } else {
            ctx.startService(intent)
        }
        _uiState.update {
            it.copy(statusBanner = it.strings.bannerStabilizerStarted)
        }
    }

    fun stopPingStabilizer() {
        val ctx = getApplication<Application>().applicationContext
        val intent = Intent(ctx, PingStabilizerService::class.java).apply {
            action = PingStabilizerService.ACTION_STOP
        }
        ctx.startService(intent)
        _uiState.update {
            it.copy(statusBanner = it.strings.bannerStabilizerStopped)
        }
    }

    fun runFullSpeedTest() {
        if (_uiState.value.speedTest.isRunning) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    speedTest = SpeedTestResult(
                        isRunning = true,
                        stage = SpeedTestStage.PING,
                        progress = 0.08f
                    )
                )
            }

            val samples = mutableListOf<Long>()
            repeat(6) { idx ->
                val p = engine.measureTcpLatencyMs(_uiState.value.selectedDns.primaryDns, 53, 1200)
                if (p != null) samples.add(p)
                _uiState.update { s ->
                    s.copy(
                        speedTest = s.speedTest.copy(
                            pingMs = samples.minOrNull() ?: 0L,
                            jitterMs = engine.calculateJitter(samples),
                            progress = 0.05f + (idx + 1) * 0.03f
                        )
                    )
                }
            }

            _uiState.update { s ->
                s.copy(speedTest = s.speedTest.copy(stage = SpeedTestStage.DOWNLOAD))
            }
            val finalDownload = try {
                engine.runDownloadSpeedTest { prog, mbps ->
                    _uiState.update { s ->
                        s.copy(
                            speedTest = s.speedTest.copy(
                                downloadMbps = mbps,
                                progress = 0.25f + prog * 0.40f
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                0.0
            }

            _uiState.update { s ->
                s.copy(
                    speedTest = s.speedTest.copy(
                        downloadMbps = finalDownload,
                        stage = SpeedTestStage.UPLOAD
                    )
                )
            }
            val finalUpload = try {
                engine.runUploadSpeedTest { prog, mbps ->
                    _uiState.update { s ->
                        s.copy(
                            speedTest = s.speedTest.copy(
                                uploadMbps = mbps,
                                progress = 0.65f + prog * 0.35f
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                0.0
            }

            _uiState.update { s ->
                s.copy(
                    speedTest = s.speedTest.copy(
                        isRunning = false,
                        stage = SpeedTestStage.DONE,
                        downloadMbps = finalDownload,
                        uploadMbps = finalUpload,
                        progress = 1f
                    )
                )
            }
        }
    }
}
