package com.example.fixlag.data

import android.app.ActivityManager
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build

data class GameBoostSnapshot(
    val availableRamMb: Long,
    val totalRamMb: Long,
    val lowLatencyWifiActive: Boolean,
    val dndActive: Boolean
)

/**
 * Real Android Game Booster engine using official, Play-compliant APIs:
 * 1. WifiManager.WIFI_MODE_FULL_LOW_LATENCY (API 29+) to keep Wi-Fi out of power-save mode.
 * 2. ActivityManager.MemoryInfo to report real device free/total RAM.
 * 3. GameFocusManager (NotificationManager DND) to silence interruptions without overlays.
 */
object GameBoosterManager {

    private var wifiLock: WifiManager.WifiLock? = null

    fun readMemoryInfo(context: Context): Pair<Long, Long> {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return@runCatching 0L to 0L
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            val availMb = info.availMem / (1024L * 1024L)
            val totalMb = info.totalMem / (1024L * 1024L)
            availMb to totalMb
        }.getOrDefault(0L to 0L)
    }

    /**
     * Engages real Android low-latency Wi-Fi lock and DND silently before launching a game.
     */
    fun activateGameBoost(context: Context, enableDnd: Boolean): GameBoostSnapshot {
        val wifiActive = acquireLowLatencyWifiLock(context)
        val dndActive = if (enableDnd) GameFocusManager.enableDndIfPermitted(context) else false
        val (availMb, totalMb) = readMemoryInfo(context)
        return GameBoostSnapshot(
            availableRamMb = availMb,
            totalRamMb = totalMb,
            lowLatencyWifiActive = wifiActive,
            dndActive = dndActive
        )
    }

    /**
     * Releases the low-latency Wi-Fi lock and restores the previous DND filter.
     */
    fun deactivateGameBoost(context: Context) {
        runCatching {
            if (wifiLock?.isHeld == true) {
                wifiLock?.release()
            }
        }
        wifiLock = null
        GameFocusManager.restorePreviousFilter(context)
    }

    @Suppress("DEPRECATION")
    private fun acquireLowLatencyWifiLock(context: Context): Boolean {
        val appCtx = context.applicationContext
        val wm = appCtx.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return false
        return runCatching {
            if (wifiLock == null) {
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm.createWifiLock(mode, "FixLag:GameBoostWifiLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
            wifiLock?.isHeld == true
        }.getOrDefault(false)
    }
}
