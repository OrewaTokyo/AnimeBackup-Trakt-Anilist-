package com.tokyo.animebackup.core.model

/** One file to upload: lands in Drive as  Anime Backups / <run> / <service> / <name> */
data class BackupFile(val service: String, val name: String, val content: String)
