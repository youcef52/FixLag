package com.example.fixlag.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Validated remote WireGuard server configuration for one of the 7 geographic regions.
 * Never fabricates endpoints; only real user/admin-provisioned hosts are stored.
 */
data class RemoteServerConfig(
    val regionId: String,
    val endpointHost: String,
    val endpointPort: Int,
    val publicKey: String,
    val apiBaseUrl: String = "",
    val clientAddress: String = "10.2.0.2/32",
    val dnsServers: String = "1.1.1.1,8.8.8.8"
) {
    fun isValid(): Boolean {
        val host = endpointHost.trim()
        return host.isNotEmpty() &&
            !host.contains(" ") &&
            endpointPort in 1..65535 &&
            publicKey.trim().length >= 32
    }

    fun serialize(): String =
        listOf(
            regionId,
            endpointHost.trim(),
            endpointPort.toString(),
            publicKey.trim(),
            apiBaseUrl.trim(),
            clientAddress.trim(),
            dnsServers.trim()
        ).joinToString("|")

    companion object {
        fun deserializeAll(raw: String): Map<String, RemoteServerConfig> {
            if (raw.isBlank()) return emptyMap()
            return raw.lines()
                .mapNotNull { line ->
                    val parts = line.split("|")
                    if (parts.size < 4) return@mapNotNull null
                    val port = parts[2].toIntOrNull() ?: return@mapNotNull null
                    val cfg = RemoteServerConfig(
                        regionId = parts[0],
                        endpointHost = parts[1],
                        endpointPort = port,
                        publicKey = parts[3],
                        apiBaseUrl = parts.getOrNull(4).orEmpty(),
                        clientAddress = parts.getOrNull(5)?.takeIf { it.isNotBlank() } ?: "10.2.0.2/32",
                        dnsServers = parts.getOrNull(6)?.takeIf { it.isNotBlank() } ?: "1.1.1.1,8.8.8.8"
                    )
                    if (cfg.isValid()) cfg.regionId to cfg else null
                }
                .toMap()
        }

        fun serializeAll(map: Map<String, RemoteServerConfig>): String =
            map.values.joinToString("\n") { it.serialize() }
    }
}

/**
 * Real TCP reachability & latency health check for configured remote VPN endpoints.
 */
object RemoteServerHealthChecker {
    suspend fun checkServerLatencyMs(host: String, port: Int, timeoutMs: Int = 2000): Int? =
        withContext(Dispatchers.IO) {
            val startNs = System.nanoTime()
            val ok = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
            }.isSuccess
            if (ok) ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1) else null
        }
}
