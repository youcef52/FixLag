package com.example.fixlag.engine

import kotlin.math.abs

/**
 * Source tag distinguishing real probe targets so test/VPN RTT is never
 * misrepresented as the game server's internal ping.
 */
enum class MetricSource {
    /** Measured against a real configured VPN PoP endpoint. */
    VPN_SERVER_PROBE,
    /** Measured against a regional cloud reference host (network baseline only). */
    REGIONAL_BASELINE,
    /** Measured against a generic public anycast host (e.g., 1.1.1.1). */
    NETWORK_BASELINE,
    /** Game server internal ping (unavailable without in-game telemetry). */
    GAME_SERVER_UNKNOWN
}

data class RouteProbeResult(
    val regionId: String,
    val serverHost: String? = null,
    val serverPort: Int? = null,
    val pingMs: Int?,
    val jitterMs: Int?,
    val packetLossPct: Float?,
    val source: MetricSource,
    val timestampMs: Long = System.currentTimeMillis(),
    val isReachable: Boolean = pingMs != null && (packetLossPct ?: 100f) < 100f
)

data class ScoredRoute(
    val regionId: String,
    val probe: RouteProbeResult,
    val score: Double, // Lower is better
    val stabilityScore: Double, // 0..100 (higher is more stable)
    val loadPenalty: Double,
    val healthPenalty: Double
)

/**
 * Smart Routing Engine with historical stability scoring and anti-flapping hysteresis.
 * Never fabricates latency, jitter, or packet loss values.
 */
class SmartRoutingEngine(
    private val maxHistoryPerRegion: Int = 20,
    private val minSwitchImprovementRatio: Double = 0.18, // 18% better score required to switch
    private val minSwitchImprovementPoints: Double = 12.0,
    private val switchCooldownMs: Long = 20_000L
) {
    private val historyLock = Any()
    private val probeHistory = mutableMapOf<String, ArrayDeque<RouteProbeResult>>()
    @Volatile
    private var lastSwitchTimestampMs: Long = 0L

    fun recordProbe(result: RouteProbeResult) {
        synchronized(historyLock) {
            val queue = probeHistory.getOrPut(result.regionId) { ArrayDeque() }
            queue.addLast(result)
            while (queue.size > maxHistoryPerRegion) {
                queue.removeFirst()
            }
        }
    }

    fun getHistory(regionId: String): List<RouteProbeResult> = synchronized(historyLock) {
        probeHistory[regionId]?.toList().orEmpty()
    }

    fun clearHistory() = synchronized(historyLock) {
        probeHistory.clear()
        lastSwitchTimestampMs = 0L
    }

    /**
     * Scores a route using Ping, Jitter, Packet Loss, historical stability,
     * server health, and load balancing — never geographic distance alone.
     */
    fun scoreRoute(
        probe: RouteProbeResult,
        healthPenalty: Double = 0.0,
        loadPenalty: Double = 0.0
    ): ScoredRoute? {
        if (!probe.isReachable || probe.pingMs == null) return null

        val ping = probe.pingMs.coerceAtLeast(1).toDouble()
        val jitter = (probe.jitterMs ?: 0).coerceAtLeast(0).toDouble()
        val loss = (probe.packetLossPct ?: 0f).coerceIn(0f, 100f).toDouble()

        val stability = computeStabilityScore(probe.regionId)
        val instabilityPenalty = ((100.0 - stability) * 0.25).coerceAtLeast(0.0)

        // Lower composite score = better route.
        // Jitter and packet loss are heavily weighted for competitive FPS games like PUBG Mobile.
        val totalScore = ping +
            (jitter * 2.5) +
            (loss * 8.0) +
            instabilityPenalty +
            loadPenalty.coerceAtLeast(0.0) +
            healthPenalty.coerceAtLeast(0.0)

        return ScoredRoute(
            regionId = probe.regionId,
            probe = probe,
            score = totalScore,
            stabilityScore = stability,
            loadPenalty = loadPenalty.coerceAtLeast(0.0),
            healthPenalty = healthPenalty.coerceAtLeast(0.0)
        )
    }

    /**
     * Picks the best reachable route from candidate probes while filtering out quarantined servers.
     */
    fun selectBestRoute(
        probes: List<RouteProbeResult>,
        healthMonitor: ServerHealthMonitor? = null
    ): ScoredRoute? {
        return probes
            .filter { probe ->
                probe.isReachable && (healthMonitor?.isServerEligible(probe.regionId) ?: true)
            }
            .mapNotNull { probe ->
                val healthPenalty = healthMonitor?.getHealthPenalty(probe.regionId) ?: 0.0
                val loadPenalty = healthMonitor?.getLoadPenalty(probe.regionId) ?: 0.0
                scoreRoute(probe, healthPenalty = healthPenalty, loadPenalty = loadPenalty)
            }
            .minByOrNull { it.score }
    }

    /**
     * Anti-flapping Automatic Failover decision:
     * - Forces failover immediately if current server is unreachable or packet loss is severe.
     * - Otherwise only switches if the alternative is meaningfully better AND cooldown elapsed.
     */
    fun shouldFailover(
        current: ScoredRoute?,
        candidate: ScoredRoute?,
        nowMs: Long = System.currentTimeMillis(),
        severePacketLossPct: Float = 15f,
        severePingMs: Int = 260,
        severeJitterMs: Int = 70
    ): Boolean {
        if (candidate == null) return false
        if (current == null) return true
        if (current.regionId == candidate.regionId) return false

        val currentLoss = current.probe.packetLossPct ?: 0f
        val currentPing = current.probe.pingMs ?: Int.MAX_VALUE
        val currentJitter = current.probe.jitterMs ?: 0

        val isSevereDegradation = !current.probe.isReachable ||
            currentLoss >= severePacketLossPct ||
            currentPing >= severePingMs ||
            currentJitter >= severeJitterMs

        if (isSevereDegradation) {
            return candidate.score < current.score
        }

        // Respect anti-flapping cooldown for non-critical route changes.
        if (nowMs - lastSwitchTimestampMs < switchCooldownMs) {
            return false
        }

        val improvementPoints = current.score - candidate.score
        val improvementRatio = if (current.score > 0.0) improvementPoints / current.score else 0.0
        return improvementPoints >= minSwitchImprovementPoints &&
            improvementRatio >= minSwitchImprovementRatio
    }

    fun markRouteSwitched(nowMs: Long = System.currentTimeMillis()) {
        lastSwitchTimestampMs = nowMs
    }

    /**
     * Computes a 0..100 stability score from recorded probe history.
     * Unseen regions start at a neutral 80.0 so they are fairly tested.
     */
    fun computeStabilityScore(regionId: String): Double {
        val samples = getHistory(regionId)
        if (samples.isEmpty()) return 80.0

        val reachRatio = samples.count { it.isReachable }.toDouble() / samples.size.toDouble()
        val reachablePings = samples.mapNotNull { it.pingMs }
        val pingVariancePenalty = if (reachablePings.size >= 2) {
            val avgDiff = reachablePings.zipWithNext { a, b -> abs(a - b) }.average()
            (avgDiff * 0.5).coerceAtMost(35.0)
        } else {
            0.0
        }
        val avgLoss = samples.mapNotNull { it.packetLossPct?.toDouble() }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
        val lossPenalty = (avgLoss * 2.0).coerceAtMost(45.0)

        return (reachRatio * 100.0 - pingVariancePenalty - lossPenalty).coerceIn(0.0, 100.0)
    }
}
