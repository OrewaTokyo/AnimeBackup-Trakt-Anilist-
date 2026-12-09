package com.tokyo.animebackup.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MainScreen(vm: MainViewModel) {
    val s = vm.form
    val uri = LocalUriHandler.current
    val clip = LocalClipboardManager.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Anime Backup", style = MaterialTheme.typography.headlineMedium)
        Text("AniList · MyAnimeList · Trakt  →  Google Drive", style = MaterialTheme.typography.bodyMedium)

        vm.prompt?.let { p ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${p.service}: enter this code on the page", style = MaterialTheme.typography.titleMedium)
                    Text(p.code, fontSize = 32.sp, fontFamily = FontFamily.Monospace)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { clip.setText(AnnotatedString(p.code)); uri.openUri(p.url) }) {
                            Text("Copy code & open page")
                        }
                    }
                    Text("Waiting for approval…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Section("AniList") {
            Field("Username", s.anilistUser) { v -> vm.update { it.copy(anilistUser = v) } }
            Field("Access token (optional, for private entries)", s.anilistToken, secret = true) { v ->
                vm.update { it.copy(anilistToken = v) }
            }
        }

        Section("MyAnimeList") {
            Field("Username", s.malUser) { v -> vm.update { it.copy(malUser = v) } }
            Field("Client ID", s.malClientId) { v -> vm.update { it.copy(malClientId = v) } }
        }

        Section("Trakt") {
            Field("Client ID", s.traktClientId) { v -> vm.update { it.copy(traktClientId = v) } }
            Field("Client secret", s.traktClientSecret, secret = true) { v ->
                vm.update { it.copy(traktClientSecret = v) }
            }
            OutlinedButton(onClick = { vm.connectTrakt() }) {
                Text(if (s.traktRefreshToken.isBlank()) "Log in to Trakt" else "Trakt connected ✓ (tap to re-login)")
            }
        }

        Section("Google Drive") {
            Field("Client ID", s.googleClientId) { v -> vm.update { it.copy(googleClientId = v) } }
            Field("Client secret", s.googleClientSecret, secret = true) { v ->
                vm.update { it.copy(googleClientSecret = v) }
            }
            OutlinedButton(onClick = { vm.connectGoogle() }) {
                Text(if (s.googleRefreshToken.isBlank()) "Connect Google Drive" else "Drive connected ✓ (tap to re-connect)")
            }
        }

        Button(onClick = { vm.runBackup() }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (vm.busy) "Backing up…" else "Back up now")
        }

        if (vm.logLines.isNotEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Text(
                    vm.logLines.joinToString("\n"),
                    modifier = Modifier.padding(12.dp),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun Field(label: String, value: String, secret: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
    )
}
