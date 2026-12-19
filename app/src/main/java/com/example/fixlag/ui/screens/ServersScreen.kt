package com.example.fixlag.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fixlag.data.RegionAvailability
import com.example.fixlag.data.RegionInfo
import com.example.fixlag.ui.FixLagUiState
import com.example.fixlag.ui.LocalizedStrings
import com.example.fixlag.ui.components.RegionEmblem
import com.example.fixlag.ui.components.SignalBars
import com.example.fixlag.ui.theme.GoldAccent
import com.example.fixlag.ui.theme.MidnightBorder
import com.example.fixlag.ui.theme.MidnightCard
import com.example.fixlag.ui.theme.MidnightCardElevated
import com.example.fixlag.ui.theme.NeonBlue
import com.example.fixlag.ui.theme.NeonCyan
import com.example.fixlag.ui.theme.ObsidianBg
import com.example.fixlag.ui.theme.PingGreen
import com.example.fixlag.ui.theme.TextMuted
import com.example.fixlag.ui.theme.TextPrimary
import com.example.fixlag.ui.theme.TextSecondary
import com.example.fixlag.ui.theme.WarningAmber

/**
 * Screen 5: Servers Screen preserving the exact reference layout,
 * strictly displaying the 7 geographic regions (NOT individual countries).
 */
@Composable
fun ServersScreen(
    uiState: FixLagUiState,
    strings: LocalizedStrings,
    isProbing: Boolean = false,
    onRefreshRegions: () -> Unit = {},
    onSelectTab: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectRegion: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit
) {
    var showSearch by remember { mutableStateOf(false) }

    val filteredRegions = remember(
        uiState.regions,
        uiState.selectedRegionTab,
        uiState.regionSearchQuery,
        uiState.prefs.language
    ) {
        uiState.regions.filter { r ->
            val tabOk = when (uiState.selectedRegionTab) {
                1 -> r.isFavorite
                2 -> r.isRecommended
                else -> true
            }
            val q = uiState.regionSearchQuery.trim()
            val queryOk = q.isEmpty() ||
                r.localizedName(uiState.prefs.language).contains(q, ignoreCase = true) ||
                r.shortCode.contains(q, ignoreCase = true)
            tabOk && queryOk
        }
    }

    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        com.example.fixlag.ui.components.FixLagNeonBackdrop(
            modifier = Modifier.fillMaxSize(),
            isDark = themeColors.isDark,
            mapAlpha = 0.25f
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .testTag("servers_screen")
        ) {
        // Header: Servers title + search icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.serversTitle,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = themeColors.textPrimary,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRefreshRegions,
                modifier = Modifier.testTag("servers_refresh_button")
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Filled.Bolt,
                    contentDescription = "Refresh ping",
                    tint = if (isProbing) themeColors.accent else themeColors.iconTint
                )
            }
            IconButton(
                onClick = {
                    showSearch = !showSearch
                    if (!showSearch) onSearchChange("")
                },
                modifier = Modifier.testTag("servers_search_toggle")
            ) {
                Icon(
                    imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = "Search regions",
                    tint = themeColors.textPrimary
                )
            }
        }

        if (showSearch) {
            OutlinedTextField(
                value = uiState.regionSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchRegionsHint, color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.border,
                    focusedTextColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    unfocusedTextColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    focusedContainerColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.card,
                    unfocusedContainerColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.card
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Tabs: All Regions | Favorites | Recommended
        val tabs = listOf(strings.tabAllRegions, strings.tabFavorites, strings.tabRecommended)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = uiState.selectedRegionTab == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) NeonBlue else com.example.fixlag.ui.theme.LocalFixLagColors.current.card)
                        .border(
                            width = 1.dp,
                            color = if (selected) NeonCyan else com.example.fixlag.ui.theme.LocalFixLagColors.current.border,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { onSelectTab(idx) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("servers_tab_$idx")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (selected) Color.White else com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Live TCP latency subtitle
        Text(
            text = if (isProbing) strings.measuringRegionsMsg
            else strings.liveRegionsSubtitle,
            style = MaterialTheme.typography.labelSmall.copy(color = themeColors.textSecondary),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )

        // List of 7 geographic regions
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filteredRegions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiState.selectedRegionTab == 1) strings.noFavoritesMsg
                            else strings.noMatchingRegionsMsg,
                            style = MaterialTheme.typography.bodyMedium.copy(color = themeColors.textMuted)
                        )
                    }
                }
            } else {
                items(filteredRegions, key = { it.id }) { region ->
                    val isSelected = uiState.prefs.selectedRegionId == region.id
                    RegionRow(
                        region = region,
                        regionName = region.localizedName(uiState.prefs.language),
                        strings = strings,
                        isSelected = isSelected,
                        isProbing = isProbing,
                        onSelect = { onSelectRegion(region.id) },
                        onToggleFavorite = { onToggleFavorite(region.id, region.isFavorite) }
                    )
                }
            }
        }

        // Pinned bottom Auto Select card with gold lightning badge (matching reference)
        val autoSelected = uiState.prefs.selectedRegionId == "auto"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (autoSelected) com.example.fixlag.ui.theme.LocalFixLagColors.current.cardElevated else com.example.fixlag.ui.theme.LocalFixLagColors.current.card)
                .border(
                    width = 1.dp,
                    color = if (autoSelected) NeonCyan else com.example.fixlag.ui.theme.LocalFixLagColors.current.border,
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable { onSelectRegion("auto") }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("servers_auto_select_card"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(GoldAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.autoSelectTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = strings.autoSelectSubtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = NeonCyan
            )
        }
        }
    }
}

@Composable
private fun RegionRow(
    region: RegionInfo,
    regionName: String,
    strings: LocalizedStrings,
    isSelected: Boolean,
    isProbing: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    val pingColor = when {
        region.latencyMs == null -> themeColors.textMuted
        region.latencyMs <= 65 -> themeColors.pingColor
        region.latencyMs <= 130 -> themeColors.lossColor
        else -> com.example.fixlag.ui.theme.DangerRed
    }
    val statusText = when {
        region.availability == RegionAvailability.ONLINE -> strings.online
        region.latencyMs != null && region.latencyMs <= 65 -> strings.optimalPing
        region.latencyMs != null && region.latencyMs <= 130 -> strings.goodPing
        region.latencyMs != null -> strings.highLatency
        isProbing -> strings.measuringShort
        region.availability == RegionAvailability.COMING_SOON -> strings.comingSoon
        else -> strings.notConfigured
    }
    val statusColor = when {
        region.latencyMs != null -> pingColor
        else -> themeColors.textSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) themeColors.accent.copy(alpha = if (themeColors.isDark) 0.16f else 0.10f) else themeColors.card)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) themeColors.accent else themeColors.border,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onSelect)
            .padding(vertical = 12.dp, horizontal = 12.dp)
            .testTag("region_row_${region.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Refined glowing purple-identity region badge
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        if (isSelected) listOf(Color(0xFF8B3DFF), Color(0xFFB57CFF))
                        else if (themeColors.isDark) listOf(Color(0xFF28194D), Color(0xFF17122B))
                        else listOf(Color(0xFFEDE4FF), Color(0xFFD9CCFF))
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (isSelected) Color(0xFFB57CFF) else themeColors.borderBright.copy(alpha = 0.45f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = region.shortCode,
                fontFamily = com.example.fixlag.ui.theme.RajdhaniFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (isSelected || themeColors.isDark) Color.White else Color(0xFF1A1033)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = regionName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                if (region.isRecommended) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(themeColors.accent.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = strings.bestBadge,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (themeColors.isDark) Color(0xFFB57CFF) else Color(0xFF8B3DFF)
                        )
                    }
                }
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall.copy(color = statusColor)
            )
        }

        // Clean Signal Bars stacked directly above the live measured ms number
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(56.dp)
        ) {
            SignalBars(latencyMs = region.latencyMs)
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = region.latencyMs?.let { "$it ms" } ?: if (isProbing) "..." else "—",
                fontFamily = com.example.fixlag.ui.theme.RajdhaniFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = pingColor,
                maxLines = 1
            )
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = if (region.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = "Favorite region",
                tint = if (region.isFavorite) GoldAccent else themeColors.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
