package com.example.fixlag.data

import android.net.TrafficStats
import com.example.fixlag.engine.MetricSource
import com.example.fixlag.engine.RouteProbeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Real network measurement engine using pre-resolved TCP connect RTT probes and TrafficStats.
 *
 * Accuracy guarantees:
 * - Resolves DNS once *before* starting the RTT timer so DNS lookup never inflates Ping/Jitter.
 * - Runs 1 untimed warmup connect to wake Wi-Fi/cellular radio before collecting timed samples.
 * - Uses the median RTT across multiple samples so single OS/radio spikes do not bounce values.
 * - Never fabricates ping, jitter, or packet-loss values when offline or unreachable.
 */
class NetworkMonitor {

    private var lastRxBytes: Long = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
    private var lastTxBytes: Long = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
    private var lastTimestampMs: Long = System.currentTimeMillis()

    /**
     * Real physical cloud endpoints for each of the 7 geographic regions (TCP port 443).
     * These measure genuine round-trip network latency to each region — zero fake numbers.
     */
    private val regionalProbeHosts: Map<String, Pair<String, Int>> = mapOf(
        "europe" to ("dynamodb.eu-central-1.amazonaws.com" to 443),
        "middle_east" to ("objectstorage.me-jeddah-1.oraclecloud.com" to 443),
        "north_america" to ("dynamodb.us-east-1.amazonaws.com" to 443),
        "south_america" to ("dynamodb.sa-east-1.amazonaws.com" to 443),
        "asia" to ("dynamodb.ap-southeast-1.amazonaws.com" to 443),
        "africa" to ("dynamodb.af-south-1.amazonaws.com" to 443),
        "oceania" to ("dynamodb.ap-southeast-2.amazonaws.com" to 443)
    )

    private val regionalFallbackHosts: Map<String, Pair<String, Int>> = mapOf(
        "middle_east" to ("s3.me-central-1.amazonaws.com" to 443)
    )

    private data class ProbeSampleResult(
        val rtts: List<Int>,
        val failures: Int,
        val totalAttempted: Int
    )

    private suspend fun collectTcpSamples(
        host: String,
        port: Int,
        sampleCount: Int,
        timeoutMs: Int,
        runWarmup: Boolean = true,
        abortOnWarmupFailure: Boolean = false
    ): ProbeSampleResult? {
        val resolved = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return null

        // 1 untimed warmup probe wakes up mobile radio / ARP table without inflating sample #1.
        if (runWarmup) {
            val warmupOk = runCatching {
                Socket().use { socket ->
                    socket.tcpNoDelay = true
                    socket.connect(InetSocketAddress(resolved, port), timeoutMs.coerceAtMost(1100))
                }
            }.isSuccess
            if (!warmupOk && abortOnWarmupFailure) {
                return ProbeSampleResult(emptyList(), sampleCount, sampleCount)
            }
            if (warmupOk) delay(45)
        }

        val rtts = mutableListOf<Int>()
        var failures = 0

        for (i in 0 until sampleCount) {
            val startNs = System.nanoTime()
            val ok = runCatching {
                Socket().use { socket ->
                    socket.tcpNoDelay = true
                    socket.connect(InetSocketAddress(resolved, port), timeoutMs)
                }
            }.isSuccess

            if (ok) {
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000.0).roundToInt().coerceAtLeast(1)
                rtts.add(elapsedMs)
            } else {
                failures++
            }
            if (i < sampleCount - 1) delay(85)
        }

        return ProbeSampleResult(rtts, failures, sampleCount.coerceAtLeast(1))
    }

    private fun computeStats(samples: ProbeSampleResult): Triple<Int, Int, Float>? {
        if (samples.rtts.isEmpty()) return null
        val sorted = samples.rtts.sorted()
        val medianPing = sorted[sorted.size / 2]
        val jitter = if (samples.rtts.size > 1) {
            samples.rtts.zipWithNext { a, b -> abs(a - b) }.average().roundToInt()
        } else {
            0
        }
        val rawLoss = (samples.failures.toFloat() / samples.totalAttempted.toFloat()) * 100f
        val lossPct = (rawLoss * 10f).roundToInt() / 10f
        return Triple(medianPing, jitter, lossPct)
    }

    private fun readThroughputKbps(nowMs: Long): Pair<Long, Long> {
        val rxNow = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        val txNow = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        val dtSec = ((nowMs - lastTimestampMs).coerceAtLeast(250L)) / 1000.0
        val downKbps = (((rxNow - lastRxBytes).coerceAtLeast(0L) * 8.0) / 1000.0 / dtSec).toLong()
        val upKbps = (((txNow - lastTxBytes).coerceAtLeast(0L) * 8.0) / 1000.0 / dtSec).toLong()
        lastRxBytes = rxNow
        lastTxBytes = txNow
        lastTimestampMs = nowMs
        return downKbps to upKbps
    }

    /**
     * Runs [sampleCount] DNS-free TCP connect probes against [host]:[port] (defaults to
     * reliable public anycast endpoint 1.1.1.1:443 for baseline network RTT).
     */
    suspend fun measureNetwork(
        host: String = "1.1.1.1",
        port: Int = 443,
        sampleCount: Int = 6,
        timeoutMs: Int = 1500
    ): NetworkMetrics = withContext(Dispatchers.IO) {
        val samples = collectTcpSamples(
            host = host,
            port = port,
            sampleCount = sampleCount,
            timeoutMs = timeoutMs,
            runWarmup = true
        )
        val now = System.currentTimeMillis()
        val (downKbps, upKbps) = readThroughputKbps(now)
        val stats = samples?.let { computeStats(it) }

        if (stats == null) {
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

        val (medianPing, jitter, lossPct) = stats
        NetworkMetrics(
            pingMs = medianPing,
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
     * Measures Home screen metrics for the currently selected region (or 1.1.1.1:443 for Auto),
     * matching the exact TCP probe methodology used on the Servers screen.
     */
    suspend fun measureForRegion(
        regionId: String?,
        overrideHost: String? = null,
        overridePort: Int? = null,
        sampleCount: Int = 6,
        timeoutMs: Int = 1500
    ): NetworkMetrics = withContext(Dispatchers.IO) {
        if (regionId.isNullOrBlank() || regionId == "auto") {
            return@withContext measureNetwork(
                host = "1.1.1.1",
                port = 443,
                sampleCount = sampleCount,
                timeoutMs = timeoutMs
            )
        }
        val probe = measureRegionProbe(
            regionId = regionId,
            overrideHost = overrideHost,
            overridePort = overridePort,
            sampleCount = sampleCount,
            timeoutMs = timeoutMs
        )
        val now = System.currentTimeMillis()
        val (downKbps, upKbps) = readThroughputKbps(now)
        NetworkMetrics(
            pingMs = probe.pingMs,
            jitterMs = probe.jitterMs,
            packetLossPct = probe.packetLossPct,
            downloadKbps = downKbps,
            uploadKbps = upKbps,
            isMeasured = true,
            probeTarget = probe.serverHost?.let { "${it}:${probe.serverPort ?: 443}" } ?: regionId,
            lastUpdatedMs = now
        )
    }

    suspend fun measureRegionPingMs(
        regionId: String,
        overrideHost: String? = null,
        overridePort: Int? = null,
        sampleCount: Int = 5,
        timeoutMs: Int = 1500
    ): Int? = measureRegionProbe(
        regionId = regionId,
        overrideHost = overrideHost,
        overridePort = overridePort,
        sampleCount = sampleCount,
        timeoutMs = timeoutMs
    ).pingMs

    /**
     * Full multi-metric DNS-free TCP probe returning median Ping, Jitter, Packet Loss %, and
     * exact [MetricSource] tag so baseline tests are never misrepresented.
     */
    suspend fun measureRegionProbe(
        regionId: String,
        overrideHost: String? = null,
        overridePort: Int? = null,
        sampleCount: Int = 5,
        timeoutMs: Int = 1500
    ): RouteProbeResult = withContext(Dispatchers.IO) {
        val isCustomEndpoint = !overrideHost.isNullOrBlank() && (overridePort ?: 0) > 0
        val customHost = overrideHost?.trim().orEmpty()
        val customPort = overridePort ?: 51820

        // Standard WireGuard UDP-only port (51820) does not answer TCP SYN handshakes.
        // Verify DNS resolution once, then probe the region's TCP/443 host cleanly without
        // wasting seconds timing out on TCP 51820.
        if (isCustomEndpoint) {
            val dnsResolved = runCatching { InetAddress.getByName(customHost) }.isSuccess
            if (!dnsResolved) {
                return@withContext RouteProbeResult(
                    regionId = regionId,
                    serverHost = customHost,
                    serverPort = customPort,
                    pingMs = null,
                    jitterMs = null,
                    packetLossPct = 100f,
                    source = MetricSource.VPN_SERVER_PROBE,
                    isReachable = false
                )
            }
            if (customPort != 51820) {
                val customSamples = collectTcpSamples(
                    host = customHost,
                    port = customPort,
                    sampleCount = sampleCount,
                    timeoutMs = timeoutMs,
                    runWarmup = true,
                    abortOnWarmupFailure = true
                )
                val customStats = customSamples?.let { computeStats(it) }
                if (customStats != null) {
                    return@withContext RouteProbeResult(
                        regionId = regionId,
                        serverHost = customHost,
                        serverPort = customPort,
                        pingMs = customStats.first,
                        jitterMs = customStats.second,
                        packetLossPct = customStats.third,
                        source = MetricSource.VPN_SERVER_PROBE,
                        isReachable = true
                    )
                }
            }
        }

        val baseline = regionalProbeHosts[regionId]
            ?: return@withContext RouteProbeResult(
                regionId = regionId,
                serverHost = if (isCustomEndpoint) customHost else null,
                serverPort = if (isCustomEndpoint) customPort else null,
                pingMs = null,
                jitterMs = null,
                packetLossPct = 100f,
                source = MetricSource.GAME_SERVER_UNKNOWN,
                isReachable = false
            )

        val baselineSamples = collectTcpSamples(
            host = baseline.first,
            port = baseline.second,
            sampleCount = sampleCount,
            timeoutMs = timeoutMs,
            runWarmup = true,
            abortOnWarmupFailure = regionalFallbackHosts.containsKey(regionId)
        )
        val baselineStats = baselineSamples?.let { computeStats(it) }

        if (baselineStats != null) {
            return@withContext RouteProbeResult(
                regionId = regionId,
                serverHost = baseline.first,
                serverPort = baseline.second,
                pingMs = baselineStats.first,
                jitterMs = baselineStats.second,
                packetLossPct = baselineStats.third,
                source = MetricSource.REGIONAL_BASELINE,
                isReachable = true
            )
        }

        val fallback = regionalFallbackHosts[regionId]
        if (fallback != null) {
            val fallbackSamples = collectTcpSamples(
                host = fallback.first,
                port = fallback.second,
                sampleCount = sampleCount,
                timeoutMs = timeoutMs,
                runWarmup = true
            )
            val fallbackStats = fallbackSamples?.let { computeStats(it) }
            if (fallbackStats != null) {
                return@withContext RouteProbeResult(
                    regionId = regionId,
                    serverHost = fallback.first,
                    serverPort = fallback.second,
                    pingMs = fallbackStats.first,
                    jitterMs = fallbackStats.second,
                    packetLossPct = fallbackStats.third,
                    source = MetricSource.REGIONAL_BASELINE,
                    isReachable = true
                )
            }
        }

        RouteProbeResult(
            regionId = regionId,
            serverHost = baseline.first,
            serverPort = baseline.second,
            pingMs = null,
            jitterMs = null,
            packetLossPct = 100f,
            source = MetricSource.REGIONAL_BASELINE,
            isReachable = false
        )
    }
}
