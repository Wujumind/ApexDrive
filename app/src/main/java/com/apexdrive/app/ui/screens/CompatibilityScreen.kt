package com.apexdrive.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexdrive.app.domain.model.CarCompatibilityCatalog
import com.apexdrive.app.domain.model.CompatibleCar
import com.apexdrive.app.domain.model.PowertrainType
import com.apexdrive.app.ui.components.TeslaCard
import com.apexdrive.app.ui.theme.ApexColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompatibilityScreen(
    onAddCarToGarage: (CompatibleCar) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf<String?>(null) }
    var selectedPowertrain by remember { mutableStateOf<PowertrainType?>(null) }
    var expandedCarId by remember { mutableStateOf<String?>(null) }

    val filteredCars = remember(searchQuery, selectedBrand, selectedPowertrain) {
        CarCompatibilityCatalog.filter(
            query = searchQuery,
            brand = selectedBrand,
            powertrain = selectedPowertrain
        )
    }

    // Preserve strict Brand -> Model -> Year ordering while grouping cleanly under Brand headers
    val groupedByBrand = remember(filteredCars) {
        filteredCars.groupBy { it.brand }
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
                .padding(horizontal = 8.dp, vertical = 10.dp),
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
                    text = "Car Compatibility",
                    color = ApexColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${filteredCars.size} vehicles · Sorted Brand → Model → Year",
                    color = ApexColors.TextMuted,
                    fontSize = 12.sp
                )
            }
        }

        // Search box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search brand, model, year, or feature…", color = ApexColors.TextMuted, fontSize = 14.sp) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = ApexColors.TextSecondary, modifier = Modifier.size(20.dp))
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = ApexColors.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ApexColors.SurfaceCard,
                unfocusedContainerColor = ApexColors.SurfaceCard,
                focusedBorderColor = ApexColors.AccentBlue,
                unfocusedBorderColor = ApexColors.Hairline,
                focusedTextColor = ApexColors.TextPrimary,
                unfocusedTextColor = ApexColors.TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Powertrain filter row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterPill(
                    label = "All Powertrains",
                    selected = selectedPowertrain == null,
                    onClick = { selectedPowertrain = null }
                )
            }
            items(PowertrainType.entries) { pt ->
                FilterPill(
                    label = "${pt.badge} · ${pt.displayName}",
                    selected = selectedPowertrain == pt,
                    onClick = { selectedPowertrain = if (selectedPowertrain == pt) null else pt }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Brand filter row (alphabetical)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterPill(
                    label = "All Brands (${CarCompatibilityCatalog.allBrands.size})",
                    selected = selectedBrand == null,
                    onClick = { selectedBrand = null }
                )
            }
            items(CarCompatibilityCatalog.allBrands) { brand ->
                FilterPill(
                    label = brand,
                    selected = selectedBrand == brand,
                    onClick = { selectedBrand = if (selectedBrand == brand) null else brand }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "obd_universal_note") {
                TeslaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Universal 1996+ OBD-II Compatibility",
                            color = ApexColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Even if your exact car isn't listed below, any 1996+ vehicle works via an ELM327 Bluetooth adapter for Fuel %, Live RPM, Coolant Temp, 12V Battery Voltage, and Check-Engine DTC codes — with unsupported controls automatically hidden.",
                            color = ApexColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (filteredCars.isEmpty()) {
                item(key = "empty") {
                    TeslaCard {
                        Text(
                            text = "No vehicles match \"$searchQuery\". Try clearing filters or add your car manually via the + button.",
                            color = ApexColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            groupedByBrand.forEach { (brand, carsInBrand) ->
                item(key = "brand_header_$brand") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = brand.uppercase(),
                            color = ApexColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "${carsInBrand.size} model-year${if (carsInBrand.size == 1) "" else "s"}",
                            color = ApexColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                items(carsInBrand, key = { it.id }) { car ->
                    val isExpanded = expandedCarId == car.id
                    CompatibleCarCard(
                        car = car,
                        expanded = isExpanded,
                        onToggleExpand = {
                            expandedCarId = if (isExpanded) null else car.id
                        },
                        onAddToGarage = { onAddCarToGarage(car) }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) ApexColors.PureWhite else ApexColors.SurfaceElevated)
            .border(
                width = 0.8.dp,
                color = if (selected) ApexColors.PureWhite else ApexColors.Hairline,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) ApexColors.ObsidianBg else ApexColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompatibleCarCard(
    car: CompatibleCar,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddToGarage: () -> Unit
) {
    val ptColor = when (car.powertrain) {
        PowertrainType.ELECTRIC -> ApexColors.AccentBlue
        PowertrainType.GASOLINE -> ApexColors.AccentAmber
        PowertrainType.PLUG_IN_HYBRID -> ApexColors.AccentEmerald
        PowertrainType.HYBRID -> ApexColors.AccentCyan
    }
    val working = remember(car.id) { car.workingFeatures() }
    val hidden = remember(car.id) { car.autoHiddenFeatures() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ApexColors.SurfaceCard)
            .border(
                width = 0.9.dp,
                color = if (expanded) ApexColors.AccentBlue.copy(alpha = 0.45f) else ApexColors.Hairline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onToggleExpand)
            .padding(14.dp)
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
                        text = "${car.brand} ${car.model}",
                        color = ApexColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${car.year}",
                        color = ApexColors.TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(ptColor.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = car.powertrain.badge,
                            color = ptColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (car.openpilotSupported) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(ApexColors.AccentEmerald.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "openpilot / sp",
                                color = ApexColors.AccentEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${car.connectionSummary} · ${working.size} features supported",
                    color = ApexColors.TextMuted,
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = ApexColors.TextSecondary
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = ApexColors.Hairline, thickness = 0.7.dp)

                // Working features list
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ApexColors.AccentEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "WORKING FEATURES (${working.size})",
                        color = ApexColors.AccentEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    working.forEach { feature ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ApexColors.AccentEmerald.copy(alpha = 0.12f))
                                .border(0.6.dp, ApexColors.AccentEmerald.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = feature,
                                color = ApexColors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Auto-hidden features summary
                if (hidden.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = ApexColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Auto-hidden: ${hidden.joinToString(", ")}",
                            color = ApexColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onAddToGarage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApexColors.PureWhite,
                        contentColor = ApexColors.ObsidianBg
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add ${car.year} ${car.brand} ${car.model} to Garage",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
