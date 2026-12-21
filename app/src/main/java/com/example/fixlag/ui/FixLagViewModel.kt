package com.example.fixlag.ui

import android.app.Application
import android.content.Context
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fixlag.data.AppLanguage
import com.example.fixlag.data.ConnectionSessionEntity
import com.example.fixlag.data.ConnectionState
import com.example.fixlag.data.FavoriteRegionEntity
import com.example.fixlag.data.FixLagCatalog
import com.example.fixlag.data.FixLagDatabase
import com.example.fixlag.data.FixLagPreferences
import com.example.fixlag.data.GameCategory
import com.example.fixlag.data.GameEntry
import com.example.fixlag.data.InstalledGamesRepository
import com.example.fixlag.data.MyGameEntity
import com.example.fixlag.data.NetworkMetrics
import com.example.fixlag.data.NetworkMonitor
import com.example.fixlag.data.RegionAvailability
import com.example.fixlag.data.RegionInfo
import com.example.fixlag.data.RemoteServerConfig
import com.example.fixlag.data.RemoteServerHealthChecker
import com.example.fixlag.data.StoredPreferences
import com.example.fixlag.data.CloudServerRecord
import com.example.fixlag.data.CloudServerRepository
import com.example.fixlag.data.CloudUserRepository
import com.example.fixlag.data.RedeemCodeRepository
import com.example.fixlag.data.RedeemErrorCode
import com.example.fixlag.data.RedeemException
import com.example.fixlag.data.SubscriptionPlanType
import com.example.fixlag.engine.ConnectionSecurityGuard
import com.example.fixlag.engine.NetworkConnectivityWatcher
import com.example.fixlag.engine.PubgTrafficOptimizer
import com.example.fixlag.engine.ScoredRoute
import com.example.fixlag.engine.ServerHealthMonitor
import com.example.fixlag.engine.SmartRoutingEngine
import com.example.fixlag.vpn.FixLagVpnService
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FixLagUiState(
    val prefs: StoredPreferences = StoredPreferences(),
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val statusMessage: String = "Ready",
    val connectedDurationSec: Long = 0L,
    val metrics: NetworkMetrics = NetworkMetrics(),
    val isMeasuring: Boolean = false,
    val vpnPermissionGranted: Boolean = false,
    val games: List<GameEntry> = FixLagCatalog.catalogGames,
    val regions: List<RegionInfo> = FixLagCatalog.sevenRegions,
    val sessions: List<ConnectionSessionEntity> = emptyList(),
    val selectedCategory: GameCategory = GameCategory.ALL,
    val gameSearchQuery: String = "",
    val selectedRegionTab: Int = 0, // 0 = All Regions, 1 = Favorites, 2 = Recommended
    val regionSearchQuery: String = "",
    val selectedPlanType: SubscriptionPlanType = SubscriptionPlanType.FREE_TRIAL,
    val bannerMessage: String? = null
) {
    val selectedGame: GameEntry
        get() = games.firstOrNull { it.packageName == prefs.selectedGamePackage }
            ?: games.firstOrNull()
            ?: FixLagCatalog.catalogGames.first()

    val selectedRegion: RegionInfo?
        get() = if (prefs.selectedRegionId == "auto") null
        else regions.firstOrNull { it.id == prefs.selectedRegionId }
}

data class BoostState(
    val active: Boolean = false,
    val progressPct: Int = 0,
    val statusLabel: String = ""
)

data class RedeemUiState(
    val isLoading: Boolean = false,
    val errorCode: RedeemErrorCode? = null,
    val successDays: Int? = null,
    val successCode: String? = null
)

class FixLagViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context get() = getApplication<Application>().applicationContext
    private val db = FixLagDatabase.getInstance(application)
    private val prefsRepo = FixLagPreferences(application)
    private val installedRepo = InstalledGamesRepository(application)
    private val networkMonitor = NetworkMonitor()
    private val cloudUserRepo = CloudUserRepository(application)
    private val cloudServerRepo = CloudServerRepository(application)
    private val redeemCodeRepo = RedeemCodeRepository(application)
    private val routingEngine = SmartRoutingEngine()
    private val healthMonitor = ServerHealthMonitor()
    private val connectivityWatcher = NetworkConnectivityWatcher(application)
    private var activeScoredRoute: ScoredRoute? = null

    private val _authUser = MutableStateFlow<FirebaseUser?>(Firebase.auth.currentUser)
    val authUser: StateFlow<FirebaseUser?> = _authUser.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        _authUser.value = auth.currentUser
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudServersFlow = _authUser
        .flatMapLatest { user ->
            cloudServerRepo.observeServers(user?.uid)
        }
        .onEach { records ->
            records.forEach { rec ->
                if (rec.regionId.isNotBlank()) {
                    healthMonitor.updateBackendTelemetry(
                        regionId = rec.regionId,
                        cpuPct = rec.cpuPct,
                        ramPct = rec.ramPct,
                        bandwidthMbps = rec.bandwidthMbps,
                        maxBandwidthMbps = rec.maxBandwidthMbps,
                        activeConnections = rec.activeConnections,
                        maxConnections = rec.maxConnections,
                        manuallyDisabled = !rec.enabled
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _installedGames = MutableStateFlow<List<GameEntry>>(emptyList())
    private val _metrics = MutableStateFlow(NetworkMetrics())
    private val _regionLatencies = MutableStateFlow<Map<String, Int?>>(emptyMap())
    private val _regionProbes = MutableStateFlow<Map<String, com.example.fixlag.engine.RouteProbeResult>>(emptyMap())
    private val _isProbingRegions = MutableStateFlow(false)
    val isProbingRegions: StateFlow<Boolean> = _isProbingRegions.asStateFlow()
    private val _isMeasuring = MutableStateFlow(false)
    private val _durationSec = MutableStateFlow(0L)
    private val _vpnGranted = MutableStateFlow(FixLagVpnService.isPermissionGranted(application))
    private val _selectedCategory = MutableStateFlow(GameCategory.ALL)
    private val _gameSearch = MutableStateFlow("")
    private val _selectedRegionTab = MutableStateFlow(0)
    private val _regionSearch = MutableStateFlow("")
    private val _selectedPlan = MutableStateFlow(SubscriptionPlanType.FREE_TRIAL)
    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _boostState = MutableStateFlow(BoostState())
    val boostState: StateFlow<BoostState> = _boostState.asStateFlow()
    private val _redeemState = MutableStateFlow(RedeemUiState())
    val redeemState: StateFlow<RedeemUiState> = _redeemState.asStateFlow()

    private var boostJob: Job? = null
    private var timerJob: Job? = null
    private var activeSessionStartedAt = 0L
    private var activeSessionPingSamples = mutableListOf<Int>()
    private var activeSessionJitterSamples = mutableListOf<Int>()
    private var activeSessionLossSamples = mutableListOf<Float>()

    val uiState: StateFlow<FixLagUiState> = combine(
        prefsRepo.preferencesFlow,
        db.myGameDao().observeMyGames(),
        db.favoriteRegionDao().observeFavoriteIds(),
        db.sessionDao().observeSessions(),
        _installedGames,
        FixLagVpnService.vpnState,
        FixLagVpnService.statusMessage,
        _metrics,
        _isMeasuring,
        _durationSec,
        _vpnGranted,
        _selectedCategory,
        _gameSearch,
        _selectedRegionTab,
        _regionSearch,
        _selectedPlan,
        _bannerMessage,
        cloudServersFlow,
        _regionLatencies,
        _regionProbes
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as StoredPreferences
        @Suppress("UNCHECKED_CAST")
        val myGames = values[1] as List<MyGameEntity>
        @Suppress("UNCHECKED_CAST")
        val favRegionIds = (values[2] as List<String>).toSet()
        @Suppress("UNCHECKED_CAST")
        val sessions = values[3] as List<ConnectionSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val installed = values[4] as List<GameEntry>
        val connState = values[5] as ConnectionState
        val statusMsg = values[6] as String
        val metrics = values[7] as NetworkMetrics
        val measuring = values[8] as Boolean
        val duration = values[9] as Long
        val vpnGranted = values[10] as Boolean
        val cat = values[11] as GameCategory
        val gSearch = values[12] as String
        val rTab = values[13] as Int
        val rSearch = values[14] as String
        val plan = values[15] as SubscriptionPlanType
        val banner = values[16] as String?
        @Suppress("UNCHECKED_CAST")
        val cloudServers = values[17] as List<CloudServerRecord>
        @Suppress("UNCHECKED_CAST")
        val regionLatencies = values[18] as Map<String, Int?>
        @Suppress("UNCHECKED_CAST")
        val regionProbes = values[19] as Map<String, com.example.fixlag.engine.RouteProbeResult>

        val myPkgSet = myGames.map { it.packageName }.toSet()
        val configuredServers = mergeConfiguredServers(prefs.remoteServersRaw, cloudServers)
        val mergedGames = mergeGames(FixLagCatalog.catalogGames, installed, myPkgSet)
        val cloudCountByRegion = cloudServers.filter { it.toRemoteServerConfigOrNull() != null }.groupingBy { it.regionId }.eachCount()
        val bestMeasuredRegionId = regionLatencies.entries
            .mapNotNull { (id, ms) -> ms?.let { id to it } }
            .minByOrNull { it.second }
            ?.first
        val mergedRegions = FixLagCatalog.sevenRegions.map { r ->
            val cfg = configuredServers[r.id]
            val pops = cloudCountByRegion[r.id] ?: if (cfg != null) 1 else 0
            val probe = regionProbes[r.id]
            r.copy(
                isFavorite = favRegionIds.contains(r.id),
                isRecommended = (bestMeasuredRegionId != null && r.id == bestMeasuredRegionId),
                endpointHost = cfg?.endpointHost,
                endpointPort = cfg?.endpointPort,
                availability = if (cfg != null) RegionAvailability.ONLINE else r.availability,
                activePops = pops,
                latencyMs = regionLatencies[r.id],
                jitterMs = probe?.jitterMs,
                packetLossPct = probe?.packetLossPct
            )
        }

        FixLagUiState(
            prefs = prefs,
            connectionState = connState,
            statusMessage = statusMsg,
            connectedDurationSec = duration,
            metrics = metrics,
            isMeasuring = measuring,
            vpnPermissionGranted = vpnGranted,
            games = mergedGames,
            regions = mergedRegions,
            sessions = sessions,
            selectedCategory = cat,
            gameSearchQuery = gSearch,
            selectedRegionTab = rTab,
            regionSearchQuery = rSearch,
            selectedPlanType = plan,
            bannerMessage = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FixLagUiState()
    )

    init {
        Firebase.auth.addAuthStateListener(authStateListener)
        connectivityWatcher.start()
        observeNetworkHandoffs()
        refreshInstalledGames()
        measureAllRegionsNow()
        observeCloudServerChanges()
        observeConnectionTimer()
        if (Firebase.auth.currentUser != null) {
            refreshVipExpiryFromCloud()
        }
    }

    private var lastServerEndpointSignature: String? = null

    private fun observeCloudServerChanges() {
        viewModelScope.launch {
            cloudServersFlow.collect { records ->
                val sig = records
                    .mapNotNull { rec ->
                        val cfg = rec.toRemoteServerConfigOrNull() ?: return@mapNotNull null
                        "${rec.regionId}:${cfg.endpointHost}:${cfg.endpointPort}"
                    }
                    .sorted()
                    .joinToString("|")
                if (lastServerEndpointSignature != null && sig != lastServerEndpointSignature) {
                    measureAllRegionsNow()
                }
                lastServerEndpointSignature = sig
            }
        }
    }

    override fun onCleared() {
        Firebase.auth.removeAuthStateListener(authStateListener)
        connectivityWatcher.stop()
        super.onCleared()
    }

    private fun observeNetworkHandoffs() {
        viewModelScope.launch {
            connectivityWatcher.networkState.collect { event ->
                if (event.changedTransport) {
                    ConnectionSecurityGuard.recordNetworkChange(
                        "Transport -> ${event.transport.name} (connected=${event.isConnected})"
                    )
                    if (event.isConnected) {
                        measureAllRegionsNow()
                        if (FixLagVpnService.vpnState.value == ConnectionState.CONNECTED) {
                            evaluateFailoverIfNeeded()
                        }
                    }
                }
            }
        }
    }

    private fun mergeConfiguredServers(
        localRaw: String,
        cloudRecords: List<CloudServerRecord> = cloudServersFlow.value
    ): Map<String, RemoteServerConfig> {
        val merged = mutableMapOf(
            "europe" to RemoteServerConfig(
                regionId = "europe",
                endpointHost = "138.199.6.181",
                endpointPort = 51820,
                publicKey = "kLP1kA+BuzvA6ecozP0c82I8u1aXkZmfMCxBZEqpNHY=",
                clientAddress = "10.2.0.2/32",
                dnsServers = "10.2.0.1,1.1.1.1"
            )
        )
        merged.putAll(RemoteServerConfig.deserializeAll(localRaw))
        // Cloud Firestore servers (free test nodes or paid nodes) override local defaults,
        // preferring enabled servers with lowest load ratio per region (and honoring disabled regions).
        cloudRecords
            .groupBy { it.regionId }
            .forEach { (regionId, nodes) ->
                val bestNode = nodes
                    .filter { it.toRemoteServerConfigOrNull() != null }
                    .minByOrNull { node ->
                        val max = node.maxConnections?.takeIf { it > 0 } ?: 100
                        val active = node.activeConnections ?: 0
                        active.toDouble() / max.toDouble()
                    }
                val cfg = bestNode?.toRemoteServerConfigOrNull()
                if (cfg != null) {
                    merged[regionId] = cfg
                } else {
                    merged.remove(regionId)
                }
            }
        return merged
    }

    fun measureAllRegionsNow() {
        if (_isProbingRegions.value) return
        viewModelScope.launch {
            _isProbingRegions.value = true
            val configuredServers = mergeConfiguredServers(uiState.value.prefs.remoteServersRaw)
            val latencyLock = Any()
            val updatedLatencies = _regionLatencies.value.toMutableMap()
            val updatedProbes = _regionProbes.value.toMutableMap()
            kotlinx.coroutines.coroutineScope {
                FixLagCatalog.sevenRegions.map { region ->
                    launch {
                        val cfg = configuredServers[region.id]
                        val probe = networkMonitor.measureRegionProbe(
                            regionId = region.id,
                            overrideHost = cfg?.endpointHost,
                            overridePort = cfg?.endpointPort
                        )
                        routingEngine.recordProbe(probe)
                        healthMonitor.recordProbeOutcome(region.id, probe.isReachable)
                        synchronized(latencyLock) {
                            updatedLatencies[region.id] = probe.pingMs
                            updatedProbes[region.id] = probe
                            _regionLatencies.value = updatedLatencies.toMap()
                            _regionProbes.value = updatedProbes.toMap()
                        }
                    }
                }
            }
            // Keep Home metrics aligned with the selected region after probing all regions
            val activeRegionId = uiState.value.prefs.selectedRegionId
            val matchingProbe = if (activeRegionId != "auto") {
                updatedProbes[activeRegionId]
            } else {
                updatedProbes.values.filter { it.isReachable && it.pingMs != null }.minByOrNull { it.pingMs ?: Int.MAX_VALUE }
            }
            if (matchingProbe != null) {
                _metrics.value = _metrics.value.copy(
                    pingMs = matchingProbe.pingMs,
                    jitterMs = matchingProbe.jitterMs,
                    packetLossPct = matchingProbe.packetLossPct,
                    isMeasured = true,
                    probeTarget = matchingProbe.serverHost?.let { "$it:${matchingProbe.serverPort ?: 443}" }
                        ?: matchingProbe.regionId,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            }
            _isProbingRegions.value = false
        }
    }

    private fun mergeGames(
        catalog: List<GameEntry>,
        installed: List<GameEntry>,
        myGamePackages: Set<String>
    ): List<GameEntry> {
        val installedByPkg = installed.associateBy { it.packageName }
        val result = catalog.map { entry ->
            val inst = installedByPkg[entry.packageName]
            entry.copy(
                title = inst?.title ?: entry.title,
                isInstalled = inst != null,
                isMyGame = myGamePackages.contains(entry.packageName)
            )
        }.toMutableList()

        val catalogPkgs = catalog.map { it.packageName }.toSet()
        installed.filter { !catalogPkgs.contains(it.packageName) }.forEach { extra ->
            result.add(extra.copy(isMyGame = myGamePackages.contains(extra.packageName)))
        }
        return result
    }

    fun getAppIcon(packageName: String): Drawable? = installedRepo.getAppIcon(packageName)

    fun refreshInstalledGames() {
        viewModelScope.launch {
            _installedGames.value = installedRepo.discoverInstalledApps()
        }
    }

    fun refreshVpnPermission() {
        _vpnGranted.value = FixLagVpnService.isPermissionGranted(context)
    }

    fun measureNetworkNow(targetRegionId: String? = null) {
        if (_isMeasuring.value) return
        viewModelScope.launch {
            _isMeasuring.value = true
            val st = uiState.value
            val requestedRegionId = targetRegionId ?: st.prefs.selectedRegionId
            val resolvedRegionId = if (requestedRegionId == "auto") {
                _regionProbes.value.values
                    .filter { it.isReachable && it.pingMs != null }
                    .minByOrNull { it.pingMs ?: Int.MAX_VALUE }
                    ?.regionId
                    ?: "auto"
            } else {
                requestedRegionId
            }
            val configuredServers = mergeConfiguredServers(st.prefs.remoteServersRaw)
            val cfg = if (resolvedRegionId != "auto") configuredServers[resolvedRegionId] else null
            val result = networkMonitor.measureForRegion(
                regionId = resolvedRegionId,
                overrideHost = cfg?.endpointHost,
                overridePort = cfg?.endpointPort,
                sampleCount = 6,
                timeoutMs = 1500
            )
            _metrics.value = result
            if (resolvedRegionId != "auto") {
                val existing = _regionProbes.value[resolvedRegionId]
                _regionLatencies.value = _regionLatencies.value + (resolvedRegionId to result.pingMs)
                if (existing != null) {
                    _regionProbes.value = _regionProbes.value + (
                        resolvedRegionId to existing.copy(
                            pingMs = result.pingMs,
                            jitterMs = result.jitterMs,
                            packetLossPct = result.packetLossPct,
                            isReachable = result.pingMs != null
                        )
                    )
                }
            }
            if (FixLagVpnService.vpnState.value == ConnectionState.CONNECTED) {
                result.pingMs?.let { activeSessionPingSamples.add(it) }
                result.jitterMs?.let { activeSessionJitterSamples.add(it) }
                result.packetLossPct?.let { activeSessionLossSamples.add(it) }
            }
            _isMeasuring.value = false
        }
    }

    private fun observeConnectionTimer() {
        viewModelScope.launch {
            FixLagVpnService.vpnState.collect { state ->
                when (state) {
                    ConnectionState.CONNECTED, ConnectionState.GAME_LAUNCHED -> {
                        if (activeSessionStartedAt == 0L) {
                            activeSessionStartedAt = System.currentTimeMillis()
                            activeSessionPingSamples.clear()
                            activeSessionJitterSamples.clear()
                            activeSessionLossSamples.clear()
                        }
                        timerJob?.cancel()
                        timerJob = viewModelScope.launch {
                            while (isActive) {
                                val since = FixLagVpnService.connectedSinceMs.value
                                _durationSec.value = if (since > 0L) {
                                    ((System.currentTimeMillis() - since) / 1000L).coerceAtLeast(0L)
                                } else 0L
                                if (_durationSec.value > 0L && _durationSec.value % 12L == 0L) {
                                    measureNetworkNow()
                                }
                                if (_durationSec.value > 0L && _durationSec.value % 24L == 0L) {
                                    evaluateFailoverIfNeeded()
                                }
                                delay(1000L)
                            }
                        }
                    }
                    ConnectionState.DISCONNECTED, ConnectionState.FAILED, ConnectionState.SERVER_NOT_CONFIGURED -> {
                        if (activeSessionStartedAt > 0L) {
                            val finishedDur = ((System.currentTimeMillis() - activeSessionStartedAt) / 1000L).coerceAtLeast(1L)
                            val st = uiState.value
                            val region = st.selectedRegion
                            db.sessionDao().insertSession(
                                ConnectionSessionEntity(
                                    gamePackage = st.selectedGame.packageName,
                                    gameTitle = st.selectedGame.title,
                                    regionId = region?.id ?: "auto",
                                    regionName = region?.localizedName(st.prefs.language) ?: "Auto Region",
                                    serverId = if (region?.endpointHost != null) "${region.shortCode}-POP-1" else "LOCAL-TUN",
                                    startedAtMs = activeSessionStartedAt,
                                    durationSec = finishedDur,
                                    avgPingMs = activeSessionPingSamples.takeIf { it.isNotEmpty() }?.average()?.toInt()
                                        ?: st.metrics.pingMs,
                                    avgJitterMs = activeSessionJitterSamples.takeIf { it.isNotEmpty() }?.average()?.toInt()
                                        ?: st.metrics.jitterMs,
                                    packetLossPct = activeSessionLossSamples.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                                        ?: st.metrics.packetLossPct,
                                    resultStatus = if (state == ConnectionState.FAILED) "Failed" else "Completed"
                                )
                            )
                            activeSessionStartedAt = 0L
                        }
                        timerJob?.cancel()
                        _durationSec.value = 0L
                    }
                    else -> Unit
                }
            }
        }
    }

    fun startVpnConnection() {
        boostJob?.cancel()
        boostJob = viewModelScope.launch {
            val st = uiState.value
            val selectedGame = st.selectedGame
            val regionLabel = st.selectedRegion?.let {
                "${it.shortCode} · ${it.localizedName(st.prefs.language)}"
            } ?: "Auto Server"

            // Step 1: Testing selected server & measuring live network
            _boostState.value = BoostState(
                active = true,
                progressPct = 5,
                statusLabel = "Testing $regionLabel..."
            )
            FixLagVpnService.setStatusOverride(
                ConnectionState.TESTING_SERVERS,
                "Testing $regionLabel..."
            )
            measureNetworkNow()

            val candidateRegions = if (st.prefs.selectedRegionId == "auto") {
                st.regions.filter { !it.endpointHost.isNullOrBlank() && (it.endpointPort ?: 0) > 0 }
            } else {
                listOfNotNull(st.selectedRegion).filter {
                    !it.endpointHost.isNullOrBlank() && (it.endpointPort ?: 0) > 0
                }
            }

            // Animate smoothly from 5% -> 40%
            for (pct in 8..40 step 4) {
                delay(45L)
                _boostState.value = BoostState(
                    active = true,
                    progressPct = pct,
                    statusLabel = "Testing $regionLabel..."
                )
            }

            // Step 2: Selecting best route & probing configured WireGuard endpoints if present
            _boostState.value = BoostState(
                active = true,
                progressPct = 44,
                statusLabel = "Optimizing route..."
            )
            FixLagVpnService.setStatusOverride(
                ConnectionState.SELECTING_BEST_ROUTE,
                "Optimizing route..."
            )

            val configuredServers = mergeConfiguredServers(st.prefs.remoteServersRaw)
            val probes = candidateRegions.mapNotNull { region ->
                val host = region.endpointHost ?: return@mapNotNull null
                val port = region.endpointPort ?: return@mapNotNull null
                val probe = networkMonitor.measureRegionProbe(
                    regionId = region.id,
                    overrideHost = host,
                    overridePort = port
                )
                routingEngine.recordProbe(probe)
                healthMonitor.recordProbeOutcome(region.id, probe.isReachable)
                if (probe.isReachable) probe else null
            }

            for (pct in 48..72 step 4) {
                delay(45L)
                _boostState.value = BoostState(
                    active = true,
                    progressPct = pct,
                    statusLabel = "Boosting ${selectedGame.title}..."
                )
            }

            // Step 3: Start real VpnService tunnel using SmartRoutingEngine best score & PUBG split tunneling
            val bestScored = routingEngine.selectBestRoute(probes, healthMonitor)
            val bestRegion = bestScored?.let { scored ->
                st.regions.firstOrNull { it.id == scored.regionId }
            }
            val hasClientKey = FixLagVpnService.hasConfiguredClientKey()
            val canStartVpn = bestRegion != null &&
                hasClientKey &&
                FixLagVpnService.isPermissionGranted(context)
            var vpnStartDispatched = false
            if (canStartVpn && bestRegion != null) {
                activeScoredRoute = bestScored
                routingEngine.markRouteSwitched()
                val activeLabel = "${bestRegion.shortCode} · ${bestRegion.localizedName(st.prefs.language)}"
                val allowed = PubgTrafficOptimizer.buildAllowedPackagesForSplitTunnel(
                    selectedGame = selectedGame,
                    installedGames = st.games,
                    universalRouting = st.prefs.universalRouting,
                    appPackageName = context.packageName
                )
                val serverCfg = configuredServers[bestRegion.id]
                vpnStartDispatched = FixLagVpnService.start(
                    context = context,
                    allowedPackages = allowed,
                    regionLabel = activeLabel,
                    gameLabel = selectedGame.title,
                    universalRouting = st.prefs.universalRouting,
                    endpointHost = bestRegion.endpointHost,
                    endpointPort = bestRegion.endpointPort ?: 51820,
                    regionId = bestRegion.id,
                    dnsLeakProtection = true,
                    killSwitchEnabled = true,
                    publicKey = serverCfg?.publicKey,
                    clientAddress = serverCfg?.clientAddress ?: "10.2.0.2/32",
                    dnsServers = serverCfg?.dnsServers ?: "10.2.0.1,1.1.1.1"
                )
            } else if (bestRegion != null && !hasClientKey) {
                val msg = if (st.prefs.language == AppLanguage.ARABIC) {
                    "مفتاح خادم VPN غير مُعد بعد — تم تفعيل تسريع اللعبة فقط"
                } else {
                    "VPN key not configured yet — Game Boost activated only"
                }
                showBanner(msg)
            }

            // Step 4: Activate real Android Game Booster (low-latency Wi-Fi lock + silent DND + RAM check)
            val snapshot = com.example.fixlag.data.GameBoosterManager.activateGameBoost(
                context = context,
                enableDnd = st.prefs.gameFocusDnd
            )
            val availGb = String.format("%.1f", snapshot.availableRamMb / 1024.0)
            val boostMsg = if (snapshot.lowLatencyWifiActive) {
                "Low-Latency Wi-Fi ON · ${availGb}GB free"
            } else {
                "Launching ${selectedGame.title} · ${availGb}GB free"
            }
            if (!vpnStartDispatched) {
                FixLagVpnService.setStatusOverride(
                    ConnectionState.PREPARING_GAME,
                    boostMsg
                )
            }
            for (pct in 76..100 step 4) {
                delay(40L)
                _boostState.value = BoostState(
                    active = true,
                    progressPct = pct,
                    statusLabel = if (pct >= 92) "Launching ${selectedGame.title}..." else boostMsg
                )
            }
            delay(220L)
            _boostState.value = BoostState(active = false, progressPct = 0, statusLabel = "")

            // Auto-launch the selected game immediately via Android PackageManager (enabled by default)
            if (st.prefs.autoLaunchGame) {
                launchSelectedGame(isAutoLaunch = true)
            }

            if (!vpnStartDispatched && !FixLagVpnService.isRemoteVerified.value) {
                if (!hasClientKey && bestRegion != null) {
                    FixLagVpnService.setStatusOverride(
                        ConnectionState.SERVER_NOT_CONFIGURED,
                        if (st.prefs.language == AppLanguage.ARABIC) {
                            "مفتاح خادم VPN غير مُعد بعد · تم تفعيل تسريع اللعبة"
                        } else {
                            "VPN key missing · Game Boost ready (${availGb}GB free RAM)"
                        }
                    )
                } else {
                    FixLagVpnService.setStatusOverride(
                        ConnectionState.DISCONNECTED,
                        "Game Boost ready · ${availGb}GB free RAM"
                    )
                }
            }
        }
    }

    fun registerRemoteServer(
        regionId: String,
        endpointHost: String,
        endpointPort: Int,
        publicKey: String
    ) {
        viewModelScope.launch {
            val cfg = RemoteServerConfig(
                regionId = regionId,
                endpointHost = endpointHost.trim(),
                endpointPort = endpointPort,
                publicKey = publicKey.trim()
            )
            if (!cfg.isValid()) {
                showBanner("Invalid endpoint host, port (1-65535), or WireGuard public key.")
                return@launch
            }
            val current = RemoteServerConfig.deserializeAll(uiState.value.prefs.remoteServersRaw).toMutableMap()
            current[regionId] = cfg
            prefsRepo.saveRemoteServersRaw(RemoteServerConfig.serializeAll(current))
            val latency = RemoteServerHealthChecker.checkServerLatencyMs(cfg.endpointHost, cfg.endpointPort)
            if (latency != null) {
                showBanner("Server saved · Reachable (${latency} ms)")
            } else {
                showBanner("Server saved · Endpoint did not respond to TCP health check yet")
            }
            if (FixLagVpnService.vpnState.value == ConnectionState.SERVER_NOT_CONFIGURED) {
                FixLagVpnService.setStatusOverride(ConnectionState.DISCONNECTED, "Ready")
            }
        }
    }

    fun removeRemoteServer(regionId: String) {
        viewModelScope.launch {
            val current = RemoteServerConfig.deserializeAll(uiState.value.prefs.remoteServersRaw).toMutableMap()
            current.remove(regionId)
            prefsRepo.saveRemoteServersRaw(RemoteServerConfig.serializeAll(current))
            showBanner("Removed remote server configuration")
        }
    }

    /**
     * Launches the selected Android game using native PackageManager.getLaunchIntentForPackage().
     * Only sets GAME_LAUNCHED when Android accepts the startActivity request.
     * Never interrupts the background VPN service.
     */
    fun launchSelectedGame(isAutoLaunch: Boolean = false) {
        val game = uiState.value.selectedGame
        val pm = context.packageManager
        val launchIntent = runCatching { pm.getLaunchIntentForPackage(game.packageName) }.getOrNull()

        if (launchIntent == null) {
            val msg = "${game.title} is not installed or cannot be launched on this device."
            showBanner(msg)
            if (isAutoLaunch && FixLagVpnService.isRemoteVerified.value) {
                FixLagVpnService.setStatusOverride(ConnectionState.CONNECTED, msg)
            }
            return
        }

        val currentState = FixLagVpnService.vpnState.value
        val preserveTunnelState = currentState == ConnectionState.ESTABLISHING_VPN ||
            currentState == ConnectionState.VERIFYING_ROUTING ||
            currentState == ConnectionState.SERVER_NOT_CONFIGURED ||
            currentState == ConnectionState.FAILED

        if (isAutoLaunch && !preserveTunnelState) {
            FixLagVpnService.setStatusOverride(
                ConnectionState.LAUNCHING_GAME,
                "LAUNCHING GAME: ${game.title}..."
            )
        }

        launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching {
            context.startActivity(launchIntent)
        }

        launched.onSuccess {
            if (FixLagVpnService.isRemoteVerified.value) {
                FixLagVpnService.setStatusOverride(
                    ConnectionState.GAME_LAUNCHED,
                    "GAME LAUNCHED: ${game.title} · VPN active in background"
                )
            } else if (!preserveTunnelState) {
                showBanner("Launched ${game.title} (VPN not connected)")
            }
        }.onFailure { err ->
            val reason = err.message ?: "Android blocked background activity launch"
            showBanner("Tap OPEN GAME to launch ${game.title}: $reason")
            if (isAutoLaunch && FixLagVpnService.isRemoteVerified.value) {
                FixLagVpnService.setStatusOverride(
                    ConnectionState.CONNECTED,
                    "User interaction required — tap OPEN GAME to launch ${game.title}."
                )
            }
        }
    }

    /**
     * Background Automatic Failover with anti-flapping hysteresis.
     * Only switches servers when current route degrades severely or a significantly
     * better healthy server exists after cooldown.
     */
    private fun evaluateFailoverIfNeeded() {
        val st = uiState.value
        if (st.connectionState != ConnectionState.CONNECTED) return
        if (!FixLagVpnService.hasConfiguredClientKey()) return
        val configuredServers = mergeConfiguredServers(st.prefs.remoteServersRaw)
        if (configuredServers.size < 2) return

        viewModelScope.launch {
            val activeId = FixLagVpnService.activeRegionId.value ?: return@launch
            val probes = configuredServers.values.mapNotNull { cfg ->
                if (!cfg.isValid()) return@mapNotNull null
                val probe = networkMonitor.measureRegionProbe(
                    regionId = cfg.regionId,
                    overrideHost = cfg.endpointHost,
                    overridePort = cfg.endpointPort
                )
                routingEngine.recordProbe(probe)
                healthMonitor.recordProbeOutcome(cfg.regionId, probe.isReachable)
                probe
            }
            val currentProbe = probes.firstOrNull { it.regionId == activeId }
            val currentScored = currentProbe?.let {
                routingEngine.scoreRoute(
                    it,
                    healthPenalty = healthMonitor.getHealthPenalty(activeId),
                    loadPenalty = healthMonitor.getLoadPenalty(activeId)
                )
            } ?: activeScoredRoute
            val bestCandidate = routingEngine.selectBestRoute(probes, healthMonitor) ?: return@launch

            if (routingEngine.shouldFailover(currentScored, bestCandidate)) {
                val targetRegion = st.regions.firstOrNull { it.id == bestCandidate.regionId } ?: return@launch
                val targetCfg = configuredServers[bestCandidate.regionId] ?: return@launch
                activeScoredRoute = bestCandidate
                routingEngine.markRouteSwitched()
                ConnectionSecurityGuard.recordFailover(activeId, bestCandidate.regionId)

                val allowed = PubgTrafficOptimizer.buildAllowedPackagesForSplitTunnel(
                    selectedGame = st.selectedGame,
                    installedGames = st.games,
                    universalRouting = st.prefs.universalRouting,
                    appPackageName = context.packageName
                )
                FixLagVpnService.start(
                    context = context,
                    allowedPackages = allowed,
                    regionLabel = "${targetRegion.shortCode} · ${targetRegion.localizedName(st.prefs.language)}",
                    gameLabel = st.selectedGame.title,
                    universalRouting = st.prefs.universalRouting,
                    endpointHost = targetCfg.endpointHost,
                    endpointPort = targetCfg.endpointPort,
                    regionId = targetRegion.id,
                    dnsLeakProtection = true,
                    killSwitchEnabled = true,
                    publicKey = targetCfg.publicKey,
                    clientAddress = targetCfg.clientAddress,
                    dnsServers = targetCfg.dnsServers
                )
            }
        }
    }

    fun stopVpnConnection() {
        boostJob?.cancel()
        activeScoredRoute = null
        _boostState.value = BoostState(active = false, progressPct = 0, statusLabel = "")
        com.example.fixlag.data.GameBoosterManager.deactivateGameBoost(context)
        FixLagVpnService.stop(context)
    }

    fun setGameFocusDnd(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setGameFocusDnd(enabled)
            if (enabled && !com.example.fixlag.data.GameFocusManager.hasPolicyAccess(context)) {
                com.example.fixlag.data.GameFocusManager.openPolicySettings(context)
                showBanner("Allow Do Not Disturb access so FIX LAG can silence interruptions while gaming.")
            } else if (!enabled) {
                com.example.fixlag.data.GameFocusManager.restorePreviousFilter(context)
            }
        }
    }

    fun selectGame(game: GameEntry) {
        viewModelScope.launch { prefsRepo.setSelectedGame(game.packageName) }
    }

    fun toggleMyGame(game: GameEntry) {
        viewModelScope.launch {
            if (game.isMyGame) {
                db.myGameDao().removeMyGame(game.packageName)
                showBanner("Removed ${game.title} from My Games")
            } else {
                db.myGameDao().addMyGame(MyGameEntity(game.packageName, game.title))
                showBanner("Added ${game.title} to My Games")
            }
        }
    }

    fun selectRegion(regionId: String) {
        viewModelScope.launch {
            prefsRepo.setSelectedRegion(regionId)
            val cached = if (regionId != "auto") {
                _regionProbes.value[regionId]
            } else {
                _regionProbes.value.values
                    .filter { it.isReachable && it.pingMs != null }
                    .minByOrNull { it.pingMs ?: Int.MAX_VALUE }
            }
            if (cached != null) {
                _metrics.value = _metrics.value.copy(
                    pingMs = cached.pingMs,
                    jitterMs = cached.jitterMs,
                    packetLossPct = cached.packetLossPct,
                    isMeasured = true,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            }
            measureNetworkNow(targetRegionId = regionId)
        }
    }

    fun toggleFavoriteRegion(regionId: String, currentlyFav: Boolean) {
        viewModelScope.launch {
            if (currentlyFav) {
                db.favoriteRegionDao().removeFavorite(regionId)
            } else {
                db.favoriteRegionDao().addFavorite(FavoriteRegionEntity(regionId))
            }
        }
    }

    fun setGameCategory(category: GameCategory) { _selectedCategory.value = category }
    fun setGameSearch(query: String) { _gameSearch.value = query }
    fun setRegionTab(tab: Int) { _selectedRegionTab.value = tab }
    fun setRegionSearch(query: String) { _regionSearch.value = query }
    fun selectPlan(plan: SubscriptionPlanType) { _selectedPlan.value = plan }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(lang) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkMode(enabled) }
    }

    fun setAutoConnect(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoConnect(enabled) }
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNotifications(enabled) }
    }

    fun setStartOnBoot(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setStartOnBoot(enabled) }
    }

    fun setUniversalRouting(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setUniversalRouting(enabled) }
    }

    fun setAutoLaunchGame(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoLaunchGame(enabled) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefsRepo.completeOnboarding() }
    }

    fun completeWelcome() {
        viewModelScope.launch { prefsRepo.completeWelcome() }
    }

    fun onGoogleSignInSuccess(user: FirebaseUser) {
        _authUser.value = user
        viewModelScope.launch {
            val displayName = user.displayName?.trim().takeIf { !it.isNullOrBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Player"
            val email = user.email?.trim().orEmpty()
            prefsRepo.signInLocal(displayName, email)

            val favIds = uiState.value.regions.filter { it.isFavorite }.map { it.id }
            val myGamePkgs = uiState.value.games.filter { it.isMyGame }.map { it.packageName }
            cloudUserRepo.syncUserProfile(
                user = user,
                favoriteRegionIds = favIds,
                myGamePackages = myGamePkgs
            )
            refreshVipExpiryFromCloud()
            showBanner("Signed in with Google: $displayName")
        }
    }

    fun onGoogleSignOutComplete() {
        _authUser.value = null
        _redeemState.value = RedeemUiState()
        viewModelScope.launch {
            prefsRepo.signOut()
            showBanner("Signed out")
        }
    }

    fun refreshVipExpiryFromCloud() {
        viewModelScope.launch {
            redeemCodeRepo.fetchComputedVipExpiryMs().onSuccess { computedExpiry ->
                prefsRepo.setVipExpiresAtMs(computedExpiry)
            }
        }
    }

    fun redeemPromoCode(rawCode: String) {
        if (_redeemState.value.isLoading) return
        viewModelScope.launch {
            _redeemState.value = RedeemUiState(isLoading = true)
            val currentPrefs = uiState.value.prefs
            val result = redeemCodeRepo.redeemCode(
                rawCode = rawCode,
                currentActiveExpiryMs = currentPrefs.vipExpiresAtMs
            )
            result.onSuccess { outcome ->
                prefsRepo.setVipExpiresAtMs(outcome.newVipExpiresAtMs)
                _redeemState.value = RedeemUiState(
                    isLoading = false,
                    successDays = outcome.durationDays,
                    successCode = outcome.code
                )
            }.onFailure { err ->
                val code = (err as? RedeemException)?.errorCode
                    ?: RedeemErrorCode.NETWORK_OR_PERMISSION
                _redeemState.value = RedeemUiState(
                    isLoading = false,
                    errorCode = code
                )
            }
        }
    }

    fun clearRedeemFeedback() {
        _redeemState.value = RedeemUiState()
    }

    fun activateFreeTrial() {
        viewModelScope.launch {
            val started = prefsRepo.activateFreeTrial()
            if (started) {
                showBanner("3-Day Free Trial activated!")
            } else {
                showBanner("Your 3-day free trial was already used. Please choose a plan.")
            }
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch { db.sessionDao().deleteSession(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { db.sessionDao().clearAll() }
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }
}
