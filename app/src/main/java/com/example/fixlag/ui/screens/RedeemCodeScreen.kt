package com.example.fixlag.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.fixlag.auth.launchGoogleSignIn
import com.example.fixlag.data.RedeemErrorCode
import com.example.fixlag.ui.FixLagUiState
import com.example.fixlag.ui.LocalizedStrings
import com.example.fixlag.ui.RedeemUiState
import com.example.fixlag.ui.components.ContactSupportDialog
import com.example.fixlag.ui.components.FixLagNeonBackdrop
import com.example.fixlag.ui.theme.DangerRed
import com.example.fixlag.ui.theme.DangerRedBg
import com.example.fixlag.ui.theme.DangerRedBorder
import com.example.fixlag.ui.theme.GoldAccent
import com.example.fixlag.ui.theme.LocalFixLagColors
import com.example.fixlag.ui.theme.PingGreen
import com.google.firebase.auth.FirebaseUser
import java.util.Locale

@Composable
fun RedeemCodeScreen(
    uiState: FixLagUiState,
    redeemState: RedeemUiState,
    strings: LocalizedStrings,
    isGoogleSignedIn: Boolean,
    sharedCredentialManager: CredentialManager? = null,
    onBack: () -> Unit,
    onRedeem: (String) -> Unit,
    onClearFeedback: () -> Unit,
    onGoogleSignInSuccess: (FirebaseUser) -> Unit,
    onInfoMessage: (String) -> Unit
) {
    val themeColors = LocalFixLagColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val credentialManager = sharedCredentialManager ?: remember(context) { CredentialManager.create(context) }

    var codeText by remember { mutableStateOf("") }
    var isAuthLoading by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { onClearFeedback() }
    }

    LaunchedEffect(redeemState.successCode) {
        if (redeemState.successCode != null) {
            codeText = ""
            keyboard?.hide()
        }
    }

    val errorMessage = redeemState.errorCode?.let { err ->
        when (err) {
            RedeemErrorCode.NOT_SIGNED_IN -> strings.redeemErrNotSignedIn
            RedeemErrorCode.INVALID_FORMAT -> strings.redeemErrInvalidFormat
            RedeemErrorCode.NOT_FOUND -> strings.redeemErrNotFound
            RedeemErrorCode.INACTIVE -> strings.redeemErrInactive
            RedeemErrorCode.EXPIRED -> strings.redeemErrExpired
            RedeemErrorCode.MAX_USES_REACHED -> strings.redeemErrMaxUses
            RedeemErrorCode.ALREADY_REDEEMED -> strings.redeemErrAlreadyRedeemed
            RedeemErrorCode.NETWORK_OR_PERMISSION -> strings.redeemErrNetwork
        }
    }

    val canSubmit = codeText.trim().isNotEmpty() && !redeemState.isLoading && isGoogleSignedIn

    Box(modifier = Modifier.fillMaxSize()) {
        FixLagNeonBackdrop(
            modifier = Modifier.fillMaxSize(),
            isDark = themeColors.isDark,
            mapAlpha = 0.20f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .testTag("redeem_code_screen"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("redeem_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = themeColors.textPrimary
                    )
                }
                Text(
                    text = strings.redeemCodeTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Redeem Code Card (inspired by GearUP's clean two-card layout)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(themeColors.card)
                    .border(1.dp, themeColors.border, RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(themeColors.accent.copy(alpha = 0.14f))
                        .border(1.dp, themeColors.accent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = strings.redeemCodeTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )

                if (uiState.prefs.hasActiveVipCode) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(PingGreen.copy(alpha = 0.15f))
                            .border(1.dp, PingGreen.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${strings.vipActiveLabel} · ${strings.expiresInDays(uiState.prefs.activeRemainingDays)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = PingGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                OutlinedTextField(
                    value = codeText,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase(Locale.ROOT).filter { ch ->
                            ch.isLetterOrDigit() || ch == '_' || ch == '-'
                        }.take(32)
                        codeText = cleaned
                        if (redeemState.errorCode != null || redeemState.successDays != null) {
                            onClearFeedback()
                        }
                    },
                    placeholder = {
                        Text(
                            text = strings.redeemCodeHint,
                            color = themeColors.textMuted,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    },
                    singleLine = true,
                    enabled = !redeemState.isLoading,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        letterSpacing = 1.6.sp
                    ),
                    trailingIcon = {
                        if (codeText.isNotEmpty()) {
                            IconButton(onClick = {
                                codeText = ""
                                onClearFeedback()
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear",
                                    tint = themeColors.textMuted
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = themeColors.accent,
                        unfocusedBorderColor = themeColors.border,
                        focusedContainerColor = if (themeColors.isDark) Color(0xFF140D28) else Color(0xFFF6F3FF),
                        unfocusedContainerColor = if (themeColors.isDark) Color(0xFF140D28) else Color(0xFFF6F3FF),
                        cursorColor = themeColors.accent
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canSubmit) {
                                keyboard?.hide()
                                onRedeem(codeText)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redeem_code_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (!isGoogleSignedIn) {
                    Text(
                        text = strings.redeemSignInPrompt,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = themeColors.textSecondary
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(themeColors.accent.copy(alpha = 0.16f))
                            .border(1.dp, themeColors.accent, RoundedCornerShape(25.dp))
                            .clickable(enabled = !isAuthLoading) {
                                isAuthLoading = true
                                launchGoogleSignIn(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = { user ->
                                        isAuthLoading = false
                                        onGoogleSignInSuccess(user)
                                    },
                                    onAuthCancelled = { isAuthLoading = false },
                                    onAuthError = { msg ->
                                        isAuthLoading = false
                                        onInfoMessage(msg)
                                    }
                                )
                            }
                            .testTag("redeem_google_signin_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isAuthLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = themeColors.accent,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MailOutline,
                                    contentDescription = null,
                                    tint = themeColors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.signInWithGoogle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = themeColors.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Primary "Redeem Now" button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(27.dp))
                        .background(
                            if (canSubmit) {
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF7B2FFF), Color(0xFFB15DFF))
                                )
                            } else {
                                Brush.horizontalGradient(
                                    listOf(
                                        themeColors.border.copy(alpha = 0.65f),
                                        themeColors.border.copy(alpha = 0.65f)
                                    )
                                )
                            }
                        )
                        .clickable(enabled = canSubmit) {
                            keyboard?.hide()
                            onRedeem(codeText)
                        }
                        .testTag("redeem_submit_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (redeemState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = strings.redeemNowBtn,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = if (canSubmit) Color.White else themeColors.textMuted,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                // Success feedback
                redeemState.successDays?.let { days ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PingGreen.copy(alpha = 0.14f))
                            .border(1.dp, PingGreen.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("redeem_success_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = PingGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.redeemSuccessMsg(days),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = PingGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                // Error feedback
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (themeColors.isDark) DangerRedBg else Color(0xFFFFEBEE))
                            .border(1.dp, DangerRedBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("redeem_error_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = DangerRed,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Instructions Card matching the 4 clear rules + support pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(themeColors.card)
                    .border(1.dp, themeColors.border, RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Text(
                    text = strings.redeemInstructionsTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                RedeemBulletRow(strings.redeemRule1)
                Spacer(modifier = Modifier.height(12.dp))
                RedeemBulletRow(strings.redeemRule2)
                Spacer(modifier = Modifier.height(12.dp))
                RedeemBulletRow(strings.redeemRule3)
                Spacer(modifier = Modifier.height(12.dp))
                RedeemBulletRow(strings.redeemRule4)

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = { openPlayRedeemPage(context) },
                        modifier = Modifier.testTag("redeem_play_store_link")
                    ) {
                        Text(
                            text = strings.redeemPlayStoreLink,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = themeColors.accent,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(26.dp))
                            .border(1.dp, themeColors.border, RoundedCornerShape(26.dp))
                            .clickable { showSupportDialog = true }
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .testTag("redeem_contact_support_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.redeemNeedHelp,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = themeColors.textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = themeColors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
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
}

@Composable
private fun RedeemBulletRow(text: String) {
    val themeColors = LocalFixLagColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(themeColors.accent)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = themeColors.textSecondary,
                lineHeight = 22.sp
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

private fun openPlayRedeemPage(context: Context) {
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/redeem")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
