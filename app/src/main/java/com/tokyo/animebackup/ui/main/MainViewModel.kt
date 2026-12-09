package com.tokyo.animebackup.ui.main

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tokyo.animebackup.core.backup.BackupManager
import com.tokyo.animebackup.core.model.Settings
import com.tokyo.animebackup.core.storage.SettingsStore
import com.tokyo.animebackup.data.auth.GoogleAuth
import com.tokyo.animebackup.data.auth.TraktAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DevicePrompt(val service: String, val code: String, val url: String)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)

    var form by mutableStateOf(store.load()); private set
    var prompt by mutableStateOf<DevicePrompt?>(null); private set
    var busy by mutableStateOf(false); private set
    var logLines by mutableStateOf(listOf<String>()); private set

    fun update(f: (Settings) -> Settings) {
        synchronized(this) {
            form = f(form)
            store.save(form)
        }
    }

    fun log(line: String) {
        logLines = (logLines + line).takeLast(300)
    }

    fun connectTrakt() = viewModelScope.launch {
        try {
            val s = form
            require(s.traktClientId.isNotBlank() && s.traktClientSecret.isNotBlank()) {
                "Fill in the Trakt client ID and secret first"
            }
            val dc = withContext(Dispatchers.IO) { TraktAuth.start(s.traktClientId) }
            prompt = DevicePrompt("Trakt", dc.userCode, dc.url)
            val t = TraktAuth.awaitToken(dc, s.traktClientId, s.traktClientSecret)
            update { it.copy(traktAccessToken = t.access, traktRefreshToken = t.refresh) }
            log("Trakt connected ✓")
        } catch (e: Exception) {
            log("Trakt login failed: ${e.message}")
        } finally {
            prompt = null
        }
    }

    fun connectGoogle() = viewModelScope.launch {
        try {
            val s = form
            require(s.googleClientId.isNotBlank() && s.googleClientSecret.isNotBlank()) {
                "Fill in the Google client ID and secret first"
            }
            val dc = withContext(Dispatchers.IO) { GoogleAuth.start(s.googleClientId) }
            prompt = DevicePrompt("Google", dc.userCode, dc.url)
            val t = GoogleAuth.awaitToken(dc, s.googleClientId, s.googleClientSecret)
            require(t.refresh.isNotBlank()) { "Google gave no refresh token – try again" }
            update { it.copy(googleRefreshToken = t.refresh) }
            log("Google Drive connected ✓")
        } catch (e: Exception) {
            log("Google login failed: ${e.message}")
        } finally {
            prompt = null
        }
    }

    fun runBackup() {
        if (busy) return
        busy = true
        logLines = emptyList()
        viewModelScope.launch {
            try {
                BackupManager(get = { form }, set = ::update, log = ::log).execute()
            } catch (e: Exception) {
                log("✗ ${e.message}")
            } finally {
                busy = false
            }
        }
    }
}
