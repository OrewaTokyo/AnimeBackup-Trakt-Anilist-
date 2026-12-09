package com.tokyo.animebackup.core.backup

import com.tokyo.animebackup.core.model.BackupFile
import com.tokyo.animebackup.core.model.Settings
import com.tokyo.animebackup.data.auth.GoogleAuth
import com.tokyo.animebackup.data.cloud.GoogleDrive
import com.tokyo.animebackup.data.source.anilist.AniListSource
import com.tokyo.animebackup.data.source.mal.MalSource
import com.tokyo.animebackup.data.source.trakt.TraktSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Drive layout:   Anime Backups / 2026-12-09_153012 / AniList | MyAnimeList | Trakt / *.json
 */
class BackupManager(
    private val get: () -> Settings,
    private val set: ((Settings) -> Settings) -> Unit,
    private val log: (String) -> Unit,
) {
    suspend fun execute() = withContext(Dispatchers.IO) {
        val s = get()
        require(s.googleRefreshToken.isNotBlank()) { "Connect Google Drive first" }

        log("Signing in to Google…")
        val drive = GoogleDrive(GoogleAuth.accessToken(s.googleClientId, s.googleClientSecret, s.googleRefreshToken))

        val files = mutableListOf<BackupFile>()

        if (s.anilistUser.isNotBlank()) {
            attempt("AniList") { files += AniListSource.fetch(s.anilistUser, s.anilistToken, log) }
        }
        if (s.malUser.isNotBlank() && s.malClientId.isNotBlank()) {
            attempt("MyAnimeList") { files += MalSource.fetch(s.malUser, s.malClientId, log) }
        }
        if (s.traktClientId.isNotBlank() && (s.traktAccessToken.isNotBlank() || s.traktRefreshToken.isNotBlank())) {
            attempt("Trakt") { files += TraktSource.fetch(get, set, log) }
        }

        if (files.isEmpty()) {
            log("Nothing to upload – fill in at least one service.")
            return@withContext
        }

        log("Uploading ${files.size} files to Google Drive…")
        val stamp = SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.US).format(Date())
        val root = drive.ensureFolder("Anime Backups", "root")
        val run = drive.ensureFolder(stamp, root)
        val serviceDirs = mutableMapOf<String, String>()
        for (f in files) {
            val dir = serviceDirs.getOrPut(f.service) { drive.ensureFolder(f.service, run) }
            drive.upload(f.name, f.content, dir)
            log("  ✓ ${f.service}/${f.name}")
        }
        log("Done ✓  Anime Backups/$stamp")
    }

    private inline fun attempt(name: String, block: () -> Unit) {
        try {
            log("Fetching $name…")
            block()
        } catch (e: Exception) {
            log("✗ $name failed: ${e.message}")
        }
    }
}
