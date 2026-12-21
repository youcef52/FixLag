package com.example.fixlag.ui.components

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.fixlag.data.ConnectionState
import com.example.fixlag.data.GameEntry
import com.example.fixlag.data.RegionInfo
import com.example.fixlag.ui.LocalizedStrings
import com.example.fixlag.ui.theme.DangerRed
import com.example.fixlag.ui.theme.MidnightBorder
import com.example.fixlag.ui.theme.MidnightNav
import com.example.fixlag.ui.theme.NeonBlue
import com.example.fixlag.ui.theme.NeonCyan
import com.example.fixlag.ui.theme.NeonCyanGlow
import com.example.fixlag.ui.theme.NeonDeepBlue
import com.example.fixlag.ui.theme.NeonPurple
import com.example.fixlag.ui.theme.ObsidianBg
import com.example.fixlag.ui.theme.PingGreen
import com.example.fixlag.ui.theme.RajdhaniFontFamily
import com.example.fixlag.ui.theme.TextMuted
import com.example.fixlag.ui.theme.TextPrimary
import com.example.fixlag.ui.theme.WarningAmber

/** Bold geometric stylized "F" mark matching the FIX LAG reference logo. */
@Composable
fun FixLagEmblemMark(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Subtle cyan glow halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonCyan.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.5f, h * 0.5f)
        )

        val topBar = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.90f, h * 0.14f)
            lineTo(w * 0.77f, h * 0.36f)
            lineTo(w * 0.14f, h * 0.36f)
            close()
        }
        val midBar = Path().apply {
            moveTo(w * 0.26f, h * 0.44f)
            lineTo(w * 0.76f, h * 0.44f)
            lineTo(w * 0.64f, h * 0.64f)
            lineTo(w * 0.36f, h * 0.64f)
            lineTo(w * 0.22f, h * 0.90f)
            lineTo(w * 0.10f, h * 0.72f)
            close()
        }

        drawPath(
            path = topBar,
            brush = Brush.linearGradient(
                colors = listOf(NeonCyanGlow, NeonBlue),
                start = Offset(0f, 0f),
                end = Offset(w, h * 0.4f)
            )
        )
        drawPath(
            path = midBar,
            brush = Brush.linearGradient(
                colors = listOf(NeonCyan, NeonDeepBlue),
                start = Offset(w * 0.1f, h * 0.4f),
                end = Offset(w * 0.7f, h * 0.9f)
            )
        )
    }
}

/** FIX (white) + LAG (electric cyan) italic wordmark matching the reference header & splash. */
@Composable
fun FixLagWordmark(
    fontSize: TextUnit = 24.sp,
    modifier: Modifier = Modifier,
    forceLightText: Boolean = false
) {
    val colors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
        Text(
            text = "FIX ",
            fontFamily = RajdhaniFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic,
            fontSize = fontSize,
            letterSpacing = 1.sp,
            color = if (forceLightText) TextPrimary else colors.textPrimary
        )
        Text(
            text = "LAG",
            fontFamily = RajdhaniFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic,
            fontSize = fontSize,
            letterSpacing = 1.sp,
            color = if (forceLightText) NeonCyan else colors.accent
        )
        }
    }
}

/**
 * Full-screen atmospheric dark gaming backdrop matching the reference image:
 * deep obsidian black-blue center with vibrant electric blue, cyan, and subtle
 * violet neon glows along the edges and corners.
 */
@Composable
fun FixLagNeonBackdrop(
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    mapAlpha: Float = 0.35f,
    alignTopHero: Boolean = false
) {
    val themeColors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    Box(
        modifier = modifier.background(if (isDark) Color(0xFF07060F) else themeColors.bg)
    ) {
        if (isDark) {
            // Very soft (~15%) purple glow at the screen edges and behind connect button
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF8B3DFF).copy(alpha = 0.15f), Color.Transparent),
                        center = Offset(w * 0.04f, h * 0.14f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.04f, h * 0.14f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF8B3DFF).copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.96f, h * 0.12f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.96f, h * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF8B3DFF).copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.40f),
                        radius = w * 0.80f
                    ),
                    radius = w * 0.80f,
                    center = Offset(w * 0.50f, h * 0.40f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF8B3DFF).copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.96f),
                        radius = w * 0.80f
                    ),
                    radius = w * 0.80f,
                    center = Offset(w * 0.50f, h * 0.96f)
                )
            }
        } else {
            // Light theme: #F5F2FF with a faint purple glow behind the connect button
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF8B3DFF).copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.39f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.50f, h * 0.39f)
                )
            }
        }

        // Cropped dotted purple world map image (never drawn with code)
        if (mapAlpha > 0f) {
            if (alignTopHero) {
                Image(
                    painter = painterResource(id = R.drawable.img_purple_map_final),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    alpha = if (isDark) 0.65f else 0.28f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 188.dp)
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_purple_map_final),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    alpha = if (isDark) 0.30f else 0.10f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                )
            }
        }
    }
}

/** Crisp dotted purple world-map backdrop (#8B3DFF, ~70% opacity, ~4px dot size, ~8px spacing). */
@Composable
fun WorldMapBackdrop(
    modifier: Modifier = Modifier,
    alphaScale: Float = 1f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val step = 8.dp.toPx()
        val dotRadius = 2.dp.toPx()

        fun inContinent(nx: Float, ny: Float): Boolean {
            val northAm = (nx in 0.01f..0.28f && ny in 0.12f..0.44f && (nx * 0.85f + ny < 0.60f)) ||
                (nx in 0.12f..0.27f && ny in 0.35f..0.52f)
            val greenland = nx in 0.28f..0.38f && ny in 0.06f..0.19f
            val southAm = nx in 0.20f..0.33f && ny in 0.50f..0.88f && (nx + (1f - ny) * 0.16f < 0.44f)
            val europe = nx in 0.43f..0.60f && ny in 0.12f..0.34f
            val africa = nx in 0.43f..0.61f && ny in 0.35f..0.78f &&
                !(nx < 0.47f && ny > 0.58f) && !(nx > 0.57f && ny > 0.67f)
            val asia = nx in 0.58f..0.97f && ny in 0.10f..0.52f && !(nx > 0.86f && ny > 0.44f)
            val oceania = nx in 0.77f..0.94f && ny in 0.60f..0.82f
            return northAm || greenland || southAm || europe || africa || asia || oceania
        }

        var y = step
        while (y < h) {
            var x = step * 0.5f
            while (x < w) {
                val nx = x / w
                val ny = y / h
                if (inContinent(nx, ny)) {
                    drawCircle(
                        color = Color(0xFF8B3DFF).copy(alpha = 0.70f * alphaScale),
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                }
                x += step
            }
            y += step
        }
    }
}

/** Iconic large circular glowing neon power button matching the Home reference screen. */
@Composable
fun NeonConnectButton(
    state: ConnectionState,
    onClick: () -> Unit,
    boostProgress: Int? = null,
    boostingLabel: String = "BOOSTING",
    buttonSize: androidx.compose.ui.unit.Dp = 204.dp,
    modifier: Modifier = Modifier
) {
    val isBoosting = boostProgress != null
    val transition = rememberInfiniteTransition(label = "connect_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBoosting) 650 else 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBoosting) 900 else 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("home_connect_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            // Soft purple outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF8B3DFF).copy(alpha = if (isBoosting) 0.58f else 0.40f),
                        Color(0xFF8B3DFF).copy(alpha = if (isBoosting) 0.24f else 0.16f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = maxR * pulse * 1.18f
                ),
                radius = maxR * pulse * 1.18f,
                center = c
            )

            // Outer ring in subtle purple
            drawCircle(
                color = Color(0xFF8B3DFF).copy(alpha = 0.32f),
                radius = maxR * 0.93f,
                center = c,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Arc track geometry
            val arcRadius = maxR * 0.82f
            val arcTopLeft = Offset(c.x - arcRadius, c.y - arcRadius)
            val arcSize = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f)

            if (isBoosting) {
                // Dark background track for boost progress
                drawCircle(
                    color = Color(0xFF4B2A8F).copy(alpha = 0.45f),
                    radius = arcRadius,
                    center = c,
                    style = Stroke(width = 6.dp.toPx())
                )
                // Bright glowing boost sweep arc (0% -> 100%)
                val sweep = ((boostProgress ?: 0).coerceIn(0, 100) / 100f) * 360f
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color(0xFF8B3DFF), Color(0xFFB57CFF), Color(0xFF1EC8FF), Color(0xFF8B3DFF))
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
                // Fast spinning bright energy comet
                drawArc(
                    color = Color.White.copy(alpha = 0.92f),
                    startAngle = spin,
                    sweepAngle = 62f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                // Standard resting gradient arcs (#B57CFF to #8B3DFF)
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFB57CFF), Color(0xFF8B3DFF))
                    ),
                    startAngle = 126f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFF4B2A8F).copy(alpha = 0.85f),
                    startAngle = 298f,
                    sweepAngle = 98f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Spinning arc while connecting/verifying
            if (!isBoosting && state in setOf(
                    ConnectionState.CONNECTING,
                    ConnectionState.TESTING_SERVERS,
                    ConnectionState.SELECTING_BEST_ROUTE,
                    ConnectionState.ESTABLISHING_VPN,
                    ConnectionState.VERIFYING_VPN,
                    ConnectionState.VERIFYING_ROUTING,
                    ConnectionState.PREPARING_GAME,
                    ConnectionState.LAUNCHING_GAME,
                    ConnectionState.RECONNECTING
                )
            ) {
                drawArc(
                    color = Color.White.copy(alpha = 0.92f),
                    startAngle = spin,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Dark purple glass fill (#2E1560 center to #14092E edge) — SAME in both themes
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2E1560),
                        Color(0xFF200E47),
                        Color(0xFF14092E)
                    ),
                    center = c,
                    radius = maxR * 0.70f
                ),
                radius = maxR * 0.70f,
                center = c
            )

            // Subtle inner glow rim (#B57CFF -> #8B3DFF)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFB57CFF), Color(0xFF8B3DFF))
                ),
                radius = maxR * 0.70f,
                center = c,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        val buttonScale = (buttonSize / 204.dp).coerceIn(0.65f, 1.15f)
        // Show crisp bold percentage counter while boosting, otherwise power icon
        if (isBoosting) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${boostProgress}%",
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (40f * buttonScale).sp,
                    color = Color.White
                )
                Text(
                    text = boostingLabel,
                    fontSize = (12f * buttonScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = if (boostingLabel == "BOOSTING") 1.8.sp else 0.sp,
                    color = Color(0xFFB57CFF)
                )
            }
        } else {
            PowerGlowIcon(
                tint = if (state == ConnectionState.CONNECTED || state == ConnectionState.GAME_LAUNCHED) {
                    PingGreen
                } else {
                    Color.White
                },
                size = 74.dp * buttonScale
            )
        }
    }
}

/** Primary full-width bright cyan-blue pill button matching Onboarding, Welcome, and Subscription. */
@Composable
fun PrimaryCyanButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String = "primary_cyan_button"
) {
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(Color(0xFF00C6FF), Color(0xFF0099FF)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF283A56), Color(0xFF1F2D45)))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = if (enabled) 14.dp else 0.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = NeonCyan.copy(alpha = 0.5f),
                spotColor = NeonCyan.copy(alpha = 0.5f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(brush)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) ObsidianBg else TextMuted
                )
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = if (enabled) ObsidianBg else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Four-bar network signal indicator matching the reference Servers screen. */
@Composable
fun SignalBars(
    latencyMs: Int?,
    modifier: Modifier = Modifier
) {
    val activeBars = when {
        latencyMs == null -> 0
        latencyMs <= 45 -> 4
        latencyMs <= 80 -> 3
        latencyMs <= 140 -> 2
        else -> 1
    }
    val activeColor = when {
        latencyMs == null -> TextMuted
        latencyMs <= 60 -> PingGreen
        latencyMs <= 120 -> WarningAmber
        else -> DangerRed
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        listOf(6.dp, 10.dp, 14.dp, 18.dp).forEachIndexed { idx, h ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (idx < activeBars) activeColor else MidnightBorder)
            )
        }
    }
}

/** Geographic region circular emblem (region-based, never country flags). */
@Composable
fun RegionEmblem(
    region: RegionInfo,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp
) {
    val colors = when (region.id) {
        "europe" -> listOf(Color(0xFF0A4BFF), Color(0xFF00D4FF))
        "middle_east" -> listOf(Color(0xFFE09F3E), Color(0xFFFFC133))
        "north_america" -> listOf(Color(0xFF0088FF), Color(0xFF00E5FF))
        "south_america" -> listOf(Color(0xFF1EE87A), Color(0xFF0A8754))
        "asia" -> listOf(Color(0xFF087BFF), Color(0xFF00CFFF))
        "africa" -> listOf(Color(0xFFFF6B35), Color(0xFFFFC133))
        else -> listOf(Color(0xFF00B4D8), Color(0xFF48CAE4))
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Public,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(size * 0.42f)
            )
            Text(
                text = region.shortCode,
                fontFamily = RajdhaniFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.White
            )
        }
    }
}

/** Stylized game cover artwork card supporting both real Android app icons and catalog art. */
@Composable
fun GameCoverArt(
    game: GameEntry,
    appIcon: Drawable?,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true
) {
    val iconBitmap: Bitmap? = remember(game.packageName, appIcon) {
        runCatching { appIcon?.toBitmap(width = 160, height = 160) }.getOrNull()
    }
    val coverResId = remember(game.packageName, game.emblemTag, game.category) {
        when {
            game.emblemTag == "SPORTS" ||
                game.packageName.contains("fifa") ||
                game.packageName.contains("konami") ||
                game.packageName.contains("fctactical") ||
                game.packageName.contains("RL2D") -> R.drawable.img_game_sports
            game.emblemTag.startsWith("BR") ||
                game.packageName.contains("pubg") ||
                game.packageName.contains("tencent.ig") ||
                game.packageName.contains("freefire") ||
                game.packageName.contains("fortnite") -> R.drawable.img_game_br
            game.category == com.example.fixlag.data.GameCategory.MOBA -> R.drawable.img_game_moba
            game.category == com.example.fixlag.data.GameCategory.RPG -> R.drawable.img_game_rpg
            else -> R.drawable.img_game_fps
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(game.accentStart, game.accentEnd.copy(alpha = 0.65f))
                )
            )
            .border(
                width = 1.dp,
                color = game.accentEnd.copy(alpha = 0.40f),
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        // Full-bleed high-detail gaming poster artwork
        Image(
            painter = painterResource(id = coverResId),
            contentDescription = game.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Subtle tinted overlay so each game retains its signature color identity
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            game.accentStart.copy(alpha = 0.18f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Category pill top-left
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = game.emblemTag,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = NeonCyanGlow
            )
        }

        // If the game is actually installed on the device, overlay its real Android launcher icon
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap.asImageBitmap(),
                contentDescription = game.title,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = if (showTitle) 22.dp else 0.dp)
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
        }

        if (showTitle) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        lineHeight = 14.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

enum class BottomNavTab(val route: String) {
    HOME("home"),
    GAMES("games"),
    SERVERS("servers"),
    HISTORY("history"),
    PROFILE("profile")
}

/** Custom dark bottom navigation bar matching the reference blueprint with proper system insets. */
@Composable
fun FixLagBottomBar(
    currentRoute: String,
    strings: LocalizedStrings,
    onNavigate: (String) -> Unit
) {
    val colors = com.example.fixlag.ui.theme.LocalFixLagColors.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 20.dp else 14.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                ambientColor = if (colors.isDark) Color(0xFF8B3DFF) else Color(0xFF8B3DFF).copy(alpha = 0.35f),
                spotColor = if (colors.isDark) Color(0xFFB57CFF) else Color(0xFF8B3DFF).copy(alpha = 0.30f)
            )
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(colors.nav)
            .border(
                width = 1.dp,
                color = colors.navBorder,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
        val items = listOf(
            BottomNavTab.HOME to strings.navHome,
            BottomNavTab.GAMES to strings.navGames,
            BottomNavTab.SERVERS to strings.navServers,
            BottomNavTab.HISTORY to strings.navHistory,
            BottomNavTab.PROFILE to strings.navProfile
        )
        items.forEach { (tab, label) ->
            val selected = currentRoute == tab.route
            val tint = if (selected) colors.navActive else colors.navInactive
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected) {
                            Brush.radialGradient(
                                colors = listOf(
                                    colors.navActive.copy(alpha = if (colors.isDark) 0.28f else 0.16f),
                                    Color.Transparent
                                )
                            )
                        } else {
                            Brush.radialGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .clickable { onNavigate(tab.route) }
                    .padding(vertical = 6.dp)
                    .testTag("nav_${tab.route}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (tab) {
                    BottomNavTab.HOME -> HomeSolidIcon(tint = tint, size = 28.dp)
                    BottomNavTab.GAMES -> GamepadIcon(
                        tint = tint,
                        cutoutColor = colors.nav,
                        size = 28.dp
                    )
                    BottomNavTab.SERVERS -> ServerStackIcon(
                        tint = tint,
                        cutoutColor = colors.nav,
                        size = 28.dp
                    )
                    BottomNavTab.HISTORY -> ClockHistoryIcon(
                        tint = tint,
                        size = 28.dp
                    )
                    BottomNavTab.PROFILE -> Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = tint,
                    maxLines = 1
                )
            }
        }
        }
    }
    }
}
