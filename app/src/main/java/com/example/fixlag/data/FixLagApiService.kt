package com.example.fixlag.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class AuthRequest(val email: String, val password: String, val username: String? = null)
data class AuthResponse(val accessToken: String, val refreshToken: String, val username: String, val email: String)

data class RemoteRegionDto(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val shortCode: String,
    val online: Boolean,
    val activePops: Int,
    val healthPct: Int?,
    val recommended: Boolean,
    val probeHost: String?,
    val probePort: Int?
)

data class RemoteGameDto(
    val packageName: String,
    val title: String,
    val category: String,
    val routingPolicy: String
)

data class VpnConfigRequest(val regionId: String, val gamePackage: String?)
data class VpnConfigResponse(
    val serverId: String,
    val endpointHost: String,
    val endpointPort: Int,
    val serverPublicKey: String,
    val assignedAddress: String,
    val dnsServers: List<String>
)

/**
 * Retrofit contract for the FIX LAG Python FastAPI backend.
 * Base URL should be configured in Secrets / BuildConfig (FIX_LAG_API_BASE_URL).
 * Private WireGuard keys are never sent by or stored on the backend response.
 */
interface FixLagApiService {
    @POST("v1/auth/login")
    suspend fun login(@Body request: AuthRequest): AuthResponse

    @POST("v1/auth/register")
    suspend fun register(@Body request: AuthRequest): AuthResponse

    @GET("v1/regions")
    suspend fun getRegions(): List<RemoteRegionDto>

    @GET("v1/games")
    suspend fun getCatalogGames(): List<RemoteGameDto>

    @POST("v1/vpn/config")
    suspend fun requestVpnConfig(@Body request: VpnConfigRequest): VpnConfigResponse

    @GET("v1/sessions")
    suspend fun getSessions(): List<Map<String, Any>>

    @GET("v1/subscriptions/{userId}")
    suspend fun getSubscriptionStatus(@Path("userId") userId: String): Map<String, Any>
}
