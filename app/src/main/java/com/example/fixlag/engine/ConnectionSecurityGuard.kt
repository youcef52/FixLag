package com.example.fixlag.engine

import android.util.Base64

data class DiagnosticEvent(
    val timestampMs: Long = System.currentTimeMillis(),
    val category: String,
    val message: String,
    val durationMs: Long? = null,
    val regionId: String? = null
)

data class ConnectionAnalyticsSnapshot(
    val totalAttempts: Int = 0,
    val successfulConnections: Int = 0,
    val failedConnections: Int = 0,
    val failoverCount: Int = 0,
    val avgSetupTimeMs: Long = 0L,
    val lastFailureReason: String? = null
) {
    val successRatePct: Float
        get() = if (totalAttempts <= 0) 0f else (successfulConnections.toFloat() / totalAttempts.toFloat()) * 100f
}

/**
 * Security & diagnostics guard for VPN tunnel configuration:
 * - Validates WireGuard public key format (never stores or embeds private/admin keys).
 * - Holds DNS leak protection & internal Kill Switch defaults.
 * - Records privacy-safe, capped in-memory diagnostics with zero personal data.
 */
object ConnectionSecurityGuard {

    private const val MAX_EVENTS = 100
    val DEFAULT_SECURE_DNS: List<String> = listOf("1.1.1.1", "8.8.8.8")

    private val lock = Any()
    private val events = ArrayDeque<DiagnosticEvent>()
    private val setupDurationsMs = ArrayDeque<Long>()

    private var totalAttempts = 0
    private var successfulConnections = 0
    private var failedConnections = 0
    private var failoverCount = 0
    private var lastFailureReason: String? = null

    /**
     * Validates a Base64-encoded 32-byte WireGuard Curve25519 public key.
     * Works safely on both Android and pure JVM unit tests.
     */
    fun isValidWireGuardPublicKey(key: String?): Boolean {
        val trimmed = key?.trim().orEmpty()
        if (trimmed.length != 44 || !trimmed.endsWith("=")) return false
        return runCatching {
            val decoded = Base64.decode(trimmed, Base64.DEFAULT)
            decoded.size == 32
        }.getOrElse {
            // Pure JVM fallback if android.util.Base64 is unavailable in unit tests
            runCatching {
                java.util.Base64.getDecoder().decode(trimmed).size == 32
            }.getOrDefault(false)
        }
    }

    fun isSafeDnsServer(address: String): Boolean {
        val trimmed = address.trim()
        val ipv4Pattern = Regex("""^(\d{1,3}\.){3}\d{1,3}$""")
        if (!ipv4Pattern.matches(trimmed)) return false
        return trimmed.split(".").all { part ->
            val n = part.toIntOrNull() ?: return false
            n in 0..255
        }
    }

    fun recordAttempt(regionId: String?) = synchronized(lock) {
        totalAttempts++
        addEventLocked("CONNECT_ATTEMPT", "Initiating connection", regionId = regionId)
    }

    fun recordSuccess(setupDurationMs: Long, regionId: String?) = synchronized(lock) {
        successfulConnections++
        if (setupDurationMs >= 0L) {
            setupDurationsMs.addLast(setupDurationMs)
            while (setupDurationsMs.size > 30) setupDurationsMs.removeFirst()
        }
        addEventLocked("CONNECT_SUCCESS", "Connection established", durationMs = setupDurationMs, regionId = regionId)
    }

    fun recordFailure(reason: String, regionId: String?) = synchronized(lock) {
        failedConnections++
        lastFailureReason = reason.take(200)
        addEventLocked("CONNECT_FAILURE", lastFailureReason ?: "Unknown error", regionId = regionId)
    }

    fun recordFailover(fromRegion: String, toRegion: String) = synchronized(lock) {
        failoverCount++
        addEventLocked("FAILOVER", "Switched $fromRegion -> $toRegion", regionId = toRegion)
    }

    fun recordNetworkChange(transportLabel: String) = synchronized(lock) {
        addEventLocked("NETWORK_CHANGE", transportLabel)
    }

    fun getAnalytics(): ConnectionAnalyticsSnapshot = synchronized(lock) {
        val avg = if (setupDurationsMs.isEmpty()) 0L else setupDurationsMs.average().toLong()
        ConnectionAnalyticsSnapshot(
            totalAttempts = totalAttempts,
            successfulConnections = successfulConnections,
            failedConnections = failedConnections,
            failoverCount = failoverCount,
            avgSetupTimeMs = avg,
            lastFailureReason = lastFailureReason
        )
    }

    fun getRecentEvents(): List<DiagnosticEvent> = synchronized(lock) {
        events.toList()
    }

    fun resetDiagnostics() = synchronized(lock) {
        events.clear()
        setupDurationsMs.clear()
        totalAttempts = 0
        successfulConnections = 0
        failedConnections = 0
        failoverCount = 0
        lastFailureReason = null
    }

    private fun addEventLocked(
        category: String,
        message: String,
        durationMs: Long? = null,
        regionId: String? = null
    ) {
        events.addLast(
            DiagnosticEvent(
                category = category,
                message = message,
                durationMs = durationMs,
                regionId = regionId
            )
        )
        while (events.size > MAX_EVENTS) {
            events.removeFirst()
        }
    }
}
