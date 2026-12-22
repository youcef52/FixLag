package com.example.fixlag.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.fixlag.data.ConnectionState
import com.example.fixlag.ui.FixLagUiState
import com.example.fixlag.ui.LocalizedStrings
import com.example.fixlag.ui.components.FixLagWordmark
import com.example.fixlag.ui.components.NeonConnectButton
import com.example.fixlag.ui.theme.DangerRed
import com.example.fixlag.ui.theme.NeonCyan
import com.example.fixlag.ui.theme.PingGreen
import com.example.fixlag.ui.theme.RajdhaniFontFamily
import com.example.fixlag.ui.theme.WarningAmber

/** Screen 3: Main Home Dashboard matching the exact FIX LAG reference layout. */
@Composable
fun HomeScreen(
    uiState: FixLagUiState,
    strings: LocalizedStrings,
    boostState: com.example.fixlag.ui.BoostState = com.example.fixlag.ui.BoostState(),
    getAppIcon: (String) -> android.graphics.drawable.Drawable? = { null },
    onToggleConnection: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenServers: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGame: () -> Unit
) {
    val statusCaption = when (uiState.connectionState) {
        ConnectionState.DISCONNECTED -> strings.readyState
        ConnectionState.TESTING_SERVERS -> strings.testingServers
        ConnectionState.SELECTING_BEST_ROUTE -> strings.selectingBestRoute
        ConnectionState.CONNECTING -> strings.connecting
        ConnectionState.ESTABLISHING_VPN -> strings.establishingVpn
        ConnectionState.VERIFYING_VPN -> strings.verifyingVpn
        ConnectionState.VERIFYING_ROUTING -> strings.verifyingRouting
        ConnectionState.PREPARING_GAME -> strings.preparingGame
        ConnectionState.LAUNCHING_GAME -> strings.launchingGame
        ConnectionState.CONNECTED, ConnectionState.GAME_LAUNCHED -> strings.connected
        ConnectionState.RECONNECTING -> strings.reconnecting
        ConnectionState.SERVER_NOT_CONFIGURED -> strings.serverNotConfigured
        ConnectionState.FAILED -> strings.connectionFailed
    }
    val statusColor = when (uiState.connectionState) {
        ConnectionState.CONNECTED, ConnectionState.GAME_LAUNCHED -> PingGreen
        ConnectionState.CONNECTING,
        ConnectionState.TESTING_SERVERS,
        ConnectionState.SELECTING_BEST_ROUTE,
        ConnectionState.ESTABLISHING_VPN,
        ConnectionState.VERIFYING_VPN,
        ConnectionState.VERIFYING_ROUTING,
        ConnectionState.PREPARING_GAME,
        ConnectionState.LAUNCHING_GAME,
        ConnectionState.RECONNECTING -> NeonCyan
        ConnectionState.SERVER_NOT_CONFIGURED -> WarningAmber
        ConnectionState.FAILED -> DangerRed
        ConnectionState.DISCONNECTED -> com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary
    }
    val isInProgress = uiState.connectionState in setOf(
        ConnectionState.TESTING_SERVERS,
        ConnectionState.SELECTING_BEST_ROUTE,
        ConnectionState.CONNECTING,
        ConnectionState.ESTABLISHING_VPN,
        ConnectionState.VERIFYING_VPN,
        ConnectionState.VERIFYING_ROUTING,
        ConnectionState.PREPARING_GAME,
        ConnectionState.LAUNCHING_GAME,
        ConnectionState.RECONNECTING
    )

    val remainingDays = uiState.prefs.activeRemainingDays

    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        com.example.fixlag.ui.components.FixLagNeonBackdrop(
            modifier = Modifier.fillMaxSize(),
            isDark = themeColors.isDark,
            mapAlpha = 0f,
            alignTopHero = true
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Top bar: FIX LAG wordmark | Avatar | Settings icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FixLagWordmark(fontSize = 30.sp)
                Spacer(modifier = Modifier.weight(1f))
                Image(
                    painter = painterResource(id = R.drawable.img_profile_avatar),
                    contentDescription = "Profile",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFF8B3DFF), CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_avatar_button"),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = themeColors.textPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sleek single-line Premium Plan / Free Trial card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(
                        elevation = if (themeColors.isDark) 14.dp else 8.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = themeColors.shadowAmbient,
                        spotColor = themeColors.shadowSpot
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                themeColors.premiumStart,
                                themeColors.premiumMid,
                                themeColors.premiumEnd
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            colors = if (themeColors.isDark) {
                                listOf(Color(0xFF8B3DFF), Color(0xFFB57CFF), Color(0xFF4B2A8F))
                            } else {
                                listOf(themeColors.premiumBorder, themeColors.premiumBorder)
                            }
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable(onClick = onOpenSubscription)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("home_plan_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    com.example.fixlag.ui.components.CrownIcon(
                        tint = Color(0xFFFFC83D),
                        size = 26.dp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            uiState.prefs.hasActiveVipCode -> strings.vipActiveLabel
                            uiState.prefs.hasPaidPlan -> strings.premiumPlan
                            uiState.prefs.trialActive -> strings.freeTrialActive
                            else -> strings.premiumPlan
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (uiState.prefs.hasActiveVipCode || uiState.prefs.trialActive) {
                            strings.expiresInDays(remainingDays)
                        } else {
                            strings.freeTrialCardTitle
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                            color = themeColors.textSecondary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.viewDetails,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        color = themeColors.chevron,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = themeColors.chevron,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Weighted hero area: map and power button locked in exact geometric ratio
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                // img_purple_map_final.png is 863x550; measured on device (1080x2340),
                // map cutout dots sit at ~320-330px top and ~341px bottom from center.
                // At buttonSize = 0.59w (~637px / R_outer=296px), the button sits cleanly
                // inside the dotted map circle with a uniform balanced halo gap on all sides.
                val mapAspect = 863f / 550f
                val mapWidth = if (maxHeight > 0.dp) minOf(maxWidth, maxHeight * mapAspect) else maxWidth
                val mapHeight = mapWidth / mapAspect
                val lockedButtonSize = mapWidth * 0.59f

                Image(
                    painter = painterResource(id = R.drawable.img_purple_map_final),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    alpha = if (themeColors.isDark) 0.65f else 0.28f,
                    modifier = Modifier
                        .width(mapWidth)
                        .height(mapHeight)
                        .align(Alignment.Center)
                )

                val selectedGame = uiState.selectedGame
                val selectedGameIcon = androidx.compose.runtime.remember(selectedGame.packageName, selectedGame.isInstalled) {
                    if (selectedGame.isInstalled) getAppIcon(selectedGame.packageName) else null
                }

                NeonConnectButton(
                    state = uiState.connectionState,
                    onClick = onToggleConnection,
                    boostProgress = if (boostState.active) boostState.progressPct else null,
                    boostingLabel = strings.boosting,
                    buttonSize = lockedButtonSize,
                    selectedGame = selectedGame,
                    gameAppIcon = selectedGameIcon,
                    modifier = Modifier.align(Alignment.Center)
                )
            } // End weighted hero area

            Spacer(modifier = Modifier.height(4.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = when {
                        boostState.active && boostState.statusLabel.isNotBlank() -> boostState.statusLabel
                        uiState.connectionState == ConnectionState.DISCONNECTED ||
                            uiState.connectionState == ConnectionState.SERVER_NOT_CONFIGURED -> strings.tapToConnect
                        else -> statusCaption
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = if (boostState.active) 16.sp else 18.sp,
                        lineHeight = 22.sp,
                        color = when {
                            boostState.active -> Color(0xFFB57CFF)
                            uiState.connectionState == ConnectionState.CONNECTED ||
                                uiState.connectionState == ConnectionState.GAME_LAUNCHED -> statusColor
                            else -> themeColors.textPrimary
                        },
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                when {
                    isInProgress -> {
                        Spacer(modifier = Modifier.height(6.dp))
                        androidx.compose.material3.LinearProgressIndicator(
                            color = NeonCyan,
                            trackColor = themeColors.border,
                            modifier = Modifier
                                .width(170.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                    uiState.connectionState == ConnectionState.CONNECTED ||
                        uiState.connectionState == ConnectionState.GAME_LAUNCHED -> {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = formatDuration(uiState.connectedDurationSec),
                                style = androidx.compose.ui.text.TextStyle(
                                    fontFamily = RajdhaniFontFamily,
                                    fontSize = 18.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                            if (uiState.connectionState == ConnectionState.CONNECTED) {
                                Text(
                                    text = strings.openGameBtn,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 16.sp,
                                        color = NeonCyan.copy(alpha = 0.90f),
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenGame)
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                        .testTag("home_open_game_recovery")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Unified Game + Auto Server selector card (rounded 20dp, themed bg & border)
            val regionText = uiState.selectedRegion?.let {
                "${it.shortCode} · ${it.localizedName(uiState.prefs.language)}"
            } ?: strings.autoServer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(
                        elevation = if (themeColors.isDark) 14.dp else 8.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = themeColors.shadowAmbient,
                        spotColor = themeColors.shadowSpot
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(themeColors.card)
                    .border(
                        width = 1.dp,
                        color = themeColors.selectorBorder,
                        shape = RoundedCornerShape(20.dp)
                    )
            ) {
                SelectorDropdownInnerRow(
                    leadingIcon = {
                        com.example.fixlag.ui.components.GamepadIcon(
                            tint = if (themeColors.isDark) Color.White else themeColors.textPrimary,
                            cutoutColor = themeColors.card,
                            size = 28.dp
                        )
                    },
                    label = uiState.selectedGame.title,
                    onClick = onOpenGames,
                    testTag = "home_game_selector"
                )
                androidx.compose.material3.HorizontalDivider(
                    color = themeColors.border.copy(alpha = 0.85f),
                    thickness = 1.dp
                )
                SelectorDropdownInnerRow(
                    leadingIcon = {
                        com.example.fixlag.ui.components.WireframeGlobeIcon(
                            tint = Color(0xFF8B3DFF),
                            glow = themeColors.isDark,
                            size = 28.dp
                        )
                    },
                    label = regionText,
                    onClick = onOpenServers,
                    testTag = "home_region_selector"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Three equal stat cards in one row (rounded 20dp, themed bg & border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val pingValue = uiState.metrics.pingMs?.toString() ?: "—"
                val jitterValue = uiState.metrics.jitterMs?.toString() ?: "—"
                val lossValue = uiState.metrics.packetLossPct?.let {
                    if (it % 1f == 0f) it.toInt().toString() else String.format("%.1f", it)
                } ?: "—"

                MetricCard(
                    label = strings.ping,
                    value = pingValue,
                    unit = "ms",
                    valueColor = themeColors.pingColor,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = strings.jitter,
                    value = jitterValue,
                    unit = "ms",
                    valueColor = themeColors.jitterColor,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = strings.packetLoss,
                    value = lossValue,
                    unit = "%",
                    valueColor = themeColors.lossColor,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
    }
}

@Composable
private fun SelectorDropdownInnerRow(
    leadingIcon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingIcon()
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = themeColors.chevron,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    unit: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    Column(
        modifier = modifier
            .shadow(
                elevation = if (themeColors.isDark) 12.dp else 10.dp,
                shape = RoundedCornerShape(if (themeColors.isDark) 18.dp else 20.dp),
                ambientColor = themeColors.shadowAmbient,
                spotColor = themeColors.shadowSpot
            )
            .clip(RoundedCornerShape(if (themeColors.isDark) 18.dp else 20.dp))
            .background(themeColors.card)
            .border(
                width = 1.dp,
                color = themeColors.border,
                shape = RoundedCornerShape(if (themeColors.isDark) 18.dp else 20.dp)
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = themeColors.textSecondary,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        lineHeight = 36.sp,
                        color = valueColor,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
                if (value != "—") {
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = unit,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = valueColor.copy(alpha = 0.90f),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}

private fun formatDuration(totalSec: Long): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%02d:%02d:%02d", h, m, s)
    else String.format("%02d:%02d", m, s)
}
