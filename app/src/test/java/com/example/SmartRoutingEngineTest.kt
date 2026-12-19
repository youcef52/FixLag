package com.example

import com.example.fixlag.data.GameCategory
import com.example.fixlag.data.GameEntry
import com.example.fixlag.engine.ConnectionSecurityGuard
import com.example.fixlag.engine.MetricSource
import com.example.fixlag.engine.PubgTrafficOptimizer
import com.example.fixlag.engine.RouteProbeResult
import com.example.fixlag.engine.ServerHealthMonitor
import com.example.fixlag.engine.SmartRoutingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Base64

class SmartRoutingEngineTest {

    private lateinit var routingEngine: SmartRoutingEngine
    private lateinit var healthMonitor: ServerHealthMonitor

    @Before
    fun setup() {
        routingEngine = SmartRoutingEngine(
            minSwitchImprovementRatio = 0.18,
            minSwitchImprovementPoints = 12.0,
            switchCooldownMs = 20_000L
        )
        healthMonitor = ServerHealthMonitor(
            maxConsecutiveFailures = 3,
            recoverySuccessesRequired = 2,
            quarantineDurationMs = 45_000L
        )
        ConnectionSecurityGuard.resetDiagnostics()
    }

    @Test
    fun selectsStableLowLossRouteOverLowerPingWithPacketLoss() {
        val noisyFast = RouteProbeResult(
            regionId = "europe",
            pingMs = 35,
            jitterMs = 25,
            packetLossPct = 10f,
            source = MetricSource.VPN_SERVER_PROBE
        )
        val stableClean = RouteProbeResult(
            regionId = "middle_east",
            pingMs = 48,
            jitterMs = 2,
            packetLossPct = 0f,
            source = MetricSource.VPN_SERVER_PROBE
        )

        val best = routingEngine.selectBestRoute(listOf(noisyFast, stableClean), healthMonitor)
        assertNotNull(best)
        assertEquals("middle_east", best!!.regionId)
    }

    @Test
    fun antiFlappingPreventsSwitchForMinorImprovementOrDuringCooldown() {
        val current = routingEngine.scoreRoute(
            RouteProbeResult("europe", pingMs = 60, jitterMs = 4, packetLossPct = 0f, source = MetricSource.VPN_SERVER_PROBE)
        )!!
        val slightlyBetter = routingEngine.scoreRoute(
            RouteProbeResult("middle_east", pingMs = 55, jitterMs = 4, packetLossPct = 0f, source = MetricSource.VPN_SERVER_PROBE)
        )!!

        // Minor 5ms improvement must not trigger switching
        assertFalse(routingEngine.shouldFailover(current, slightlyBetter, nowMs = 100_000L))

        val muchBetter = routingEngine.scoreRoute(
            RouteProbeResult("middle_east", pingMs = 22, jitterMs = 2, packetLossPct = 0f, source = MetricSource.VPN_SERVER_PROBE)
        )!!
        routingEngine.markRouteSwitched(nowMs = 95_000L)
        // Inside 20s cooldown, non-critical switch must wait
        assertFalse(routingEngine.shouldFailover(current, muchBetter, nowMs = 100_000L))
        // After cooldown expires, meaningful improvement triggers switch
        assertTrue(routingEngine.shouldFailover(current, muchBetter, nowMs = 120_000L))
    }

    @Test
    fun severeDegradationForcesImmediateFailoverEvenDuringCooldown() {
        val degraded = routingEngine.scoreRoute(
            RouteProbeResult("europe", pingMs = 290, jitterMs = 80, packetLossPct = 20f, source = MetricSource.VPN_SERVER_PROBE)
        )!!
        val healthyBackup = routingEngine.scoreRoute(
            RouteProbeResult("middle_east", pingMs = 52, jitterMs = 3, packetLossPct = 0f, source = MetricSource.VPN_SERVER_PROBE)
        )!!

        routingEngine.markRouteSwitched(nowMs = 100_000L)
        assertTrue(routingEngine.shouldFailover(degraded, healthyBackup, nowMs = 101_000L))
    }

    @Test
    fun healthMonitorQuarantinesFailingServerAndRestoresAfterRecovery() {
        val now = 1_000_000L
        healthMonitor.recordProbeOutcome("europe", reachable = false, nowMs = now)
        healthMonitor.recordProbeOutcome("europe", reachable = false, nowMs = now + 1000)
        assertTrue(healthMonitor.isServerEligible("europe", nowMs = now + 1000))

        // 3rd failure quarantines the server
        healthMonitor.recordProbeOutcome("europe", reachable = false, nowMs = now + 2000)
        assertFalse(healthMonitor.isServerEligible("europe", nowMs = now + 5000))

        // 1 success is not enough to restore yet
        healthMonitor.recordProbeOutcome("europe", reachable = true, nowMs = now + 6000)
        assertFalse(healthMonitor.isServerEligible("europe", nowMs = now + 6000))

        // 2 consecutive successes restore the server
        healthMonitor.recordProbeOutcome("europe", reachable = true, nowMs = now + 7000)
        assertTrue(healthMonitor.isServerEligible("europe", nowMs = now + 7000))
    }

    @Test
    fun loadBalancingAvoidsSaturatedServer() {
        healthMonitor.updateBackendTelemetry("europe", activeConnections = 100, maxConnections = 100)
        healthMonitor.updateBackendTelemetry("middle_east", activeConnections = 25, maxConnections = 100)

        val probes = listOf(
            RouteProbeResult("europe", pingMs = 30, jitterMs = 1, packetLossPct = 0f, source = MetricSource.VPN_SERVER_PROBE),
            RouteProbeResult("middle_east", pingMs = 45, jitterMs = 2, packetLossPct = 0f, source = MetricSource.VPN_SERVER_PROBE)
        )
        val best = routingEngine.selectBestRoute(probes, healthMonitor)
        assertNotNull(best)
        assertEquals("middle_east", best!!.regionId)
    }

    @Test
    fun pubgOptimizerRecognizesVariantsAndBuildsSplitTunnelList() {
        assertTrue(PubgTrafficOptimizer.isPubgVariant("com.tencent.ig"))
        assertTrue(PubgTrafficOptimizer.isPubgVariant("com.pubg.krmobile"))
        assertTrue(PubgTrafficOptimizer.isPubgVariant("com.pubg.imobile"))
        assertFalse(PubgTrafficOptimizer.isPubgVariant("com.example.fixlag"))

        val pubg = GameEntry(
            packageName = "com.tencent.ig",
            title = "PUBG Mobile Global",
            category = GameCategory.FPS,
            isInstalled = true,
            isMyGame = true
        )
        val otherApp = GameEntry(
            packageName = "com.instagram.android",
            title = "Instagram",
            category = GameCategory.ALL,
            isInstalled = true,
            isMyGame = false
        )

        val allowed = PubgTrafficOptimizer.buildAllowedPackagesForSplitTunnel(
            selectedGame = pubg,
            installedGames = listOf(pubg, otherApp),
            universalRouting = false,
            appPackageName = "com.example"
        )
        assertEquals(listOf("com.tencent.ig"), allowed)
    }

    @Test
    fun securityGuardValidatesWireGuardKeysDnsAndAnalytics() {
        val validKey = Base64.getEncoder().encodeToString(ByteArray(32) { it.toByte() })
        assertTrue(ConnectionSecurityGuard.isValidWireGuardPublicKey(validKey))
        assertFalse(ConnectionSecurityGuard.isValidWireGuardPublicKey("not-a-valid-key"))
        assertFalse(ConnectionSecurityGuard.isValidWireGuardPublicKey(null))

        assertTrue(ConnectionSecurityGuard.isSafeDnsServer("1.1.1.1"))
        assertTrue(ConnectionSecurityGuard.isSafeDnsServer("8.8.8.8"))
        assertFalse(ConnectionSecurityGuard.isSafeDnsServer("999.1.1.1"))
        assertFalse(ConnectionSecurityGuard.isSafeDnsServer("dns.evil.com"))

        ConnectionSecurityGuard.recordAttempt("middle_east")
        ConnectionSecurityGuard.recordSuccess(setupDurationMs = 120L, regionId = "middle_east")
        val stats = ConnectionSecurityGuard.getAnalytics()
        assertEquals(1, stats.totalAttempts)
        assertEquals(1, stats.successfulConnections)
        assertEquals(120L, stats.avgSetupTimeMs)
        assertEquals(100f, stats.successRatePct, 0.01f)
        assertNull(stats.lastFailureReason)
    }

    @Test
    fun cloudServerRecordFiltersDisabledAndMapsValidFreeOrPaidNodes() {
        val validKey = Base64.getEncoder().encodeToString(ByteArray(32) { 7 })
        val enabledFree = com.example.fixlag.data.CloudServerRecord(
            id = "eu_free_1",
            regionId = "europe",
            endpointHost = "198.51.100.10",
            endpointPort = 51820,
            publicKey = validKey,
            enabled = true,
            tier = "free"
        )
        val disabledPaid = enabledFree.copy(id = "eu_paid_1", enabled = false, tier = "paid")

        assertNotNull(enabledFree.toRemoteServerConfigOrNull())
        assertNull(disabledPaid.toRemoteServerConfigOrNull())
    }
}
