package com.example.fixlag.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Classic 3-point solid crown matching the FIX LAG reference Premium Plan banner. */
@Composable
fun CrownIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val crown = Path().apply {
            moveTo(w * 0.14f, h * 0.72f)
            lineTo(w * 0.08f, h * 0.30f)
            lineTo(w * 0.32f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.72f)
            close()
        }
        drawPath(
            path = crown,
            color = tint
        )
        // Base band
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.76f),
            size = Size(w * 0.72f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        // Tiny rounded crown tips
        val r = w * 0.065f
        drawCircle(color = tint, radius = r, center = Offset(w * 0.09f, h * 0.28f))
        drawCircle(color = tint, radius = r * 1.15f, center = Offset(w * 0.50f, h * 0.16f))
        drawCircle(color = tint, radius = r, center = Offset(w * 0.91f, h * 0.28f))
    }
}

/** Glowing wireframe latitude/longitude globe icon matching the reference Auto Server row. */
@Composable
fun WireframeGlobeIcon(
    tint: Color,
    glow: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h / 2f)
        val r = minOf(w, h) * 0.40f
        val strokeW = minOf(w, h) * 0.08f

        if (glow) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tint.copy(alpha = 0.62f), tint.copy(alpha = 0.22f), Color.Transparent),
                    center = c,
                    radius = minOf(w, h) * 0.80f
                ),
                radius = minOf(w, h) * 0.80f,
                center = c
            )
        }
        val lineColor = if (glow) Color(0xFFD4B3FF) else tint

        // Outer circle
        drawCircle(
            color = lineColor,
            radius = r,
            center = c,
            style = Stroke(width = strokeW)
        )

        // Vertical meridian ellipse
        drawOval(
            color = lineColor,
            topLeft = Offset(c.x - r * 0.46f, c.y - r),
            size = Size(r * 0.92f, r * 2f),
            style = Stroke(width = strokeW * 0.85f)
        )

        // Equator line
        drawLine(
            color = lineColor,
            start = Offset(c.x - r, c.y),
            end = Offset(c.x + r, c.y),
            strokeWidth = strokeW * 0.85f
        )

        // Upper & lower latitude curves
        val latOffset = r * 0.46f
        val latHalfW = kotlin.math.sqrt((r * r - latOffset * latOffset).coerceAtLeast(0f))
        drawLine(
            color = lineColor,
            start = Offset(c.x - latHalfW, c.y - latOffset),
            end = Offset(c.x + latHalfW, c.y - latOffset),
            strokeWidth = strokeW * 0.75f
        )
        drawLine(
            color = lineColor,
            start = Offset(c.x - latHalfW, c.y + latOffset),
            end = Offset(c.x + latHalfW, c.y + latOffset),
            strokeWidth = strokeW * 0.75f
        )
    }
}

/** 3 stacked horizontal server discs matching the reference bottom navigation "Servers" icon. */
@Composable
fun ServerStackIcon(
    tint: Color,
    cutoutColor: Color = Color(0xFF0D0A1F),
    modifier: Modifier = Modifier,
    size: Dp = 23.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barH = h * 0.21f
        val corner = CornerRadius(barH * 0.45f, barH * 0.45f)
        val x = w * 0.12f
        val barW = w * 0.76f
        val ys = listOf(h * 0.12f, h * 0.395f, h * 0.67f)

        ys.forEach { y ->
            drawRoundRect(
                color = tint,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = corner
            )
            // Small status cutout dots matching active nav bar surface
            drawCircle(
                color = cutoutColor,
                radius = barH * 0.16f,
                center = Offset(x + barW * 0.20f, y + barH * 0.5f)
            )
        }
    }
}

/** Clean circular clock icon matching the reference bottom navigation "History" icon. */
@Composable
fun ClockHistoryIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 23.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h / 2f)
        val r = minOf(w, h) * 0.41f
        val strokeW = minOf(w, h) * 0.095f

        drawCircle(
            color = tint,
            radius = r,
            center = c,
            style = Stroke(width = strokeW)
        )
        // Clock hands
        drawLine(
            color = tint,
            start = c,
            end = Offset(c.x, c.y - r * 0.56f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = c,
            end = Offset(c.x + r * 0.42f, c.y + r * 0.22f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

/** Crisp rounded gamepad controller matching the reference selector & bottom navigation. */
@Composable
fun GamepadIcon(
    tint: Color,
    cutoutColor: Color = Color(0xFF061022),
    modifier: Modifier = Modifier,
    size: Dp = 23.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val body = Path().apply {
            moveTo(w * 0.26f, h * 0.28f)
            lineTo(w * 0.74f, h * 0.28f)
            cubicTo(w * 0.89f, h * 0.28f, w * 0.96f, h * 0.52f, w * 0.90f, h * 0.73f)
            cubicTo(w * 0.86f, h * 0.84f, w * 0.75f, h * 0.84f, w * 0.67f, h * 0.70f)
            lineTo(w * 0.60f, h * 0.63f)
            lineTo(w * 0.40f, h * 0.63f)
            lineTo(w * 0.33f, h * 0.70f)
            cubicTo(w * 0.25f, h * 0.84f, w * 0.14f, h * 0.84f, w * 0.10f, h * 0.73f)
            cubicTo(w * 0.04f, h * 0.52f, w * 0.11f, h * 0.28f, w * 0.26f, h * 0.28f)
            close()
        }
        drawPath(path = body, color = tint)

        // D-pad cross cutout on left
        val dStroke = w * 0.075f
        val dx = w * 0.31f
        val dy = h * 0.47f
        val dArm = w * 0.085f
        drawLine(cutoutColor, Offset(dx - dArm, dy), Offset(dx + dArm, dy), strokeWidth = dStroke, cap = StrokeCap.Round)
        drawLine(cutoutColor, Offset(dx, dy - dArm), Offset(dx, dy + dArm), strokeWidth = dStroke, cap = StrokeCap.Round)

        // Action button cutouts on right
        val br = w * 0.045f
        drawCircle(cutoutColor, radius = br, center = Offset(w * 0.66f, h * 0.50f))
        drawCircle(cutoutColor, radius = br, center = Offset(w * 0.75f, h * 0.43f))
    }
}

/** Crisp solid rounded house icon matching the active Home tab in the reference. */
@Composable
fun HomeSolidIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 23.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val house = Path().apply {
            moveTo(w * 0.50f, h * 0.13f)
            lineTo(w * 0.89f, h * 0.47f)
            lineTo(w * 0.79f, h * 0.47f)
            lineTo(w * 0.79f, h * 0.86f)
            lineTo(w * 0.58f, h * 0.86f)
            lineTo(w * 0.58f, h * 0.62f)
            lineTo(w * 0.42f, h * 0.62f)
            lineTo(w * 0.42f, h * 0.86f)
            lineTo(w * 0.21f, h * 0.86f)
            lineTo(w * 0.21f, h * 0.47f)
            lineTo(w * 0.11f, h * 0.47f)
            close()
        }
        drawPath(
            path = house,
            color = tint
        )
        drawPath(
            path = house,
            color = tint,
            style = Stroke(width = w * 0.04f, join = StrokeJoin.Round)
        )
    }
}

/** Sleek glowing power button symbol with thinner rounded white stroke. */
@Composable
fun PowerGlowIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 82.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h * 0.54f)
        val r = minOf(w, h) * 0.36f
        val strokeW = minOf(w, h) * 0.072f

        // Soft outer glow halo
        drawArc(
            color = tint.copy(alpha = 0.22f),
            startAngle = -52f,
            sweepAngle = 284f,
            useCenter = false,
            topLeft = Offset(c.x - r, c.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = strokeW * 2.1f, cap = StrokeCap.Round)
        )
        drawLine(
            color = tint.copy(alpha = 0.22f),
            start = Offset(c.x, h * 0.12f),
            end = Offset(c.x, c.y - r * 0.12f),
            strokeWidth = strokeW * 2.1f,
            cap = StrokeCap.Round
        )

        // Crisp thin white main power arc
        drawArc(
            color = tint,
            startAngle = -52f,
            sweepAngle = 284f,
            useCenter = false,
            topLeft = Offset(c.x - r, c.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        // Crisp thin white main top bar
        drawLine(
            color = tint,
            start = Offset(c.x, h * 0.12f),
            end = Offset(c.x, c.y - r * 0.12f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}
