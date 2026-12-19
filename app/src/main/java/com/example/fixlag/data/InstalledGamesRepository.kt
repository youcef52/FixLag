package com.example.fixlag.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Universal Game Discovery backed by Android PackageManager.
 * Uses Play-policy-compliant <queries> launcher intent instead of QUERY_ALL_PACKAGES.
 */
class InstalledGamesRepository(private val context: Context) {

    private val iconCache = mutableMapOf<String, Drawable?>()

    suspend fun discoverInstalledApps(): List<GameEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val catalogByPkg = FixLagCatalog.catalogGames.associateBy { it.packageName }
        val seen = mutableSetOf<String>()

        resolveInfos.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName || !seen.add(pkg)) return@mapNotNull null

            val appInfo = info.activityInfo.applicationInfo
            val isGame = isLikelyGame(appInfo, pkg)
            val catalog = catalogByPkg[pkg]
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)

            // Cache icon for UI display
            if (!iconCache.containsKey(pkg)) {
                iconCache[pkg] = runCatching { info.loadIcon(pm) }.getOrNull()
            }

            if (catalog != null) {
                catalog.copy(
                    title = label.ifBlank { catalog.title },
                    isInstalled = true
                )
            } else {
                GameEntry(
                    packageName = pkg,
                    title = label,
                    category = GameCategory.INSTALLED,
                    isInstalled = true,
                    isCatalogEntry = false,
                    isSupported = true,
                    policyNote = if (isGame) "Installed Game" else "Installed App",
                    accentStart = if (isGame) Color(0xFF2E1560) else Color(0xFF1A1033),
                    accentEnd = if (isGame) Color(0xFF8B3DFF) else Color(0xFF5A45A3),
                    emblemTag = if (isGame) "GAME" else "APP"
                )
            }
        }.sortedBy { it.title.lowercase() }
    }

    fun getAppIcon(packageName: String): Drawable? {
        return iconCache[packageName] ?: runCatching {
            context.packageManager.getApplicationIcon(packageName)
        }.getOrNull().also { iconCache[packageName] = it }
    }

    private fun isLikelyGame(appInfo: ApplicationInfo, packageName: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            appInfo.category == ApplicationInfo.CATEGORY_GAME
        ) {
            return true
        }
        @Suppress("DEPRECATION")
        if ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0) {
            return true
        }
        val lower = packageName.lowercase()
        val keywords = listOf(
            "game", "gaming", "pubg", "callofduty", "fortnite", "freefire",
            "roblox", "minecraft", "mihoyo", "supercell", "riotgames",
            "ea.gp", "mobile.legends", "brawlstars", "clash", "genshin", "arena"
        )
        return keywords.any { lower.contains(it) }
    }
}
