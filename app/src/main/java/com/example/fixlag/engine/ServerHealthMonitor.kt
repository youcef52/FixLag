package com.example.fixlag.engine

/**
 * Server health telemetry snapshot.
 * Optional backend metrics remain null until supplied by a real monitoring endpoint.
 */
data class ServerHealthSnapshot(
    val regionId: String,
    val isOnline: Boolean = true,
    val isManuallyDisabled: Boolean = false,
    val cpuPct: Float? = null,
    val ramPct: Float? = null,
    val bandwidthMbps: Float? = null,
    val maxBandwidthMbps: Float? = null,
    val activeConnections: Int? = null,
    val maxConnections: Int? = null,
    val consecutiveFailures: Int = 0,
    val consecutiveSuccesses: Int = 0,
    val quarantinedUntilMs: Long = 0L,
    val lastCheckedMs: Long = 0L
) {
    val isCongested: Boolean
        get() {
            val cpuHigh = cpuPct != null && cpuPct >= 85f
            val ramHigh = ramPct != null && ramPct >= 88f
            val connHigh = activeConnections != null && maxConnections != null && maxConnections > 0 &&
                (activeConnections.toFloat() / maxConnections.toFloat()) >= 0.90f
            val bwHigh = bandwidthMbps != null && maxBandwidthMbps != null && maxBandwidthMbps > 0f &&
                (bandwidthMbps / maxBandwidthMbps) >= 0.90f
            return cpuHigh || ramHigh || connHigh || bwHigh
        }
}

/**
 * Internal Server Health Monitoring & Intelligent Load Balancing registry.
 * Automatically quarantines unhealthy servers and restores them after consecutive healthy checks.
 */
class ServerHealthMonitor(
    private val maxConsecutiveFailures: Int = 3,
    private val recoverySuccessesRequired: Int = 2,
    private val quarantineDurationMs: Long = 45_000L
) {
    private val lock = Any()
    private val snapshots = mutableMapOf<String, ServerHealthSnapshot>()

    fun recordProbeOutcome(
        regionId: String,
        reachable: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): ServerHealthSnapshot = synchronized(lock) {
        val current = snapshots[regionId] ?: ServerHealthSnapshot(regionId = regionId)
        val updated = if (reachable) {
            val newSuccesses = current.consecutiveSuccesses + 1
            val stillQuarantined = current.quarantinedUntilMs > nowMs && newSuccesses < recoverySuccessesRequired
            current.copy(
                isOnline = !stillQuarantined,
                consecutiveFailures = 0,
                consecutiveSuccesses = newSuccesses,
                quarantinedUntilMs = if (stillQuarantined) current.quarantinedUntilMs else 0L,
                lastCheckedMs = nowMs
            )
        } else {
            val newFailures = current.consecutiveFailures + 1
            val shouldQuarantine = newFailures >= maxConsecutiveFailures
            current.copy(
                isOnline = !shouldQuarantine,
                consecutiveFailures = newFailures,
                consecutiveSuccesses = 0,
                quarantinedUntilMs = if (shouldQuarantine) nowMs + quarantineDurationMs else current.quarantinedUntilMs,
                lastCheckedMs = nowMs
            )
        }
        snapshots[regionId] = updated
        updated
    }

    /**
     * Updates optional backend capacity telemetry (CPU, RAM, Bandwidth, connection caps)
     * when reported by an authenticated monitoring API.
     */
    fun updateBackendTelemetry(
        regionId: String,
        cpuPct: Float? = null,
        ramPct: Float? = null,
        bandwidthMbps: Float? = null,
        maxBandwidthMbps: Float? = null,
        activeConnections: Int? = null,
        maxConnections: Int? = null,
        manuallyDisabled: Boolean? = null,
        nowMs: Long = System.currentTimeMillis()
    ) = synchronized(lock) {
        val current = snapshots[regionId] ?: ServerHealthSnapshot(regionId = regionId)
        snapshots[regionId] = current.copy(
            cpuPct = cpuPct ?: current.cpuPct,
            ramPct = ramPct ?: current.ramPct,
            bandwidthMbps = bandwidthMbps ?: current.bandwidthMbps,
            maxBandwidthMbps = maxBandwidthMbps ?: current.maxBandwidthMbps,
            activeConnections = activeConnections ?: current.activeConnections,
            maxConnections = maxConnections ?: current.maxConnections,
            isManuallyDisabled = manuallyDisabled ?: current.isManuallyDisabled,
            lastCheckedMs = nowMs
        )
    }

    fun getSnapshot(regionId: String): ServerHealthSnapshot? = synchronized(lock) {
        snapshots[regionId]
    }

    fun getAllSnapshots(): Map<String, ServerHealthSnapshot> = synchronized(lock) {
        snapshots.toMap()
    }

    fun isServerEligible(regionId: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        synchronized(lock) {
            val snap = snapshots[regionId] ?: return true
            if (snap.isManuallyDisabled) return false
            if (snap.quarantinedUntilMs > nowMs) return false
            if (snap.activeConnections != null && snap.maxConnections != null &&
                snap.maxConnections > 0 && snap.activeConnections >= snap.maxConnections
            ) {
                return false
            }
            return true
        }

    fun getHealthPenalty(regionId: String): Double = synchronized(lock) {
        val snap = snapshots[regionId] ?: return 0.0
        var penalty = snap.consecutiveFailures * 25.0
        if (snap.cpuPct != null && snap.cpuPct > 70f) penalty += (snap.cpuPct - 70f) * 0.8
        if (snap.ramPct != null && snap.ramPct > 75f) penalty += (snap.ramPct - 75f) * 0.7
        if (!snap.isOnline) penalty += 500.0
        penalty
    }

    fun getLoadPenalty(regionId: String): Double = synchronized(lock) {
        val snap = snapshots[regionId] ?: return 0.0
        var penalty = 0.0
        if (snap.activeConnections != null && snap.maxConnections != null && snap.maxConnections > 0) {
            val ratio = (snap.activeConnections.toDouble() / snap.maxConnections.toDouble()).coerceIn(0.0, 1.0)
            penalty += ratio * ratio * 60.0 // Nonlinear penalty to spread load before saturation
        }
        if (snap.bandwidthMbps != null && snap.maxBandwidthMbps != null && snap.maxBandwidthMbps > 0f) {
            val bwRatio = (snap.bandwidthMbps.toDouble() / snap.maxBandwidthMbps.toDouble()).coerceIn(0.0, 1.0)
            penalty += bwRatio * 40.0
        }
        penalty
    }
}
