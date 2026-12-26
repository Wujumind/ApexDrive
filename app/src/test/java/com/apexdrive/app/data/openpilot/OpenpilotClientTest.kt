package com.apexdrive.app.data.openpilot

import com.apexdrive.app.domain.model.OpenpilotFork
import com.apexdrive.app.domain.model.OpenpilotParamKeys
import com.apexdrive.app.domain.model.OpenpilotPersonality
import com.apexdrive.app.domain.model.OpenpilotSettings
import com.apexdrive.app.domain.model.SunnypilotLaneMode
import com.apexdrive.app.domain.model.SunnypilotParamKeys
import com.apexdrive.app.domain.model.SunnypilotSettings
import com.apexdrive.app.domain.model.SunnypilotSlcPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenpilotClientTest {

    @Test
    fun `parses real openpilot params map into typed settings`() {
        val raw = mapOf(
            OpenpilotParamKeys.OPENPILOT_ENABLED to "1",
            OpenpilotParamKeys.EXPERIMENTAL_MODE to "1",
            OpenpilotParamKeys.DISENGAGE_ON_ACCELERATOR to "0",
            OpenpilotParamKeys.IS_METRIC to "1",
            OpenpilotParamKeys.LONGITUDINAL_PERSONALITY to "0",
            OpenpilotParamKeys.ALWAYS_ON_DM to "1",
            OpenpilotParamKeys.SSH_ENABLED to "1"
        )

        val settings = OpenpilotSettings.fromParamMap(raw)
        assertTrue(settings.openpilotEnabled)
        assertTrue(settings.experimentalMode)
        assertFalse(settings.disengageOnAccelerator)
        assertTrue(settings.isMetric)
        assertEquals(OpenpilotPersonality.AGGRESSIVE, settings.personality)
        assertTrue(settings.alwaysOnDriverMonitoring)
        assertTrue(settings.sshEnabled)
    }

    @Test
    fun `serializes and parses Athena JSON-RPC payloads accurately`() {
        val setPayload = OpenpilotClient.buildAthenaSetParamsPayload(
            OpenpilotParamKeys.EXPERIMENTAL_MODE,
            "1"
        )
        assertTrue(setPayload.contains("\"method\":\"setParams\""))
        assertTrue(setPayload.contains("\"ExperimentalMode\":\"1\""))

        val parsed = OpenpilotClient.parseAthenaParamsResponse(
            """{"jsonrpc":"2.0","id":1,"result":{"OpenpilotEnabledToggle":"1","LongitudinalPersonality":"2"}}"""
        )
        assertEquals("1", parsed["OpenpilotEnabledToggle"])
        assertEquals("2", parsed["LongitudinalPersonality"])
    }

    @Test
    fun `maps comma hardware codenames to readable models`() {
        assertEquals("comma 3X", OpenpilotClient.mapDeviceTypeToModel("tizi"))
        assertEquals("comma 3", OpenpilotClient.mapDeviceTypeToModel("tici"))
        assertEquals("comma two", OpenpilotClient.mapDeviceTypeToModel("two"))
    }

    @Test
    fun `automatically detects sunnypilot vs stock openpilot fork and parses sunnypilot params`() {
        assertEquals(
            OpenpilotFork.SUNNYPILOT,
            OpenpilotClient.detectFork(gitRemote = "https://github.com/sunnyhaibin/sunnypilot.git", gitBranch = "release-c3")
        )
        assertEquals(
            OpenpilotFork.SUNNYPILOT,
            OpenpilotClient.detectFork(params = mapOf(SunnypilotParamKeys.ENABLE_MADS to "1"))
        )
        assertEquals(
            OpenpilotFork.STOCK_OPENPILOT,
            OpenpilotClient.detectFork(gitRemote = "https://github.com/commaai/openpilot.git", gitBranch = "release3")
        )

        val sunny = SunnypilotSettings.fromParamMap(
            mapOf(
                SunnypilotParamKeys.ENABLE_MADS to "1",
                SunnypilotParamKeys.NEURAL_NETWORK_LATERAL to "1",
                SunnypilotParamKeys.DYNAMIC_EXPERIMENTAL to "1",
                SunnypilotParamKeys.SPEED_LIMIT_CONTROL to "1",
                SunnypilotParamKeys.SPEED_LIMIT_POLICY to "1",
                SunnypilotParamKeys.SPEED_LIMIT_OFFSET to "7",
                SunnypilotParamKeys.DYNAMIC_LANE_PROFILE to "1",
                SunnypilotParamKeys.CUSTOM_DRIVING_MODEL to "Blue Diamond V2"
            )
        )
        assertTrue(sunny.enableMads)
        assertTrue(sunny.neuralNetworkLateralControl)
        assertTrue(sunny.dynamicExperimentalControl)
        assertTrue(sunny.speedLimitControl)
        assertEquals(SunnypilotSlcPolicy.MAP_ONLY, sunny.speedLimitPolicy)
        assertEquals(7, sunny.speedLimitOffsetMph)
        assertEquals(SunnypilotLaneMode.LANELESS, sunny.laneMode)
        assertEquals("Blue Diamond V2", sunny.customDrivingModel)
    }
}
