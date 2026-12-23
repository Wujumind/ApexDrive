package com.apexdrive.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apexdrive.app.ui.screens.AddVehicleScreen
import com.apexdrive.app.ui.screens.SectionDetailScreen
import com.apexdrive.app.ui.screens.VehicleHomeScreen
import com.apexdrive.app.ui.theme.ApexColors
import com.apexdrive.app.ui.theme.ApexDriveTheme
import com.apexdrive.app.viewmodel.GarageViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ApexDriveTheme {
                ApexDriveRoot()
            }
        }
    }
}

@Composable
private fun ApexDriveRoot(viewModel: GarageViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.scanPairedObdDevices()
    }

    val requestBluetoothScan: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            )
        } else {
            viewModel.scanPairedObdDevices()
        }
    }

    BackHandler(enabled = uiState.showAddVehicle || uiState.activeSection != null) {
        if (uiState.showAddVehicle) viewModel.openAddVehicle(false)
        else viewModel.openSection(null)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when {
            uiState.showAddVehicle -> AddVehicleScreen(
                isConnectingExternal = uiState.isConnectingExternal,
                viewModel = viewModel,
                onBack = { viewModel.openAddVehicle(false) }
            )
            uiState.activeSection != null -> SectionDetailScreen(
                section = uiState.activeSection!!,
                uiState = uiState,
                viewModel = viewModel,
                onRequestBluetoothScan = requestBluetoothScan,
                onBack = { viewModel.openSection(null) }
            )
            else -> VehicleHomeScreen(
                uiState = uiState,
                viewModel = viewModel
            )
        }

        // Sleek Tesla-style floating status toast banner
        AnimatedVisibility(
            visible = uiState.bannerMessage != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 24.dp, end = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ApexColors.SurfaceElevated.copy(alpha = 0.96f))
                    .border(0.9.dp, ApexColors.Hairline, RoundedCornerShape(50))
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = uiState.bannerMessage.orEmpty(),
                    color = ApexColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
