package com.example.fixlag.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.fixlag.engine.ConnectionSecurityGuard
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Firestore document model for `/servers/{serverId}`.
 * Matches `firebase-blueprint.json` and `firestore.rules` 1:1.
 * No `is`-prefixed booleans to preserve reliable Firestore property mapping.
 */
@Keep
@IgnoreExtraProperties
data class CloudServerRecord(
    @DocumentId val id: String = "",
    val regionId: String = "",
    val endpointHost: String = "",
    val endpointPort: Int = 51820,
    val publicKey: String = "",
    val enabled: Boolean = true,
    val tier: String = "free",
    val maxConnections: Int? = null,
    val activeConnections: Int? = null,
    val cpuPct: Float? = null,
    val ramPct: Float? = null,
    val bandwidthMbps: Float? = null,
    val maxBandwidthMbps: Float? = null,
    val apiBaseUrl: String = "",
    val clientAddress: String = "10.2.0.2/32",
    val dnsServers: String = "10.2.0.1,1.1.1.1"
) {
    fun toRemoteServerConfigOrNull(): RemoteServerConfig? {
        if (!enabled) return null
        val host = endpointHost.trim()
        val key = publicKey.trim()
        if (regionId.isBlank() || host.isBlank() || host.contains(" ") || endpointPort !in 1..65535) {
            return null
        }
        if (!ConnectionSecurityGuard.isValidWireGuardPublicKey(key) && key.length < 32) {
            return null
        }
        return RemoteServerConfig(
            regionId = regionId.trim(),
            endpointHost = host,
            endpointPort = endpointPort,
            publicKey = key,
            apiBaseUrl = apiBaseUrl.trim(),
            clientAddress = clientAddress.trim().ifBlank { "10.2.0.2/32" },
            dnsServers = dnsServers.trim().ifBlank { "10.2.0.1,1.1.1.1" }
        )
    }
}

/**
 * Real-time Firestore listener for admin-managed VPN server nodes (`/servers`).
 * Allows adding free test servers now and swapping in paid servers later from
 * Firebase Console without modifying app UI or shipping a new APK.
 */
class CloudServerRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeServers(uid: String?): Flow<List<CloudServerRecord>> {
        if (uid.isNullOrBlank()) {
            return flowOf(emptyList())
        }
        val path = "servers"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    runCatching { doc.toObject(CloudServerRecord::class.java) }.getOrNull()
                }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, path)
                emit(emptyList())
            }
    }
}
