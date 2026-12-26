package com.apexdrive.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.ui.components.TeslaCard
import com.apexdrive.app.ui.theme.ApexColors
import com.apexdrive.app.viewmodel.GarageUiState
import com.apexdrive.app.viewmodel.GarageViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Tesla Model 3 / Y inspired Live OBD-II Driving Display.
 * Streams real-time telemetry from any Bluetooth ELM327 OBD-II scanner (or built-in Demo Drive)
 * with a giant minimalist speedometer, Tesla power/RPM sweep bar, speed-reactive lane canvas,
 * live engine telemetry cards, and one-tap Bluetooth scanner pairing.
 */
@Composable
fun TeslaObdDriveScreen(
    vehicle: Vehicle,
    uiState: GarageUiState,
    viewModel: GarageViewModel,
    onRequestBluetoothScan: () -> Unit,
    onBack: () -> Unit
) {
    var useKmh by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.ObsidianBg)
    ) {
        val isWideDashboard = maxWidth >= 720.dp

        Column(modifier = Modifier.fillMaxSize()) {
            DriveTopHeader(
                vehicle = vehicle,
                useKmh = useKmh,
                onToggleUnit = { useKmh = !useKmh },
                onBack = onBack
            )

            if (isWideDashboard) {
                // True Tesla horizontal dashboard for Android tablets & in-car head units
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TeslaSpeedAndRoadPanel(
                            vehicle = vehicle,
                            useKmh = useKmh,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(ApexColors.Hairline)
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiveTelemetryCards(vehicle = vehicle)
                        ScannerConnectionPanel(
                            vehicle = vehicle,
                            uiState = uiState,
                            viewModel = viewModel,
                            onRequestBluetoothScan = onRequestBluetoothScan
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                    }
                }
            } else {
                // Portrait phone Tesla driving layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TeslaSpeedAndRoadPanel(
                        vehicle = vehicle,
                        useKmh = useKmh,
                        modifier = Modifier.height(315.dp)
                    )
                    LiveTelemetryCards(vehicle = vehicle)
                    ScannerConnectionPanel(
                        vehicle = vehicle,
                        uiState = uiState,
                        viewModel = viewModel,
                        onRequestBluetoothScan = onRequestBluetoothScan
                    )
                    Spacer(modifier = Modifier.height(26.dp))
                }
            }
        }
    }
}

@Composable
private fun DriveTopHeader(
    vehicle: Vehicle,
    useKmh: Boolean,
    onToggleUnit: () -> Unit,
    onBack: () -> Unit
) {
    val st = vehicle.state
    val isMoving = st.obdSpeedMph > 0
    val liveLabel = when {
        st.obdIsLiveStreaming -> "LIVE · ${st.obdConnectedDeviceName.ifBlank { "OBD-II" }}"
        st.obdIsDemoDrive -> "DEMO DRIVE"
        st.obdConnected -> "OBD-II READY"
        else -> "SCANNER OFF"
    }
    val liveColor = when {
        st.obdIsLiveStreaming -> ApexColors.AccentEmerald
        st.obdIsDemoDrive -> ApexColors.AccentCyan
        st.obdConnected -> ApexColors.AccentBlue
        else -> ApexColors.TextMuted
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = ApexColors.TextPrimary
            )
        }

        // Classic Tesla PRND gear strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp)
        ) {
            listOf("P", "R", "N", "D").forEach { gear ->
                val active = (gear == "D" && isMoving) || (gear == "P" && !isMoving)
                Text(
                    text = gear,
                    color = if (active) ApexColors.TextPrimary else ApexColors.TextMuted.copy(alpha = 0.55f),
                    fontSize = 15.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Live connection pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(liveColor.copy(alpha = 0.14f))
                .border(0.7.dp, liveColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(liveColor)
            )
            Text(
                text = liveLabel,
                color = liveColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // MPH / KM/H toggle pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(ApexColors.SurfaceElevated)
                .clickable(onClick = onToggleUnit)
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (useKmh) "KM/H" else "MPH",
                color = ApexColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
    }
}

@Composable
private fun TeslaSpeedAndRoadPanel(
    vehicle: Vehicle,
    useKmh: Boolean,
    modifier: Modifier = Modifier
) {
    val st = vehicle.state
    val speedDisplay = if (useKmh) (st.obdSpeedMph * 1.60934).roundToInt() else st.obdSpeedMph
    val powerRatioTarget = ((st.obdThrottlePercent * 0.65f + (st.obdRpm / 7000f * 100f) * 0.35f) / 100f)
        .coerceIn(0f, 1f)
    val animatedPower by animateFloatAsState(
        targetValue = powerRatioTarget,
        animationSpec = tween(220),
        label = "powerBar"
    )

    // Scroll phase advances smoothly proportional to real live OBD-II speed
    var roadOffset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(st.obdSpeedMph) {
        if (st.obdSpeedMph <= 0) return@LaunchedEffect
        while (true) {
            val step = (st.obdSpeedMph / 65f).coerceIn(0.08f, 2.2f) * 0.045f
            roadOffset = (roadOffset + step) % 1f
            delay(28L)
        }
    }

    val powerColor = when {
        st.obdRpm >= 5800 -> ApexColors.AccentRed
        st.obdRpm >= 4200 -> ApexColors.AccentAmber
        st.obdThrottlePercent <= 5 && st.obdSpeedMph > 5 -> ApexColors.AccentEmerald
        else -> ApexColors.PureWhite
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0E1015))
            .border(0.9.dp, ApexColors.Hairline, RoundedCornerShape(20.dp))
            .padding(top = 14.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Giant Tesla minimalist speedometer
        Text(
            text = "$speedDisplay",
            color = ApexColors.TextPrimary,
            fontSize = 76.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-2).sp
        )
        Text(
            text = if (useKmh) "KM/H" else "MPH",
            color = ApexColors.TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Iconic Tesla razor-thin horizontal power/throttle bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ApexColors.SurfaceHighlight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedPower.coerceAtLeast(0.03f))
                    .background(powerColor)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Perspective Tesla driving lane + top-down car canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val cx = size.width / 2f
            val horizonY = size.height * 0.08f
            val bottomY = size.height * 0.96f

            // Perspective road surface subtle gradient
            val roadPath = Path().apply {
                moveTo(cx - size.width * 0.14f, horizonY)
                lineTo(cx + size.width * 0.14f, horizonY)
                lineTo(cx + size.width * 0.44f, bottomY)
                lineTo(cx - size.width * 0.44f, bottomY)
                close()
            }
            drawPath(
                path = roadPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xFF171C26).copy(alpha = 0.72f)),
                    startY = horizonY,
                    endY = bottomY
                )
            )

            // Outer lane lines (glow blue when moving like Autopilot visualization)
            val laneColor = if (st.obdSpeedMph > 0) ApexColors.AccentBlue.copy(alpha = 0.75f) else ApexColors.Hairline
            drawLine(
                color = laneColor,
                start = Offset(cx - size.width * 0.13f, horizonY),
                end = Offset(cx - size.width * 0.40f, bottomY),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = laneColor,
                start = Offset(cx + size.width * 0.13f, horizonY),
                end = Offset(cx + size.width * 0.40f, bottomY),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )

            // Animated scrolling dashed center markers
            val dashCount = 5
            for (i in 0 until dashCount) {
                val t0 = ((i.toFloat() / dashCount) + roadOffset) % 1f
                val t1 = (t0 + 0.08f).coerceAtMost(1f)
                val y0 = horizonY + (bottomY - horizonY) * (t0 * t0)
                val y1 = horizonY + (bottomY - horizonY) * (t1 * t1)
                if (y1 > y0 + 2f) {
                    drawLine(
                        color = ApexColors.TextMuted.copy(alpha = (t0 * 0.7f).coerceIn(0.08f, 0.5f)),
                        start = Offset(cx, y0),
                        end = Offset(cx, y1),
                        strokeWidth = 2f + t0 * 2.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Top-down Tesla-style car render in center of lane
            val carW = size.width * 0.19f
            val carH = size.height * 0.54f
            val carLeft = cx - carW / 2f
            val carTop = size.height * 0.36f
            val paint = Color(vehicle.paintHex)

            // Headlight projection cone when moving or engine running
            if (st.obdRpm > 0 || st.obdSpeedMph > 0) {
                val cone = Path().apply {
                    moveTo(carLeft + 4f, carTop + 4f)
                    lineTo(cx - carW * 1.15f, horizonY)
                    lineTo(cx + carW * 1.15f, horizonY)
                    lineTo(carLeft + carW - 4f, carTop + 4f)
                    close()
                }
                drawPath(
                    path = cone,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xFFBAE6FD).copy(alpha = 0.16f)),
                        startY = horizonY,
                        endY = carTop + 4f
                    )
                )
            }

            // Soft ground shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = Offset(carLeft - 4f, carTop + 4f),
                size = Size(carW + 8f, carH + 4f),
                cornerRadius = CornerRadius(18f, 18f)
            )

            // Car body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(paint, paint.copy(alpha = 0.72f)),
                    startY = carTop,
                    endY = carTop + carH
                ),
                topLeft = Offset(carLeft, carTop),
                size = Size(carW, carH),
                cornerRadius = CornerRadius(16f, 16f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.32f),
                topLeft = Offset(carLeft, carTop),
                size = Size(carW, carH),
                cornerRadius = CornerRadius(16f, 16f),
                style = Stroke(width = 1.4f)
            )

            // Panoramic glass roof
            drawRoundRect(
                color = Color(0xFF0D1117),
                topLeft = Offset(carLeft + carW * 0.14f, carTop + carH * 0.22f),
                size = Size(carW * 0.72f, carH * 0.52f),
                cornerRadius = CornerRadius(10f, 10f)
            )

            // Taillight glow when stopped or off-throttle
            val brakingGlow = st.obdSpeedMph == 0 || st.obdThrottlePercent < 4
            drawRoundRect(
                color = ApexColors.AccentRed.copy(alpha = if (brakingGlow) 0.95f else 0.45f),
                topLeft = Offset(carLeft + 5f, carTop + carH - 5f),
                size = Size(carW - 10f, 3.5f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

@Composable
private fun LiveTelemetryCards(vehicle: Vehicle) {
    val st = vehicle.state
    val rpmFraction = (st.obdRpm / 7000f).coerceIn(0f, 1f)
    val rpmColor = when {
        st.obdRpm >= 5800 -> ApexColors.AccentRed
        st.obdRpm >= 4200 -> ApexColors.AccentAmber
        else -> ApexColors.AccentBlue
    }
    val coolantColor = when {
        st.obdCoolantTempF >= 225 -> ApexColors.AccentRed
        st.obdCoolantTempF >= 210 -> ApexColors.AccentAmber
        else -> ApexColors.TextPrimary
    }
    val voltColor = when {
        st.obdBatteryVoltage < 11.8 -> ApexColors.AccentRed
        st.obdBatteryVoltage in 13.3..14.8 -> ApexColors.AccentEmerald
        else -> ApexColors.TextPrimary
    }

    // RPM Hero Bar Card
    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text("ENGINE RPM", color = ApexColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
                Text(
                    text = "${"%,d".format(st.obdRpm)} rpm",
                    color = ApexColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            LinearProgressIndicator(
                progress = { rpmFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = rpmColor,
                trackColor = ApexColors.SurfaceHighlight
            )
        }
    }

    // 2x3 Minimalist Telemetry Grid
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TelemetryTile(
            label = "THROTTLE",
            value = "${st.obdThrottlePercent}%",
            sub = "Load ${st.obdEngineLoadPercent}%",
            modifier = Modifier.weight(1f)
        )
        TelemetryTile(
            label = "BOOST / VAC",
            value = String.format("%+.1f psi", st.obdBoostPsi),
            sub = if (st.obdBoostPsi >= 0) "Positive Boost" else "Manifold Vac",
            valueColor = if (st.obdBoostPsi > 1.0) ApexColors.AccentCyan else ApexColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        TelemetryTile(
            label = "COOLANT",
            value = "${st.obdCoolantTempF}°F",
            sub = "Intake ${st.obdIntakeTempF}°F",
            valueColor = coolantColor,
            modifier = Modifier.weight(1f)
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TelemetryTile(
            label = "FUEL TANK",
            value = "${st.fuelPercent}%",
            sub = "${st.fuelRangeMiles} mi est",
            valueColor = if (st.fuelPercent <= 20) ApexColors.AccentAmber else ApexColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        TelemetryTile(
            label = "12V SYSTEM",
            value = String.format("%.1f V", st.obdBatteryVoltage),
            sub = if (st.obdBatteryVoltage >= 13.3) "Charging" else "Battery",
            valueColor = voltColor,
            modifier = Modifier.weight(1f)
        )
        TelemetryTile(
            label = "ECONOMY",
            value = String.format("%.1f", st.obdInstantMpg ?: st.obdAverageMpg),
            sub = if (st.obdInstantMpg != null) "Instant MPG" else "Avg MPG",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    sub: String,
    valueColor: Color = ApexColors.TextPrimary,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ApexColors.SurfaceCard)
            .border(0.8.dp, ApexColors.Hairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, color = ApexColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
        Text(value, color = valueColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(sub, color = ApexColors.TextSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun ScannerConnectionPanel(
    vehicle: Vehicle,
    uiState: GarageUiState,
    viewModel: GarageViewModel,
    onRequestBluetoothScan: () -> Unit
) {
    val st = vehicle.state

    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (st.obdIsLiveStreaming) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        tint = if (st.obdIsLiveStreaming) ApexColors.AccentEmerald else ApexColors.AccentBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text("Bluetooth OBD-II Scanner", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = when {
                                st.obdIsLiveStreaming -> "Streaming live from ${st.obdConnectedDeviceName}"
                                st.obdIsDemoDrive -> "Simulated live drive active"
                                else -> "Plug in any ELM327 / Veepeak / OBDLink adapter"
                            },
                            color = ApexColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (st.obdIsLiveStreaming) {
                    OutlinedButton(
                        onClick = viewModel::disconnectObdStream,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = ApexColors.AccentRed)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Disconnect Scanner", color = ApexColors.AccentRed, fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = onRequestBluetoothScan,
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.AccentBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Connect OBD Scanner", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedButton(
                    onClick = viewModel::toggleObdDemoDrive,
                    modifier = Modifier.weight(0.85f)
                ) {
                    Icon(
                        imageVector = if (st.obdIsDemoDrive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (st.obdIsDemoDrive) ApexColors.AccentCyan else ApexColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (st.obdIsDemoDrive) "Stop Demo" else "Demo Drive",
                        color = if (st.obdIsDemoDrive) ApexColors.AccentCyan else ApexColors.TextPrimary,
                        fontSize = 12.sp
                    )
                }
            }

            if (uiState.isConnectingExternal) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ApexColors.AccentBlue)
                    Text("Initializing ELM327 Bluetooth stream…", color = ApexColors.TextSecondary, fontSize = 12.sp)
                }
            }

            if (uiState.pairedObdDevices.isNotEmpty() && !st.obdIsLiveStreaming) {
                HorizontalDivider(color = ApexColors.Hairline, thickness = 0.7.dp)
                Text(
                    text = "Select Paired Bluetooth Adapter",
                    color = ApexColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                uiState.pairedObdDevices.forEach { dev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ApexColors.SurfaceElevated)
                            .clickable { viewModel.connectObdDevice(dev) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(dev.name, color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                if (dev.isLikelyObdAdapter) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(ApexColors.AccentEmerald.copy(alpha = 0.16f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text("OBD-II", color = ApexColors.AccentEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(dev.address, color = ApexColors.TextMuted, fontSize = 11.sp)
                        }
                        Text("Stream", color = ApexColors.AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Check-Engine DTC compact status bar
            if (st.dtcCodes.isNotEmpty()) {
                HorizontalDivider(color = ApexColors.Hairline, thickness = 0.7.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = ApexColors.AccentAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${st.dtcCodes.size} Check-Engine Code: ${st.dtcCodes.first().code}",
                            color = ApexColors.AccentAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Clear",
                        color = ApexColors.AccentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { viewModel.clearDtcCodes() }
                    )
                }
            }
        }
    }
}
