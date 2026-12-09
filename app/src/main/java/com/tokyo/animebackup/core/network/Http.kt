package com.tokyo.animebackup.core.network

import okhttp3.FormBody
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Tiny blocking HTTP helper. Always call from a background (IO) thread. */
object Http {
    class Resp(val code: Int, val body: String, val headers: Headers) {
        val ok: Boolean get() = code in 200..299
        fun orThrow(): String {
            if (!ok) throw IOException("HTTP $code ${body.take(300)}")
            return body
        }
    }

    private const val UA = "AnimeBackup/1.0"
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    fun builder(url: String, headers: Map<String, String> = emptyMap()): Request.Builder =
        Request.Builder().url(url).header("User-Agent", UA).also { b ->
            headers.forEach { (k, v) -> b.header(k, v) }
        }

    fun get(url: String, headers: Map<String, String> = emptyMap()): Resp =
        send(builder(url, headers).get().build())

    fun postJson(url: String, json: JSONObject, headers: Map<String, String> = emptyMap()): Resp =
        send(
            builder(url, headers)
                .post(json.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
        )

    fun postForm(url: String, form: Map<String, String>): Resp {
        val body = FormBody.Builder()
        form.forEach { (k, v) -> body.add(k, v) }
        return send(builder(url).post(body.build()).build())
    }

    fun send(req: Request): Resp =
        client.newCall(req).execute().use { Resp(it.code, it.body?.string().orEmpty(), it.headers) }
}
