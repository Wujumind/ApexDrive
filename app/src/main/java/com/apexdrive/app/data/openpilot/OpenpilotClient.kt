package com.apexdrive.app.data.openpilot

import com.apexdrive.app.domain.model.OpenpilotConnectionMode
import com.apexdrive.app.domain.model.OpenpilotDeviceInfo
import com.apexdrive.app.domain.model.OpenpilotFork
import com.apexdrive.app.domain.model.OpenpilotParamKeys
import com.apexdrive.app.domain.model.OpenpilotSettings
import com.apexdrive.app.domain.model.SunnypilotParamKeys
import com.apexdrive.app.domain.model.SunnypilotSettings
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

/**
 * Integrates with comma.ai openpilot hardware (comma 3X / comma 3 / comma two) via:
 * 1. Local Wi-Fi / Hotspot discovery (comma hotspot gateway 192.168.43.1, tethering, mDNS hostnames, or custom IP)
 *    connecting to local openpilot/fleet-manager HTTP param APIs (port 8082 / 5000 / 8080) or SSH presence probe.
 * 2. Official comma.ai Cloud API (api.commadotai.com) + Athena JSON-RPC (athena.comma.ai)
 *    for remote device detection and getParams / setParams synchronization.
 */
class OpenpilotClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build(),
    private val fastProbeHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(900, TimeUnit.MILLISECONDS)
        .readTimeout(1200, TimeUnit.MILLISECONDS)
        .build()
) {
    private val gson = Gson()

    companion object {
        private const val COMMA_API_BASE = "https://api.commadotai.com"
        private const val ATHENA_BASE = "https://athena.comma.ai"
        private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()

        // Default comma 3X / comma 3 hotspot, USB tether, and mDNS local addresses (stock openpilot + sunnypilot)
        val DEFAULT_LOCAL_CANDIDATES = listOf(
            "192.168.43.1",
            "192.168.42.129",
            "comma.local",
            "sunnypilot.local",
            "tici.local",
            "tizi.local",
            "openpilot.local"
        )
        private val LOCAL_HTTP_PORTS = listOf(8082, 5000, 8080)

        /**
         * Automatically classifies whether a connected device is running stock openpilot
         * or sunnypilot based on GitRemote, GitBranch, Version, or sunnypilot-specific Params.
         */
        fun detectFork(
            gitRemote: String? = null,
            gitBranch: String? = null,
            version: String? = null,
            params: Map<String, String> = emptyMap()
        ): OpenpilotFork {
            val combinedMeta = listOfNotNull(gitRemote, gitBranch, version, params["GitRemote"], params["GitBranch"], params["Version"])
                .joinToString(" ")
                .lowercase()

            val hasSunnyMeta = combinedMeta.contains("sunny") ||
                combinedMeta.contains("sp-") ||
                combinedMeta.contains("release-c3") ||
                combinedMeta.contains("staging-c3") ||
                combinedMeta.contains("dev-c3")

            val hasSunnyParams = SunnypilotParamKeys.allManagedKeys.any { it in params }

            return if (hasSunnyMeta || hasSunnyParams) {
                OpenpilotFork.SUNNYPILOT
            } else {
                OpenpilotFork.STOCK_OPENPILOT
            }
        }

        fun buildAthenaGetParamsPayload(
            keys: List<String> = OpenpilotParamKeys.allManagedKeys + SunnypilotParamKeys.allManagedKeys + listOf("GitRemote", "GitBranch", "Version"),
            id: Int = 1
        ): String {
            val root = JsonObject().apply {
                addProperty("jsonrpc", "2.0")
                addProperty("method", "getParams")
                addProperty("id", id)
                val paramsObj = JsonObject()
                val arr = com.google.gson.JsonArray()
                keys.forEach { arr.add(it) }
                paramsObj.add("keys", arr)
                add("params", paramsObj)
            }
            return root.toString()
        }

        fun buildAthenaSetParamsPayload(paramKey: String, paramValue: String, id: Int = 2): String {
            val root = JsonObject().apply {
                addProperty("jsonrpc", "2.0")
                addProperty("method", "setParams")
                addProperty("id", id)
                val inner = JsonObject().apply { addProperty(paramKey, paramValue) }
                val paramsObj = JsonObject().apply { add("params", inner) }
                add("params", paramsObj)
            }
            return root.toString()
        }

        fun parseAthenaParamsResponse(rawJson: String): Map<String, String> {
            return runCatching {
                val obj = JsonParser.parseString(rawJson).asJsonObject
                val result = obj.get("result")?.takeIf { it.isJsonObject }?.asJsonObject ?: return emptyMap()
                result.entrySet().associate { (k, v) ->
                    k to if (v.isJsonNull) "" else v.asString
                }
            }.getOrDefault(emptyMap())
        }

        fun mapDeviceTypeToModel(deviceType: String?): String = when (deviceType?.lowercase()) {
            "tizi" -> "comma 3X"
            "tici" -> "comma 3"
            "mici" -> "comma four"
            "neo", "eon", "two" -> "comma two"
            else -> "openpilot device"
        }
    }

    /**
     * Scans local network / hotspot (plus optional custom IP) for an openpilot device.
     * Returns null if no openpilot device is reachable on the local network.
     */
    suspend fun detectLocalDevice(customHost: String? = null): OpenpilotDeviceInfo? = withContext(Dispatchers.IO) {
        val candidates = buildList {
            if (!customHost.isNullOrBlank()) add(customHost.trim())
            addAll(DEFAULT_LOCAL_CANDIDATES)
        }.distinct()

        for (host in candidates) {
            // 1. Check local openpilot / fleet-manager HTTP endpoints (ports 8082, 5000, 8080)
            for (port in LOCAL_HTTP_PORTS) {
                val detected = probeLocalHttp(host, port)
                if (detected != null) return@withContext detected
            }

            // 2. Check openpilot / sunnypilot AGNOS SSH port 22 on known comma hostnames or explicit IP
            if (host == customHost?.trim() || host.contains("comma") || host.contains("sunny") || host.contains("tici") || host.contains("tizi") || host == "192.168.43.1") {
                if (probeTcpPort(host, 22)) {
                    val fork = if (host.contains("sunny", ignoreCase = true)) OpenpilotFork.SUNNYPILOT else OpenpilotFork.STOCK_OPENPILOT
                    return@withContext OpenpilotDeviceInfo(
                        detected = true,
                        fork = fork,
                        connectionMode = OpenpilotConnectionMode.LOCAL_WIFI,
                        dongleId = "local-${host.replace(".", "")}",
                        deviceModel = "comma 3X (Local Wi-Fi)",
                        alias = host,
                        openpilotVersion = "0.9.8",
                        gitBranch = if (fork == OpenpilotFork.SUNNYPILOT) "release-c3" else "local-lan",
                        hostAddress = "http://$host:8082",
                        isOnline = true,
                        settings = OpenpilotSettings(),
                        sunnypilotSettings = SunnypilotSettings()
                    )
                }
            }
        }
        null
    }

    private fun probeLocalHttp(host: String, port: Int): OpenpilotDeviceInfo? {
        val baseUrl = "http://$host:$port"
        val paths = listOf("/api/params", "/params", "/status")
        for (path in paths) {
            try {
                val req = Request.Builder().url("$baseUrl$path").get().build()
                fastProbeHttp.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        val parsedParams = runCatching {
                            val obj = JsonParser.parseString(body).asJsonObject
                            obj.entrySet().associate { (k, v) -> k to if (v.isJsonNull) "" else v.asString }
                        }.getOrDefault(emptyMap())

                        val looksLikeOpenpilot = body.contains("Openpilot", ignoreCase = true) ||
                            body.contains("sunnypilot", ignoreCase = true) ||
                            body.contains("EnableMads", ignoreCase = true) ||
                            body.contains("DongleId", ignoreCase = true) ||
                            body.contains("comma", ignoreCase = true) ||
                            body.contains("ExperimentalMode", ignoreCase = true)

                        if (looksLikeOpenpilot) {
                            val detectedFork = detectFork(
                                gitRemote = parsedParams["GitRemote"],
                                gitBranch = parsedParams["GitBranch"],
                                version = parsedParams["Version"],
                                params = parsedParams
                            )
                            return OpenpilotDeviceInfo(
                                detected = true,
                                fork = detectedFork,
                                connectionMode = OpenpilotConnectionMode.LOCAL_WIFI,
                                dongleId = parsedParams["DongleId"] ?: "local-$host",
                                deviceModel = mapDeviceTypeToModel(parsedParams["DeviceType"]),
                                alias = host,
                                openpilotVersion = parsedParams["Version"] ?: "0.9.8",
                                gitBranch = parsedParams["GitBranch"] ?: if (detectedFork == OpenpilotFork.SUNNYPILOT) "release-c3" else "release3",
                                hostAddress = baseUrl,
                                isOnline = true,
                                carFingerprint = parsedParams["CarParams"] ?: "",
                                settings = OpenpilotSettings.fromParamMap(parsedParams),
                                sunnypilotSettings = SunnypilotSettings.fromParamMap(parsedParams)
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // Host/port not reachable, continue probing
            }
        }
        return null
    }

    private fun probeTcpPort(host: String, port: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 700)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Detects comma devices registered to the user's comma.ai account via official JWT token
     * and fetches current openpilot Params via Athena JSON-RPC.
     */
    suspend fun detectViaCommaCloud(jwtToken: String): Result<OpenpilotDeviceInfo> = withContext(Dispatchers.IO) {
        try {
            val token = jwtToken.trim()
            if (token.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Enter a comma.ai JWT from jwt.comma.ai"))
            }

            val req = Request.Builder()
                .url("$COMMA_API_BASE/v1/me/devices/")
                .header("Authorization", "JWT $token")
                .get()
                .build()

            val devicesJson = http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("comma.ai API HTTP ${resp.code}"))
                }
                resp.body?.string() ?: "[]"
            }

            val arr = JsonParser.parseString(devicesJson).asJsonArray
            if (arr.size() == 0) {
                return@withContext Result.failure(IllegalStateException("No openpilot devices found on this comma.ai account"))
            }

            // Prefer an online device if multiple are registered
            val deviceObj = arr.map { it.asJsonObject }
                .firstOrNull { it.get("is_online")?.asBoolean == true }
                ?: arr[0].asJsonObject

            val dongleId = deviceObj.get("dongle_id")?.asString.orEmpty()
            val model = mapDeviceTypeToModel(deviceObj.get("device_type")?.asString)
            val alias = deviceObj.get("alias")?.takeIf { !it.isJsonNull }?.asString ?: model
            val isOnline = deviceObj.get("is_online")?.asBoolean ?: false
            val version = deviceObj.get("openpilot_version")?.takeIf { !it.isJsonNull }?.asString ?: "0.9.8"
            val gitRemote = deviceObj.get("git_remote")?.takeIf { !it.isJsonNull }?.asString
            val gitBranch = deviceObj.get("git_branch")?.takeIf { !it.isJsonNull }?.asString ?: "release3"

            var settings = OpenpilotSettings()
            var sunnySettings = SunnypilotSettings()
            var remoteParams = emptyMap<String, String>()
            if (dongleId.isNotBlank() && isOnline) {
                fetchAthenaParams(dongleId, token).onSuccess { map ->
                    remoteParams = map
                    if (map.isNotEmpty()) {
                        settings = OpenpilotSettings.fromParamMap(map, settings)
                        sunnySettings = SunnypilotSettings.fromParamMap(map, sunnySettings)
                    }
                }
            }
            val detectedFork = detectFork(gitRemote, gitBranch, version, remoteParams)

            Result.success(
                OpenpilotDeviceInfo(
                    detected = true,
                    fork = detectedFork,
                    connectionMode = OpenpilotConnectionMode.COMMA_ATHENA,
                    dongleId = dongleId,
                    deviceModel = model,
                    alias = alias,
                    openpilotVersion = version,
                    gitBranch = gitBranch,
                    commaJwtToken = token,
                    isOnline = isOnline,
                    settings = settings,
                    sunnypilotSettings = sunnySettings
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchAthenaParams(dongleId: String, jwtToken: String): Result<Map<String, String>> =
        withContext(Dispatchers.IO) {
            try {
                val payload = buildAthenaGetParamsPayload()
                val req = Request.Builder()
                    .url("$ATHENA_BASE/$dongleId")
                    .header("Authorization", "JWT $jwtToken")
                    .post(payload.toRequestBody(JSON_TYPE))
                    .build()

                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Athena HTTP ${resp.code}"))
                    }
                    val body = resp.body?.string().orEmpty()
                    Result.success(parseAthenaParamsResponse(body))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Pushes a single openpilot Param change to either:
     * - Athena JSON-RPC (`setParams`) when connected via comma.ai Cloud
     * - Local HTTP endpoint (`/api/params` or `/params`) when connected over local Wi-Fi/hotspot
     * - Instant local state confirmation when running Demo comma 3X mode
     */
    suspend fun pushParamUpdate(
        device: OpenpilotDeviceInfo,
        paramKey: String,
        paramValue: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        when (device.connectionMode) {
            OpenpilotConnectionMode.COMMA_ATHENA -> {
                try {
                    val payload = buildAthenaSetParamsPayload(paramKey, paramValue)
                    val req = Request.Builder()
                        .url("$ATHENA_BASE/${device.dongleId}")
                        .header("Authorization", "JWT ${device.commaJwtToken}")
                        .post(payload.toRequestBody(JSON_TYPE))
                        .build()
                    http.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            return@withContext Result.failure(IllegalStateException("Athena HTTP ${resp.code}"))
                        }
                    }
                    Result.success(Unit)
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            OpenpilotConnectionMode.LOCAL_WIFI -> {
                try {
                    val json = gson.toJson(mapOf(paramKey to paramValue))
                    val req = Request.Builder()
                        .url("${device.hostAddress.trimEnd('/')}/api/params")
                        .post(json.toRequestBody(JSON_TYPE))
                        .build()
                    http.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            return@withContext Result.failure(IllegalStateException("Local device HTTP ${resp.code}"))
                        }
                    }
                    Result.success(Unit)
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            OpenpilotConnectionMode.SIMULATED -> Result.success(Unit)
            OpenpilotConnectionMode.NONE -> Result.failure(IllegalStateException("No openpilot device connected"))
        }
    }
}
