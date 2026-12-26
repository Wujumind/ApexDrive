package com.apexdrive.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexdrive.app.domain.model.CapabilityResolver
import com.apexdrive.app.domain.model.CarCompatibilityCatalog
import com.apexdrive.app.domain.model.ConnectionType
import com.apexdrive.app.domain.model.MenuSection
import com.apexdrive.app.domain.model.PowertrainType
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.ui.components.AdaptiveEnergyStrip
import com.apexdrive.app.ui.components.TeslaCard
import com.apexdrive.app.ui.components.TeslaMenuRow
import com.apexdrive.app.ui.components.TeslaQuickActionRow
import com.apexdrive.app.ui.components.VehicleHeroCanvas
import com.apexdrive.app.ui.theme.ApexColors
import com.apexdrive.app.viewmodel.GarageUiState
import com.apexdrive.app.viewmodel.GarageViewModel

@Composable
fun VehicleHomeScreen(
    uiState: GarageUiState,
    viewModel: GarageViewModel,
    modifier: Modifier = Modifier
) {
    val vehicle = uiState.activeVehicle ?: return
    val quickActions = CapabilityResolver.resolveQuickActions(vehicle.capabilities)
    val menuSections = CapabilityResolver.resolveMenuSections(vehicle.capabilities)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideTabletOrHeadUnit = maxWidth >= 760.dp

        if (isWideTabletOrHeadUnit) {
            // Responsive 2-pane layout for Android tablets and in-car Android head units
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                        .background(ApexColors.ObsidianBg)
                        .padding(bottom = 12.dp)
                ) {
                    HomeHeaderBlock(
                        vehicle = vehicle,
                        vehicleCount = uiState.vehicles.size,
                        selectedIndex = uiState.selectedIndex,
                        onSelectIndex = viewModel::selectVehicle,
                        onOpenObdDrive = { viewModel.openSection(MenuSection.OBD_DRIVE) },
                        onAddVehicle = { viewModel.openAddVehicle(true) }
                    )
                    VehicleHeroCanvas(
                        vehicle = vehicle,
                        isHeadlightsFlashing = uiState.isHeadlightsFlashing,
                        onSwipeNext = viewModel::nextVehicle,
                        onSwipePrevious = viewModel::previousVehicle,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    if (quickActions.isNotEmpty()) {
                        TeslaQuickActionRow(
                            vehicle = vehicle,
                            actions = quickActions,
                            onActionClick = viewModel::handleQuickAction
                        )
                    } else if (vehicle.capabilities.hasObdDiagnostics) {
                        ObdQuickTelemetryStrip(vehicle = vehicle)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    AdaptiveFooterBadge(vehicle = vehicle)
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(ApexColors.Hairline)
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                ) {
                    if (uiState.updateState.availableRelease != null) {
                        item(key = "ota_banner_wide") {
                            SoftwareUpdateBanner(
                                versionTag = uiState.updateState.availableRelease.tagName,
                                onClick = { viewModel.openSection(MenuSection.SOFTWARE) }
                            )
                        }
                    }
                    items(menuSections, key = { it.name }) { section ->
                        val meta = resolveMenuMeta(vehicle, section, uiState)
                        TeslaMenuRow(
                            icon = meta.icon,
                            title = meta.titleOverride ?: section.title,
                            subtitle = meta.subtitle,
                            accentDot = meta.accentDot,
                            onClick = { viewModel.openSection(section) }
                        )
                    }
                }
            }
        } else {
            // Classic portrait Tesla app experience for Android phones
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ApexColors.ObsidianBg)
            ) {
                item(key = "header") {
                    HomeHeaderBlock(
                        vehicle = vehicle,
                        vehicleCount = uiState.vehicles.size,
                        selectedIndex = uiState.selectedIndex,
                        onSelectIndex = viewModel::selectVehicle,
                        onOpenObdDrive = { viewModel.openSection(MenuSection.OBD_DRIVE) },
                        onAddVehicle = { viewModel.openAddVehicle(true) }
                    )
                }

                item(key = "hero") {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        VehicleHeroCanvas(
                            vehicle = vehicle,
                            isHeadlightsFlashing = uiState.isHeadlightsFlashing,
                            onSwipeNext = viewModel::nextVehicle,
                            onSwipePrevious = viewModel::previousVehicle
                        )
                        if (uiState.vehicles.size > 1) {
                            IconButton(
                                onClick = viewModel::previousVehicle,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Previous vehicle",
                                    tint = ApexColors.TextMuted
                                )
                            }
                            IconButton(
                                onClick = viewModel::nextVehicle,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Next vehicle",
                                    tint = ApexColors.TextMuted
                                )
                            }
                        }
                    }
                }

                item(key = "quick_actions") {
                    if (quickActions.isNotEmpty()) {
                        TeslaQuickActionRow(
                            vehicle = vehicle,
                            actions = quickActions,
                            onActionClick = viewModel::handleQuickAction
                        )
                    } else if (vehicle.capabilities.hasObdDiagnostics) {
                        ObdQuickTelemetryStrip(vehicle = vehicle)
                    }
                    if (uiState.updateState.availableRelease != null) {
                        SoftwareUpdateBanner(
                            versionTag = uiState.updateState.availableRelease.tagName,
                            onClick = { viewModel.openSection(MenuSection.SOFTWARE) }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                items(menuSections, key = { it.name }) { section ->
                    val meta = resolveMenuMeta(vehicle, section, uiState)
                    TeslaMenuRow(
                        icon = meta.icon,
                        title = meta.titleOverride ?: section.title,
                        subtitle = meta.subtitle,
                        accentDot = meta.accentDot,
                        onClick = { viewModel.openSection(section) }
                    )
                }

                item(key = "footer") {
                    Spacer(modifier = Modifier.height(22.dp))
                    AdaptiveFooterBadge(vehicle = vehicle)
                    Spacer(modifier = Modifier.height(34.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeHeaderBlock(
    vehicle: Vehicle,
    vehicleCount: Int,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onOpenObdDrive: () -> Unit,
    onAddVehicle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = vehicle.name,
                        color = ApexColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp
                    )
                    PowertrainBadge(vehicle.powertrain)
                }
                Spacer(modifier = Modifier.height(4.dp))
                AdaptiveEnergyStrip(vehicle = vehicle)
                Text(
                    text = vehicle.state.statusSubtitle,
                    color = ApexColors.TextMuted,
                    fontSize = 13.sp
                )
            }

            // One-tap Bluetooth OBD-II Tesla Live Drive Display button
            val obdActive = vehicle.state.obdIsLiveStreaming || vehicle.state.obdIsDemoDrive
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (obdActive) ApexColors.AccentEmerald.copy(alpha = 0.18f) else ApexColors.SurfaceElevated)
                    .border(
                        0.8.dp,
                        if (obdActive) ApexColors.AccentEmerald else ApexColors.Hairline,
                        CircleShape
                    )
                    .clickable(onClick = onOpenObdDrive),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = "Bluetooth OBD-II Live Drive Display",
                    tint = if (obdActive) ApexColors.AccentEmerald else ApexColors.TextPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Add Vehicle "+" button (Tesla top-right minimalist icon style)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ApexColors.SurfaceElevated)
                    .border(0.8.dp, ApexColors.Hairline, CircleShape)
                    .clickable(onClick = onAddVehicle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Vehicle",
                    tint = ApexColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (vehicleCount > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(vehicleCount) { idx ->
                    val selected = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (selected) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) ApexColors.TextPrimary else ApexColors.Hairline)
                            .clickable { onSelectIndex(idx) }
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Swipe car to switch (${selectedIndex + 1}/$vehicleCount)",
                    color = ApexColors.TextMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun PowertrainBadge(powertrain: PowertrainType) {
    val color = when (powertrain) {
        PowertrainType.ELECTRIC -> ApexColors.AccentBlue
        PowertrainType.GASOLINE -> ApexColors.AccentAmber
        PowertrainType.PLUG_IN_HYBRID -> ApexColors.AccentEmerald
        PowertrainType.HYBRID -> ApexColors.AccentCyan
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(0.8.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = powertrain.badge,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )
    }
}

/**
 * Shown on OBD-II-only vehicles (e.g., older gas cars) where remote lock/climate buttons
 * are not supported, giving instant glanceable engine telemetry in the exact same Tesla aesthetic.
 */
@Composable
private fun ObdQuickTelemetryStrip(vehicle: Vehicle) {
    val st = vehicle.state
    TeslaCard(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MiniGauge("RPM", "${st.obdRpm}")
            MiniGauge("COOLANT", "${st.obdCoolantTempF}°F")
            MiniGauge("BATTERY", String.format("%.1fV", st.obdBatteryVoltage))
            MiniGauge("AVG MPG", String.format("%.1f", st.obdAverageMpg))
        }
    }
}

@Composable
private fun MiniGauge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = ApexColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, color = ApexColors.TextMuted, fontSize = 10.sp, letterSpacing = 0.6.sp)
    }
}

@Composable
private fun AdaptiveFooterBadge(vehicle: Vehicle) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${vehicle.year} ${vehicle.make} ${vehicle.model} · ${vehicle.trim}",
            color = ApexColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "VIN ${vehicle.vin} · ${"%,d".format(vehicle.state.odometerMiles)} mi",
            color = ApexColors.TextMuted,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${vehicle.connectionType.displayName} · Adaptive UI (${vehicle.capabilities.supportedFeatureCount} supported features)",
            color = ApexColors.TextMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SoftwareUpdateBanner(versionTag: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ApexColors.AccentBlue.copy(alpha = 0.14f))
            .border(0.9.dp, ApexColors.AccentBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.SystemUpdate,
            contentDescription = "Software Update",
            tint = ApexColors.AccentBlue,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Software Update Available",
                color = ApexColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "$versionTag ready to download & install",
                color = ApexColors.TextSecondary,
                fontSize = 12.sp
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = ApexColors.AccentBlue
        )
    }
}

private data class MenuMeta(
    val icon: ImageVector,
    val subtitle: String,
    val accentDot: Color? = null,
    val titleOverride: String? = null
)

private fun resolveMenuMeta(vehicle: Vehicle, section: MenuSection, uiState: GarageUiState): MenuMeta {
    val st = vehicle.state
    val caps = vehicle.capabilities
    return when (section) {
        MenuSection.CONTROLS -> {
            val parts = buildList {
                if (caps.hasRemoteLock) add(if (st.isLocked) "Locked" else "Unlocked")
                if (caps.hasRemoteStart && st.isEngineRunning) add("Engine Running")
                if (caps.hasFrunk && st.isFrunkOpen) add("Frunk Open")
                if (caps.hasPowerTrunk && st.isTrunkOpen) add("Trunk Open")
            }
            MenuMeta(
                icon = Icons.Rounded.DirectionsCar,
                subtitle = parts.joinToString(" · ").ifBlank { "Access & Hardware" },
                accentDot = if (caps.hasRemoteLock && !st.isLocked) ApexColors.AccentAmber else null
            )
        }
        MenuSection.CLIMATE -> MenuMeta(
            icon = Icons.Rounded.AcUnit,
            subtitle = if (st.isClimateOn) "On · Target ${st.targetTempF}°F (Interior ${st.cabinTempF}°F)"
            else "Interior ${st.cabinTempF}°F",
            accentDot = if (st.isClimateOn) ApexColors.AccentBlue else null
        )
        MenuSection.CHARGING -> MenuMeta(
            icon = Icons.Rounded.EvStation,
            subtitle = if (st.isCharging) "Charging · ${st.batteryPercent}% (${st.chargeRateKw} kW)"
            else "${st.batteryPercent}% · Limit ${st.chargeLimitPercent}%",
            accentDot = if (st.isCharging) ApexColors.AccentEmerald else null
        )
        MenuSection.FUEL -> MenuMeta(
            icon = Icons.Rounded.LocalGasStation,
            subtitle = "${st.fuelPercent}% · ${st.fuelRangeMiles} mi to empty",
            accentDot = if (st.fuelPercent <= 20) ApexColors.AccentAmber else null
        )
        MenuSection.LOCATION -> MenuMeta(
            icon = Icons.Rounded.LocationOn,
            subtitle = st.locationLabel
        )
        MenuSection.SECURITY -> MenuMeta(
            icon = Icons.Rounded.Security,
            subtitle = buildList {
                if (caps.hasSentryMode) add(if (st.isSentryActive) "Sentry Armed" else "Sentry Off")
                if (caps.hasPhoneKey && st.isPhoneKeyConnected) add("Phone Key Connected")
                if (caps.hasSpeedLimitMode && st.isSpeedLimitActive) add("Speed Limit ${st.speedLimitMph} mph")
            }.joinToString(" · ").ifBlank { "Security Settings" },
            accentDot = if (caps.hasSentryMode && st.isSentryActive) ApexColors.AccentRed else null
        )
        MenuSection.OPENPILOT -> {
            val op = st.openpilotDevice
            val modeSummary = buildList {
                if (op.isSunnypilot && op.sunnypilotSettings.enableMads) add("MADS On")
                else add(if (op.settings.openpilotEnabled) "Enabled" else "Dashcam Only")
                if (op.isSunnypilot && op.sunnypilotSettings.neuralNetworkLateralControl) add("NNLC")
                add(op.settings.personality.label)
                if (op.settings.experimentalMode) add("Experimental")
            }.joinToString(" · ")
            MenuMeta(
                icon = if (op.isSunnypilot) Icons.Rounded.WbSunny else Icons.Rounded.Memory,
                titleOverride = op.fork.displayName,
                subtitle = "${op.deviceModel} · $modeSummary",
                accentDot = if (op.isSunnypilot) ApexColors.AccentAmber
                else if (op.settings.openpilotEnabled) ApexColors.AccentEmerald
                else ApexColors.AccentAmber
            )
        }
        MenuSection.SUMMON -> MenuMeta(
            icon = Icons.Rounded.Navigation,
            subtitle = "Move vehicle forward or reverse"
        )
        MenuSection.OBD_DRIVE -> MenuMeta(
            icon = Icons.Rounded.Speed,
            subtitle = when {
                st.obdIsLiveStreaming -> "Live Bluetooth · ${st.obdSpeedMph} mph · ${st.obdRpm} RPM"
                st.obdIsDemoDrive -> "Demo Drive · ${st.obdSpeedMph} mph · ${st.obdRpm} RPM"
                else -> "Connect Bluetooth OBD-II scanner for Tesla driving HUD"
            },
            accentDot = when {
                st.obdIsLiveStreaming -> ApexColors.AccentEmerald
                st.obdIsDemoDrive -> ApexColors.AccentCyan
                else -> null
            }
        )
        MenuSection.DIAGNOSTICS -> {
            val alertCount = st.dtcCodes.size
            val sub = buildList {
                if (caps.hasObdDiagnostics) add(if (st.obdConnected) "${st.obdRpm} RPM" else "Tap to connect ELM327")
                if (caps.hasOilLifeMonitor) add("Oil ${st.oilLifePercent}%")
                if (alertCount > 0) add("$alertCount Fault Code${if (alertCount > 1) "s" else ""}")
            }.joinToString(" · ")
            MenuMeta(
                icon = Icons.Rounded.Build,
                subtitle = sub.ifBlank { "Vehicle Health" },
                accentDot = when {
                    alertCount > 0 -> ApexColors.AccentAmber
                    st.obdConnected -> ApexColors.AccentEmerald
                    else -> null
                }
            )
        }
        MenuSection.SCHEDULE -> MenuMeta(
            icon = Icons.Rounded.CalendarMonth,
            subtitle = "Departure ${st.scheduledDepartureTime}"
        )
        MenuSection.SPECS -> MenuMeta(
            icon = Icons.Rounded.Info,
            subtitle = "${caps.supportedFeatureCount} active capabilities · Customize features"
        )
        MenuSection.COMPATIBILITY -> MenuMeta(
            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
            subtitle = "${CarCompatibilityCatalog.allBrands.size} brands · ${CarCompatibilityCatalog.allCars.size} models (Brand → Model → Year)"
        )
        MenuSection.SOFTWARE -> MenuMeta(
            icon = Icons.Rounded.SystemUpdate,
            subtitle = uiState.updateState.statusText,
            accentDot = if (uiState.updateState.availableRelease != null) ApexColors.AccentBlue else null
        )
    }
}
