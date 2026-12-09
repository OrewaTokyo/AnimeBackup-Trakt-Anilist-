package com.tokyo.animebackup.data.auth

/** Result of starting an OAuth "device flow" login. */
data class DeviceCode(
    val deviceCode: String,
    val userCode: String,
    val url: String,
    val interval: Int,
    val expiresIn: Int,
)

data class Tokens(val access: String, val refresh: String)
