package com.example.fixlag.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.fixLagDataStore: DataStore<Preferences> by preferencesDataStore(name = "fixlag_prefs")

data class StoredPreferences(
    val language: AppLanguage = AppLanguage.systemDefault(),
    val darkMode: Boolean = true,
    val autoConnect: Boolean = false,
    val autoServerSelect: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val startOnBoot: Boolean = false,
    val universalRouting: Boolean = false,
    val autoLaunchGame: Boolean = true,
    val gameFocusDnd: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val welcomeCompleted: Boolean = false,
    val selectedGamePackage: String = "com.activision.callofduty.shooter",
    val selectedRegionId: String = "auto",
    val isSignedIn: Boolean = false,
    val username: String = "Guest Player",
    val email: String = "Sign in to sync profile",
    val trialActive: Boolean = false,
    val trialStartedAtMs: Long = 0L,
    val activePlanId: String = SubscriptionPlanType.FREE_TRIAL.id,
    val remoteServersRaw: String = "",
    val vipExpiresAtMs: Long = 0L
) {
    val hasActiveVipCode: Boolean
        get() = vipExpiresAtMs > System.currentTimeMillis()

    val hasPaidPlan: Boolean
        get() = hasActiveVipCode || (trialActive && activePlanId != SubscriptionPlanType.FREE_TRIAL.id)

    val isTrialExpired: Boolean
        get() = trialStartedAtMs > 0L &&
            (System.currentTimeMillis() - trialStartedAtMs) >= TRIAL_DURATION_MS &&
            !hasPaidPlan

    val hasActiveAccess: Boolean
        get() = hasPaidPlan || (trialActive && !isTrialExpired)

    val activeRemainingDays: Int
        get() {
            val now = System.currentTimeMillis()
            val trialExpiry = if (trialActive && trialStartedAtMs > 0L) {
                trialStartedAtMs + TRIAL_DURATION_MS
            } else 0L
            val bestExpiry = maxOf(vipExpiresAtMs, trialExpiry)
            val left = bestExpiry - now
            return if (left <= 0L) 0 else ((left + 86_399_999L) / 86_400_000L).toInt()
        }

    companion object {
        const val TRIAL_DURATION_MS: Long = 3L * 24L * 60L * 60L * 1000L
    }
}

class FixLagPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val AUTO_CONNECT = booleanPreferencesKey("auto_connect")
        val AUTO_SERVER_SELECT = booleanPreferencesKey("auto_server_select")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
        val UNIVERSAL_ROUTING = booleanPreferencesKey("universal_routing")
        val AUTO_LAUNCH_GAME = booleanPreferencesKey("auto_launch_game")
        val GAME_FOCUS_DND = booleanPreferencesKey("game_focus_dnd")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val WELCOME_DONE = booleanPreferencesKey("welcome_done")
        val SELECTED_GAME = stringPreferencesKey("selected_game")
        val SELECTED_REGION = stringPreferencesKey("selected_region")
        val IS_SIGNED_IN = booleanPreferencesKey("is_signed_in")
        val USERNAME = stringPreferencesKey("username")
        val EMAIL = stringPreferencesKey("email")
        val TRIAL_ACTIVE = booleanPreferencesKey("trial_active")
        val TRIAL_STARTED_MS = longPreferencesKey("trial_started_ms")
        val ACTIVE_PLAN_ID = stringPreferencesKey("active_plan_id")
        val REMOTE_SERVERS_RAW = stringPreferencesKey("remote_servers_raw")
        val VIP_EXPIRES_AT_MS = longPreferencesKey("vip_expires_at_ms")
    }

    val preferencesFlow: Flow<StoredPreferences> = context.fixLagDataStore.data.map { prefs ->
        StoredPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            autoConnect = prefs[Keys.AUTO_CONNECT] ?: false,
            autoServerSelect = prefs[Keys.AUTO_SERVER_SELECT] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            startOnBoot = prefs[Keys.START_ON_BOOT] ?: false,
            universalRouting = prefs[Keys.UNIVERSAL_ROUTING] ?: false,
            autoLaunchGame = prefs[Keys.AUTO_LAUNCH_GAME] ?: true,
            gameFocusDnd = prefs[Keys.GAME_FOCUS_DND] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            welcomeCompleted = prefs[Keys.WELCOME_DONE] ?: false,
            selectedGamePackage = prefs[Keys.SELECTED_GAME] ?: "com.activision.callofduty.shooter",
            selectedRegionId = prefs[Keys.SELECTED_REGION] ?: "auto",
            isSignedIn = prefs[Keys.IS_SIGNED_IN] ?: false,
            username = prefs[Keys.USERNAME] ?: "Guest Player",
            email = prefs[Keys.EMAIL] ?: "Sign in to sync profile",
            trialActive = prefs[Keys.TRIAL_ACTIVE] ?: false,
            trialStartedAtMs = prefs[Keys.TRIAL_STARTED_MS] ?: 0L,
            activePlanId = prefs[Keys.ACTIVE_PLAN_ID] ?: SubscriptionPlanType.FREE_TRIAL.id,
            remoteServersRaw = prefs[Keys.REMOTE_SERVERS_RAW] ?: "",
            vipExpiresAtMs = prefs[Keys.VIP_EXPIRES_AT_MS] ?: 0L
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.fixLagDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.fixLagDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setAutoConnect(enabled: Boolean) {
        context.fixLagDataStore.edit { it[Keys.AUTO_CONNECT] = enabled }
    }

    suspend fun setAutoServerSelect(enabled: Boolean) {
        context.fixLagDataStore.edit { it[Keys.AUTO_SERVER_SELECT] = enabled }
    }

    suspend fun setNotifications(enabled: Boolean) {
        context.fixLagDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setStartOnBoot(enabled: Boolean) {
        context.fixLagDataStore.edit { it[Keys.START_ON_BOOT] = enabled }
    }

    suspend fun setUniversalRouting(enabled: Boolean) {
        context.fixLagDataStore.edit { it[Keys.UNIVERSAL_ROUTING] = enabled }
    }

    suspend fun setAutoLaunchGame(enabled: Boolean) {
        context.fixLagDataStore.edit { it[Keys.AUTO_LAUNCH_GAME] = enabled }
    }

    suspend fun setGameFocusDnd(enabled: Boolean) {
        context.fixLagDataStore.edit { it[Keys.GAME_FOCUS_DND] = enabled }
    }

    suspend fun saveRemoteServersRaw(raw: String) {
        context.fixLagDataStore.edit { it[Keys.REMOTE_SERVERS_RAW] = raw }
    }

    suspend fun completeOnboarding() {
        context.fixLagDataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    suspend fun completeWelcome() {
        context.fixLagDataStore.edit { it[Keys.WELCOME_DONE] = true }
    }

    suspend fun setSelectedGame(packageName: String) {
        context.fixLagDataStore.edit { it[Keys.SELECTED_GAME] = packageName }
    }

    suspend fun setSelectedRegion(regionId: String) {
        context.fixLagDataStore.edit {
            it[Keys.SELECTED_REGION] = regionId
            it[Keys.AUTO_SERVER_SELECT] = (regionId == "auto")
        }
    }

    suspend fun signInLocal(username: String, email: String) {
        context.fixLagDataStore.edit {
            it[Keys.IS_SIGNED_IN] = true
            it[Keys.USERNAME] = username.trim()
            it[Keys.EMAIL] = email.trim()
        }
    }

    suspend fun signOut() {
        context.fixLagDataStore.edit {
            it[Keys.IS_SIGNED_IN] = false
            it[Keys.USERNAME] = "Guest Player"
            it[Keys.EMAIL] = "Sign in to sync profile"
            it[Keys.VIP_EXPIRES_AT_MS] = 0L
        }
    }

    suspend fun setVipExpiresAtMs(expiresAtMs: Long) {
        context.fixLagDataStore.edit {
            it[Keys.VIP_EXPIRES_AT_MS] = expiresAtMs
        }
    }

    suspend fun activateFreeTrial(): Boolean {
        var activated = false
        context.fixLagDataStore.edit {
            val alreadyStarted = (it[Keys.TRIAL_STARTED_MS] ?: 0L) > 0L
            if (!alreadyStarted || com.example.BuildConfig.DEBUG) {
                it[Keys.TRIAL_ACTIVE] = true
                it[Keys.TRIAL_STARTED_MS] = System.currentTimeMillis()
                it[Keys.ACTIVE_PLAN_ID] = SubscriptionPlanType.FREE_TRIAL.id
                activated = true
            }
        }
        return activated
    }
}
