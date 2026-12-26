package com.apexdrive.app.domain.model

enum class OpenpilotConnectionMode(val label: String) {
    NONE("Not Detected"),
    LOCAL_WIFI("Local Wi-Fi / Hotspot"),
    COMMA_ATHENA("comma.ai Cloud (Athena)"),
    SIMULATED("Demo comma 3X")
}

enum class OpenpilotFork(val displayName: String, val badge: String) {
    STOCK_OPENPILOT("openpilot", "openpilot"),
    SUNNYPILOT("sunnypilot", "sunnypilot")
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

enum class SunnypilotSlcPolicy(val paramValue: Int, val label: String, val desc: String) {
    CAR_ONLY(0, "Car Only", "Uses vehicle dash sign recognition only"),
    MAP_ONLY(1, "Map Only", "Uses offline OpenStreetMap (OSM) limits"),
    COMBINED(2, "Combined", "Blends dash sign recognition + OSM map data");

    companion object {
        fun fromParam(raw: String?): SunnypilotSlcPolicy =
            when (raw?.trim()) {
                "0" -> CAR_ONLY
                "1" -> MAP_ONLY
                else -> COMBINED
            }
    }
}

enum class SunnypilotLaneMode(val paramValue: Int, val label: String) {
    END_TO_END(0, "Auto / E2E"),
    LANELESS(1, "Laneless"),
    LANEFUL(2, "Laneful");

    companion object {
        fun fromParam(raw: String?): SunnypilotLaneMode =
            when (raw?.trim()) {
                "1" -> LANELESS
                "2" -> LANEFUL
                else -> END_TO_END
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

/**
 * Mirrors real persistent keys from sunnyhaibin/sunnypilot params registry.
 */
object SunnypilotParamKeys {
    const val ENABLE_MADS = "EnableMads"
    const val MADS_MAIN_ENABLED = "MadsMainEnabled"
    const val MADS_LANE_CHANGE_ASSIST = "EnableMadsLaneChangeAssist"
    const val NEURAL_NETWORK_LATERAL = "NeuralNetworkLateralControl"
    const val DYNAMIC_EXPERIMENTAL = "DynamicExperimentalControl"
    const val SPEED_LIMIT_CONTROL = "SpeedLimitControl"
    const val SPEED_LIMIT_POLICY = "SpeedLimitControlPolicy"
    const val SPEED_LIMIT_OFFSET = "SpeedLimitValueOffset"
    const val VISION_TURN_CONTROL = "VisionTurnControl"
    const val MAP_TURN_CONTROL = "TurnSpeedControl"
    const val DYNAMIC_LANE_PROFILE = "DynamicLaneProfile"
    const val CUSTOM_DRIVING_MODEL = "CustomDrivingModel"
    const val HANDS_ON_WHEEL_MONITOR = "HandsOnWheelMonitoring"

    val availableDrivingModels = listOf(
        "Stock Default",
        "North Dakota V2",
        "Blue Diamond V2",
        "Farmville",
        "Notre Dame"
    )

    val allManagedKeys = listOf(
        ENABLE_MADS,
        MADS_MAIN_ENABLED,
        MADS_LANE_CHANGE_ASSIST,
        NEURAL_NETWORK_LATERAL,
        DYNAMIC_EXPERIMENTAL,
        SPEED_LIMIT_CONTROL,
        SPEED_LIMIT_POLICY,
        SPEED_LIMIT_OFFSET,
        VISION_TURN_CONTROL,
        MAP_TURN_CONTROL,
        DYNAMIC_LANE_PROFILE,
        CUSTOM_DRIVING_MODEL,
        HANDS_ON_WHEEL_MONITOR
    )
}

data class SunnypilotSettings(
    val enableMads: Boolean = true,
    val madsMainEnabled: Boolean = true,
    val madsLaneChangeAssist: Boolean = true,
    val neuralNetworkLateralControl: Boolean = true,
    val dynamicExperimentalControl: Boolean = true,
    val speedLimitControl: Boolean = false,
    val speedLimitPolicy: SunnypilotSlcPolicy = SunnypilotSlcPolicy.COMBINED,
    val speedLimitOffsetMph: Int = 5,
    val visionTurnControl: Boolean = true,
    val mapTurnControl: Boolean = true,
    val laneMode: SunnypilotLaneMode = SunnypilotLaneMode.END_TO_END,
    val customDrivingModel: String = "North Dakota V2",
    val handsOnWheelMonitoring: Boolean = false
) {
    companion object {
        private fun paramToBool(raw: String?, default: Boolean): Boolean = when (raw?.trim()?.lowercase()) {
            "1", "true" -> true
            "0", "false" -> false
            else -> default
        }

        fun fromParamMap(params: Map<String, String>, base: SunnypilotSettings = SunnypilotSettings()): SunnypilotSettings {
            return base.copy(
                enableMads = paramToBool(params[SunnypilotParamKeys.ENABLE_MADS], base.enableMads),
                madsMainEnabled = paramToBool(params[SunnypilotParamKeys.MADS_MAIN_ENABLED], base.madsMainEnabled),
                madsLaneChangeAssist = paramToBool(params[SunnypilotParamKeys.MADS_LANE_CHANGE_ASSIST], base.madsLaneChangeAssist),
                neuralNetworkLateralControl = paramToBool(params[SunnypilotParamKeys.NEURAL_NETWORK_LATERAL], base.neuralNetworkLateralControl),
                dynamicExperimentalControl = paramToBool(params[SunnypilotParamKeys.DYNAMIC_EXPERIMENTAL], base.dynamicExperimentalControl),
                speedLimitControl = paramToBool(params[SunnypilotParamKeys.SPEED_LIMIT_CONTROL], base.speedLimitControl),
                speedLimitPolicy = if (SunnypilotParamKeys.SPEED_LIMIT_POLICY in params) {
                    SunnypilotSlcPolicy.fromParam(params[SunnypilotParamKeys.SPEED_LIMIT_POLICY])
                } else base.speedLimitPolicy,
                speedLimitOffsetMph = params[SunnypilotParamKeys.SPEED_LIMIT_OFFSET]?.toIntOrNull()?.coerceIn(-5, 15)
                    ?: base.speedLimitOffsetMph,
                visionTurnControl = paramToBool(params[SunnypilotParamKeys.VISION_TURN_CONTROL], base.visionTurnControl),
                mapTurnControl = paramToBool(params[SunnypilotParamKeys.MAP_TURN_CONTROL], base.mapTurnControl),
                laneMode = if (SunnypilotParamKeys.DYNAMIC_LANE_PROFILE in params) {
                    SunnypilotLaneMode.fromParam(params[SunnypilotParamKeys.DYNAMIC_LANE_PROFILE])
                } else base.laneMode,
                customDrivingModel = params[SunnypilotParamKeys.CUSTOM_DRIVING_MODEL]?.takeIf { it.isNotBlank() }
                    ?: base.customDrivingModel,
                handsOnWheelMonitoring = paramToBool(params[SunnypilotParamKeys.HANDS_ON_WHEEL_MONITOR], base.handsOnWheelMonitoring)
            )
        }
    }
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
    val fork: OpenpilotFork = OpenpilotFork.STOCK_OPENPILOT,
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
    val settings: OpenpilotSettings = OpenpilotSettings(),
    val sunnypilotSettings: SunnypilotSettings = SunnypilotSettings()
) {
    val isSunnypilot: Boolean
        get() = fork == OpenpilotFork.SUNNYPILOT
}
