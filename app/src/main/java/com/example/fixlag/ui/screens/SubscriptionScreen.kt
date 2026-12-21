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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fixlag.data.SubscriptionPlanType
import com.example.fixlag.ui.FixLagUiState
import com.example.fixlag.ui.LocalizedStrings
import com.example.fixlag.ui.components.PrimaryCyanButton
import com.example.fixlag.ui.theme.GoldAccent
import com.example.fixlag.ui.theme.NeonCyan
import com.example.fixlag.ui.theme.PingGreen

/** Screen 6: Subscription Screen matching the exact reference blueprint. */
@Composable
fun SubscriptionScreen(
    uiState: FixLagUiState,
    strings: LocalizedStrings,
    onBack: () -> Unit,
    onSelectPlan: (SubscriptionPlanType) -> Unit,
    onOpenRedeemCode: () -> Unit = {},
    onConfirmPlan: () -> Unit
) {
    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    val context = LocalContext.current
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
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .testTag("subscription_screen")
        ) {
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("subscription_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary
                )
            }
            Text(
                text = strings.subscriptionTitle,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Highlighted Free Trial Card with cyan glowing border & gold gift icon
        val trialSelected = uiState.selectedPlanType == SubscriptionPlanType.FREE_TRIAL
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(themeColors.premiumStart, themeColors.premiumEnd)
                    )
                )
                .border(
                    width = if (trialSelected) 1.8.dp else 1.dp,
                    color = if (trialSelected) NeonCyan else com.example.fixlag.ui.theme.LocalFixLagColors.current.border,
                    shape = RoundedCornerShape(18.dp)
                )
                .clickable { onSelectPlan(SubscriptionPlanType.FREE_TRIAL) }
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .testTag("plan_card_trial"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.CardGiftcard,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.freeTrialCardTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = strings.freeTrialCardSub,
                    style = MaterialTheme.typography.bodyMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
                )
            }
            if (uiState.prefs.trialActive) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PingGreen.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = strings.activeBadge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = PingGreen
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Monthly ($4.99) / 3 Months ($11.99) / 6 Months ($19.99) / Annual ($24.99) Plan Cards
        PlanOptionCard(
            title = strings.monthlyPlan,
            priceLine = "${SubscriptionPlanType.MONTHLY.priceLabel} ${strings.periodMonthly}",
            badge = null,
            selected = uiState.selectedPlanType == SubscriptionPlanType.MONTHLY,
            onClick = { onSelectPlan(SubscriptionPlanType.MONTHLY) },
            testTag = "plan_card_monthly"
        )
        Spacer(modifier = Modifier.height(10.dp))

        PlanOptionCard(
            title = strings.quarterlyPlan,
            priceLine = "${SubscriptionPlanType.QUARTERLY.priceLabel} ${strings.periodQuarterly}",
            badge = strings.save20Badge,
            selected = uiState.selectedPlanType == SubscriptionPlanType.QUARTERLY,
            onClick = { onSelectPlan(SubscriptionPlanType.QUARTERLY) },
            testTag = "plan_card_quarterly"
        )
        Spacer(modifier = Modifier.height(10.dp))

        PlanOptionCard(
            title = strings.semiAnnualPlan,
            priceLine = "${SubscriptionPlanType.SEMI_ANNUAL.priceLabel} ${strings.periodSemiAnnual}",
            badge = strings.save33Badge,
            selected = uiState.selectedPlanType == SubscriptionPlanType.SEMI_ANNUAL,
            onClick = { onSelectPlan(SubscriptionPlanType.SEMI_ANNUAL) },
            testTag = "plan_card_semi_annual"
        )
        Spacer(modifier = Modifier.height(10.dp))

        PlanOptionCard(
            title = strings.annualPlan,
            priceLine = "${SubscriptionPlanType.ANNUAL.priceLabel} ${strings.periodAnnual}",
            badge = strings.save58Badge,
            selected = uiState.selectedPlanType == SubscriptionPlanType.ANNUAL,
            onClick = { onSelectPlan(SubscriptionPlanType.ANNUAL) },
            testTag = "plan_card_annual"
        )

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(20.dp))

        val ctaText = if (uiState.selectedPlanType == SubscriptionPlanType.FREE_TRIAL) {
            if (uiState.prefs.trialActive) strings.freeTrialActive else strings.startFreeTrial
        } else {
            strings.subscribeNow
        }
        PrimaryCyanButton(
            text = ctaText,
            enabled = !(uiState.selectedPlanType == SubscriptionPlanType.FREE_TRIAL && uiState.prefs.trialActive),
            onClick = onConfirmPlan,
            testTag = "subscription_cta_button"
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = PingGreen,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = strings.securePayments,
                style = MaterialTheme.typography.bodyMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(themeColors.card)
                    .border(1.dp, themeColors.accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenRedeemCode)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("subscription_redeem_code_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.redeemCodeTitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            TextButton(
                onClick = { openPlaySubscriptions(context) },
                modifier = Modifier.testTag("subscription_manage_play_button")
            ) {
                Text(
                    text = strings.manageSubscriptionLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = themeColors.accent,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private fun openPlaySubscriptions(context: Context) {
    val pkgUri = Uri.parse("https://play.google.com/store/account/subscriptions?package=${context.packageName}")
    val intent = Intent(Intent.ACTION_VIEW, pkgUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) {
        val fallback = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/account/subscriptions")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    priceLine: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(com.example.fixlag.ui.theme.LocalFixLagColors.current.card)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) NeonCyan else com.example.fixlag.ui.theme.LocalFixLagColors.current.border,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) NeonCyan else com.example.fixlag.ui.theme.LocalFixLagColors.current.textMuted,
                    shape = CircleShape
                )
                .background(if (selected) NeonCyan.copy(alpha = 0.2f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = priceLine,
                style = MaterialTheme.typography.bodyMedium.copy(color = com.example.fixlag.ui.theme.LocalFixLagColors.current.textSecondary)
            )
        }
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(GoldAccent)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.example.fixlag.ui.theme.LocalFixLagColors.current.bg
                )
            }
        }
    }
}
