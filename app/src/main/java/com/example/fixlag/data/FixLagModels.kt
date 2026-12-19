package com.example.fixlag.data

import androidx.compose.ui.graphics.Color

enum class ConnectionState {
    DISCONNECTED,       // READY
    TESTING_SERVERS,
    SELECTING_BEST_ROUTE,
    CONNECTING,
    ESTABLISHING_VPN,
    VERIFYING_VPN,
    VERIFYING_ROUTING,
    PREPARING_GAME,
    LAUNCHING_GAME,
    GAME_LAUNCHED,
    CONNECTED,
    RECONNECTING,
    SERVER_NOT_CONFIGURED,
    FAILED
}

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    ENGLISH("en", "English", false),
    ARABIC("ar", "العربية", true),
    FRENCH("fr", "Français", false),
    SPANISH("es", "Español", false),
    TURKISH("tr", "Türkçe", false),
    PORTUGUESE("pt", "Português", false),
    GERMAN("de", "Deutsch", false),
    RUSSIAN("ru", "Русский", false),
    INDONESIAN("id", "Bahasa Indonesia", false),
    PERSIAN("fa", "فارسی", true),
    URDU("ur", "اردو", true),
    HINDI("hi", "हिन्दी", false),
    CHINESE("zh", "中文", false),
    JAVANESE("jv", "Basa Jawa", false),
    UKRAINIAN("uk", "Українська", false),
    KOREAN("ko", "한국어", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code == null) systemDefault()
            else entries.firstOrNull { it.code == code } ?: ENGLISH

        fun systemDefault(): AppLanguage {
            val sysCode = java.util.Locale.getDefault().language.lowercase()
            val normalized = when (sysCode) {
                "in" -> "id" // Android legacy code for Indonesian
                else -> sysCode
            }
            return entries.firstOrNull { it.code == normalized } ?: ENGLISH
        }
    }
}

enum class GameCategory(val id: String) {
    ALL("all"),
    MY_GAMES("my_games"),
    INSTALLED("installed"),
    POPULAR("popular"),
    FPS("fps"),
    MOBA("moba"),
    RPG("rpg")
}

enum class RegionAvailability {
    ONLINE,
    DEGRADED,
    COMING_SOON,
    NOT_CONFIGURED
}

enum class SubscriptionPlanType(
    val id: String,
    val priceLabel: String,
    val periodLabel: String,
    val badge: String? = null
) {
    FREE_TRIAL("trial", "Free", "3 Days"),
    MONTHLY("monthly", "$4.99", "/ month", null),
    QUARTERLY("quarterly", "$12.99", "/ 3 months", "Save 35%"),
    ANNUAL("annual", "$39.99", "/ year", "Save 67%")
}

data class GameEntry(
    val packageName: String,
    val title: String,
    val category: GameCategory,
    val isPopular: Boolean = false,
    val isInstalled: Boolean = false,
    val isMyGame: Boolean = false,
    val isCatalogEntry: Boolean = true,
    val isSupported: Boolean = true,
    val policyNote: String = "Generic VPN Routing",
    val accentStart: Color = Color(0xFF0A244D),
    val accentEnd: Color = Color(0xFF00D4FF),
    val emblemTag: String = "GAME"
)

data class RegionInfo(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val shortCode: String,
    val availability: RegionAvailability = RegionAvailability.NOT_CONFIGURED,
    val latencyMs: Int? = null,
    val jitterMs: Int? = null,
    val packetLossPct: Float? = null,
    val serverHealthPct: Int? = null,
    val activePops: Int = 0,
    val isRecommended: Boolean = false,
    val isFavorite: Boolean = false,
    val endpointHost: String? = null,
    val endpointPort: Int? = null
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.FRENCH -> when (id) {
            "europe" -> "Europe"
            "middle_east" -> "Moyen-Orient"
            "north_america" -> "Amérique du Nord"
            "south_america" -> "Amérique du Sud"
            "asia" -> "Asie"
            "africa" -> "Afrique"
            else -> "Océanie"
        }
        AppLanguage.SPANISH -> when (id) {
            "europe" -> "Europa"
            "middle_east" -> "Oriente Medio"
            "north_america" -> "Norteamérica"
            "south_america" -> "Sudamérica"
            "asia" -> "Asia"
            "africa" -> "África"
            else -> "Oceanía"
        }
        AppLanguage.TURKISH -> when (id) {
            "europe" -> "Avrupa"
            "middle_east" -> "Orta Doğu"
            "north_america" -> "Kuzey Amerika"
            "south_america" -> "Güney Amerika"
            "asia" -> "Asya"
            "africa" -> "Afrika"
            else -> "Okyanusya"
        }
        AppLanguage.PORTUGUESE -> when (id) {
            "europe" -> "Europa"
            "middle_east" -> "Oriente Médio"
            "north_america" -> "América do Norte"
            "south_america" -> "América do Sul"
            "asia" -> "Ásia"
            "africa" -> "África"
            else -> "Oceania"
        }
        AppLanguage.GERMAN -> when (id) {
            "europe" -> "Europa"
            "middle_east" -> "Naher Osten"
            "north_america" -> "Nordamerika"
            "south_america" -> "Südamerika"
            "asia" -> "Asien"
            "africa" -> "Afrika"
            else -> "Ozeanien"
        }
        AppLanguage.RUSSIAN -> when (id) {
            "europe" -> "Европа"
            "middle_east" -> "Ближний Восток"
            "north_america" -> "Северная Америка"
            "south_america" -> "Южная Америка"
            "asia" -> "Азия"
            "africa" -> "Африка"
            else -> "Океания"
        }
        AppLanguage.INDONESIAN -> when (id) {
            "europe" -> "Eropa"
            "middle_east" -> "Timur Tengah"
            "north_america" -> "Amerika Utara"
            "south_america" -> "Amerika Selatan"
            "asia" -> "Asia"
            "africa" -> "Afrika"
            else -> "Oseania"
        }
        AppLanguage.PERSIAN -> when (id) {
            "europe" -> "اروپا"
            "middle_east" -> "خاورمیانه"
            "north_america" -> "آمریکای شمالی"
            "south_america" -> "آمریکای جنوبی"
            "asia" -> "آسیا"
            "africa" -> "آفریقا"
            else -> "اقیانوسیه"
        }
        AppLanguage.URDU -> when (id) {
            "europe" -> "یورپ"
            "middle_east" -> "مشرق وسطیٰ"
            "north_america" -> "شمالی امریکہ"
            "south_america" -> "جنوبی امریکہ"
            "asia" -> "ایشیا"
            "africa" -> "افریقہ"
            else -> "اوشیانا"
        }
        AppLanguage.HINDI -> when (id) {
            "europe" -> "यूरोप"
            "middle_east" -> "मध्य पूर्व"
            "north_america" -> "उत्तरी अमेरिका"
            "south_america" -> "दक्षिण अमेरिका"
            "asia" -> "एशिया"
            "africa" -> "अफ्रीका"
            else -> "ओशिनिया"
        }
        AppLanguage.CHINESE -> when (id) {
            "europe" -> "欧洲"
            "middle_east" -> "中东"
            "north_america" -> "北美"
            "south_america" -> "南美"
            "asia" -> "亚洲"
            "africa" -> "非洲"
            else -> "大洋洲"
        }
        AppLanguage.JAVANESE -> when (id) {
            "europe" -> "Eropa"
            "middle_east" -> "Timur Tengah"
            "north_america" -> "Amerika Lor"
            "south_america" -> "Amerika Kidul"
            "asia" -> "Asia"
            "africa" -> "Afrika"
            else -> "Oseania"
        }
        AppLanguage.UKRAINIAN -> when (id) {
            "europe" -> "Європа"
            "middle_east" -> "Близький Схід"
            "north_america" -> "Північна Америка"
            "south_america" -> "Південна Америка"
            "asia" -> "Азія"
            "africa" -> "Африка"
            else -> "Океанія"
        }
        AppLanguage.KOREAN -> when (id) {
            "europe" -> "유럽"
            "middle_east" -> "중동"
            "north_america" -> "북미"
            "south_america" -> "남미"
            "asia" -> "아시아"
            "africa" -> "아프리카"
            else -> "오세아니아"
        }
        AppLanguage.ENGLISH -> nameEn
    }
}

data class NetworkMetrics(
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val packetLossPct: Float? = null,
    val downloadKbps: Long? = null,
    val uploadKbps: Long? = null,
    val isMeasured: Boolean = false,
    val probeTarget: String = "Network Probe",
    val lastUpdatedMs: Long = 0L
)

data class UserAccount(
    val isSignedIn: Boolean = false,
    val username: String = "Guest Player",
    val email: String = "Sign in to sync profile",
    val activePlan: SubscriptionPlanType = SubscriptionPlanType.FREE_TRIAL,
    val isTrialActive: Boolean = false,
    val trialStartedAtMs: Long = 0L,
    val trialDurationDays: Int = 3,
    val subscriptionExpiresAtMs: Long = 0L
) {
    val remainingTrialDays: Int
        get() {
            if (!isTrialActive || trialStartedAtMs <= 0L) return 0
            val expires = trialStartedAtMs + trialDurationDays * 86_400_000L
            val diff = expires - System.currentTimeMillis()
            return if (diff <= 0L) 0 else ((diff + 86_399_999L) / 86_400_000L).toInt()
        }
}

object FixLagCatalog {
    /**
     * Exactly seven geographic regions as mandated by the FIX LAG architecture.
     * No country names are displayed in the region selector.
     * No fake IPs, availability, or latency values are invented; regions without verified
     * backend endpoints honestly report NOT_CONFIGURED / COMING_SOON until synced.
     */
    val sevenRegions: List<RegionInfo> = listOf(
        RegionInfo(
            id = "europe",
            nameEn = "Europe",
            nameAr = "أوروبا",
            shortCode = "EU",
            availability = RegionAvailability.NOT_CONFIGURED,
            isRecommended = true
        ),
        RegionInfo(
            id = "middle_east",
            nameEn = "Middle East",
            nameAr = "الشرق الأوسط",
            shortCode = "ME",
            availability = RegionAvailability.NOT_CONFIGURED,
            isRecommended = true
        ),
        RegionInfo(
            id = "north_america",
            nameEn = "North America",
            nameAr = "أمريكا الشمالية",
            shortCode = "NA",
            availability = RegionAvailability.NOT_CONFIGURED
        ),
        RegionInfo(
            id = "south_america",
            nameEn = "South America",
            nameAr = "أمريكا الجنوبية",
            shortCode = "SA",
            availability = RegionAvailability.COMING_SOON
        ),
        RegionInfo(
            id = "asia",
            nameEn = "Asia",
            nameAr = "آسيا",
            shortCode = "AS",
            availability = RegionAvailability.NOT_CONFIGURED,
            isRecommended = true
        ),
        RegionInfo(
            id = "africa",
            nameEn = "Africa",
            nameAr = "أفريقيا",
            shortCode = "AF",
            availability = RegionAvailability.COMING_SOON
        ),
        RegionInfo(
            id = "oceania",
            nameEn = "Oceania",
            nameAr = "أوقيانوسيا",
            shortCode = "OC",
            availability = RegionAvailability.COMING_SOON
        )
    )

    /**
     * Official catalog definitions with original stylized artwork themes.
     * These are paired with real installed Android packages via PackageManager when present.
     */
    val catalogGames: List<GameEntry> = listOf(
        GameEntry(
            packageName = "com.activision.callofduty.shooter",
            title = "Call of Duty Mobile",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Low-Jitter Profile",
            accentStart = Color(0xFF0E1B2F),
            accentEnd = Color(0xFF00B4D8),
            emblemTag = "FPS"
        ),
        GameEntry(
            packageName = "com.tencent.ig",
            title = "PUBG Mobile Global",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Battle Royale Profile",
            accentStart = Color(0xFF282012),
            accentEnd = Color(0xFFE09F3E),
            emblemTag = "BR"
        ),
        GameEntry(
            packageName = "com.pubg.krmobile",
            title = "PUBG Mobile KR",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Korea Region Profile",
            accentStart = Color(0xFF1F1630),
            accentEnd = Color(0xFFFFC133),
            emblemTag = "BR · KR"
        ),
        GameEntry(
            packageName = "com.vng.pubgmobile",
            title = "PUBG Mobile VN",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Vietnam Region Profile",
            accentStart = Color(0xFF2E1212),
            accentEnd = Color(0xFFFF9A1F),
            emblemTag = "BR · VN"
        ),
        GameEntry(
            packageName = "com.tencent.tmgp.pubgmhd",
            title = "PUBG Mobile CN",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Game for Peace Profile",
            accentStart = Color(0xFF261812),
            accentEnd = Color(0xFFFF6B35),
            emblemTag = "BR · CN"
        ),
        GameEntry(
            packageName = "com.pubg.imobile",
            title = "BGMI (PUBG India)",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Low-Ping Profile",
            accentStart = Color(0xFF1A1E2E),
            accentEnd = Color(0xFFE09F3E),
            emblemTag = "BR · IN"
        ),
        GameEntry(
            packageName = "com.tencent.iglite",
            title = "PUBG Mobile Lite",
            category = GameCategory.FPS,
            isPopular = false,
            policyNote = "UDP Lightweight BR Profile",
            accentStart = Color(0xFF242010),
            accentEnd = Color(0xFFFFC83D),
            emblemTag = "BR"
        ),
        GameEntry(
            packageName = "com.rekoo.pubgm",
            title = "PUBG Mobile TW (Flash)",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Taiwan/Flash BR Profile",
            accentStart = Color(0xFF201638),
            accentEnd = Color(0xFFB57CFF),
            emblemTag = "BR · TW"
        ),
        GameEntry(
            packageName = "com.pubg.newstate",
            title = "New State Mobile",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Next-Gen BR Profile",
            accentStart = Color(0xFF141830),
            accentEnd = Color(0xFF1EC8FF),
            emblemTag = "BR"
        ),
        GameEntry(
            packageName = "com.epicgames.fortnite",
            title = "Fortnite",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Match Routing",
            accentStart = Color(0xFF1F1240),
            accentEnd = Color(0xFF7B3FE4),
            emblemTag = "BR"
        ),
        GameEntry(
            packageName = "com.dts.freefireth",
            title = "Free Fire",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Fast-Tick Profile",
            accentStart = Color(0xFF33141C),
            accentEnd = Color(0xFFFF5A5F),
            emblemTag = "BR"
        ),
        GameEntry(
            packageName = "com.dts.freefiremax",
            title = "Free Fire MAX",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP HD Fast-Tick Profile",
            accentStart = Color(0xFF36121A),
            accentEnd = Color(0xFFFF7A00),
            emblemTag = "BR"
        ),
        GameEntry(
            packageName = "com.ea.gp.fifamobile",
            title = "EA Sports FC (FIFA)",
            category = GameCategory.POPULAR,
            isPopular = true,
            policyNote = "UDP H2H Stability Profile",
            accentStart = Color(0xFF0B2922),
            accentEnd = Color(0xFF1EE87A),
            emblemTag = "SPORTS"
        ),
        GameEntry(
            packageName = "jp.konami.pesam",
            title = "eFootball (PES)",
            category = GameCategory.POPULAR,
            isPopular = true,
            policyNote = "UDP Match Stability Profile",
            accentStart = Color(0xFF0E1D3B),
            accentEnd = Color(0xFF1EC8FF),
            emblemTag = "SPORTS"
        ),
        GameEntry(
            packageName = "com.ea.gp.fctactical",
            title = "FC Tactical",
            category = GameCategory.POPULAR,
            isPopular = false,
            policyNote = "UDP Online Match Profile",
            accentStart = Color(0xFF102A22),
            accentEnd = Color(0xFF2EE62E),
            emblemTag = "SPORTS"
        ),
        GameEntry(
            packageName = "com.Psyonix.RL2D",
            title = "Rocket League Sideswipe",
            category = GameCategory.POPULAR,
            isPopular = false,
            policyNote = "UDP Arena Physics Profile",
            accentStart = Color(0xFF121C3A),
            accentEnd = Color(0xFF00CFFF),
            emblemTag = "SPORTS"
        ),
        GameEntry(
            packageName = "com.activision.callofduty.warzone",
            title = "COD Warzone Mobile",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Low-Jitter Profile",
            accentStart = Color(0xFF0F1B2B),
            accentEnd = Color(0xFF8B3DFF),
            emblemTag = "FPS"
        ),
        GameEntry(
            packageName = "com.netease.newspike",
            title = "Blood Strike",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Fast-Tick FPS Profile",
            accentStart = Color(0xFF2E101E),
            accentEnd = Color(0xFFFF4B5C),
            emblemTag = "FPS"
        ),
        GameEntry(
            packageName = "com.axlebolt.standoff2",
            title = "Standoff 2",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Competitive FPS Profile",
            accentStart = Color(0xFF181C2C),
            accentEnd = Color(0xFF00D4FF),
            emblemTag = "FPS"
        ),
        GameEntry(
            packageName = "com.proximabeta.mf.uamo",
            title = "Delta Force",
            category = GameCategory.FPS,
            isPopular = true,
            policyNote = "UDP Tactical Warfare Profile",
            accentStart = Color(0xFF122624),
            accentEnd = Color(0xFF2EE62E),
            emblemTag = "FPS"
        ),
        GameEntry(
            packageName = "com.proximabeta.mf.liteuamo",
            title = "Arena Breakout",
            category = GameCategory.FPS,
            isPopular = false,
            policyNote = "UDP Extraction FPS Profile",
            accentStart = Color(0xFF261E14),
            accentEnd = Color(0xFFFF9A1F),
            emblemTag = "FPS"
        ),
        GameEntry(
            packageName = "com.miHoYo.GenshinImpact",
            title = "Genshin Impact",
            category = GameCategory.RPG,
            isPopular = true,
            policyNote = "TCP+UDP Hybrid Profile",
            accentStart = Color(0xFF11293B),
            accentEnd = Color(0xFF56CCF2),
            emblemTag = "RPG"
        ),
        GameEntry(
            packageName = "com.riotgames.league.wildrift",
            title = "Wild Rift",
            category = GameCategory.MOBA,
            isPopular = true,
            policyNote = "UDP Arena Profile",
            accentStart = Color(0xFF0D213A),
            accentEnd = Color(0xFF00D4FF),
            emblemTag = "MOBA"
        ),
        GameEntry(
            packageName = "com.levelinfinite.sgameGlobal",
            title = "Honor of Kings",
            category = GameCategory.MOBA,
            isPopular = true,
            policyNote = "UDP 5v5 MOBA Profile",
            accentStart = Color(0xFF24163A),
            accentEnd = Color(0xFFFFC83D),
            emblemTag = "MOBA"
        ),
        GameEntry(
            packageName = "com.ea.gp.apexlegendsmobilefps",
            title = "Apex Legends",
            category = GameCategory.FPS,
            isPopular = false,
            policyNote = "UDP Squad Profile",
            accentStart = Color(0xFF36121A),
            accentEnd = Color(0xFFFF4B5C),
            emblemTag = "FPS"
        ),
        GameEntry(
            packageName = "com.mojang.minecraftpe",
            title = "Minecraft",
            category = GameCategory.RPG,
            isPopular = true,
            policyNote = "UDP Realm Routing",
            accentStart = Color(0xFF102A1E),
            accentEnd = Color(0xFF1EE87A),
            emblemTag = "SANDBOX"
        ),
        GameEntry(
            packageName = "com.roblox.client",
            title = "Roblox",
            category = GameCategory.RPG,
            isPopular = true,
            policyNote = "UDP Universal Profile",
            accentStart = Color(0xFF161E2E),
            accentEnd = Color(0xFF8FA8D6),
            emblemTag = "ONLINE"
        ),
        GameEntry(
            packageName = "com.mobile.legends",
            title = "Mobile Legends",
            category = GameCategory.MOBA,
            isPopular = true,
            policyNote = "UDP MOBA Profile",
            accentStart = Color(0xFF1D183B),
            accentEnd = Color(0xFF00A8FF),
            emblemTag = "MOBA"
        ),
        GameEntry(
            packageName = "com.supercell.brawlstars",
            title = "Brawl Stars",
            category = GameCategory.MOBA,
            isPopular = false,
            policyNote = "UDP Short-Match Profile",
            accentStart = Color(0xFF2D230B),
            accentEnd = Color(0xFFFFC133),
            emblemTag = "ARENA"
        ),
        GameEntry(
            packageName = "com.supercell.clashroyale",
            title = "Clash Royale",
            category = GameCategory.MOBA,
            isPopular = true,
            policyNote = "UDP Real-Time PvP Profile",
            accentStart = Color(0xFF10203E),
            accentEnd = Color(0xFF1EC8FF),
            emblemTag = "PVP"
        ),
        GameEntry(
            packageName = "com.supercell.clashofclans",
            title = "Clash of Clans",
            category = GameCategory.RPG,
            isPopular = true,
            policyNote = "TCP+UDP Strategy Profile",
            accentStart = Color(0xFF281F0E),
            accentEnd = Color(0xFFFFC83D),
            emblemTag = "STRATEGY"
        ),
        GameEntry(
            packageName = "com.innersloth.spacemafia",
            title = "Among Us",
            category = GameCategory.POPULAR,
            isPopular = false,
            policyNote = "UDP Lobby Routing",
            accentStart = Color(0xFF2E121E),
            accentEnd = Color(0xFFFF4B5C),
            emblemTag = "PARTY"
        )
    )
}
