package com.apexdrive.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexdrive.app.domain.model.OpenpilotParamKeys
import com.apexdrive.app.domain.model.OpenpilotPersonality
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.ui.components.TeslaCard
import com.apexdrive.app.ui.components.TeslaToggleRow
import com.apexdrive.app.ui.theme.ApexColors
import com.apexdrive.app.viewmodel.GarageViewModel

/**
 * Tesla Autopilot-inspired settings screen for comma.ai openpilot hardware.
 * Only surfaced when an openpilot device is actually detected/connected.
 */
@Composable
fun OpenpilotScreen(
    vehicle: Vehicle,
    isSyncing: Boolean,
    viewModel: GarageViewModel,
    onBack: () -> Unit
) {
    val device = vehicle.state.openpilotDevice
    val settings = device.settings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.ObsidianBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = ApexColors.TextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "openpilot",
                    color = ApexColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${device.deviceModel} · ${device.connectionMode.label}",
                    color = ApexColors.TextMuted,
                    fontSize = 12.sp
                )
            }
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .size(18.dp),
                    strokeWidth = 2.dp,
                    color = ApexColors.AccentBlue
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Detected Hardware Card
            TeslaCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(ApexColors.AccentEmerald.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = null,
                                    tint = ApexColors.AccentEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = device.deviceModel,
                                    color = ApexColors.TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "openpilot v${device.openpilotVersion} · ${device.gitBranch}",
                                    color = ApexColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (device.isOnline) ApexColors.AccentEmerald else ApexColors.AccentAmber)
                            )
                            Text(
                                text = if (device.isOnline) "Online" else "Standby",
                                color = if (device.isOnline) ApexColors.AccentEmerald else ApexColors.AccentAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    HorizontalDivider(color = ApexColors.Hairline, thickness = 0.7.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Dongle: ${device.dongleId.ifBlank { "local" }}",
                            color = ApexColors.TextMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        if (device.carFingerprint.isNotBlank()) {
                            Text(
                                text = device.carFingerprint,
                                color = ApexColors.TextMuted,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Master openpilot toggle
            TeslaCard {
                Column {
                    TeslaToggleRow(
                        title = "Enable openpilot",
                        subtitle = "Lane centering & adaptive cruise control (${OpenpilotParamKeys.OPENPILOT_ENABLED})",
                        checked = settings.openpilotEnabled,
                        activeColor = ApexColors.AccentEmerald,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.OPENPILOT_ENABLED, it)
                        }
                    )
                }
            }

            // Driving Personality (LongitudinalPersonality: 0=Aggressive, 1=Standard, 2=Relaxed)
            TeslaCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Driving Personality",
                            color = ApexColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = OpenpilotParamKeys.LONGITUDINAL_PERSONALITY,
                            color = ApexColors.TextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OpenpilotPersonality.entries.forEach { p ->
                            val selected = settings.personality == p
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) ApexColors.AccentBlue.copy(alpha = 0.2f) else ApexColors.SurfaceElevated)
                                    .border(
                                        0.9.dp,
                                        if (selected) ApexColors.AccentBlue else Color.Transparent,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { viewModel.updateOpenpilotPersonality(p) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = p.label,
                                    color = if (selected) ApexColors.TextPrimary else ApexColors.TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Text(
                        text = settings.personality.followDesc,
                        color = ApexColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            // Autopilot & Longitudinal Controls
            Text(
                text = "DRIVING & EXPERIMENTAL CONTROLS",
                color = ApexColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp
            )
            TeslaCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ApexColors.AccentAmber, modifier = Modifier.size(15.dp))
                        Text("ALPHA END-TO-END", color = ApexColors.AccentAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    }
                    TeslaToggleRow(
                        title = "Experimental Mode",
                        subtitle = "End-to-end model for traffic lights, stop signs, and curves (${OpenpilotParamKeys.EXPERIMENTAL_MODE})",
                        checked = settings.experimentalMode,
                        activeColor = ApexColors.AccentAmber,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.EXPERIMENTAL_MODE, it)
                        }
                    )
                    HorizontalDivider(color = ApexColors.Hairline, thickness = 0.6.dp)
                    TeslaToggleRow(
                        title = "openpilot Longitudinal Control (Alpha)",
                        subtitle = "Let openpilot control gas & brakes instead of stock ACC (${OpenpilotParamKeys.ALPHA_LONGITUDINAL})",
                        checked = settings.alphaLongitudinalEnabled,
                        activeColor = ApexColors.AccentAmber,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.ALPHA_LONGITUDINAL, it)
                        }
                    )
                    HorizontalDivider(color = ApexColors.Hairline, thickness = 0.6.dp)
                    TeslaToggleRow(
                        title = "Disengage on Accelerator Pedal",
                        subtitle = "Pressing gas pedal immediately disengages openpilot (${OpenpilotParamKeys.DISENGAGE_ON_ACCELERATOR})",
                        checked = settings.disengageOnAccelerator,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.DISENGAGE_ON_ACCELERATOR, it)
                        }
                    )
                    HorizontalDivider(color = ApexColors.Hairline, thickness = 0.6.dp)
                    TeslaToggleRow(
                        title = "Lane Departure Warnings",
                        subtitle = "Alert when drifting over lane markings above 31 mph (${OpenpilotParamKeys.LANE_DEPARTURE_WARNING})",
                        checked = settings.laneDepartureWarning,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.LANE_DEPARTURE_WARNING, it)
                        }
                    )
                    HorizontalDivider(color = ApexColors.Hairline, thickness = 0.6.dp)
                    TeslaToggleRow(
                        title = "Quiet Drive",
                        subtitle = "Mute non-critical engage/disengage chimes (${OpenpilotParamKeys.QUIET_DRIVE})",
                        checked = settings.quietDrive,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.QUIET_DRIVE, it)
                        }
                    )
                }
            }

            // Driver Monitoring & Device Preferences
            Text(
                text = "DRIVER MONITORING & DEVICE",
                color = ApexColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp
            )
            TeslaCard {
                Column {
                    TeslaToggleRow(
                        title = "Always-On Driver Monitoring",
                        subtitle = "Keep driver attention monitoring active when disengaged (${OpenpilotParamKeys.ALWAYS_ON_DM})",
                        checked = settings.alwaysOnDriverMonitoring,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.ALWAYS_ON_DM, it)
                        }
                    )
                    HorizontalDivider(color = ApexColors.Hairline, thickness = 0.6.dp)
                    TeslaToggleRow(
                        title = "Record & Upload Driver Camera",
                        subtitle = "Save interior driver monitoring video (${OpenpilotParamKeys.RECORD_FRONT})",
                        checked = settings.recordDriverCamera,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.RECORD_FRONT, it)
                        }
                    )
                    HorizontalDivider(color = ApexColors.Hairline, thickness = 0.6.dp)
                    TeslaToggleRow(
                        title = "Use Metric System (km/h)",
                        subtitle = "Switch openpilot HUD to kilometers per hour (${OpenpilotParamKeys.IS_METRIC})",
                        checked = settings.isMetric,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.IS_METRIC, it)
                        }
                    )
                    HorizontalDivider(color = ApexColors.Hairline, thickness = 0.6.dp)
                    TeslaToggleRow(
                        title = "Enable SSH Access",
                        subtitle = "Allow SSH login via GitHub public keys (${OpenpilotParamKeys.SSH_ENABLED})",
                        checked = settings.sshEnabled,
                        onCheckedChange = {
                            viewModel.updateOpenpilotToggle(OpenpilotParamKeys.SSH_ENABLED, it)
                        }
                    )
                }
            }

            // Sync & Unpair buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::syncOpenpilotParams,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = ApexColors.TextPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Params", color = ApexColors.TextPrimary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = viewModel::disconnectOpenpilotDevice,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = ApexColors.AccentRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unpair Device", color = ApexColors.AccentRed, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}
