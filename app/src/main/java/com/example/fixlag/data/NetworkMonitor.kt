package com.example.fixlag.data

import android.net.TrafficStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

/**
 * Real network measurement engine using TCP connect RTT probes and Android TrafficStats.
 * Never fabricates ping, jitter, or packet-loss values when offline or unreachable.
 */
class NetworkMonitor {

    private var lastRxBytes: Long = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
    private var lastTxBytes: Long = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
    private var lastTimestampMs: Long = System.currentTimeMillis()

    /**
     * Runs [sampleCount] TCP connect probes against [host]:[port] (defaults to reliable
     * public anycast endpoint 1.1.1.1:443 to measure baseline network RTT when no regional
     * VPN PoP endpoint is configured yet).
     */
    suspend fun measureNetwork(
        host: String = "1.1.1.1",
        port: Int = 443,
        sampleCount: Int = 4,
        timeoutMs: Int = 1800
    ): NetworkMetrics = withContext(Dispatchers.IO) {
        val rtts = mutableListOf<Int>()
        var failures = 0

        for (i in 0 until sampleCount) {
            val startNs = System.nanoTime()
            val ok = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
            }.isSuccess

            if (ok) {
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                rtts.add(elapsedMs)
            } else {
                failures++
            }
            if (i < sampleCount - 1) delay(120)
        }

        val now = System.currentTimeMillis()
        val rxNow = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        val txNow = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        val dtSec = ((now - lastTimestampMs).coerceAtLeast(250L)) / 1000.0
        val downKbps = (((rxNow - lastRxBytes).coerceAtLeast(0L) * 8.0) / 1000.0 / dtSec).toLong()
        val upKbps = (((txNow - lastTxBytes).coerceAtLeast(0L) * 8.0) / 1000.0 / dtSec).toLong()
        lastRxBytes = rxNow
        lastTxBytes = txNow
        lastTimestampMs = now

        if (rtts.isEmpty()) {
            return@withContext NetworkMetrics(
                pingMs = null,
                jitterMs = null,
                packetLossPct = 100f,
                downloadKbps = downKbps,
                uploadKbps = upKbps,
                isMeasured = true,
                probeTarget = "$host:$port",
                lastUpdatedMs = now
            )
        }

        val avgPing = rtts.average().toInt()
        val jitter = if (rtts.size > 1) {
            rtts.zipWithNext { a, b -> abs(a - b) }.average().toInt()
        } else {
            0
        }
        val lossPct = (failures.toFloat() / sampleCount.toFloat()) * 100f

        NetworkMetrics(
            pingMs = avgPing,
            jitterMs = jitter,
            packetLossPct = lossPct,
            downloadKbps = downKbps,
            uploadKbps = upKbps,
            isMeasured = true,
            probeTarget = "$host:$port",
            lastUpdatedMs = now
        )
    }

    /**
     * Real physical cloud endpoints for each of the 7 geographic regions (TCP port 443).
     * These measure genuine round-trip network latency to each region — zero fake numbers.
     */
    private val regionalProbeHosts: Map<String, Pair<String, Int>> = mapOf(
        "europe" to ("dynamodb.eu-central-1.amazonaws.com" to 443),
        "middle_east" to ("dynamodb.me-south-1.amazonaws.com" to 443),
        "north_america" to ("dynamodb.us-east-1.amazonaws.com" to 443),
        "south_america" to ("dynamodb.sa-east-1.amazonaws.com" to 443),
        "asia" to ("dynamodb.ap-southeast-1.amazonaws.com" to 443),
        "africa" to ("dynamodb.af-south-1.amazonaws.com" to 443),
        "oceania" to ("dynamodb.ap-southeast-2.amazonaws.com" to 443)
    )

    suspend fun measureRegionPingMs(
        regionId: String,
        overrideHost: String? = null,
        overridePort: Int? = null,
        sampleCount: Int = 3,
        timeoutMs: Int = 1600
    ): Int? = withContext(Dispatchers.IO) {
        val target = if (!overrideHost.isNullOrBlank() && (overridePort ?: 0) > 0) {
            overrideHost to (overridePort ?: 443)
        } else {
            regionalProbeHosts[regionId] ?: return@withContext null
        }

        val samples = mutableListOf<Int>()
        for (i in 0 until sampleCount) {
            val startNs = System.nanoTime()
            val ok = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(target.first, target.second), timeoutMs)
                }
            }.isSuccess
            if (ok) {
                val rtt = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                samples.add(rtt)
            }
            if (i < sampleCount - 1) delay(60)
        }

        if (samples.isEmpty()) return@withContext null
        samples.sorted().let { sorted -> sorted[sorted.size / 2] }
    }

    /**
     * Full multi-metric TCP probe returning median Ping, Jitter, Packet Loss %, and exact
     * [com.example.fixlag.engine.MetricSource] tag so baseline tests are never misrepresented.
     */
    suspend fun measureRegionProbe(
        regionId: String,
        overrideHost: String? = null,
        overridePort: Int? = null,
        sampleCount: Int = 3,
        timeoutMs: Int = 1600
    ): com.example.fixlag.engine.RouteProbeResult = withContext(Dispatchers.IO) {
        val isCustomEndpoint = !overrideHost.isNullOrBlank() && (overridePort ?: 0) > 0
        val target = if (isCustomEndpoint) {
            overrideHost.trim() to (overridePort ?: 51820)
        } else {
            regionalProbeHosts[regionId]
                ?: return@withContext com.example.fixlag.engine.RouteProbeResult(
                    regionId = regionId,
                    pingMs = null,
                    jitterMs = null,
                    packetLossPct = 100f,
                    source = com.example.fixlag.engine.MetricSource.GAME_SERVER_UNKNOWN,
                    isReachable = false
                )
        }

        // For custom WireGuard endpoints (UDP-only ports like 51820), verify host DNS resolves
        // and try TCP reachability first; if TCP is closed/filtered on UDP port, probe regional
        // TCP/443 baseline so the WireGuard handshake itself performs the authoritative UDP check.
        val dnsResolved = if (isCustomEndpoint) {
            runCatching { java.net.InetAddress.getByName(target.first) }.isSuccess
        } else {
            true
        }
        if (!dnsResolved) {
            return@withContext com.example.fixlag.engine.RouteProbeResult(
                regionId = regionId,
                serverHost = target.first,
                serverPort = target.second,
                pingMs = null,
                jitterMs = null,
                packetLossPct = 100f,
                source = com.example.fixlag.engine.MetricSource.VPN_SERVER_PROBE,
                isReachable = false
            )
        }

        val samples = mutableListOf<Int>()
        var failures = 0
        for (i in 0 until sampleCount) {
            val startNs = System.nanoTime()
            val ok = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(target.first, target.second), timeoutMs)
                }
            }.isSuccess
            if (ok) {
                val rtt = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                samples.add(rtt)
            } else {
                failures++
            }
            if (i < sampleCount - 1) delay(60)
        }

        // Fallback latency measurement for UDP-only WireGuard servers
        var measuredSource = if (isCustomEndpoint) {
            com.example.fixlag.engine.MetricSource.VPN_SERVER_PROBE
        } else {
            com.example.fixlag.engine.MetricSource.REGIONAL_BASELINE
        }

        if (samples.isEmpty() && isCustomEndpoint) {
            val baseline = regionalProbeHosts[regionId]
            if (baseline != null) {
                failures = 0
                for (i in 0 until sampleCount) {
                    val startNs = System.nanoTime()
                    val ok = runCatching {
                        Socket().use { socket ->
                            socket.connect(InetSocketAddress(baseline.first, baseline.second), timeoutMs)
                        }
                    }.isSuccess
                    if (ok) {
                        val rtt = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                        samples.add(rtt)
                    } else {
                        failures++
                    }
                    if (i < sampleCount - 1) delay(60)
                }
                measuredSource = com.example.fixlag.engine.MetricSource.REGIONAL_BASELINE
            }
        }

        val lossPct = (failures.toFloat() / sampleCount.coerceAtLeast(1).toFloat()) * 100f

        if (samples.isEmpty()) {
            return@withContext com.example.fixlag.engine.RouteProbeResult(
                regionId = regionId,
                serverHost = target.first,
                serverPort = target.second,
                pingMs = null,
                jitterMs = null,
                packetLossPct = 100f,
                source = measuredSource,
                isReachable = false
            )
        }

        val medianPing = samples.sorted().let { it[it.size / 2] }
        val jitter = if (samples.size > 1) {
            samples.zipWithNext { a, b -> abs(a - b) }.average().toInt()
        } else {
            0
        }

        com.example.fixlag.engine.RouteProbeResult(
            regionId = regionId,
            serverHost = target.first,
            serverPort = target.second,
            pingMs = medianPing,
            jitterMs = jitter,
            packetLossPct = lossPct,
            source = measuredSource,
            isReachable = true
        )
    }
}
