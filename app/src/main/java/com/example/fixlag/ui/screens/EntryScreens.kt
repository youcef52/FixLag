package com.example.fixlag.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.fixlag.ui.LocalizedStrings
import com.example.fixlag.ui.components.FixLagEmblemMark
import com.example.fixlag.ui.components.FixLagWordmark
import com.example.fixlag.ui.components.PrimaryCyanButton
import com.example.fixlag.ui.theme.NeonBlue
import com.example.fixlag.ui.theme.NeonCyan
import com.example.fixlag.ui.theme.ObsidianBg
import com.example.fixlag.ui.theme.TextMuted
import com.example.fixlag.ui.theme.TextPrimary
import com.example.fixlag.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/** Screen 1: Splash Screen matching the reference blueprint. */
@Composable
fun SplashScreen(
    strings: LocalizedStrings,
    onFinished: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(2200L)
        onFinished()
    }

    val spinTransition = rememberInfiniteTransition(label = "splash_loader")
    val angle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A1D42), ObsidianBg, Color(0xFF02040A)),
                    center = Offset(500f, 700f),
                    radius = 1200f
                )
            )
            .testTag("splash_screen")
    ) {
        // Electric blue atmospheric streaks
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = NeonBlue.copy(alpha = 0.25f),
                start = Offset(0f, size.height * 0.22f),
                end = Offset(size.width * 0.42f, 0f),
                strokeWidth = 3.dp.toPx()
            )
            drawLine(
                color = NeonCyan.copy(alpha = 0.18f),
                start = Offset(size.width, size.height * 0.72f),
                end = Offset(size.width * 0.55f, size.height),
                strokeWidth = 3.dp.toPx()
            )
        }

        // Controller artwork at bottom half
        Image(
            painter = painterResource(id = R.drawable.img_splash_controller),
            contentDescription = "Gaming Controller",
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.BottomCenter),
            contentScale = ContentScale.Crop
        )

        // Smooth top fade over controller artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ObsidianBg, Color.Transparent, ObsidianBg.copy(alpha = 0.85f))
                    )
                )
        )

        // Center emblem & wordmark
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1.1f))
            FixLagEmblemMark(size = 112.dp)
            Spacer(modifier = Modifier.height(10.dp))
            FixLagWordmark(forceLightText = true, fontSize = 52.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.slogan,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.weight(2.0f))

            // Glowing circular cyan loading indicator
            Box(
                modifier = Modifier.size(46.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = NeonBlue.copy(alpha = 0.25f),
                        style = Stroke(width = 4.dp.toPx())
                    )
                    drawArc(
                        color = NeonCyan,
                        startAngle = angle,
                        sweepAngle = 210f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strings.loading,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
            )
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

/** Screen 2: Onboarding Screen matching the reference blueprint with interactive 4-step dots. */
@Composable
fun OnboardingScreen(
    strings: LocalizedStrings,
    onContinueToWelcome: () -> Unit,
    onSkip: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }

    val headlines = listOf(
        strings.onboardingTitle,
        "Universal Game\nDiscovery",
        "Region-Based\nSmart Routing",
        "Real Network\nDiagnostics"
    )
    val subtitles = listOf(
        strings.onboardingSubtitle,
        "Detect installed Android games automatically\nand route selected apps through FIX LAG.",
        "Choose across 7 global regions instead of\ncluttered country lists.",
        "Measure real TCP latency, jitter, and\npacket loss right from your device."
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("onboarding_screen")
    ) {
        // Upper gaming room artwork
        Image(
            painter = painterResource(id = R.drawable.img_onboarding_gamer),
            contentDescription = "Gamer Setup",
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .align(Alignment.TopCenter),
            contentScale = ContentScale.Crop
        )

        // Seamless vertical fade into obsidian black
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ObsidianBg.copy(alpha = 0.25f),
                            ObsidianBg.copy(alpha = 0.85f),
                            ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = headlines[step],
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 31.sp,
                    lineHeight = 36.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = subtitles[step],
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = TextSecondary,
                    lineHeight = 22.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))

            // 4 Pagination dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { idx ->
                    val active = idx == step
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (active) 10.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (active) NeonCyan else TextMuted.copy(alpha = 0.45f))
                            .clickable { step = idx }
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            PrimaryCyanButton(
                text = strings.continueBtn,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                onClick = {
                    if (step < 3) step++ else onContinueToWelcome()
                },
                testTag = "onboarding_continue_button"
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = strings.skipBtn,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = NeonCyan,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("onboarding_skip_button")
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

/** Screen 10: Welcome Screen matching the tactical operative & neon arrow reference blueprint. */
@Composable
fun WelcomeScreen(
    strings: LocalizedStrings,
    onGetStarted: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("welcome_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_welcome_soldier),
            contentDescription = "Gaming Operative",
            modifier = Modifier
                .fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.15f),
                            ObsidianBg.copy(alpha = 0.35f),
                            ObsidianBg.copy(alpha = 0.90f),
                            ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1.25f))

            FixLagEmblemMark(size = 86.dp)
            Spacer(modifier = Modifier.height(4.dp))
            FixLagWordmark(forceLightText = true, fontSize = 44.sp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strings.welcomeTitle,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 28.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.welcomeSubtitle,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = TextSecondary,
                    lineHeight = 22.sp
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            PrimaryCyanButton(
                text = strings.getStartedBtn,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                onClick = onGetStarted,
                testTag = "welcome_get_started_button"
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { idx ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (idx == 0) NeonCyan else TextMuted.copy(alpha = 0.45f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
