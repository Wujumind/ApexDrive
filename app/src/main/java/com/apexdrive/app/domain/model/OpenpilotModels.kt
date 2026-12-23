package com.apexdrive.app.domain.model

enum class OpenpilotConnectionMode(val label: String) {
    NONE("Not Detected"),
    LOCAL_WIFI("Local Wi-Fi / Hotspot"),
    COMMA_ATHENA("comma.ai Cloud (Athena)"),
    SIMULATED("Demo comma 3X")
}

/**
 * Exact LongitudinalPersonality values from commaai/openpilot (0, 1, 2).
 */
enum class OpenpilotPersonality(val paramValue: Int, val label: String, val followDesc: String) {
    AGGRESSIVE(0, "Aggressive", "Shorter following gap (~1.0s)"),
    STANDARD(1, "Standard", "Balanced highway spacing (~1.45s)"),
    RELAXED(2, "Relaxed", "Extra breathing room (~1.75s)");

    companion object {
        fun fromParam(raw: String?): OpenpilotPersonality =
            when (raw?.trim()) {
                "0", "aggressive" -> AGGRESSIVE
                "2", "relaxed" -> RELAXED
                else -> STANDARD
            }
    }
}

/**
 * Mirrors real persistent keys from commaai/openpilot/common/params_keys.h
 */
object OpenpilotParamKeys {
    const val OPENPILOT_ENABLED = "OpenpilotEnabledToggle"
    const val EXPERIMENTAL_MODE = "ExperimentalMode"
    const val DISENGAGE_ON_ACCELERATOR = "DisengageOnAccelerator"
    const val LANE_DEPARTURE_WARNING = "IsLdwEnabled"
    const val ALWAYS_ON_DM = "AlwaysOnDM"
    const val RECORD_FRONT = "RecordFront"
    const val IS_METRIC = "IsMetric"
    const val LONGITUDINAL_PERSONALITY = "LongitudinalPersonality"
    const val ALPHA_LONGITUDINAL = "AlphaLongitudinalEnabled"
    const val SSH_ENABLED = "SshEnabled"
    const val QUIET_DRIVE = "QuietDrive"

    val allManagedKeys = listOf(
        OPENPILOT_ENABLED,
        EXPERIMENTAL_MODE,
        DISENGAGE_ON_ACCELERATOR,
        LANE_DEPARTURE_WARNING,
        ALWAYS_ON_DM,
        RECORD_FRONT,
        IS_METRIC,
        LONGITUDINAL_PERSONALITY,
        ALPHA_LONGITUDINAL,
        SSH_ENABLED,
        QUIET_DRIVE
    )
}

data class OpenpilotSettings(
    val openpilotEnabled: Boolean = true,
    val experimentalMode: Boolean = false,
    val disengageOnAccelerator: Boolean = true,
    val laneDepartureWarning: Boolean = true,
    val alwaysOnDriverMonitoring: Boolean = false,
    val recordDriverCamera: Boolean = false,
    val isMetric: Boolean = false,
    val personality: OpenpilotPersonality = OpenpilotPersonality.STANDARD,
    val alphaLongitudinalEnabled: Boolean = false,
    val sshEnabled: Boolean = false,
    val quietDrive: Boolean = false
) {
    fun toParamMap(): Map<String, String> = mapOf(
        OpenpilotParamKeys.OPENPILOT_ENABLED to boolToParam(openpilotEnabled),
        OpenpilotParamKeys.EXPERIMENTAL_MODE to boolToParam(experimentalMode),
        OpenpilotParamKeys.DISENGAGE_ON_ACCELERATOR to boolToParam(disengageOnAccelerator),
        OpenpilotParamKeys.LANE_DEPARTURE_WARNING to boolToParam(laneDepartureWarning),
        OpenpilotParamKeys.ALWAYS_ON_DM to boolToParam(alwaysOnDriverMonitoring),
        OpenpilotParamKeys.RECORD_FRONT to boolToParam(recordDriverCamera),
        OpenpilotParamKeys.IS_METRIC to boolToParam(isMetric),
        OpenpilotParamKeys.LONGITUDINAL_PERSONALITY to personality.paramValue.toString(),
        OpenpilotParamKeys.ALPHA_LONGITUDINAL to boolToParam(alphaLongitudinalEnabled),
        OpenpilotParamKeys.SSH_ENABLED to boolToParam(sshEnabled),
        OpenpilotParamKeys.QUIET_DRIVE to boolToParam(quietDrive)
    )

    companion object {
        private fun boolToParam(value: Boolean): String = if (value) "1" else "0"
        private fun paramToBool(raw: String?, default: Boolean): Boolean = when (raw?.trim()?.lowercase()) {
            "1", "true" -> true
            "0", "false" -> false
            else -> default
        }

        fun fromParamMap(params: Map<String, String>, base: OpenpilotSettings = OpenpilotSettings()): OpenpilotSettings {
            return base.copy(
                openpilotEnabled = paramToBool(params[OpenpilotParamKeys.OPENPILOT_ENABLED], base.openpilotEnabled),
                experimentalMode = paramToBool(params[OpenpilotParamKeys.EXPERIMENTAL_MODE], base.experimentalMode),
                disengageOnAccelerator = paramToBool(params[OpenpilotParamKeys.DISENGAGE_ON_ACCELERATOR], base.disengageOnAccelerator),
                laneDepartureWarning = paramToBool(params[OpenpilotParamKeys.LANE_DEPARTURE_WARNING], base.laneDepartureWarning),
                alwaysOnDriverMonitoring = paramToBool(params[OpenpilotParamKeys.ALWAYS_ON_DM], base.alwaysOnDriverMonitoring),
                recordDriverCamera = paramToBool(params[OpenpilotParamKeys.RECORD_FRONT], base.recordDriverCamera),
                isMetric = paramToBool(params[OpenpilotParamKeys.IS_METRIC], base.isMetric),
                personality = if (OpenpilotParamKeys.LONGITUDINAL_PERSONALITY in params) {
                    OpenpilotPersonality.fromParam(params[OpenpilotParamKeys.LONGITUDINAL_PERSONALITY])
                } else base.personality,
                alphaLongitudinalEnabled = paramToBool(params[OpenpilotParamKeys.ALPHA_LONGITUDINAL], base.alphaLongitudinalEnabled),
                sshEnabled = paramToBool(params[OpenpilotParamKeys.SSH_ENABLED], base.sshEnabled),
                quietDrive = paramToBool(params[OpenpilotParamKeys.QUIET_DRIVE], base.quietDrive)
            )
        }
    }
}

data class OpenpilotDeviceInfo(
    val detected: Boolean = false,
    val connectionMode: OpenpilotConnectionMode = OpenpilotConnectionMode.NONE,
    val dongleId: String = "",
    val deviceModel: String = "comma 3X",
    val alias: String = "",
    val openpilotVersion: String = "0.9.8",
    val gitBranch: String = "release3",
    val hostAddress: String = "",
    val commaJwtToken: String = "",
    val isOnline: Boolean = false,
    val carFingerprint: String = "",
    val settings: OpenpilotSettings = OpenpilotSettings()
)
