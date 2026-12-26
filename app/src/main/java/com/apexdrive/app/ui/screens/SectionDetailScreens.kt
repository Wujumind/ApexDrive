package com.apexdrive.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexdrive.app.domain.model.ClimateKeeperMode
import com.apexdrive.app.domain.model.MenuSection
import com.apexdrive.app.domain.model.OpenpilotFork
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.ui.components.TeslaActionTile
import com.apexdrive.app.ui.components.TeslaCard
import com.apexdrive.app.ui.components.TeslaToggleRow
import com.apexdrive.app.ui.theme.ApexColors
import com.apexdrive.app.viewmodel.GarageUiState
import com.apexdrive.app.viewmodel.GarageViewModel
import kotlin.math.roundToInt

@Composable
fun SectionDetailScreen(
    section: MenuSection,
    uiState: GarageUiState,
    viewModel: GarageViewModel,
    onRequestBluetoothScan: () -> Unit,
    onBack: () -> Unit
) {
    if (section == MenuSection.COMPATIBILITY) {
        CompatibilityScreen(
            onAddCarToGarage = viewModel::addCompatibleCar,
            onBack = onBack
        )
        return
    }

    val vehicle = uiState.activeVehicle ?: return

    if (section == MenuSection.OPENPILOT) {
        OpenpilotScreen(
            vehicle = vehicle,
            isSyncing = uiState.isConnectingExternal,
            viewModel = viewModel,
            onBack = onBack
        )
        return
    }

    if (section == MenuSection.OBD_DRIVE) {
        TeslaObdDriveScreen(
            vehicle = vehicle,
            uiState = uiState,
            viewModel = viewModel,
            onRequestBluetoothScan = onRequestBluetoothScan,
            onBack = onBack
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.ObsidianBg)
    ) {
        // Minimalist Tesla top bar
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
                    text = section.title,
                    color = ApexColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = vehicle.name,
                    color = ApexColors.TextMuted,
                    fontSize = 12.sp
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
            when (section) {
                MenuSection.CONTROLS -> ControlsDetail(vehicle, viewModel)
                MenuSection.CLIMATE -> ClimateDetail(vehicle, viewModel)
                MenuSection.CHARGING -> ChargingDetail(vehicle, viewModel)
                MenuSection.FUEL -> FuelDetail(vehicle)
                MenuSection.LOCATION -> LocationDetail(vehicle)
                MenuSection.SECURITY -> SecurityDetail(vehicle, viewModel)
                MenuSection.OPENPILOT -> Unit
                MenuSection.SUMMON -> SummonDetail(viewModel)
                MenuSection.OBD_DRIVE -> Unit
                MenuSection.DIAGNOSTICS -> DiagnosticsDetail(vehicle, uiState, viewModel, onRequestBluetoothScan)
                MenuSection.SCHEDULE -> ScheduleDetail(vehicle, viewModel)
                MenuSection.SPECS -> SpecsAndCapabilitiesDetail(vehicle, uiState, viewModel)
                MenuSection.COMPATIBILITY -> Unit
                MenuSection.SOFTWARE -> SoftwareUpdateDetail(uiState, viewModel)
            }
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ControlsDetail(vehicle: Vehicle, viewModel: GarageViewModel) {
    val caps = vehicle.capabilities
    val st = vehicle.state

    // Build dynamic 2-column grid strictly from supported hardware controls
    val tiles = buildList<@Composable (Modifier) -> Unit> {
        if (caps.hasRemoteLock) {
            add { m ->
                TeslaActionTile(
                    icon = if (st.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    label = if (st.isLocked) "Unlock Doors" else "Lock Doors",
                    statusText = if (st.isLocked) "Currently Locked" else "Currently Unlocked",
                    active = !st.isLocked,
                    activeColor = ApexColors.AccentAmber,
                    onClick = viewModel::toggleLock,
                    modifier = m
                )
            }
        }
        if (caps.hasRemoteStart) {
            add { m ->
                TeslaActionTile(
                    icon = Icons.Rounded.PowerSettingsNew,
                    label = "Remote Start",
                    statusText = if (st.isEngineRunning) "Engine Running" else "Engine Off",
                    active = st.isEngineRunning,
                    activeColor = ApexColors.AccentEmerald,
                    onClick = viewModel::toggleRemoteStart,
                    modifier = m
                )
            }
        }
        if (caps.hasFrunk) {
            add { m ->
                TeslaActionTile(
                    icon = Icons.Rounded.DirectionsCar,
                    label = "Frunk",
                    statusText = if (st.isFrunkOpen) "Open" else "Closed",
                    active = st.isFrunkOpen,
                    onClick = viewModel::toggleFrunk,
                    modifier = m
                )
            }
        }
        if (caps.hasPowerTrunk) {
            add { m ->
                TeslaActionTile(
                    icon = Icons.Rounded.DirectionsCar,
                    label = "Trunk",
                    statusText = if (st.isTrunkOpen) "Open" else "Closed",
                    active = st.isTrunkOpen,
                    onClick = viewModel::toggleTrunk,
                    modifier = m
                )
            }
        }
        if (caps.hasWindowVent) {
            add { m ->
                TeslaActionTile(
                    icon = Icons.Rounded.AcUnit,
                    label = "Vent Windows",
                    statusText = if (st.areWindowsVented) "Vented" else "Closed",
                    active = st.areWindowsVented,
                    activeColor = ApexColors.AccentCyan,
                    onClick = viewModel::toggleWindowsVent,
                    modifier = m
                )
            }
        }
        if (caps.hasSunroof) {
            add { m ->
                TeslaActionTile(
                    icon = Icons.Rounded.WbSunny,
                    label = "Sunroof",
                    statusText = if (st.isSunroofOpen) "Tilted Open" else "Closed",
                    active = st.isSunroofOpen,
                    activeColor = ApexColors.AccentAmber,
                    onClick = viewModel::toggleSunroof,
                    modifier = m
                )
            }
        }
        if (caps.hasChargePortControl) {
            add { m ->
                TeslaActionTile(
                    icon = Icons.Rounded.EvStation,
                    label = "Charge Port",
                    statusText = if (st.isChargePortOpen) "Open" else "Closed",
                    active = st.isChargePortOpen,
                    activeColor = ApexColors.AccentEmerald,
                    onClick = viewModel::toggleChargePort,
                    modifier = m
                )
            }
        }
        if (caps.hasHornAndLights) {
            add { m ->
                TeslaActionTile(
                    icon = Icons.Rounded.Campaign,
                    label = "Flash & Honk",
                    statusText = "Locate vehicle",
                    active = false,
                    onClick = viewModel::triggerHornAndFlash,
                    modifier = m
                )
            }
        }
    }

    tiles.chunked(2).forEach { rowItems ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rowItems.forEach { renderTile -> renderTile(Modifier.weight(1f)) }
            if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ClimateDetail(vehicle: Vehicle, viewModel: GarageViewModel) {
    val caps = vehicle.capabilities
    val st = vehicle.state

    TeslaCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Interior ${st.cabinTempF}°F", color = ApexColors.TextSecondary, fontSize = 13.sp)
                Text("Exterior ${st.outsideTempF}°F", color = ApexColors.TextSecondary, fontSize = 13.sp)
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                IconButton(
                    onClick = { viewModel.adjustTargetTemp(-1) },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(ApexColors.SurfaceElevated)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Cooler", tint = ApexColors.TextPrimary)
                }

                Text(
                    text = "${st.targetTempF}°",
                    color = if (st.isClimateOn) ApexColors.TextPrimary else ApexColors.TextMuted,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Light
                )

                IconButton(
                    onClick = { viewModel.adjustTargetTemp(1) },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(ApexColors.SurfaceElevated)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Warmer", tint = ApexColors.TextPrimary)
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = viewModel::toggleClimate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (st.isClimateOn) ApexColors.AccentBlue else ApexColors.SurfaceElevated,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (st.isClimateOn) "Turn Climate Off" else "Turn Climate On")
            }
        }
    }

    if (caps.hasDogAndCampMode) {
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Climate Keeper", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClimateKeeperMode.entries.forEach { mode ->
                        val selected = st.climateKeeperMode == mode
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
                                .clickable { viewModel.setClimateKeeper(mode) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) ApexColors.TextPrimary else ApexColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Text(st.climateKeeperMode.description, color = ApexColors.TextSecondary, fontSize = 12.sp)
            }
        }
    }

    if (caps.hasHeatedSeats || caps.hasHeatedSteeringWheel || caps.hasDefrost) {
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Comfort & Defrost", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (caps.hasHeatedSeats) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TeslaActionTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = "Driver Seat",
                            statusText = if (st.frontLeftSeatHeat == 0) "Off" else "Level ${st.frontLeftSeatHeat}",
                            active = st.frontLeftSeatHeat > 0,
                            activeColor = ApexColors.AccentAmber,
                            onClick = { viewModel.cycleSeatHeat(true) },
                            modifier = Modifier.weight(1f)
                        )
                        TeslaActionTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = "Passenger Seat",
                            statusText = if (st.frontRightSeatHeat == 0) "Off" else "Level ${st.frontRightSeatHeat}",
                            active = st.frontRightSeatHeat > 0,
                            activeColor = ApexColors.AccentAmber,
                            onClick = { viewModel.cycleSeatHeat(false) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (caps.hasHeatedSteeringWheel) {
                    TeslaToggleRow(
                        title = "Heated Steering Wheel",
                        checked = st.isSteeringWheelHeated,
                        activeColor = ApexColors.AccentAmber,
                        onCheckedChange = { viewModel.toggleSteeringWheelHeat() }
                    )
                }
                if (caps.hasDefrost) {
                    TeslaToggleRow(
                        title = "Defrost Car",
                        subtitle = "Melts snow & ice on windshield and mirrors",
                        checked = st.isDefrostOn,
                        activeColor = ApexColors.AccentRed,
                        onCheckedChange = { viewModel.toggleDefrost() }
                    )
                }
            }
        }
    }

    if (caps.hasCabinOverheatProtection) {
        TeslaCard {
            TeslaToggleRow(
                title = "Cabin Overheat Protection",
                subtitle = "Prevents cabin from exceeding 105°F while parked",
                checked = st.cabinOverheatProtection,
                onCheckedChange = { viewModel.toggleCabinOverheat() }
            )
        }
    }
}

@Composable
private fun ChargingDetail(vehicle: Vehicle, viewModel: GarageViewModel) {
    val caps = vehicle.capabilities
    val st = vehicle.state

    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "${st.batteryPercent}%",
                        color = ApexColors.TextPrimary,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${st.electricRangeMiles} mi electric range",
                        color = ApexColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
                if (st.isCharging) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${st.chargeRateKw} kW", color = ApexColors.AccentEmerald, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("${st.timeToFullMinutes} min remaining", color = ApexColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (st.batteryPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = if (st.isCharging) ApexColors.AccentEmerald else ApexColors.AccentBlue,
                trackColor = ApexColors.SurfaceHighlight
            )

            if (caps.hasChargeLimitControl) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Charge Limit", color = ApexColors.TextSecondary, fontSize = 13.sp)
                    Text("${st.chargeLimitPercent}%", color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Slider(
                    value = st.chargeLimitPercent.toFloat(),
                    onValueChange = { viewModel.setChargeLimit(it.roundToInt()) },
                    valueRange = 50f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = ApexColors.AccentEmerald,
                        inactiveTrackColor = ApexColors.SurfaceHighlight
                    )
                )
            }

            Button(
                onClick = viewModel::toggleCharging,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (st.isCharging) ApexColors.SurfaceElevated else ApexColors.AccentEmerald,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (st.isCharging) "Stop Charging" else "Start Charging")
            }
        }
    }

    if (caps.hasChargeLimitControl) {
        TeslaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Charge Current", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text("${st.chargeRateKw} kW at 240V", color = ApexColors.TextSecondary, fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(onClick = { viewModel.adjustChargeAmps(-4) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease amps", tint = ApexColors.TextPrimary)
                    }
                    Text("${st.chargeAmps} A", color = ApexColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = { viewModel.adjustChargeAmps(4) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase amps", tint = ApexColors.TextPrimary)
                    }
                }
            }
        }
    }

    if (caps.hasBatteryPreconditioning) {
        TeslaCard {
            TeslaToggleRow(
                title = "Battery Preconditioning",
                subtitle = "Warms pack for optimal DC fast charging speed",
                checked = st.isBatteryPreconditioning,
                activeColor = ApexColors.AccentEmerald,
                onCheckedChange = { viewModel.toggleBatteryPreconditioning() }
            )
        }
    }
}

@Composable
private fun FuelDetail(vehicle: Vehicle) {
    val st = vehicle.state
    val caps = vehicle.capabilities

    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${st.fuelPercent}%",
                        color = ApexColors.TextPrimary,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text("${st.fuelRangeMiles} miles to empty", color = ApexColors.TextSecondary, fontSize = 13.sp)
                }
                Icon(
                    imageVector = Icons.Rounded.LocalGasStation,
                    contentDescription = null,
                    tint = if (st.fuelPercent <= 20) ApexColors.AccentAmber else ApexColors.TextSecondary,
                    modifier = Modifier.size(34.dp)
                )
            }
            LinearProgressIndicator(
                progress = { (st.fuelPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = if (st.fuelPercent <= 20) ApexColors.AccentAmber else ApexColors.TextPrimary,
                trackColor = ApexColors.SurfaceHighlight
            )
            Text(
                text = "Average Economy: ${String.format("%.1f", st.obdAverageMpg)} MPG",
                color = ApexColors.TextSecondary,
                fontSize = 13.sp
            )
        }
    }

    if (caps.hasOilLifeMonitor) {
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Engine Oil Life", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text("${st.oilLifePercent}%", color = ApexColors.AccentEmerald, fontWeight = FontWeight.SemiBold)
                }
                LinearProgressIndicator(
                    progress = { (st.oilLifePercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (st.oilLifePercent < 20) ApexColors.AccentAmber else ApexColors.AccentEmerald,
                    trackColor = ApexColors.SurfaceHighlight
                )
            }
        }
    }
}

@Composable
private fun LocationDetail(vehicle: Vehicle) {
    val st = vehicle.state
    val caps = vehicle.capabilities

    // Sleek dark-mode stylized map card
    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E1218))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle dark map grid streets
                    val gridColor = Color(0xFF1C2330)
                    for (x in 0..size.width.toInt() step 56) {
                        drawLine(gridColor, Offset(x.toFloat(), 0f), Offset(x.toFloat(), size.height), 1.5f)
                    }
                    for (y in 0..size.height.toInt() step 48) {
                        drawLine(gridColor, Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), 1.5f)
                    }
                    // Diagonal highway accent
                    drawLine(
                        color = Color(0xFF283447),
                        start = Offset(0f, size.height * 0.75f),
                        end = Offset(size.width, size.height * 0.2f),
                        strokeWidth = 6f
                    )
                    // Vehicle GPS pin
                    val pin = Offset(size.width * 0.52f, size.height * 0.48f)
                    drawCircle(ApexColors.AccentBlue.copy(alpha = 0.22f), radius = 34f, center = pin)
                    drawCircle(ApexColors.AccentBlue, radius = 10f, center = pin)
                    drawCircle(Color.White, radius = 4.5f, center = pin)
                }
            }
            Text(st.locationLabel, color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(
                text = String.format("GPS Coordinates · %.4f, %.4f", st.latitude, st.longitude),
                color = ApexColors.TextMuted,
                fontSize = 12.sp
            )
        }
    }

    val stationsTitle = when {
        caps.hasBatteryCharging && caps.hasFuelTank -> "Nearby Chargers & Gas Stations"
        caps.hasBatteryCharging -> "Nearby Chargers"
        else -> "Nearby Gas Stations"
    }

    if (st.nearbyStations.isNotEmpty()) {
        Text(
            text = stationsTitle,
            color = ApexColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp
        )
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                st.nearbyStations.forEachIndexed { idx, station ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (station.isCharger) Icons.Rounded.EvStation else Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = if (station.isCharger) ApexColors.AccentEmerald else ApexColors.AccentAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(station.name, color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(station.detail, color = ApexColors.TextSecondary, fontSize = 12.sp)
                        }
                        Text("${station.distanceMiles} mi", color = ApexColors.TextSecondary, fontSize = 12.sp)
                    }
                    if (idx < st.nearbyStations.lastIndex) {
                        HorizontalDivider(color = ApexColors.Hairline, thickness = 0.7.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityDetail(vehicle: Vehicle, viewModel: GarageViewModel) {
    val caps = vehicle.capabilities
    val st = vehicle.state

    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (caps.hasPhoneKey) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Phone Key", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Bluetooth proximity unlock", color = ApexColors.TextSecondary, fontSize = 12.sp)
                    }
                    Text(
                        text = if (st.isPhoneKeyConnected) "Connected" else "Disconnected",
                        color = ApexColors.AccentEmerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                HorizontalDivider(color = ApexColors.Hairline, thickness = 0.7.dp)
            }

            if (caps.hasSentryMode) {
                TeslaToggleRow(
                    title = "Sentry Mode",
                    subtitle = "Monitors surroundings & records camera clips when parked",
                    checked = st.isSentryActive,
                    activeColor = ApexColors.AccentRed,
                    onCheckedChange = { viewModel.toggleSentryMode() }
                )
            }

            if (caps.hasValetMode) {
                TeslaToggleRow(
                    title = "Valet Mode",
                    subtitle = "Limits speed, hides personal data, locks glovebox",
                    checked = st.isValetMode,
                    onCheckedChange = { viewModel.toggleValetMode() }
                )
            }

            if (caps.hasSpeedLimitMode) {
                TeslaToggleRow(
                    title = "Speed Limit Mode",
                    subtitle = "Maximum speed: ${st.speedLimitMph} mph",
                    checked = st.isSpeedLimitActive,
                    activeColor = ApexColors.AccentAmber,
                    onCheckedChange = { viewModel.toggleSpeedLimitMode() }
                )
                if (st.isSpeedLimitActive) {
                    Slider(
                        value = st.speedLimitMph.toFloat(),
                        onValueChange = { viewModel.setSpeedLimitMph(it.roundToInt()) },
                        valueRange = 50f..110f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = ApexColors.AccentAmber
                        )
                    )
                }
            }
        }
    }

    if (caps.hasSentryMode && st.sentryEvents.isNotEmpty()) {
        Text(
            text = "Recent Sentry Events",
            color = ApexColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                st.sentryEvents.forEachIndexed { idx, ev ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = ApexColors.AccentRed, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("${ev.camera} · ${ev.timestamp}", color = ApexColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(ev.description, color = ApexColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                    if (idx < st.sentryEvents.lastIndex) HorizontalDivider(color = ApexColors.Hairline, thickness = 0.7.dp)
                }
            }
        }
    }
}

@Composable
private fun SummonDetail(viewModel: GarageViewModel) {
    TeslaCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Dumb Summon", color = ApexColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "Move your vehicle straight into or out of tight parking spaces while keeping visual line of sight.",
                color = ApexColors.TextSecondary,
                fontSize = 13.sp
            )
            Button(
                onClick = { viewModel.triggerSummonMove("forward") },
                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.SurfaceElevated, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("FORWARD")
            }
            Button(
                onClick = { viewModel.triggerSummonMove("reverse") },
                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.SurfaceElevated, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("REVERSE")
            }
        }
    }
}

@Composable
private fun DiagnosticsDetail(
    vehicle: Vehicle,
    uiState: GarageUiState,
    viewModel: GarageViewModel,
    onRequestBluetoothScan: () -> Unit
) {
    val st = vehicle.state
    val caps = vehicle.capabilities

    if (caps.hasObdDiagnostics) {
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Live OBD-II Telemetry", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (st.obdConnected) "ELM327 Link Active" else "Ready to pair Bluetooth adapter",
                            color = if (st.obdConnected) ApexColors.AccentEmerald else ApexColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(onClick = onRequestBluetoothScan) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan ELM327", color = ApexColors.TextPrimary, fontSize = 12.sp)
                    }
                }

                Button(
                    onClick = { viewModel.openSection(MenuSection.OBD_DRIVE) },
                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.AccentBlue, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Tesla-Style Live Drive Display", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DiagStat("ENGINE RPM", "${st.obdRpm}")
                    DiagStat("SPEED", "${st.obdSpeedMph} mph")
                    DiagStat("COOLANT", "${st.obdCoolantTempF}°F")
                    DiagStat("12V BATT", String.format("%.1fV", st.obdBatteryVoltage))
                }

                if (uiState.isConnectingExternal) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Reading live PIDs from ELM327 adapter…", color = ApexColors.TextSecondary, fontSize = 12.sp)
                    }
                }

                if (uiState.pairedObdDevices.isNotEmpty()) {
                    HorizontalDivider(color = ApexColors.Hairline, thickness = 0.7.dp)
                    Text("Paired Bluetooth Devices", color = ApexColors.TextSecondary, fontSize = 12.sp)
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
                            Column {
                                Text(dev.name, color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(dev.address, color = ApexColors.TextMuted, fontSize = 11.sp)
                            }
                            Text("Connect", color = ApexColors.AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // DTC Trouble Code Scanner Card
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Check-Engine Codes (DTC)", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (st.dtcCodes.isNotEmpty()) {
                        Text(
                            text = "Clear Codes",
                            color = ApexColors.AccentBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { viewModel.clearSimulatedDtcCodes() }
                        )
                    }
                }

                if (st.dtcCodes.isEmpty()) {
                    Text("No active fault codes detected. Engine & emissions systems nominal.", color = ApexColors.AccentEmerald, fontSize = 13.sp)
                } else {
                    st.dtcCodes.forEach { dtc ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = ApexColors.AccentAmber, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("${dtc.code} · ${dtc.severity}", color = ApexColors.AccentAmber, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(dtc.description, color = ApexColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (caps.hasTirePressure) {
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tire Pressure (TPMS)", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    DiagStat("FRONT LEFT", "${st.tirePsiFL} psi")
                    DiagStat("FRONT RIGHT", "${st.tirePsiFR} psi")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    DiagStat("REAR LEFT", "${st.tirePsiRL} psi")
                    DiagStat("REAR RIGHT", "${st.tirePsiRR} psi")
                }
            }
        }
    }
}

@Composable
private fun DiagStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = ApexColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = ApexColors.TextMuted, fontSize = 10.sp, letterSpacing = 0.5.sp)
    }
}

@Composable
private fun ScheduleDetail(vehicle: Vehicle, viewModel: GarageViewModel) {
    val caps = vehicle.capabilities
    val st = vehicle.state

    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Departure Time · ${st.scheduledDepartureTime}", color = ApexColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (caps.hasRemoteClimate) {
                TeslaToggleRow(
                    title = "Precondition Cabin",
                    subtitle = "Automatically heat or cool interior before departure",
                    checked = st.scheduledPrecondition,
                    onCheckedChange = { viewModel.toggleScheduledPrecondition() }
                )
            }
            if (caps.hasScheduledCharging) {
                TeslaToggleRow(
                    title = "Off-Peak Charging",
                    subtitle = "Finish charging before utility peak rates begin",
                    checked = st.scheduledOffPeakCharge,
                    activeColor = ApexColors.AccentEmerald,
                    onCheckedChange = { viewModel.toggleScheduledOffPeak() }
                )
            }
        }
    }
}

@Composable
private fun SpecsAndCapabilitiesDetail(
    vehicle: Vehicle,
    uiState: GarageUiState,
    viewModel: GarageViewModel
) {
    val caps = vehicle.capabilities
    val opDevice = vehicle.state.openpilotDevice
    var customHost by remember { mutableStateOf("") }
    var commaJwt by remember { mutableStateOf("") }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ApexColors.AccentBlue,
        unfocusedBorderColor = ApexColors.Hairline,
        focusedTextColor = ApexColors.TextPrimary,
        unfocusedTextColor = ApexColors.TextPrimary,
        focusedLabelColor = ApexColors.AccentBlue,
        unfocusedLabelColor = ApexColors.TextSecondary
    )

    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${vehicle.year} ${vehicle.make} ${vehicle.model}", color = ApexColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text("Trim: ${vehicle.trim}", color = ApexColors.TextSecondary, fontSize = 13.sp)
            Text("Powertrain: ${vehicle.powertrain.displayName}", color = ApexColors.TextSecondary, fontSize = 13.sp)
            Text("Connection: ${vehicle.connectionType.displayName}", color = ApexColors.TextSecondary, fontSize = 13.sp)
            Text("VIN: ${vehicle.vin}", color = ApexColors.TextMuted, fontSize = 12.sp)
        }
    }

    // comma.ai openpilot & sunnypilot Hardware Detection Card
    Text(
        text = "OPENPILOT / SUNNYPILOT HARDWARE DETECTION (COMMA 3X / 3)",
        color = ApexColors.TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.7.sp
    )
    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (opDevice.detected) {
                Text(
                    text = "Detected: ${opDevice.fork.displayName} on ${opDevice.deviceModel} (${opDevice.connectionMode.label})",
                    color = if (opDevice.isSunnypilot) ApexColors.AccentAmber else ApexColors.AccentEmerald,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.openSection(MenuSection.OPENPILOT) },
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.AccentBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open ${opDevice.fork.displayName} Settings", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = viewModel::disconnectOpenpilotDevice,
                        modifier = Modifier.weight(0.55f)
                    ) {
                        Text("Unpair", color = ApexColors.AccentRed, fontSize = 12.sp)
                    }
                }
            } else {
                Text(
                    text = "No openpilot or sunnypilot device detected — menus stay hidden until a comma device is found. Auto-detects stock openpilot vs. sunnypilot (MADS/NNLC).",
                    color = ApexColors.TextSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = customHost,
                    onValueChange = { customHost = it },
                    label = { Text("Optional Device IP (blank = auto-scan hotspot/LAN)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.scanForLocalOpenpilot(customHost.ifBlank { null }, silent = false) },
                    enabled = !uiState.isConnectingExternal,
                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.SurfaceElevated, contentColor = ApexColors.TextPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (uiState.isConnectingExternal) "Scanning…" else "Scan Wi-Fi / Hotspot (openpilot & sunnypilot)")
                }
                HorizontalDivider(color = ApexColors.Hairline, thickness = 0.6.dp)
                OutlinedTextField(
                    value = commaJwt,
                    onValueChange = { commaJwt = it },
                    label = { Text("comma.ai JWT (from jwt.comma.ai for Cloud Athena)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.connectOpenpilotViaCloud(commaJwt) },
                    enabled = !uiState.isConnectingExternal && commaJwt.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.AccentBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Link comma.ai Cloud (Auto-Detects Fork)", fontSize = 12.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { viewModel.simulateOpenpilotDevice(OpenpilotFork.STOCK_OPENPILOT) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Demo openpilot", color = ApexColors.TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.simulateOpenpilotDevice(OpenpilotFork.SUNNYPILOT) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Demo sunnypilot", color = ApexColors.AccentAmber, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    Text(
        text = "ADAPTIVE FEATURE MATRIX — TURN OFF ANYTHING YOUR CAR DOESN'T HAVE",
        color = ApexColors.TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.7.sp
    )

    TeslaCard {
        Column {
            TeslaToggleRow("Battery & EV Charging", checked = caps.hasBatteryCharging) {
                viewModel.updateCapabilities(caps.copy(hasBatteryCharging = it, hasChargeLimitControl = it && caps.hasChargeLimitControl))
            }
            TeslaToggleRow("Gasoline Fuel Tank", checked = caps.hasFuelTank) {
                viewModel.updateCapabilities(caps.copy(hasFuelTank = it))
            }
            TeslaToggleRow("Remote Lock / Unlock", checked = caps.hasRemoteLock) {
                viewModel.updateCapabilities(caps.copy(hasRemoteLock = it))
            }
            TeslaToggleRow("Remote Engine Start", checked = caps.hasRemoteStart) {
                viewModel.updateCapabilities(caps.copy(hasRemoteStart = it))
            }
            TeslaToggleRow("Remote Climate Control", checked = caps.hasRemoteClimate) {
                viewModel.updateCapabilities(caps.copy(hasRemoteClimate = it))
            }
            TeslaToggleRow("Dog & Camp Mode", checked = caps.hasDogAndCampMode) {
                viewModel.updateCapabilities(caps.copy(hasDogAndCampMode = it))
            }
            TeslaToggleRow("Front Trunk (Frunk)", checked = caps.hasFrunk) {
                viewModel.updateCapabilities(caps.copy(hasFrunk = it))
            }
            TeslaToggleRow("Power Trunk", checked = caps.hasPowerTrunk) {
                viewModel.updateCapabilities(caps.copy(hasPowerTrunk = it))
            }
            TeslaToggleRow("Sentry Mode & Cameras", checked = caps.hasSentryMode) {
                viewModel.updateCapabilities(caps.copy(hasSentryMode = it, hasLiveCameraFeed = it))
            }
            TeslaToggleRow("Summon", checked = caps.hasSummon) {
                viewModel.updateCapabilities(caps.copy(hasSummon = it))
            }
            TeslaToggleRow("GPS Location & Nearby Stations", checked = caps.hasGpsLocation) {
                viewModel.updateCapabilities(caps.copy(hasGpsLocation = it))
            }
            TeslaToggleRow("OBD-II Engine Diagnostics", checked = caps.hasObdDiagnostics) {
                viewModel.updateCapabilities(caps.copy(hasObdDiagnostics = it))
            }
            TeslaToggleRow("Tire Pressure (TPMS)", checked = caps.hasTirePressure) {
                viewModel.updateCapabilities(caps.copy(hasTirePressure = it))
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = viewModel::resetDemoGarage,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = ApexColors.TextSecondary)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Garage", color = ApexColors.TextSecondary, fontSize = 12.sp)
        }
        OutlinedButton(
            onClick = viewModel::removeActiveVehicle,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = ApexColors.AccentRed)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Remove Car", color = ApexColors.AccentRed, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SoftwareUpdateDetail(uiState: GarageUiState, viewModel: GarageViewModel) {
    val upd = uiState.updateState
    val release = upd.availableRelease

    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "ApexDrive v${upd.installedVersion}",
                        color = ApexColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "OTA Channel · github.com/${upd.githubRepo}",
                        color = ApexColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = if (release != null) ApexColors.AccentBlue else ApexColors.AccentEmerald,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = upd.statusText,
                color = if (release != null) ApexColors.AccentBlue else ApexColors.AccentEmerald,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            OutlinedButton(
                onClick = { viewModel.checkForAppUpdates(silent = false) },
                enabled = !upd.isChecking && !upd.isDownloading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (upd.isChecking) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Checking for Updates…", color = ApexColors.TextPrimary)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = ApexColors.TextPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Check for Software Updates", color = ApexColors.TextPrimary)
                }
            }
        }
    }

    if (release != null) {
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "UPDATE AVAILABLE · ${release.tagName}",
                    color = ApexColors.AccentBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = release.title,
                    color = ApexColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (release.apkSizeBytes > 0) {
                    val sizeMb = release.apkSizeBytes / (1024.0 * 1024.0)
                    Text(
                        text = String.format("Package Size: %.1f MB · Released %s", sizeMb, release.publishedAt),
                        color = ApexColors.TextMuted,
                        fontSize = 12.sp
                    )
                }
                HorizontalDivider(color = ApexColors.Hairline, thickness = 0.7.dp)
                Text(
                    text = "Release Notes",
                    color = ApexColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = release.releaseNotes,
                    color = ApexColors.TextPrimary,
                    fontSize = 13.sp
                )

                if (upd.isDownloading) {
                    LinearProgressIndicator(
                        progress = { upd.downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = ApexColors.AccentBlue,
                        trackColor = ApexColors.SurfaceHighlight
                    )
                }

                Button(
                    onClick = viewModel::downloadAndInstallUpdate,
                    enabled = !upd.isDownloading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApexColors.AccentBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    val btnLabel = when {
                        upd.isDownloading -> "Downloading ${(upd.downloadProgress * 100).roundToInt()}%…"
                        upd.downloadedApk != null -> "Install Update (${release.tagName})"
                        else -> "Download & Install (${release.tagName})"
                    }
                    Text(btnLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    } else {
        TeslaCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Automatic Over-the-Air Updates", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Whenever a new build is pushed to GitHub, ApexDrive checks automatically on launch so you can download and install updates in-place with one tap.",
                    color = ApexColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }
    }

    TeslaCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Android Auto Support", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "ApexDrive is registered as an Android Auto app. To launch it on your car's screen after sideloading from GitHub:\n1. Open Android Auto settings on your phone\n2. Scroll to Version and tap it 10 times to unlock Developer Mode\n3. Tap ⋮ → Developer settings → enable \"Unknown sources\"\n4. Connect to Android Auto and launch ApexDrive from your car's app launcher.",
                color = ApexColors.TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}
