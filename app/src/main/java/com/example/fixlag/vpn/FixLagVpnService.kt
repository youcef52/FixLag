package com.example.fixlag.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.fixlag.data.ConnectionState
import com.example.fixlag.engine.ConnectionSecurityGuard
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import com.wireguard.config.InetEndpoint
import com.wireguard.config.InetNetwork
import com.wireguard.config.Interface
import com.wireguard.config.Peer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.InetAddress

/**
 * Android Foreground VPN Service powered by official WireGuard GoBackend.
 *
 * Strictly enforces honest infrastructure & verification reporting:
 * - Never fakes a connection: only transitions to [ConnectionState.CONNECTED] and
 *   [isRemoteVerified] = true after WireGuard reports a live remote handshake / RX bytes.
 * - Requires a valid remote endpoint, server WireGuard public key, and client private key
 *   (injected via Secrets/BuildConfig.WG_TEST_PRIVATE_KEY for testing).
 * - Guarantees foreground notification promotion immediately on ACTION_CONNECT so Android
 *   never raises ForegroundServiceDidNotStartInTimeException.
 */
class FixLagVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var connectJob: Job? = null
    private var goBackend: GoBackend? = null

    private val fixLagTunnel = object : Tunnel {
        override fun getName(): String = "fixlag_wg"
        override fun onStateChange(newState: Tunnel.State) {
            if (newState == Tunnel.State.DOWN && _vpnState.value == ConnectionState.CONNECTED) {
                _vpnState.value = ConnectionState.DISCONNECTED
                _isRemoteVerified.value = false
                _connectedSinceMs.value = 0L
                _statusMessage.value = "Tunnel closed"
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        return when (intent.action) {
            ACTION_DISCONNECT -> {
                stopTunnel()
                START_NOT_STICKY
            }
            ACTION_CONNECT -> {
                val allowedPackages = intent.getStringArrayListExtra(EXTRA_ALLOWED_PACKAGES) ?: arrayListOf()
                val regionId = intent.getStringExtra(EXTRA_REGION_ID)
                val regionLabel = intent.getStringExtra(EXTRA_REGION_LABEL) ?: "Auto Region"
                val gameLabel = intent.getStringExtra(EXTRA_GAME_LABEL) ?: "All Games"
                val universal = intent.getBooleanExtra(EXTRA_UNIVERSAL_ROUTING, false)
                val endpointHost = intent.getStringExtra(EXTRA_ENDPOINT_HOST)
                val endpointPort = intent.getIntExtra(EXTRA_ENDPOINT_PORT, 0)
                val dnsLeakProtection = intent.getBooleanExtra(EXTRA_DNS_LEAK_PROTECTION, true)
                val killSwitchEnabled = intent.getBooleanExtra(EXTRA_KILL_SWITCH, true)
                val publicKey = intent.getStringExtra(EXTRA_PUBLIC_KEY)
                val clientAddress = intent.getStringExtra(EXTRA_CLIENT_ADDRESS) ?: "10.2.0.2/32"
                val dnsServers = intent.getStringExtra(EXTRA_DNS_SERVERS) ?: "10.2.0.1,1.1.1.1"

                // Always promote to foreground immediately after startForegroundService()
                // to avoid ForegroundServiceDidNotStartInTimeException on Android 8–16.
                ensureForeground(gameLabel, regionLabel)

                val started = startTunnel(
                    allowedPackages = allowedPackages,
                    regionId = regionId,
                    regionLabel = regionLabel,
                    universal = universal,
                    endpointHost = endpointHost,
                    endpointPort = endpointPort,
                    dnsLeakProtection = dnsLeakProtection,
                    killSwitchEnabled = killSwitchEnabled,
                    publicKey = publicKey,
                    clientAddress = clientAddress,
                    dnsServers = dnsServers
                )
                if (started) START_STICKY else START_NOT_STICKY
            }
            else -> {
                stopForegroundSafely()
                stopSelf()
                START_NOT_STICKY
            }
        }
    }

    private fun startTunnel(
        allowedPackages: List<String>,
        regionId: String?,
        regionLabel: String,
        universal: Boolean,
        endpointHost: String?,
        endpointPort: Int,
        dnsLeakProtection: Boolean,
        killSwitchEnabled: Boolean,
        publicKey: String?,
        clientAddress: String,
        dnsServers: String
    ): Boolean {
        connectJob?.cancel()
        val setupStartMs = System.currentTimeMillis()
        ConnectionSecurityGuard.recordAttempt(regionId)

        if (endpointHost.isNullOrBlank() || endpointPort !in 1..65535) {
            failStart(
                ConnectionState.SERVER_NOT_CONFIGURED,
                "SERVER NOT CONFIGURED: No verified remote VPN endpoint for $regionLabel.",
                regionId
            )
            return false
        }

        val serverKey = publicKey?.trim().orEmpty()
        if (!ConnectionSecurityGuard.isValidWireGuardPublicKey(serverKey)) {
            failStart(
                ConnectionState.FAILED,
                "Invalid WireGuard server public key format.",
                regionId
            )
            return false
        }

        if (!hasConfiguredClientKey()) {
            failStart(
                ConnectionState.SERVER_NOT_CONFIGURED,
                "VPN private key is not configured yet (WG_TEST_PRIVATE_KEY).",
                regionId
            )
            return false
        }
        val clientPrivateKey = BuildConfig.WG_TEST_PRIVATE_KEY.trim()

        _vpnState.value = ConnectionState.ESTABLISHING_VPN
        _statusMessage.value = "Establishing WireGuard tunnel to $endpointHost:$endpointPort ($regionLabel)..."

        connectJob = serviceScope.launch {
            var activeBackend: GoBackend? = null
            try {
                val backend = goBackend ?: GoBackend(applicationContext).also {
                    goBackend = it
                }
                activeBackend = backend

                // Ensure clean previous state
                runCatching { backend.setState(fixLagTunnel, Tunnel.State.DOWN, null) }

                val ifaceBuilder = Interface.Builder()
                    .parsePrivateKey(clientPrivateKey)
                    .setMtu(1420)

                val parsedAddresses = clientAddress.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .ifEmpty { listOf("10.2.0.2/32") }
                parsedAddresses.forEach { cidr ->
                    ifaceBuilder.addAddress(InetNetwork.parse(cidr))
                }

                if (dnsLeakProtection) {
                    val safeDns = dnsServers.split(",")
                        .map { it.trim() }
                        .filter { ConnectionSecurityGuard.isSafeDnsServer(it) }
                        .ifEmpty { ConnectionSecurityGuard.DEFAULT_SECURE_DNS }
                    safeDns.forEach { dns ->
                        ifaceBuilder.addDnsServer(InetAddress.getByName(dns))
                    }
                }

                val appliedPackages = mutableSetOf<String>()
                if (!universal && allowedPackages.isNotEmpty()) {
                    allowedPackages.forEach { pkg ->
                        if (pkg != packageName) {
                            val ok = runCatching { ifaceBuilder.includeApplication(pkg) }.isSuccess
                            if (ok) appliedPackages.add(pkg)
                        }
                    }
                }
                if (appliedPackages.isEmpty()) {
                    runCatching { ifaceBuilder.excludeApplication(packageName) }
                    appliedPackages.add(ALL_APPS_ROUTED)
                }

                val peerBuilder = Peer.Builder()
                    .parsePublicKey(serverKey)
                    .setEndpoint(InetEndpoint.parse("${endpointHost.trim()}:$endpointPort"))
                    .addAllowedIp(InetNetwork.parse("0.0.0.0/0"))
                    .setPersistentKeepalive(25)

                val wgConfig = Config.Builder()
                    .setInterface(ifaceBuilder.build())
                    .addPeer(peerBuilder.build())
                    .build()

                backend.setState(fixLagTunnel, Tunnel.State.UP, wgConfig)

                _routedPackages.value = appliedPackages
                _activeRegionId.value = regionId
                _killSwitchEngaged.value = killSwitchEnabled
                _vpnState.value = ConnectionState.VERIFYING_ROUTING
                _statusMessage.value = "Verifying WireGuard handshake with $endpointHost..."

                // Wait for real WireGuard cryptographic handshake (latestHandshakeEpochMillis > 0 or rxBytes > 0)
                var handshakeVerified = false
                val deadlineMs = System.currentTimeMillis() + HANDSHAKE_TIMEOUT_MS
                while (isActive && System.currentTimeMillis() < deadlineMs) {
                    val stats = runCatching { backend.getStatistics(fixLagTunnel) }.getOrNull()
                    if (stats != null) {
                        val hasHandshake = stats.peers().any { pk ->
                            (stats.peer(pk)?.latestHandshakeEpochMillis ?: 0L) > 0L
                        }
                        if (hasHandshake || stats.totalRx() > 0L) {
                            handshakeVerified = true
                            break
                        }
                    }
                    delay(350L)
                }

                if (handshakeVerified) {
                    _isRemoteVerified.value = true
                    _connectedSinceMs.value = System.currentTimeMillis()
                    _vpnState.value = ConnectionState.CONNECTED
                    _statusMessage.value = "Connected · $regionLabel"
                    ConnectionSecurityGuard.recordSuccess(System.currentTimeMillis() - setupStartMs, regionId)
                } else {
                    runCatching { backend.setState(fixLagTunnel, Tunnel.State.DOWN, null) }
                    failStart(
                        ConnectionState.FAILED,
                        "WireGuard handshake timed out ($endpointHost:$endpointPort). Check network or key.",
                        regionId
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                runCatching { activeBackend?.setState(fixLagTunnel, Tunnel.State.DOWN, null) }
                failStart(
                    ConnectionState.FAILED,
                    "WireGuard error: ${err.message ?: "Unable to establish tunnel"}",
                    regionId
                )
            }
        }
        return true
    }

    private fun ensureForeground(gameLabel: String, regionLabel: String) {
        runCatching { createNotificationChannel() }
        val notification = buildNotification(gameLabel, regionLabel)
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIF_ID, notification, fgType)
        }
    }

    private fun stopForegroundSafely() {
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    private fun failStart(state: ConnectionState, message: String, regionId: String?) {
        _vpnState.value = state
        _isRemoteVerified.value = false
        _routedPackages.value = emptySet()
        _activeRegionId.value = null
        _killSwitchEngaged.value = false
        _connectedSinceMs.value = 0L
        _statusMessage.value = message
        ConnectionSecurityGuard.recordFailure(message, regionId)
        stopForegroundSafely()
        stopSelf()
    }

    private fun stopTunnel() {
        connectJob?.cancel()
        connectJob = null
        runCatching { goBackend?.setState(fixLagTunnel, Tunnel.State.DOWN, null) }
        _vpnState.value = ConnectionState.DISCONNECTED
        _isRemoteVerified.value = false
        _routedPackages.value = emptySet()
        _activeRegionId.value = null
        _killSwitchEngaged.value = false
        _connectedSinceMs.value = 0L
        _statusMessage.value = "Disconnected"
        stopForegroundSafely()
        stopSelf()
    }

    override fun onDestroy() {
        connectJob?.cancel()
        runCatching { goBackend?.setState(fixLagTunnel, Tunnel.State.DOWN, null) }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onRevoke() {
        stopTunnel()
        super.onRevoke()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.vpn_notif_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(gameLabel: String, regionLabel: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val disconnectIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FixLagVpnService::class.java).apply { action = ACTION_DISCONNECT },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_vpn_notification)
            .setContentTitle("FIX LAG Active · $gameLabel")
            .setContentText("Region: $regionLabel")
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setSilent(true)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Disconnect", disconnectIntent)
            .build()
    }

    companion object {
        const val ACTION_CONNECT = "com.example.fixlag.action.CONNECT"
        const val ACTION_DISCONNECT = "com.example.fixlag.action.DISCONNECT"
        const val EXTRA_ALLOWED_PACKAGES = "extra_allowed_packages"
        const val EXTRA_REGION_ID = "extra_region_id"
        const val EXTRA_REGION_LABEL = "extra_region_label"
        const val EXTRA_GAME_LABEL = "extra_game_label"
        const val EXTRA_UNIVERSAL_ROUTING = "extra_universal_routing"
        const val EXTRA_ENDPOINT_HOST = "extra_endpoint_host"
        const val EXTRA_ENDPOINT_PORT = "extra_endpoint_port"
        const val EXTRA_DNS_LEAK_PROTECTION = "extra_dns_leak_protection"
        const val EXTRA_KILL_SWITCH = "extra_kill_switch"
        const val EXTRA_PUBLIC_KEY = "extra_public_key"
        const val EXTRA_CLIENT_ADDRESS = "extra_client_address"
        const val EXTRA_DNS_SERVERS = "extra_dns_servers"
        const val ALL_APPS_ROUTED = "*"
        private const val CHANNEL_ID = "fixlag_vpn_channel"
        private const val NOTIF_ID = 7401
        private const val HANDSHAKE_TIMEOUT_MS = 9_000L

        private val _vpnState = MutableStateFlow(ConnectionState.DISCONNECTED)
        val vpnState: StateFlow<ConnectionState> = _vpnState.asStateFlow()

        private val _connectedSinceMs = MutableStateFlow(0L)
        val connectedSinceMs: StateFlow<Long> = _connectedSinceMs.asStateFlow()

        private val _statusMessage = MutableStateFlow("Ready")
        val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

        private val _routedPackages = MutableStateFlow<Set<String>>(emptySet())
        val routedPackages: StateFlow<Set<String>> = _routedPackages.asStateFlow()

        private val _isRemoteVerified = MutableStateFlow(false)
        val isRemoteVerified: StateFlow<Boolean> = _isRemoteVerified.asStateFlow()

        private val _activeRegionId = MutableStateFlow<String?>(null)
        val activeRegionId: StateFlow<String?> = _activeRegionId.asStateFlow()

        private val _killSwitchEngaged = MutableStateFlow(false)
        val killSwitchEngaged: StateFlow<Boolean> = _killSwitchEngaged.asStateFlow()

        fun hasConfiguredClientKey(): Boolean {
            val key = BuildConfig.WG_TEST_PRIVATE_KEY.trim()
            return key.isNotEmpty() &&
                key != "YOUR_WIREGUARD_PRIVATE_KEY" &&
                ConnectionSecurityGuard.isValidWireGuardPublicKey(key)
        }

        fun isPermissionGranted(context: Context): Boolean {
            return runCatching { prepare(context) == null }.getOrDefault(false)
        }

        fun isPackageRouted(packageName: String): Boolean {
            val current = _routedPackages.value
            return current.contains(ALL_APPS_ROUTED) || current.contains(packageName)
        }

        fun setStatusOverride(state: ConnectionState, message: String) {
            _vpnState.value = state
            _statusMessage.value = message
        }

        fun start(
            context: Context,
            allowedPackages: List<String>,
            regionLabel: String,
            gameLabel: String,
            universalRouting: Boolean,
            endpointHost: String?,
            endpointPort: Int,
            regionId: String? = null,
            dnsLeakProtection: Boolean = true,
            killSwitchEnabled: Boolean = true,
            publicKey: String? = null,
            clientAddress: String = "10.2.0.2/32",
            dnsServers: String = "10.2.0.1,1.1.1.1"
        ): Boolean {
            val intent = Intent(context, FixLagVpnService::class.java).apply {
                action = ACTION_CONNECT
                putStringArrayListExtra(EXTRA_ALLOWED_PACKAGES, ArrayList(allowedPackages))
                putExtra(EXTRA_REGION_ID, regionId)
                putExtra(EXTRA_REGION_LABEL, regionLabel)
                putExtra(EXTRA_GAME_LABEL, gameLabel)
                putExtra(EXTRA_UNIVERSAL_ROUTING, universalRouting)
                putExtra(EXTRA_ENDPOINT_HOST, endpointHost)
                putExtra(EXTRA_ENDPOINT_PORT, endpointPort)
                putExtra(EXTRA_DNS_LEAK_PROTECTION, dnsLeakProtection)
                putExtra(EXTRA_KILL_SWITCH, killSwitchEnabled)
                putExtra(EXTRA_PUBLIC_KEY, publicKey)
                putExtra(EXTRA_CLIENT_ADDRESS, clientAddress)
                putExtra(EXTRA_DNS_SERVERS, dnsServers)
            }
            val result = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
            result.onFailure { err ->
                _vpnState.value = ConnectionState.FAILED
                _isRemoteVerified.value = false
                _statusMessage.value = err.message ?: "Unable to start VPN service."
            }
            return result.isSuccess
        }

        fun stop(context: Context) {
            val intent = Intent(context, FixLagVpnService::class.java).apply {
                action = ACTION_DISCONNECT
            }
            val sent = runCatching { context.startService(intent) }.isSuccess
            if (!sent) {
                _vpnState.value = ConnectionState.DISCONNECTED
                _isRemoteVerified.value = false
                _routedPackages.value = emptySet()
                _activeRegionId.value = null
                _killSwitchEngaged.value = false
                _connectedSinceMs.value = 0L
                _statusMessage.value = "Disconnected"
            }
        }
    }
}
