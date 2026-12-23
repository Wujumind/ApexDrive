package com.apexdrive.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexdrive.app.domain.model.QuickAction
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.ui.theme.ApexColors

/**
 * Adaptive Tesla-style energy readout right under the vehicle name:
 * - EV: Sleek battery cell bar + tap to toggle % / miles
 * - Gas: Sleek fuel gauge bar + tap to toggle % / miles
 * - PHEV: Dual battery + gas bar seamlessly combined
 */
@Composable
fun AdaptiveEnergyStrip(vehicle: Vehicle, modifier: Modifier = Modifier) {
    var showMiles by remember(vehicle.id) { mutableStateOf(true) }
    val caps = vehicle.capabilities
    val state = vehicle.state

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { showMiles = !showMiles }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (caps.hasBatteryCharging) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TeslaBatteryPill(
                    percent = state.batteryPercent,
                    isCharging = state.isCharging
                )
                Text(
                    text = if (showMiles) "${state.electricRangeMiles} mi" else "${state.batteryPercent}%",
                    color = ApexColors.TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                if (state.isCharging) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Charging",
                        tint = ApexColors.AccentEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (caps.hasFuelTank) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.LocalGasStation,
                    contentDescription = "Fuel",
                    tint = if (state.fuelPercent <= 20) ApexColors.AccentAmber else ApexColors.TextSecondary,
                    modifier = Modifier.size(17.dp)
                )
                TeslaFuelBar(percent = state.fuelPercent)
                Text(
                    text = if (showMiles) "${state.fuelRangeMiles} mi" else "${state.fuelPercent}%",
                    color = ApexColors.TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun TeslaBatteryPill(percent: Int, isCharging: Boolean) {
    val fill = when {
        isCharging -> ApexColors.AccentEmerald
        percent <= 20 -> ApexColors.AccentAmber
        else -> ApexColors.TextPrimary.copy(alpha = 0.85f)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(15.dp)
                .clip(RoundedCornerShape(3.5.dp))
                .border(1.2.dp, ApexColors.TextMuted, RoundedCornerShape(3.5.dp))
                .padding(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((percent / 100f).coerceIn(0.05f, 1f))
                    .clip(RoundedCornerShape(2.dp))
                    .background(fill)
            )
        }
        Spacer(modifier = Modifier.width(1.5.dp))
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(6.dp)
                .background(ApexColors.TextMuted, RoundedCornerShape(1.dp))
        )
    }
}

@Composable
private fun TeslaFuelBar(percent: Int) {
    val fill = if (percent <= 20) ApexColors.AccentAmber else ApexColors.TextPrimary.copy(alpha = 0.85f)
    Box(
        modifier = Modifier
            .width(34.dp)
            .height(9.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ApexColors.SurfaceHighlight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth((percent / 100f).coerceIn(0.06f, 1f))
                .clip(RoundedCornerShape(4.dp))
                .background(fill)
        )
    }
}

/**
 * Tesla-style 4-button monochrome quick action row.
 * Only actions resolved by CapabilityResolver are shown.
 */
@Composable
fun TeslaQuickActionRow(
    vehicle: Vehicle,
    actions: List<QuickAction>,
    onActionClick: (QuickAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (actions.isEmpty()) return

    val state = vehicle.state
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.forEach { action ->
            val (icon, label, active, activeColor) = when (action) {
                QuickAction.LOCK -> Quad(
                    if (state.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    if (state.isLocked) "Locked" else "Unlocked",
                    !state.isLocked,
                    ApexColors.AccentAmber
                )
                QuickAction.CLIMATE -> Quad(
                    Icons.Rounded.AcUnit,
                    if (state.isClimateOn) "${state.targetTempF}°" else "Climate",
                    state.isClimateOn,
                    if (state.targetTempF > state.cabinTempF) ApexColors.AccentAmber else ApexColors.AccentBlue
                )
                QuickAction.REMOTE_START -> Quad(
                    Icons.Rounded.PowerSettingsNew,
                    if (state.isEngineRunning) "Running" else "Start",
                    state.isEngineRunning,
                    ApexColors.AccentEmerald
                )
                QuickAction.CHARGE_PORT -> Quad(
                    Icons.Rounded.EvStation,
                    if (state.isChargePortOpen) "Port Open" else "Charge",
                    state.isCharging || state.isChargePortOpen,
                    ApexColors.AccentEmerald
                )
                QuickAction.FRUNK -> Quad(
                    Icons.Rounded.DirectionsCar,
                    if (state.isFrunkOpen) "Open" else "Frunk",
                    state.isFrunkOpen,
                    ApexColors.AccentBlue
                )
                QuickAction.TRUNK -> Quad(
                    Icons.Rounded.DirectionsCar,
                    if (state.isTrunkOpen) "Open" else "Trunk",
                    state.isTrunkOpen,
                    ApexColors.AccentBlue
                )
                QuickAction.HONK_FLASH -> Quad(
                    Icons.Rounded.Campaign,
                    "Honk",
                    false,
                    ApexColors.TextPrimary
                )
                QuickAction.SENTRY -> Quad(
                    Icons.Rounded.Visibility,
                    "Sentry",
                    state.isSentryActive,
                    ApexColors.AccentRed
                )
                QuickAction.OBD_SCAN -> Quad(
                    Icons.Rounded.Build,
                    "OBD-II",
                    state.obdConnected,
                    ApexColors.AccentEmerald
                )
            }

            val iconTint by animateColorAsState(
                targetValue = if (active) activeColor else ApexColors.TextSecondary,
                label = "qaTint"
            )
            val bgColor by animateColorAsState(
                targetValue = if (active) activeColor.copy(alpha = 0.14f) else Color.Transparent,
                label = "qaBg"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onActionClick(action) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(bgColor)
                        .border(
                            width = 1.dp,
                            color = if (active) activeColor.copy(alpha = 0.45f) else ApexColors.Hairline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    color = if (active) ApexColors.TextPrimary else ApexColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Clean Tesla-style navigation menu row with icon, title, live status subtitle, and chevron.
 */
@Composable
fun TeslaMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentDot: Color? = null,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = ApexColors.TextSecondary,
                modifier = Modifier.size(23.dp)
            )
            Spacer(modifier = Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = ApexColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (accentDot != null) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(accentDot)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = subtitle,
                            color = ApexColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ApexColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 63.dp, end = 22.dp),
            thickness = 0.7.dp,
            color = ApexColors.Hairline
        )
    }
}

@Composable
fun TeslaCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ApexColors.SurfaceCard)
            .border(0.8.dp, ApexColors.Hairline, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
fun TeslaToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    activeColor: Color = ApexColors.AccentBlue,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = ApexColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = ApexColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = activeColor,
                uncheckedThumbColor = ApexColors.TextSecondary,
                uncheckedTrackColor = ApexColors.SurfaceHighlight,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun TeslaActionTile(
    icon: ImageVector,
    label: String,
    statusText: String,
    active: Boolean,
    activeColor: Color = ApexColors.AccentBlue,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (active) activeColor.copy(alpha = 0.14f) else ApexColors.SurfaceCard
    val borderColor = if (active) activeColor.copy(alpha = 0.5f) else ApexColors.Hairline

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(0.9.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeColor else ApexColors.TextPrimary,
            modifier = Modifier.size(24.dp)
        )
        Column {
            Text(
                text = label,
                color = ApexColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = statusText,
                color = if (active) activeColor else ApexColors.TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}
