package com.tokyo.animebackup.data.cloud

import com.tokyo.animebackup.core.network.Http
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

class GoogleDrive(private val token: String) {
    private val auth get() = mapOf("Authorization" to "Bearer $token")

    /** Finds (or creates) a folder with [name] inside [parent] ("root" = My Drive). Returns its id. */
    fun ensureFolder(name: String, parent: String): String {
        val q = "name='${name.replace("'", "\\'")}' and mimeType='$FOLDER' and '$parent' in parents and trashed=false"
        val found = JSONObject(
            Http.get(
                "$API/files?q=${URLEncoder.encode(q, "UTF-8")}&fields=files(id)&pageSize=1",
                auth
            ).orThrow()
        ).getJSONArray("files")
        if (found.length() > 0) return found.getJSONObject(0).getString("id")

        val meta = JSONObject().put("name", name).put("mimeType", FOLDER).put("parents", JSONArray().put(parent))
        return JSONObject(Http.postJson("$API/files?fields=id", meta, auth).orThrow()).getString("id")
    }

    fun upload(name: String, content: String, parent: String) {
        val meta = JSONObject().put("name", name).put("parents", JSONArray().put(parent))
        val body = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(meta.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .addPart(content.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()
        val req = Http.builder("$UPLOAD/files?uploadType=multipart&fields=id", auth).post(body).build()
        Http.send(req).orThrow()
    }

    private companion object {
        const val FOLDER = "application/vnd.google-apps.folder"
        const val API = "https://www.googleapis.com/drive/v3"
        const val UPLOAD = "https://www.googleapis.com/upload/drive/v3"
    }
}
