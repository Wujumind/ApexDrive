package com.apexdrive.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexdrive.app.domain.model.BodyStyle
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.ui.theme.ApexColors

/**
 * Studio-lit Tesla-inspired vehicle render canvas.
 * Dynamically adapts its silhouette to the vehicle's BodyStyle (Sedan, Coupe, SUV, Truck, Hatchback),
 * paint color, and live states (charging pulse, climate airflow, sentry halo, open frunk/trunk, headlight flash).
 */
@Composable
fun VehicleHeroCanvas(
    vehicle: Vehicle,
    isHeadlightsFlashing: Boolean,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "vehiclePulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val paintColor = Color(vehicle.paintHex)
    val state = vehicle.state
    val caps = vehicle.capabilities

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(215.dp)
            .pointerInput(vehicle.id) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                    onDragEnd = {
                        if (totalDrag < -75f) onSwipeNext()
                        else if (totalDrag > 75f) onSwipePrevious()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.56f

            // Studio floor ambient glow
            val glowColor = when {
                caps.hasBatteryCharging && state.isCharging -> ApexColors.AccentEmerald.copy(alpha = 0.22f * pulse)
                caps.hasRemoteClimate && state.isClimateOn -> {
                    val c = if (state.targetTempF > state.cabinTempF) ApexColors.AccentAmber else ApexColors.AccentBlue
                    c.copy(alpha = 0.22f * pulse)
                }
                caps.hasSentryMode && state.isSentryActive -> ApexColors.AccentRed.copy(alpha = 0.16f * pulse)
                caps.hasRemoteStart && state.isEngineRunning -> ApexColors.AccentEmerald.copy(alpha = 0.18f * pulse)
                else -> Color.White.copy(alpha = 0.08f)
            }

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(cx, cy + 28f),
                    radius = size.width * 0.46f
                ),
                topLeft = Offset(cx - size.width * 0.44f, cy - 16f),
                size = Size(size.width * 0.88f, 92f)
            )

            // Proportions by body style
            val carWidth = size.width * when (vehicle.bodyStyle) {
                BodyStyle.TRUCK -> 0.78f
                BodyStyle.SUV -> 0.74f
                BodyStyle.COUPE -> 0.70f
                BodyStyle.HATCHBACK -> 0.66f
                BodyStyle.SEDAN -> 0.73f
            }
            val bodyHeight = when (vehicle.bodyStyle) {
                BodyStyle.TRUCK -> 66f
                BodyStyle.SUV -> 68f
                BodyStyle.COUPE -> 52f
                BodyStyle.HATCHBACK -> 58f
                BodyStyle.SEDAN -> 54f
            }
            val left = cx - carWidth / 2f
            val right = cx + carWidth / 2f
            val bottom = cy + 26f
            val beltline = bottom - bodyHeight * 0.56f

            // Ground shadow
            drawOval(
                color = Color.Black.copy(alpha = 0.72f),
                topLeft = Offset(left - 12f, bottom - 8f),
                size = Size(carWidth + 24f, 24f)
            )

            // Headlight beam if flashing or engine running
            if (isHeadlightsFlashing || state.isEngineRunning) {
                val beamAlpha = if (isHeadlightsFlashing) 0.55f else 0.24f
                val beamPath = Path().apply {
                    moveTo(right - 8f, beltline + 4f)
                    lineTo(size.width, beltline - 22f)
                    lineTo(size.width, bottom + 12f)
                    lineTo(right - 8f, bottom - 10f)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFE0F2FE).copy(alpha = beamAlpha), Color.Transparent),
                        startX = right - 8f,
                        endX = size.width
                    )
                )
            }

            // Sculpted side-profile body path
            val bodyPath = Path().apply {
                moveTo(left + 12f, bottom - 6f)
                // Rear bumper & deck
                lineTo(left + 4f, beltline + 12f)
                when (vehicle.bodyStyle) {
                    BodyStyle.TRUCK -> {
                        lineTo(left + 8f, beltline - 2f)
                        lineTo(left + carWidth * 0.34f, beltline - 2f) // truck bed
                        lineTo(left + carWidth * 0.38f, beltline - 34f) // rear cab pillar
                        lineTo(left + carWidth * 0.66f, beltline - 34f) // cab roof
                        lineTo(left + carWidth * 0.77f, beltline - 4f)  // windshield
                    }
                    BodyStyle.SUV -> {
                        lineTo(left + 14f, beltline - 26f)
                        lineTo(left + carWidth * 0.22f, beltline - 36f)
                        lineTo(left + carWidth * 0.62f, beltline - 36f)
                        lineTo(left + carWidth * 0.78f, beltline - 4f)
                    }
                    BodyStyle.COUPE -> {
                        lineTo(left + 16f, beltline - 4f)
                        lineTo(left + carWidth * 0.36f, beltline - 30f)
                        lineTo(left + carWidth * 0.58f, beltline - 30f)
                        lineTo(left + carWidth * 0.74f, beltline - 2f)
                    }
                    BodyStyle.HATCHBACK -> {
                        lineTo(left + 16f, beltline - 22f)
                        lineTo(left + carWidth * 0.28f, beltline - 32f)
                        lineTo(left + carWidth * 0.60f, beltline - 32f)
                        lineTo(left + carWidth * 0.76f, beltline - 2f)
                    }
                    BodyStyle.SEDAN -> {
                        lineTo(left + 18f, beltline - 6f)
                        lineTo(left + carWidth * 0.34f, beltline - 31f)
                        lineTo(left + carWidth * 0.60f, beltline - 31f)
                        lineTo(left + carWidth * 0.77f, beltline - 3f)
                    }
                }
                // Hood to nose
                lineTo(right - 14f, beltline + 4f)
                lineTo(right - 2f, beltline + 16f)
                lineTo(right - 6f, bottom - 6f)
                close()
            }

            // Metallic studio gradient body fill
            drawPath(
                path = bodyPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        paintColor.copy(alpha = 0.96f),
                        paintColor.copy(alpha = 0.72f),
                        Color(0xFF1A1D24)
                    ),
                    startY = beltline - 36f,
                    endY = bottom
                )
            )

            // Crisp metallic rim highlight
            drawPath(
                path = bodyPath,
                color = Color.White.copy(alpha = 0.28f),
                style = Stroke(width = 1.6f)
            )

            // Tinted glasshouse
            val glassPath = Path().apply {
                when (vehicle.bodyStyle) {
                    BodyStyle.TRUCK -> {
                        moveTo(left + carWidth * 0.40f, beltline - 4f)
                        lineTo(left + carWidth * 0.42f, beltline - 28f)
                        lineTo(left + carWidth * 0.64f, beltline - 28f)
                        lineTo(left + carWidth * 0.74f, beltline - 4f)
                    }
                    BodyStyle.SUV -> {
                        moveTo(left + carWidth * 0.14f, beltline - 4f)
                        lineTo(left + carWidth * 0.24f, beltline - 29f)
                        lineTo(left + carWidth * 0.60f, beltline - 29f)
                        lineTo(left + carWidth * 0.74f, beltline - 4f)
                    }
                    else -> {
                        moveTo(left + carWidth * 0.22f, beltline - 3f)
                        lineTo(left + carWidth * 0.36f, beltline - 25f)
                        lineTo(left + carWidth * 0.58f, beltline - 25f)
                        lineTo(left + carWidth * 0.73f, beltline - 3f)
                    }
                }
                close()
            }
            drawPath(
                path = glassPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F2937), Color(0xFF090B10)),
                    startY = beltline - 30f,
                    endY = beltline
                )
            )

            // Animated climate waves inside cabin when HVAC is running
            if (caps.hasRemoteClimate && state.isClimateOn) {
                val waveColor = if (state.targetTempF > state.cabinTempF) {
                    ApexColors.AccentAmber.copy(alpha = 0.75f * pulse)
                } else {
                    ApexColors.AccentCyan.copy(alpha = 0.75f * pulse)
                }
                for (i in 0..2) {
                    val yOff = beltline - 8f - (i * 6f)
                    drawLine(
                        color = waveColor,
                        start = Offset(cx - 24f, yOff),
                        end = Offset(cx + 22f, yOff - 3f),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Headlight & taillight LED signatures
            drawRoundRect(
                color = if (isHeadlightsFlashing) Color.White else Color(0xFFDCEEFF),
                topLeft = Offset(right - 19f, beltline + 9f),
                size = Size(14f, 4.5f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = ApexColors.AccentRed.copy(alpha = 0.9f),
                topLeft = Offset(left + 6f, beltline + 8f),
                size = Size(13f, 4.5f),
                cornerRadius = CornerRadius(3f, 3f)
            )

            // Charging port pulse on rear-left quarter (EV / PHEV only)
            if (caps.hasBatteryCharging && (state.isCharging || state.isChargePortOpen)) {
                drawCircle(
                    color = ApexColors.AccentEmerald.copy(alpha = 0.35f * pulse),
                    radius = 16f,
                    center = Offset(left + 20f, beltline + 6f)
                )
                drawCircle(
                    color = ApexColors.AccentEmerald,
                    radius = 5f,
                    center = Offset(left + 20f, beltline + 6f)
                )
            }

            // Open frunk / trunk subtle indicator lines
            if (caps.hasFrunk && state.isFrunkOpen) {
                drawLine(
                    color = ApexColors.AccentBlue,
                    start = Offset(right - 44f, beltline + 2f),
                    end = Offset(right - 10f, beltline - 14f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
            if (caps.hasPowerTrunk && state.isTrunkOpen) {
                drawLine(
                    color = ApexColors.AccentBlue,
                    start = Offset(left + 40f, beltline - 4f),
                    end = Offset(left + 8f, beltline - 22f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            // Wheels (dark turbine alloys)
            val wheelRadius = if (vehicle.bodyStyle == BodyStyle.TRUCK || vehicle.bodyStyle == BodyStyle.SUV) 23f else 20f
            val rearWheelX = left + carWidth * 0.21f
            val frontWheelX = right - carWidth * 0.21f
            val wheelY = bottom - 6f

            listOf(rearWheelX, frontWheelX).forEach { wx ->
                // Wheel well arch
                drawCircle(color = Color(0xFF050608), radius = wheelRadius + 3.5f, center = Offset(wx, wheelY))
                // Tire
                drawCircle(color = Color(0xFF14161B), radius = wheelRadius, center = Offset(wx, wheelY))
                // Alloy rim
                drawCircle(
                    color = Color(0xFF6B7280),
                    radius = wheelRadius * 0.64f,
                    center = Offset(wx, wheelY),
                    style = Stroke(width = 2.4f)
                )
                // Brake caliper subtle detail
                drawCircle(
                    color = Color(0xFF9CA3AF),
                    radius = wheelRadius * 0.22f,
                    center = Offset(wx, wheelY)
                )
            }
        }

        // Open state pill badges floating neatly at top of vehicle stage
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (caps.hasFrunk && state.isFrunkOpen) {
                HeroStatusBadge("FRUNK OPEN", ApexColors.AccentBlue)
            }
            if (caps.hasPowerTrunk && state.isTrunkOpen) {
                HeroStatusBadge("TRUNK OPEN", ApexColors.AccentBlue)
            }
            if (caps.hasWindowVent && state.areWindowsVented) {
                HeroStatusBadge("VENTED", ApexColors.AccentCyan)
            }
            if (caps.hasSentryMode && state.isSentryActive) {
                HeroStatusBadge("SENTRY", ApexColors.AccentRed)
            }
            if (caps.hasRemoteStart && state.isEngineRunning) {
                HeroStatusBadge("ENGINE ON", ApexColors.AccentEmerald)
            }
        }
    }
}

@Composable
private fun HeroStatusBadge(label: String, accent: Color) {
    Box(
        modifier = Modifier
            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
    }
}
