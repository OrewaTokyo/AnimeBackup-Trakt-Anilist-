package com.tokyo.animebackup.data.source.trakt

import com.tokyo.animebackup.core.model.BackupFile
import com.tokyo.animebackup.core.model.Settings
import com.tokyo.animebackup.core.network.Http
import com.tokyo.animebackup.data.auth.TraktAuth
import org.json.JSONArray
import org.json.JSONObject

object TraktSource {
    private const val BASE = "https://api.trakt.tv"

    private val SIMPLE = listOf(
        "trakt_watched_movies.json" to "/users/me/watched/movies",
        "trakt_watched_shows.json" to "/users/me/watched/shows",
        "trakt_ratings.json" to "/users/me/ratings",
        "trakt_watchlist.json" to "/users/me/watchlist",
        "trakt_collection_movies.json" to "/users/me/collection/movies",
        "trakt_collection_shows.json" to "/users/me/collection/shows",
        "trakt_favorites.json" to "/users/me/favorites",
    )

    fun fetch(get: () -> Settings, set: ((Settings) -> Settings) -> Unit, log: (String) -> Unit): List<BackupFile> {
        // Refresh first (refresh tokens rotate, so store the new pair).
        val s = get()
        if (s.traktRefreshToken.isNotBlank()) {
            try {
                val t = TraktAuth.refresh(s.traktClientId, s.traktClientSecret, s.traktRefreshToken)
                set { it.copy(traktAccessToken = t.access, traktRefreshToken = t.refresh) }
            } catch (e: Exception) {
                log("  Trakt token refresh failed, using saved token")
            }
        }
        val now = get()
        require(now.traktAccessToken.isNotBlank()) { "Log in to Trakt first" }
        val headers = mapOf(
            "trakt-api-version" to "2",
            "trakt-api-key" to now.traktClientId,
            "Authorization" to "Bearer ${now.traktAccessToken}",
        )

        val files = mutableListOf<BackupFile>()

        for ((name, path) in SIMPLE) {
            try {
                log("  Trakt ${name.removePrefix("trakt_").removeSuffix(".json")}…")
                files += BackupFile("Trakt", name, Http.get("$BASE$path", headers).orThrow())
            } catch (e: Exception) {
                log("  ✗ $name skipped: ${e.message}")
            }
        }

        try {
            log("  Trakt history…")
            files += BackupFile("Trakt", "trakt_history.json", history(headers).toString())
        } catch (e: Exception) {
            log("  ✗ history skipped: ${e.message}")
        }

        try {
            log("  Trakt custom lists…")
            files += BackupFile("Trakt", "trakt_lists.json", lists(headers).toString())
        } catch (e: Exception) {
            log("  ✗ lists skipped: ${e.message}")
        }
        return files
    }

    private fun history(headers: Map<String, String>): JSONArray {
        val out = JSONArray()
        var page = 1
        while (true) {
            val r = Http.get("$BASE/users/me/history?page=$page&limit=1000", headers)
            val arr = JSONArray(r.orThrow())
            for (i in 0 until arr.length()) out.put(arr.get(i))
            val pages = r.headers["X-Pagination-Page-Count"]?.toIntOrNull() ?: 1
            if (page >= pages) break
            page++
        }
        return out
    }

    private fun lists(headers: Map<String, String>): JSONArray {
        val out = JSONArray()
        val all = JSONArray(Http.get("$BASE/users/me/lists", headers).orThrow())
        for (i in 0 until all.length()) {
            val list = all.getJSONObject(i)
            val id = list.getJSONObject("ids").getInt("trakt")
            val items = JSONArray(Http.get("$BASE/users/me/lists/$id/items", headers).orThrow())
            out.put(JSONObject().put("list", list).put("items", items))
        }
        return out
    }
}
