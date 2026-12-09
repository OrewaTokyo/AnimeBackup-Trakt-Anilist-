package com.tokyo.animebackup.core.storage

import android.content.Context
import com.tokyo.animebackup.core.model.Settings

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load() = Settings(
        anilistUser = prefs.getString("anilistUser", "").orEmpty(),
        anilistToken = prefs.getString("anilistToken", "").orEmpty(),
        malUser = prefs.getString("malUser", "").orEmpty(),
        malClientId = prefs.getString("malClientId", "").orEmpty(),
        traktClientId = prefs.getString("traktClientId", "").orEmpty(),
        traktClientSecret = prefs.getString("traktClientSecret", "").orEmpty(),
        traktAccessToken = prefs.getString("traktAccessToken", "").orEmpty(),
        traktRefreshToken = prefs.getString("traktRefreshToken", "").orEmpty(),
        googleClientId = prefs.getString("googleClientId", "").orEmpty(),
        googleClientSecret = prefs.getString("googleClientSecret", "").orEmpty(),
        googleRefreshToken = prefs.getString("googleRefreshToken", "").orEmpty(),
    )

    fun save(s: Settings) {
        prefs.edit()
            .putString("anilistUser", s.anilistUser)
            .putString("anilistToken", s.anilistToken)
            .putString("malUser", s.malUser)
            .putString("malClientId", s.malClientId)
            .putString("traktClientId", s.traktClientId)
            .putString("traktClientSecret", s.traktClientSecret)
            .putString("traktAccessToken", s.traktAccessToken)
            .putString("traktRefreshToken", s.traktRefreshToken)
            .putString("googleClientId", s.googleClientId)
            .putString("googleClientSecret", s.googleClientSecret)
            .putString("googleRefreshToken", s.googleRefreshToken)
            .apply()
    }
}
