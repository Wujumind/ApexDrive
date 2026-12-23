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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexdrive.app.domain.model.BodyStyle
import com.apexdrive.app.domain.model.CarCompatibilityCatalog
import com.apexdrive.app.domain.model.ConnectionType
import com.apexdrive.app.domain.model.MenuSection
import com.apexdrive.app.domain.model.PowertrainType
import com.apexdrive.app.domain.model.VehicleCapabilities
import com.apexdrive.app.ui.components.TeslaCard
import com.apexdrive.app.ui.components.TeslaToggleRow
import com.apexdrive.app.ui.theme.ApexColors
import com.apexdrive.app.viewmodel.GarageViewModel

private val PaintSwatches = listOf(
    0xFFD4D8E0L to "Quicksilver",
    0xFFF8FAFC to "Pearl White",
    0xFF334155 to "Stealth Grey",
    0xFFDC2626 to "Ultra Red",
    0xFF2563EB to "Deep Blue",
    0xFF10B981 to "Forest Green"
)

@Composable
fun AddVehicleScreen(
    isConnectingExternal: Boolean,
    viewModel: GarageViewModel,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2024") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var bodyStyle by remember { mutableStateOf(BodyStyle.SEDAN) }
    var paintHex by remember { mutableLongStateOf(PaintSwatches.first().first) }
    var powertrain by remember { mutableStateOf(PowertrainType.GASOLINE) }
    var connection by remember { mutableStateOf(ConnectionType.SIMULATOR) }
    var capabilities by remember { mutableStateOf(VehicleCapabilities.forPowertrain(PowertrainType.GASOLINE, ConnectionType.SIMULATOR)) }
    var smartcarToken by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ApexColors.AccentBlue,
        unfocusedBorderColor = ApexColors.Hairline,
        focusedTextColor = ApexColors.TextPrimary,
        unfocusedTextColor = ApexColors.TextPrimary,
        focusedLabelColor = ApexColors.AccentBlue,
        unfocusedLabelColor = ApexColors.TextSecondary
    )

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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ApexColors.TextPrimary)
            }
            Text("Add Your Vehicle", color = ApexColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Quick-pick from sorted Compatibility Catalog
            TeslaCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pick from Car Compatibility List",
                        color = ApexColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Browse ${CarCompatibilityCatalog.allBrands.size} brands and ${CarCompatibilityCatalog.allCars.size} model-years sorted by Brand → Model → Year to auto-configure exact supported features.",
                        color = ApexColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = {
                            viewModel.openAddVehicle(false)
                            viewModel.openSection(MenuSection.COMPATIBILITY)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ApexColors.SurfaceElevated,
                            contentColor = ApexColors.TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Browse Compatibility List", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Connection Method
            TeslaCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Connection Type", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    ConnectionType.entries.forEach { type ->
                        val selected = connection == type
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) ApexColors.AccentBlue.copy(alpha = 0.16f) else ApexColors.SurfaceElevated)
                                .border(0.9.dp, if (selected) ApexColors.AccentBlue else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable {
                                    connection = type
                                    capabilities = VehicleCapabilities.forPowertrain(powertrain, type)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(type.displayName, color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(type.subtitle, color = ApexColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    if (connection == ConnectionType.SMARTCAR_API) {
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = smartcarToken,
                            onValueChange = { smartcarToken = it },
                            label = { Text("Smartcar OAuth Access Token") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { viewModel.importSmartcarVehicle(smartcarToken) },
                            enabled = !isConnectingExternal,
                            colors = ButtonDefaults.buttonColors(containerColor = ApexColors.AccentBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isConnectingExternal) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Auto-Detect Car & Features via Smartcar")
                        }
                    }
                }
            }

            // Powertrain selector
            TeslaCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Powertrain", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Unsupported menus (like EV Charging on a Gas car) are automatically hidden.",
                        color = ApexColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PowertrainType.entries.forEach { pt ->
                            val selected = powertrain == pt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) ApexColors.PureWhite else ApexColors.SurfaceElevated)
                                    .clickable {
                                        powertrain = pt
                                        capabilities = VehicleCapabilities.forPowertrain(pt, connection)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pt.badge,
                                    color = if (selected) ApexColors.ObsidianBg else ApexColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Vehicle details
            TeslaCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Vehicle Details", color = ApexColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nickname (e.g. My Civic)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it.filter(Char::isDigit).take(4) },
                            label = { Text("Year") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(0.32f)
                        )
                        OutlinedTextField(
                            value = make,
                            onValueChange = { make = it },
                            label = { Text("Make") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(0.34f)
                        )
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = { Text("Model") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(0.34f)
                        )
                    }

                    Text("Body Style", color = ApexColors.TextSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        BodyStyle.entries.forEach { style ->
                            val selected = bodyStyle == style
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) ApexColors.AccentBlue.copy(alpha = 0.2f) else ApexColors.SurfaceElevated)
                                    .border(0.8.dp, if (selected) ApexColors.AccentBlue else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable { bodyStyle = style }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = style.displayName,
                                    color = if (selected) ApexColors.TextPrimary else ApexColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Text("Exterior Color", color = ApexColors.TextSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PaintSwatches.forEach { (hex, _) ->
                            val selected = paintHex == hex
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) ApexColors.AccentBlue else ApexColors.Hairline,
                                        shape = CircleShape
                                    )
                                    .clickable { paintHex = hex }
                            )
                        }
                    }
                }
            }

            // Quick capability overrides
            TeslaCard {
                Column {
                    Text(
                        "Supported Features (${capabilities.supportedFeatureCount} active)",
                        color = ApexColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TeslaToggleRow("Remote Lock / Unlock", checked = capabilities.hasRemoteLock) {
                        capabilities = capabilities.copy(hasRemoteLock = it)
                    }
                    TeslaToggleRow("Remote Engine Start", checked = capabilities.hasRemoteStart) {
                        capabilities = capabilities.copy(hasRemoteStart = it)
                    }
                    TeslaToggleRow("Remote Climate Control", checked = capabilities.hasRemoteClimate) {
                        capabilities = capabilities.copy(hasRemoteClimate = it)
                    }
                    TeslaToggleRow("Frunk", checked = capabilities.hasFrunk) {
                        capabilities = capabilities.copy(hasFrunk = it)
                    }
                    TeslaToggleRow("Sentry Mode", checked = capabilities.hasSentryMode) {
                        capabilities = capabilities.copy(hasSentryMode = it, hasLiveCameraFeed = it)
                    }
                    TeslaToggleRow("OBD-II Diagnostics", checked = capabilities.hasObdDiagnostics) {
                        capabilities = capabilities.copy(hasObdDiagnostics = it)
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.addCustomVehicle(
                        name = name,
                        year = year.toIntOrNull() ?: 2024,
                        make = make,
                        model = model,
                        bodyStyle = bodyStyle,
                        paintHex = paintHex,
                        powertrain = powertrain,
                        connectionType = connection,
                        capabilities = capabilities
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.PureWhite, contentColor = ApexColors.ObsidianBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Add to Garage", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
