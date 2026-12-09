package com.tokyo.animebackup.data.source.anilist

import com.tokyo.animebackup.core.model.BackupFile
import com.tokyo.animebackup.core.network.Http
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/** Public lists need only the username. Add a token to also include private entries. */
object AniListSource {
    private const val URL = "https://graphql.anilist.co"

    private val QUERY = """
        query(${'$'}user: String, ${'$'}type: MediaType, ${'$'}chunk: Int, ${'$'}perChunk: Int) {
          MediaListCollection(userName: ${'$'}user, type: ${'$'}type, chunk: ${'$'}chunk, perChunk: ${'$'}perChunk) {
            hasNextChunk
            lists {
              name
              status
              isCustomList
              entries {
                id status score(format: POINT_100) progress progressVolumes repeat
                private notes hiddenFromStatusLists customLists
                startedAt { year month day }
                completedAt { year month day }
                updatedAt createdAt
                media { id idMal type format title { romaji english native } }
              }
            }
          }
        }
    """.trimIndent()

    fun fetch(user: String, token: String, log: (String) -> Unit): List<BackupFile> =
        listOf("ANIME" to "anilist_anime.json", "MANGA" to "anilist_manga.json").map { (type, file) ->
            log("  AniList $type…")
            BackupFile("AniList", file, fetchType(user, token, type).toString())
        }

    private fun fetchType(user: String, token: String, type: String): JSONObject {
        val headers = buildMap {
            put("Accept", "application/json")
            if (token.isNotBlank()) put("Authorization", "Bearer $token")
        }
        val merged = LinkedHashMap<String, JSONObject>()
        var chunk = 1
        while (true) {
            val payload = JSONObject().put("query", QUERY).put(
                "variables",
                JSONObject().put("user", user).put("type", type).put("chunk", chunk).put("perChunk", 500)
            )
            val r = Http.postJson(URL, payload, headers)
            if (r.code == 429) { // rate limited – wait and retry
                Thread.sleep((r.headers["Retry-After"]?.toLongOrNull() ?: 60L) * 1000)
                continue
            }
            val json = JSONObject(r.orThrow())
            if (json.isNull("data")) throw IOException("AniList: ${json.optJSONArray("errors")?.toString()?.take(200)}")
            val data = json.getJSONObject("data").getJSONObject("MediaListCollection")
            val lists = data.getJSONArray("lists")
            for (i in 0 until lists.length()) {
                val l = lists.getJSONObject(i)
                val existing = merged[l.optString("name")]
                if (existing == null) {
                    merged[l.optString("name")] = l
                } else {
                    val into = existing.getJSONArray("entries")
                    val from = l.getJSONArray("entries")
                    for (j in 0 until from.length()) into.put(from.get(j))
                }
            }
            if (!data.optBoolean("hasNextChunk", false)) break
            chunk++
        }
        return JSONObject().put("user", user).put("type", type).put("lists", JSONArray(merged.values.toList()))
    }
}
