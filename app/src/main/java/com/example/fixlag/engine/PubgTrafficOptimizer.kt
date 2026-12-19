package com.example.fixlag.engine

import com.example.fixlag.data.GameEntry

/**
 * PUBG Mobile regional variant catalog and Split Tunneling routing planner.
 * Keeps game traffic isolated without routing unrelated apps unnecessarily.
 */
object PubgTrafficOptimizer {

    val pubgPackageVariants: Set<String> = setOf(
        "com.tencent.ig",           // PUBG Mobile Global
        "com.pubg.krmobile",        // PUBG Mobile KR
        "com.vng.pubgmobile",       // PUBG Mobile VN
        "com.tencent.tmgp.pubgmhd", // Game for Peace (CN)
        "com.pubg.imobile",         // BGMI (India)
        "com.tencent.iglite",       // PUBG Mobile Lite
        "com.rekoo.pubgm",          // PUBG Mobile TW
        "com.pubg.newstate"         // New State Mobile
    )

    fun isPubgVariant(packageName: String): Boolean =
        pubgPackageVariants.contains(packageName)

    /**
     * Resolves the exact list of packages to place inside Android VpnService Split Tunneling.
     * Excludes FIX LAG's own packageName and never routes unrelated background apps.
     */
    fun buildAllowedPackagesForSplitTunnel(
        selectedGame: GameEntry,
        installedGames: List<GameEntry>,
        universalRouting: Boolean,
        appPackageName: String
    ): List<String> {
        if (universalRouting) return emptyList()

        val targetPackages = linkedSetOf<String>()
        if (selectedGame.isInstalled && selectedGame.packageName != appPackageName) {
            targetPackages.add(selectedGame.packageName)
        }

        // If user selected a PUBG variant, also include any other installed PUBG variants
        // marked as My Games (or keep strict single-app routing when only one is installed).
        installedGames
            .filter { it.isMyGame && it.isInstalled && it.packageName != appPackageName }
            .forEach { targetPackages.add(it.packageName) }

        return targetPackages.toList()
    }
}
