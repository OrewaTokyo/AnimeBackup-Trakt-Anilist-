package com.tokyo.animebackup.data.auth

import com.tokyo.animebackup.core.network.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

object TraktAuth {
    private const val BASE = "https://api.trakt.tv"

    fun start(clientId: String): DeviceCode {
        val j = JSONObject(
            Http.postJson("$BASE/oauth/device/code", JSONObject().put("client_id", clientId)).orThrow()
        )
        return DeviceCode(
            deviceCode = j.getString("device_code"),
            userCode = j.getString("user_code"),
            url = j.getString("verification_url"),
            interval = j.optInt("interval", 5),
            expiresIn = j.optInt("expires_in", 600),
        )
    }

    suspend fun awaitToken(dc: DeviceCode, clientId: String, secret: String): Tokens {
        var interval = dc.interval
        val deadline = System.currentTimeMillis() + dc.expiresIn * 1000L
        while (System.currentTimeMillis() < deadline) {
            delay(interval * 1000L)
            val r = withContext(Dispatchers.IO) {
                Http.postJson(
                    "$BASE/oauth/device/token",
                    JSONObject().put("code", dc.deviceCode).put("client_id", clientId).put("client_secret", secret)
                )
            }
            when (r.code) {
                200 -> return parse(r.body)
                400 -> {} // still waiting for approval
                429 -> interval += 1
                404 -> error("Invalid device code")
                409 -> error("Code already used")
                410 -> error("Code expired")
                418 -> error("Login denied")
                else -> error("HTTP ${r.code}")
            }
        }
        error("Timed out waiting for approval")
    }

    /** Blocking – call from IO. Trakt refresh tokens are single-use, so always store the new pair. */
    fun refresh(clientId: String, secret: String, refreshToken: String): Tokens {
        val body = JSONObject()
            .put("refresh_token", refreshToken)
            .put("client_id", clientId)
            .put("client_secret", secret)
            .put("redirect_uri", "urn:ietf:wg:oauth:2.0:oob")
            .put("grant_type", "refresh_token")
        return parse(Http.postJson("$BASE/oauth/token", body).orThrow())
    }

    private fun parse(body: String): Tokens {
        val j = JSONObject(body)
        return Tokens(j.getString("access_token"), j.getString("refresh_token"))
    }
}
