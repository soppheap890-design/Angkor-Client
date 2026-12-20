package com.example.data.api

import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed class MsAuthStep {
    data class DeviceCodeIssued(
        val userCode: String,
        val deviceCode: String,
        val verificationUri: String,
        val expiresIn: Int,
        val intervalSeconds: Int,
        val message: String
    ) : MsAuthStep()

    data class Success(
        val username: String,
        val uuid: String,
        val accessToken: String,
        val refreshToken: String,
        val skinUrl: String?
    ) : MsAuthStep()

    data class Pending(val statusText: String) : MsAuthStep()
    data class Error(val message: String) : MsAuthStep()
}

class MicrosoftAuthService(
    private val client: OkHttpClient,
    private val moshi: Moshi
) {
    // Users can configure their own Azure Entra public client ID in Settings if desired.
    // Default public Xbox/Minecraft launcher client ID placeholder format requires user app registration.
    companion object {
        const val DEFAULT_SCOPE = "XboxLive.signin offline_access"
        private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    suspend fun requestDeviceCode(clientId: String): Result<MsAuthStep.DeviceCodeIssued> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(clientId.isNotBlank()) {
                    "Microsoft Azure Client ID is required to start OAuth device sign-in. Configure it in Accounts or Settings, or use Offline Mode."
                }
                val body = FormBody.Builder()
                    .add("client_id", clientId.trim())
                    .add("scope", DEFAULT_SCOPE)
                    .build()

                val req = Request.Builder()
                    .url("https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode")
                    .post(body)
                    .build()

                client.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        val desc = runCatching {
                            JSONObject(raw).optString("error_description")
                        }.getOrNull().orEmpty()
                        error(desc.ifBlank { "Microsoft OAuth error HTTP ${res.code}" })
                    }
                    val parsed = moshi.adapter(MsDeviceCodeResponse::class.java).fromJson(raw)
                        ?: error("Unable to parse Microsoft device code response")
                    MsAuthStep.DeviceCodeIssued(
                        userCode = parsed.userCode,
                        deviceCode = parsed.deviceCode,
                        verificationUri = parsed.verificationUri,
                        expiresIn = parsed.expiresIn,
                        intervalSeconds = parsed.interval.coerceAtLeast(3),
                        message = parsed.message
                    )
                }
            }
        }

    suspend fun pollTokenOnce(clientId: String, deviceCode: String): MsAuthStep =
        withContext(Dispatchers.IO) {
            try {
                val body = FormBody.Builder()
                    .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                    .add("client_id", clientId.trim())
                    .add("device_code", deviceCode)
                    .build()

                val req = Request.Builder()
                    .url("https://login.microsoftonline.com/consumers/oauth2/v2.0/token")
                    .post(body)
                    .build()

                val tokenRaw = client.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        val json = runCatching { JSONObject(raw) }.getOrNull()
                        val err = json?.optString("error").orEmpty()
                        return@withContext when (err) {
                            "authorization_pending" -> MsAuthStep.Pending("Waiting for sign-in confirmation in browser…")
                            "slow_down" -> MsAuthStep.Pending("Microsoft asked to slow polling, still waiting…")
                            "expired_token" -> MsAuthStep.Error("Device code expired. Please request a new code.")
                            "authorization_declined" -> MsAuthStep.Error("Sign-in was declined.")
                            else -> MsAuthStep.Error(
                                json?.optString("error_description").orEmpty()
                                    .ifBlank { "Authentication failed (HTTP ${res.code})." }
                            )
                        }
                    }
                    raw
                }

                val msToken = moshi.adapter(MsTokenResponse::class.java).fromJson(tokenRaw)
                    ?: return@withContext MsAuthStep.Error("Invalid Microsoft token response.")

                // Step 2: Xbox Live User Authenticate
                val xblPayload = JSONObject().apply {
                    put("Properties", JSONObject().apply {
                        put("AuthMethod", "RPS")
                        put("SiteName", "user.auth.xboxlive.com")
                        put("RpsTicket", "d=${msToken.accessToken}")
                    })
                    put("RelyingParty", "http://auth.xboxlive.com")
                    put("TokenType", "JWT")
                }

                val xblRes = postJson("https://user.auth.xboxlive.com/user/authenticate", xblPayload)
                val xblToken = xblRes.optString("Token")
                val userHash = xblRes.optJSONObject("DisplayClaims")
                    ?.optJSONArray("xui")
                    ?.optJSONObject(0)
                    ?.optString("uhs")
                    .orEmpty()

                if (xblToken.isBlank() || userHash.isBlank()) {
                    return@withContext MsAuthStep.Error("Xbox Live authentication did not return a valid token.")
                }

                // Step 3: XSTS Authorize
                val xstsPayload = JSONObject().apply {
                    put("Properties", JSONObject().apply {
                        put("SandboxId", "RETAIL")
                        put("UserTokens", JSONArray().put(xblToken))
                    })
                    put("RelyingParty", "rp://api.minecraftservices.com/")
                    put("TokenType", "JWT")
                }
                val xstsRes = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", xstsPayload)
                val xstsToken = xstsRes.optString("Token")
                if (xstsToken.isBlank()) {
                    return@withContext MsAuthStep.Error("XSTS authorization failed. Ensure this account has an Xbox profile.")
                }

                // Step 4: Minecraft Services Login
                val mcPayload = JSONObject().apply {
                    put("identityToken", "XBL3.0 x=$userHash;$xstsToken")
                }
                val mcRes = postJson(
                    "https://api.minecraftservices.com/authentication/login_with_xbox",
                    mcPayload
                )
                val mcAccessToken = mcRes.optString("access_token")
                if (mcAccessToken.isBlank()) {
                    return@withContext MsAuthStep.Error("Minecraft Services login failed.")
                }

                // Step 5: Minecraft Profile fetch
                val profileReq = Request.Builder()
                    .url("https://api.minecraftservices.com/minecraft/profile")
                    .header("Authorization", "Bearer $mcAccessToken")
                    .get()
                    .build()

                val profileRaw = client.newCall(profileReq).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (res.code == 404) {
                        return@withContext MsAuthStep.Error("This Microsoft account does not own Minecraft: Java Edition.")
                    }
                    if (!res.isSuccessful) {
                        return@withContext MsAuthStep.Error("Failed to fetch Minecraft profile (HTTP ${res.code}).")
                    }
                    raw
                }

                val profile = moshi.adapter(MinecraftProfileResponse::class.java).fromJson(profileRaw)
                    ?: return@withContext MsAuthStep.Error("Invalid Minecraft profile response.")

                val activeSkin = profile.skins.firstOrNull { it.state.equals("ACTIVE", true) }?.url
                    ?: profile.skins.firstOrNull()?.url

                MsAuthStep.Success(
                    username = profile.name,
                    uuid = formatUuid(profile.id),
                    accessToken = mcAccessToken,
                    refreshToken = msToken.refreshToken,
                    skinUrl = activeSkin
                )
            } catch (e: Exception) {
                MsAuthStep.Error(e.message ?: "Network error during authentication.")
            }
        }

    private fun postJson(url: String, payload: JSONObject): JSONObject {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody(JSON_TYPE))
            .build()
        client.newCall(req).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                error("Auth service HTTP ${res.code}: ${raw.take(180)}")
            }
            return JSONObject(raw)
        }
    }

    private fun formatUuid(raw: String): String {
        val clean = raw.replace("-", "")
        if (clean.length != 32) return raw
        return "${clean.substring(0, 8)}-${clean.substring(8, 12)}-${clean.substring(12, 16)}-${clean.substring(16, 20)}-${clean.substring(20, 32)}"
    }

    fun generateOfflineUuid(username: String): String {
        return UUID.nameUUIDFromBytes("OfflinePlayer:$username".toByteArray(Charsets.UTF_8)).toString()
    }
}
