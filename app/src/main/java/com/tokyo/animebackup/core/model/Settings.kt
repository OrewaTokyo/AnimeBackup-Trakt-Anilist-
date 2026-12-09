package com.tokyo.animebackup.core.model

data class Settings(
    val anilistUser: String = "",
    val anilistToken: String = "",
    val malUser: String = "",
    val malClientId: String = "",
    val traktClientId: String = "",
    val traktClientSecret: String = "",
    val traktAccessToken: String = "",
    val traktRefreshToken: String = "",
    val googleClientId: String = "",
    val googleClientSecret: String = "",
    val googleRefreshToken: String = "",
)
