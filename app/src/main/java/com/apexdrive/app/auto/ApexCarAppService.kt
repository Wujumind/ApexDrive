package com.apexdrive.app.auto

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

/**
 * Official Android Auto CarAppService entry point.
 * Registers ApexDrive on the Android Auto launcher so drivers can launch it
 * directly on their car's infotainment screen.
 */
class ApexCarAppService : CarAppService() {

    override fun createHostValidator(): HostValidator {
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }

    override fun onCreateSession(): Session {
        return ApexCarSession()
    }
}

class ApexCarSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        return AutoHomeScreen(carContext)
    }
}
