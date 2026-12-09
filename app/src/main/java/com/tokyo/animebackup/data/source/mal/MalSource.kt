package com.tokyo.animebackup.data.source.mal

import com.tokyo.animebackup.core.model.BackupFile
import com.tokyo.animebackup.core.network.Http
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/** Official MAL API v2. Public lists only need a Client ID (no login). */
object MalSource {
    private const val BASE = "https://api.myanimelist.net/v2"

    fun fetch(user: String, clientId: String, log: (String) -> Unit): List<BackupFile> {
        log("  MAL anime…")
        val anime = all(user, clientId, "anime", "list_status,num_episodes")
        log("  MAL manga…")
        val manga = all(user, clientId, "manga", "list_status,num_volumes,num_chapters")
        return listOf(
            BackupFile("MyAnimeList", "mal_anime.json", JSONObject().put("user", user).put("data", anime).toString()),
            BackupFile("MyAnimeList", "mal_manga.json", JSONObject().put("user", user).put("data", manga).toString()),
        )
    }

    private fun all(user: String, clientId: String, kind: String, fields: String): JSONArray {
        val out = JSONArray()
        val name = URLEncoder.encode(user, "UTF-8")
        var url: String? = "$BASE/users/$name/${kind}list?fields=$fields&limit=1000&nsfw=true"
        while (url != null) {
            val json = JSONObject(Http.get(url, mapOf("X-MAL-CLIENT-ID" to clientId)).orThrow())
            val data = json.optJSONArray("data") ?: JSONArray()
            for (i in 0 until data.length()) out.put(data.get(i))
            url = json.optJSONObject("paging")?.optString("next")?.takeIf { it.isNotBlank() }
        }
        return out
    }
}
