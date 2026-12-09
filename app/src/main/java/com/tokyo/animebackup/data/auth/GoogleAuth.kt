package com.tokyo.animebackup.data.auth

import com.tokyo.animebackup.core.network.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Google "TVs and Limited Input devices" OAuth flow – no SHA-1 / redirect setup needed. */
object GoogleAuth {
    private const val SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val TOKEN_URL = "https://oauth2.googleapis.com/token"

    fun start(clientId: String): DeviceCode {
        val j = JSONObject(
            Http.postForm(
                "https://oauth2.googleapis.com/device/code",
                mapOf("client_id" to clientId, "scope" to SCOPE)
            ).orThrow()
        )
        return DeviceCode(
            deviceCode = j.getString("device_code"),
            userCode = j.getString("user_code"),
            url = j.getString("verification_url"),
            interval = j.optInt("interval", 5),
            expiresIn = j.optInt("expires_in", 1800),
        )
    }

    suspend fun awaitToken(dc: DeviceCode, clientId: String, secret: String): Tokens {
        var interval = dc.interval
        val deadline = System.currentTimeMillis() + dc.expiresIn * 1000L
        while (System.currentTimeMillis() < deadline) {
            delay(interval * 1000L)
            val r = withContext(Dispatchers.IO) {
                Http.postForm(
                    TOKEN_URL,
                    mapOf(
                        "client_id" to clientId,
                        "client_secret" to secret,
                        "device_code" to dc.deviceCode,
                        "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
                    )
                )
            }
            if (r.ok) {
                val j = JSONObject(r.body)
                return Tokens(j.getString("access_token"), j.optString("refresh_token"))
            }
            when (val err = runCatching { JSONObject(r.body).optString("error") }.getOrDefault("")) {
                "authorization_pending" -> {}
                "slow_down" -> interval += 5
                else -> error("Google: $err")
            }
        }
        error("Timed out waiting for approval")
    }

    /** Blocking – call from IO. Returns a fresh short-lived access token. */
    fun accessToken(clientId: String, secret: String, refreshToken: String): String {
        val r = Http.postForm(
            TOKEN_URL,
            mapOf(
                "client_id" to clientId,
                "client_secret" to secret,
                "refresh_token" to refreshToken,
                "grant_type" to "refresh_token",
            )
        ).orThrow()
        return JSONObject(r).getString("access_token")
    }
}
