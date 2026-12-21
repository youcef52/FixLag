package com.example.fixlag.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.fixlag.data.AppLanguage
import com.example.fixlag.data.ConnectionSessionEntity
import com.example.fixlag.ui.FixLagUiState
import com.example.fixlag.ui.LocalizedStrings
import com.example.fixlag.ui.components.AboutFixLagDialog
import com.example.fixlag.ui.components.ContactSupportDialog
import com.example.fixlag.ui.components.NotificationsDialog
import com.example.fixlag.ui.components.PrivacyPolicyDialog
import com.example.fixlag.ui.components.TermsOfServiceDialog
import com.example.fixlag.ui.theme.DangerRed
import com.example.fixlag.ui.theme.DangerRedBg
import com.example.fixlag.ui.theme.DangerRedBorder
import com.example.fixlag.ui.theme.GoldAccent
import com.example.fixlag.ui.theme.GoldBg
import com.example.fixlag.ui.theme.GoldBorder
import com.example.fixlag.ui.theme.NeonCyan
import com.example.fixlag.ui.theme.PingGreen
import com.example.fixlag.ui.theme.RajdhaniFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Screen 7: My Profile Screen matching the exact reference blueprint. */
@Composable
fun ProfileScreen(
    uiState: FixLagUiState,
    strings: LocalizedStrings,
    googlePhotoUrl: String? = null,
    isGoogleSignedIn: Boolean = false,
    sharedCredentialManager: androidx.credentials.CredentialManager? = null,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenRedeemCode: () -> Unit = {},
    onGoogleSignInSuccess: (com.google.firebase.auth.FirebaseUser) -> Unit,
    onGoogleSignOutComplete: () -> Unit,
    onSetNotifications: (Boolean) -> Unit = {},
    onInfoMessage: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val credentialManager = sharedCredentialManager ?: remember(context) { androidx.credentials.CredentialManager.create(context) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val signedIn = isGoogleSignedIn || uiState.prefs.isSignedIn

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .testTag("profile_screen"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_button")) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = strings.settingsTitle,
                    tint = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Circular avatar with glowing purple ring
        Box(
            modifier = Modifier
                .size(106.dp)
                .clip(CircleShape)
                .border(3.dp, themeColors.accent, CircleShape)
                .padding(3.dp)
        ) {
            if (!googlePhotoUrl.isNullOrBlank()) {
                coil.compose.AsyncImage(
                    model = googlePhotoUrl,
                    contentDescription = "Google Profile Avatar",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_profile_avatar),
                    contentDescription = "User Avatar",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = uiState.prefs.username,
            style = MaterialTheme.typography.titleLarge.copy(
                color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = uiState.prefs.email,
            style = MaterialTheme.typography.bodyMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Gold-accented membership card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    if (themeColors.isDark) {
                        Brush.horizontalGradient(listOf(GoldBg, Color(0xFF1F190D)))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFFFFF8E1), Color(0xFFFFFFFF)))
                    }
                )
                .border(1.dp, if (themeColors.isDark) GoldBorder else Color(0xFFFFC83D), RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenSubscription)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = if (themeColors.isDark) GoldAccent else Color(0xFFD99600),
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        uiState.prefs.hasActiveVipCode -> strings.vipActiveLabel
                        uiState.prefs.trialActive -> strings.freeTrialActive
                        else -> strings.freePlan
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = if (themeColors.isDark) GoldAccent else Color(0xFF8C5F00),
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = when {
                        uiState.prefs.hasActiveVipCode -> strings.expiresInDays(uiState.prefs.activeRemainingDays)
                        uiState.prefs.trialActive -> strings.trialManageSubtitle
                        else -> strings.trialStartSubtitle
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(color = themeColors.textSecondary)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (themeColors.isDark) GoldAccent else Color(0xFFD99600)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Menu items matching reference
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(com.example.fixlag.ui.theme.LocalFixLagColors.current.card)
                .border(1.dp, com.example.fixlag.ui.theme.LocalFixLagColors.current.border, RoundedCornerShape(16.dp))
        ) {
            ProfileMenuRow(Icons.Filled.CardGiftcard, strings.redeemCodeTitle, onOpenRedeemCode)
            HorizontalDivider(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.border.copy(alpha = 0.6f))
            ProfileMenuRow(Icons.Filled.History, strings.connectionHistory, onOpenHistory)
            HorizontalDivider(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.border.copy(alpha = 0.6f))
            ProfileMenuRow(Icons.Filled.Settings, strings.accountSettings, onOpenSettings)
            HorizontalDivider(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.border.copy(alpha = 0.6f))
            ProfileMenuRow(Icons.Filled.Notifications, strings.notifications) {
                showNotificationsDialog = true
            }
            HorizontalDivider(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.border.copy(alpha = 0.6f))
            ProfileMenuRow(Icons.Filled.HelpOutline, strings.helpSupport) {
                showSupportDialog = true
            }
            HorizontalDivider(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.border.copy(alpha = 0.6f))
            ProfileMenuRow(Icons.Filled.Info, strings.aboutFixLag) {
                showAboutDialog = true
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Gmail-only Google Sign-In / Sign-Out button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    when {
                        signedIn && themeColors.isDark -> DangerRedBg
                        signedIn && !themeColors.isDark -> Color(0xFFFFEBEE)
                        else -> themeColors.accent.copy(alpha = 0.16f)
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (signedIn) DangerRedBorder else themeColors.accent,
                    shape = RoundedCornerShape(26.dp)
                )
                .clickable(enabled = !isAuthLoading) {
                    if (signedIn) {
                        isAuthLoading = true
                        com.example.fixlag.auth.signOutFromGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                isAuthLoading = false
                                onGoogleSignOutComplete()
                            }
                        )
                    } else {
                        isAuthLoading = true
                        com.example.fixlag.auth.launchGoogleSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = { user ->
                                isAuthLoading = false
                                onGoogleSignInSuccess(user)
                            },
                            onAuthCancelled = {
                                isAuthLoading = false
                            },
                            onAuthError = { msg ->
                                isAuthLoading = false
                                onInfoMessage(msg)
                            }
                        )
                    }
                }
                .testTag("profile_auth_button"),
            contentAlignment = Alignment.Center
        ) {
            if (isAuthLoading) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = if (signedIn) DangerRed else themeColors.accent,
                    strokeWidth = 2.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!signedIn) {
                        Icon(
                            imageVector = Icons.Filled.MailOutline,
                            contentDescription = null,
                            tint = themeColors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = if (signedIn) strings.logout else strings.signInWithGoogle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = if (signedIn) DangerRed else themeColors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        if (!signedIn) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.googleOnlyHint,
                style = MaterialTheme.typography.labelSmall.copy(color = themeColors.textMuted),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showSupportDialog) {
        ContactSupportDialog(
            language = uiState.prefs.language,
            title = strings.helpSupport,
            onDismiss = { showSupportDialog = false },
            onInfoMessage = onInfoMessage
        )
    }

    if (showNotificationsDialog) {
        NotificationsDialog(
            language = uiState.prefs.language,
            title = strings.notifications,
            notificationsEnabled = uiState.prefs.notificationsEnabled,
            onToggleNotifications = onSetNotifications,
            onOpenSettings = onOpenSettings,
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showAboutDialog) {
        AboutFixLagDialog(
            language = uiState.prefs.language,
            title = strings.aboutFixLag,
            onDismiss = { showAboutDialog = false }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = themeColors.iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(color = themeColors.textPrimary),
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = themeColors.chevron
        )
    }
}

/** Screen 8: Connection History Screen matching the exact reference blueprint. */
@Composable
fun HistoryScreen(
    uiState: FixLagUiState,
    strings: LocalizedStrings,
    onBack: (() -> Unit)? = null,
    onDeleteSession: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    var selectedSession by remember { mutableStateOf<ConnectionSessionEntity?>(null) }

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
                .testTag("history_screen")
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary)
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = strings.historyTitle,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )
            if (uiState.sessions.isNotEmpty()) {
                IconButton(onClick = onClearAll) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear history", tint = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
                }
            }
        }

        if (uiState.sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(com.example.fixlag.ui.theme.LocalFixLagColors.current.card)
                            .border(1.dp, com.example.fixlag.ui.theme.LocalFixLagColors.current.border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.noHistoryTitle,
                        style = MaterialTheme.typography.titleMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.noHistorySub,
                        style = MaterialTheme.typography.bodyMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.sessions, key = { it.id }) { session ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(com.example.fixlag.ui.theme.LocalFixLagColors.current.card)
                            .border(1.dp, com.example.fixlag.ui.theme.LocalFixLagColors.current.border, RoundedCornerShape(16.dp))
                            .clickable { selectedSession = session }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        if (themeColors.isDark) listOf(Color(0xFF2E1560), Color(0xFF8B3DFF))
                                        else listOf(Color(0xFFEDE4FF), Color(0xFFD9CCFF))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = if (themeColors.isDark) Color.White else Color(0xFF8B3DFF),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.gameTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = session.regionName,
                                style = MaterialTheme.typography.bodyMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
                            )
                            Text(
                                text = "${dateFmt.format(Date(session.startedAtMs))} · ${formatSessionDuration(session.durationSec)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted)
                            )
                        }
                        Text(
                            text = session.avgPingMs?.let { "$it ms" } ?: "—",
                            fontFamily = RajdhaniFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = if (session.avgPingMs != null) PingGreen else com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted
                        )
                    }
                }
            }
        }
        }
    }

    selectedSession?.let { s ->
        AlertDialog(
            onDismissRequest = { selectedSession = null },
            containerColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.card,
            title = { Text(s.gameTitle, color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Region: ${s.regionName}", color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
                    Text("Server ID: ${s.serverId}", color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
                    Text("Duration: ${formatSessionDuration(s.durationSec)}", color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
                    Text("Avg Ping: ${s.avgPingMs?.let { "$it ms" } ?: "Not measured"}", color = PingGreen)
                    Text("Avg Jitter: ${s.avgJitterMs?.let { "$it ms" } ?: "Not measured"}", color = NeonCyan)
                    Text("Packet Loss: ${s.packetLossPct?.let { "${it.toInt()}%" } ?: "Not measured"}", color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
                    Text("Result: ${s.resultStatus}", color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedSession = null }) {
                    Text("Close", color = NeonCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onDeleteSession(s.id)
                    selectedSession = null
                }) {
                    Text("Delete", color = DangerRed)
                }
            }
        )
    }
}

/** Screen 9: Settings Screen matching the exact reference blueprint. */
@Composable
fun SettingsScreen(
    uiState: FixLagUiState,
    strings: LocalizedStrings,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetAutoConnect: (Boolean) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onSetStartOnBoot: (Boolean) -> Unit,
    onSetUniversalRouting: (Boolean) -> Unit,
    onSetAutoLaunchGame: (Boolean) -> Unit,
    onSetGameFocusDnd: (Boolean) -> Unit = {},
    onInfoMessage: (String) -> Unit
) {
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .testTag("settings_screen")
        ) {
        Spacer(modifier = Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary)
            }
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Grouped settings card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(themeColors.card)
                .border(1.dp, themeColors.border, RoundedCornerShape(20.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLanguageDialog = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("settings_language_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Language, contentDescription = null, tint = themeColors.iconTint)
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = strings.languageLabel,
                    style = MaterialTheme.typography.titleMedium.copy(color = themeColors.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = uiState.prefs.language.displayName,
                    style = MaterialTheme.typography.bodyMedium.copy(color = themeColors.accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = themeColors.chevron)
            }
            HorizontalDivider(color = themeColors.border.copy(alpha = 0.7f))
            SettingsSwitchRow(
                icon = Icons.Filled.DarkMode,
                label = strings.themeLabel,
                valueLabel = if (uiState.prefs.darkMode) strings.themeDark else strings.themeLight,
                checked = uiState.prefs.darkMode,
                onCheckedChange = onSetDarkMode
            )
            HorizontalDivider(color = themeColors.border.copy(alpha = 0.7f))
            SettingsSwitchRow(Icons.Filled.PowerSettingsNew, strings.autoConnect, null, uiState.prefs.autoConnect, onSetAutoConnect)
            HorizontalDivider(color = themeColors.border.copy(alpha = 0.7f))
            SettingsSwitchRow(Icons.Filled.Notifications, strings.notifications, null, uiState.prefs.notificationsEnabled, onSetNotifications)
            HorizontalDivider(color = themeColors.border.copy(alpha = 0.7f))
            SettingsSwitchRow(Icons.Filled.Settings, strings.startOnBoot, null, uiState.prefs.startOnBoot, onSetStartOnBoot)
            HorizontalDivider(color = themeColors.border.copy(alpha = 0.7f))
            SettingsSwitchRow(Icons.Filled.Public, strings.universalRouting, null, uiState.prefs.universalRouting, onSetUniversalRouting)
            HorizontalDivider(color = themeColors.border.copy(alpha = 0.7f))
            SettingsSwitchRow(Icons.Filled.SportsEsports, strings.autoLaunchGame, null, uiState.prefs.autoLaunchGame, onSetAutoLaunchGame)
            HorizontalDivider(color = themeColors.border.copy(alpha = 0.7f))
            SettingsSwitchRow(
                icon = Icons.Filled.Notifications,
                label = strings.dndTitle,
                valueLabel = strings.dndSubtitle,
                checked = uiState.prefs.gameFocusDnd,
                onCheckedChange = onSetGameFocusDnd
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(com.example.fixlag.ui.theme.LocalFixLagColors.current.card)
                .border(1.dp, com.example.fixlag.ui.theme.LocalFixLagColors.current.border, RoundedCornerShape(16.dp))
        ) {
            ProfileMenuRow(Icons.Filled.Shield, strings.privacyPolicy) {
                showPrivacyDialog = true
            }
            HorizontalDivider(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.border.copy(alpha = 0.6f))
            ProfileMenuRow(Icons.Filled.Description, strings.termsOfService) {
                showTermsDialog = true
            }
            HorizontalDivider(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.border.copy(alpha = 0.6f))
            ProfileMenuRow(Icons.Filled.MailOutline, strings.contactSupport) {
                showSupportDialog = true
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "FIX LAG · Version 1.0",
            style = MaterialTheme.typography.labelSmall.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = com.example.fixlag.ui.theme.LocalFixLagColors.current.card,
            title = { Text(strings.languageLabel, color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = lang == uiState.prefs.language
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) NeonCyan.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable {
                                    onSelectLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (selected) NeonCyan else com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Close", color = NeonCyan)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            language = uiState.prefs.language,
            title = strings.privacyPolicy,
            onDismiss = { showPrivacyDialog = false }
        )
    }

    if (showTermsDialog) {
        TermsOfServiceDialog(
            language = uiState.prefs.language,
            title = strings.termsOfService,
            onDismiss = { showTermsDialog = false }
        )
    }

    if (showSupportDialog) {
        ContactSupportDialog(
            language = uiState.prefs.language,
            title = strings.contactSupport,
            onDismiss = { showSupportDialog = false },
            onInfoMessage = onInfoMessage
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    label: String,
    valueLabel: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = themeColors.iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(color = themeColors.textPrimary)
            )
            if (valueLabel != null) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.bodySmall.copy(color = themeColors.textSecondary)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = themeColors.toggleOnTrack,
                checkedBorderColor = themeColors.toggleOnTrack,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = themeColors.toggleOffTrack,
                uncheckedBorderColor = themeColors.border
            )
        )
    }
}

private fun formatSessionDuration(totalSec: Long): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${s}s"
        else -> "${s}s"
    }
}
