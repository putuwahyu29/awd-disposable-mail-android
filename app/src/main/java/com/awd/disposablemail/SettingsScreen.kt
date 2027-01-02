package com.awd.disposablemail

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(vertical = 6.dp)) { content() }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    ListItem(
        modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        headlineContent = { Text(title, fontWeight = FontWeight.SemiBold) },
        supportingContent = if (subtitle != null) {
            { Text(subtitle, style = MaterialTheme.typography.bodySmall) }
        } else null,
        trailingContent = trailing
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: AppState) {
    val strings = state.strings
    val context = LocalContext.current
    var accountEmail by remember { mutableStateOf(state.session?.email ?: "") }
    var sessions by remember { mutableStateOf<List<SessionInfo>>(emptyList()) }
    var forwarding by remember { mutableStateOf<List<ForwardingAddress>>(emptyList()) }
    var webhooks by remember { mutableStateOf<List<WebhookInfo>>(emptyList()) }
    var passkeys by remember { mutableStateOf<List<PasskeyInfo>>(emptyList()) }
    var backups by remember { mutableStateOf<List<BackupInfo>>(emptyList()) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var showChangePassword by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    var newForwarding by remember { mutableStateOf("") }
    var newWebhook by remember { mutableStateOf("") }
    var biometric by remember { mutableStateOf(state.prefs.biometricLock) }
    val polling = state.pollingEnabled
    var updateAuto by remember { mutableStateOf(state.prefs.updateAutoCheck) }
    var backupBusy by remember { mutableStateOf(false) }
    var deleteBackup by remember { mutableStateOf<BackupInfo?>(null) }
    var downloadingBackup by remember { mutableStateOf<String?>(null) }

    val notifGranted = state.notifPermissionGranted

    fun loadAll() {
        state.scope.launch {
            try {
                val me = state.api.request("GET", "/api/v1/auth/me")
                me.optJSONObject("data")?.optString("email")?.takeIf { it.isNotBlank() }
                    ?.let { accountEmail = it }
                loadError = null
            } catch (e: Exception) {
                loadError = friendlyError(e, strings)
            }
            try {
                val json = state.api.request("GET", "/api/v1/sessions")
                sessions = parseSessions(json.optJSONArray("data") ?: JSONArray())
            } catch (e: Exception) {
            }
            try {
                val json = state.api.request("GET", "/api/v1/forwarding-addresses")
                forwarding = parseForwarding(json.optJSONArray("data") ?: JSONArray())
            } catch (e: Exception) {
            }
            try {
                val json = state.api.request("GET", "/api/v1/webhooks")
                webhooks = parseWebhooks(json.optJSONArray("data") ?: JSONArray())
            } catch (e: Exception) {
            }
            try {
                val json = state.api.request("GET", "/api/v1/passkey/credentials")
                passkeys = parsePasskeys(json.optJSONArray("data") ?: JSONArray())
            } catch (e: Exception) {
            }
            try {
                val json = state.api.request("GET", "/api/v1/backups")
                backups = parseBackups(json.optJSONArray("data") ?: JSONArray())
            } catch (e: Exception) {
            }
        }
    }

    LaunchedEffect(Unit) { loadAll() }

    fun act(block: suspend () -> Unit) {
        state.scope.launch {
            try {
                block()
                loadAll()
            } catch (e: Exception) {
                state.toast(friendlyError(e, strings))
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    strings.settings,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
        CenteredContent(Modifier.weight(1f)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                if (loadError != null) {
                    ErrorBox(loadError!!, strings) { loadAll() }
                }

                // --- Akun & server ---
                SectionTitle(strings.accountAndServer)
                SettingsCard {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarCircle(accountEmail.ifBlank { "?" }, 52)
                        Spacer(Modifier.size(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                accountEmail,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    state.session?.serverUrl ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    SettingRow(
                        Icons.Filled.Lock,
                        strings.changePassword,
                        trailing = {
                            TextButton(onClick = { showChangePassword = true }) {
                                Text(strings.changePassword)
                            }
                        }
                    )
                }

                // --- Sesi ---
                SectionTitle(strings.sessions)
                SettingsCard {
                    if (sessions.isEmpty()) {
                        Text(
                            strings.emptyList,
                            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    sessions.forEachIndexed { index, session ->
                        if (index > 0) HorizontalDivider(Modifier.padding(start = 56.dp))
                        val last = parseIsoToMillis(session.lastActive)
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = {
                                Icon(
                                    Icons.Filled.Devices,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            headlineContent = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        session.deviceName ?: "-",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (session.current) {
                                        StatusPill(
                                            strings.currentSession,
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            },
                            supportingContent = {
                                Text(
                                    listOfNotNull(
                                        session.ipAddress,
                                        last?.let {
                                            "${strings.lastActive}: " +
                                                formatDate(it, strings.lang)
                                        }
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            trailingContent = if (!session.current) {
                                {
                                    TextButton(onClick = {
                                        act {
                                            state.api.request(
                                                "DELETE", "/api/v1/sessions/${session.id}"
                                            )
                                        }
                                    }) { Text(strings.revoke) }
                                }
                            } else null
                        )
                    }
                    if (sessions.count { !it.current } > 0) {
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        TextButton(
                            onClick = {
                                act { state.api.request("DELETE", "/api/v1/sessions") }
                            },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) { Text(strings.revokeOthers) }
                    }
                }

                // --- Passkey ---
                SectionTitle(strings.passkeys)
                SettingsCard {
                    Text(
                        strings.passkeyHelp,
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (passkeys.isEmpty()) {
                        Text(
                            strings.passkeyNone,
                            Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    passkeys.forEachIndexed { index, passkey ->
                        if (index > 0) HorizontalDivider(Modifier.padding(start = 56.dp))
                        val created = parseIsoToMillis(passkey.createdAt)
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = {
                                Icon(
                                    Icons.Filled.VpnKey,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            headlineContent = {
                                Text(
                                    passkey.deviceName ?: strings.passkeys,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            supportingContent = if (created != null) {
                                {
                                    Text(
                                        "${strings.passkeyAdded}: " +
                                            formatDate(created, strings.lang),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            } else null,
                            trailingContent = {
                                IconButton(onClick = {
                                    act {
                                        state.api.request(
                                            "DELETE",
                                            "/api/v1/passkey/credentials/${passkey.id}"
                                        )
                                    }
                                }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = strings.delete
                                    )
                                }
                            }
                        )
                    }
                }

                // --- Forwarding ---
                SectionTitle(strings.forwardingAddresses)
                SettingsCard {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (forwarding.isEmpty()) {
                            Text(
                                strings.emptyList,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        forwarding.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.size(10.dp))
                                Text(
                                    item.email,
                                    Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = {
                                    act {
                                        state.api.request(
                                            "DELETE",
                                            "/api/v1/forwarding-addresses/${item.id}"
                                        )
                                    }
                                }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = strings.delete
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newForwarding,
                                onValueChange = { newForwarding = it },
                                label = { Text(strings.addForwarding) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = newForwarding.isNotBlank(),
                                onClick = {
                                    val value = newForwarding.trim().lowercase()
                                    if (!isValidEmail(value)) {
                                        state.toast(strings.invalidForwarding)
                                    } else {
                                        newForwarding = ""
                                        act {
                                            state.api.request(
                                                "POST", "/api/v1/forwarding-addresses",
                                                JSONObject().put("email", value)
                                            )
                                        }
                                    }
                                }
                            ) { Text(strings.add) }
                        }
                    }
                }

                // --- Webhook ---
                SectionTitle(strings.webhooks)
                SettingsCard {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            strings.webhookHelp,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (webhooks.isEmpty()) {
                            Text(
                                strings.emptyList,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        webhooks.forEach { hook ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.size(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        hook.url,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (hook.failureCount > 0) {
                                        Text(
                                            "×${hook.failureCount}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    act {
                                        state.api.request(
                                            "DELETE", "/api/v1/webhooks/${hook.id}"
                                        )
                                    }
                                }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = strings.delete
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newWebhook,
                                onValueChange = { newWebhook = it },
                                label = { Text(strings.addWebhook) },
                                placeholder = { Text("https://…") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = newWebhook.isNotBlank(),
                                onClick = {
                                    val value = newWebhook.trim()
                                    newWebhook = ""
                                    act {
                                        state.api.request(
                                            "POST", "/api/v1/webhooks",
                                            JSONObject().put("url", value)
                                        )
                                    }
                                }
                            ) { Text(strings.add) }
                        }
                    }
                }

                // --- Backup ---
                SectionTitle(strings.backup)
                SettingsCard {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Backup,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                strings.backupHelp,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            enabled = !backupBusy,
                            onClick = {
                                backupBusy = true
                                state.scope.launch {
                                    try {
                                        state.api.request(
                                            "POST", "/api/v1/backups", JSONObject()
                                        )
                                        state.toast(strings.backupCreated)
                                        loadAll()
                                    } catch (e: Exception) {
                                        state.toast(friendlyError(e, strings))
                                    } finally {
                                        backupBusy = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (backupBusy) {
                                CircularProgressIndicator(
                                    Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(strings.backupCreating)
                            } else {
                                Text(strings.backupCreate)
                            }
                        }
                        if (backups.isEmpty()) {
                            Text(
                                strings.backupNone,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        backups.forEach { backup ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        backup.name,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val created = parseIsoToMillis(backup.createdAt)
                                    Text(
                                        listOfNotNull(
                                            formatSize(backup.size),
                                            created?.let { formatDate(it, strings.lang) }
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    enabled = downloadingBackup == null,
                                    onClick = {
                                        downloadingBackup = backup.key
                                        state.scope.launch {
                                            try {
                                                val encoded = URLEncoder.encode(
                                                    backup.key, "UTF-8"
                                                )
                                                val bytes = state.api.downloadBytes(
                                                    "/api/v1/backups/$encoded"
                                                )
                                                saveToDownloads(
                                                    context,
                                                    backup.name + ".sql",
                                                    "application/sql",
                                                    bytes
                                                )
                                                state.toast(
                                                    "${strings.downloaded}: ${backup.name}.sql"
                                                )
                                            } catch (e: Exception) {
                                                state.toast(
                                                    "${strings.downloadFailed}: " +
                                                        friendlyError(e, strings)
                                                )
                                            } finally {
                                                downloadingBackup = null
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.Download,
                                        contentDescription = strings.download
                                    )
                                }
                                IconButton(onClick = { deleteBackup = backup }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = strings.delete
                                    )
                                }
                            }
                        }
                    }
                }

                // --- Tampilan ---
                SectionTitle(strings.appearance)
                SettingsCard {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(strings.theme, style = MaterialTheme.typography.labelLarge)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "system" to strings.themeSystem,
                                "light" to strings.themeLight,
                                "dark" to strings.themeDark,
                            ).forEach { (value, label) ->
                                FilterChip(
                                    selected = state.themeMode == value,
                                    onClick = {
                                        state.themeMode = value
                                        state.prefs.theme = value
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(strings.language, style = MaterialTheme.typography.labelLarge)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.lang == "id",
                                onClick = { state.lang = "id"; state.prefs.language = "id" },
                                label = { Text("Indonesia") }
                            )
                            FilterChip(
                                selected = state.lang == "en",
                                onClick = { state.lang = "en"; state.prefs.language = "en" },
                                label = { Text("English") }
                            )
                        }
                    }
                }

                // --- Keamanan & notifikasi ---
                SectionTitle(strings.security)
                SettingsCard {
                    SettingRow(
                        Icons.Filled.Fingerprint,
                        strings.biometricLock,
                        strings.biometricHelp,
                        trailing = {
                            Switch(
                                checked = biometric,
                                onCheckedChange = { enabled ->
                                    if (enabled &&
                                        !(state.activity as MainActivity).biometricAvailable()
                                    ) {
                                        state.toast(strings.biometricUnavailable)
                                    } else {
                                        biometric = enabled
                                        state.prefs.biometricLock = enabled
                                    }
                                }
                            )
                        }
                    )
                }

                SectionTitle(strings.notifications)
                SettingsCard {
                    SettingRow(
                        Icons.Filled.Notifications,
                        strings.polling,
                        strings.pollingHelp,
                        trailing = {
                            Switch(
                                checked = polling,
                                onCheckedChange = { enabled ->
                                    state.updatePollingEnabled(enabled)
                                    if (enabled) {
                                        val needsPermission =
                                            Build.VERSION.SDK_INT >= 33 &&
                                                ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                ) != PackageManager.PERMISSION_GRANTED
                                        if (needsPermission) {
                                            // Penjadwalan dilakukan di callback
                                            // sesudah pengguna menjawab izin.
                                            state.requestNotificationPermission()
                                        } else if (!PollWorker.schedule(context)) {
                                            state.updatePollingEnabled(false)
                                            state.toast(strings.notifScheduleFailed)
                                        }
                                    } else {
                                        PollWorker.cancel(context)
                                    }
                                }
                            )
                        }
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val granted = notifGranted
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (granted) Icons.Filled.CloudDone
                                else Icons.Filled.Info,
                                contentDescription = null,
                                tint = if (granted) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                if (granted) strings.notifPermissionGranted
                                else strings.notifPermissionDenied,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (granted) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!granted) {
                                Button(
                                    onClick = {
                                        state.requestNotificationPermission()
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text(strings.notifEnable) }
                            }
                        }
                    }
                }

                // --- Diagnostik ---
                SectionTitle(strings.diagnostics)
                SettingsCard {
                    SettingRow(
                        Icons.Filled.Article,
                        strings.diagnostics,
                        strings.diagnosticsRowHelp,
                        onClick = { state.screen = Screen.Diagnostics }
                    )
                }

                // --- Tentang ---
                SectionTitle(strings.about)
                SettingsCard {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LogoMark(48)
                        Spacer(Modifier.size(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${strings.appName} · ${strings.version} ${currentVersionName(context)}",
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                strings.aboutBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    SettingRow(
                        Icons.Filled.SystemUpdate,
                        strings.updateAutoCheck,
                        strings.updateAutoCheckHelp,
                        trailing = {
                            Switch(
                                checked = updateAuto,
                                onCheckedChange = { enabled ->
                                    updateAuto = enabled
                                    state.prefs.updateAutoCheck = enabled
                                    if (enabled) {
                                        if (!UpdateWorker.schedule(context)) {
                                            updateAuto = false
                                            state.prefs.updateAutoCheck = false
                                            state.toast(strings.updateScheduleFailed)
                                        }
                                    } else {
                                        UpdateWorker.cancel(context)
                                    }
                                }
                            )
                        }
                    )
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { state.checkForUpdate(manual = true) },
                            enabled = !state.updateChecking,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.updateChecking) {
                                CircularProgressIndicator(
                                    Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(strings.updateChecking)
                            } else {
                                Text(strings.updateCheckNow)
                            }
                        }
                        state.updateCheckMessage?.let { message ->
                            Text(
                                message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                OutlinedButton(
                    onClick = { confirmLogout = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        Icons.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(strings.logout, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showChangePassword) {
        var current by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showChangePassword = false },
            title = { Text(strings.changePassword) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = current, onValueChange = { current = it },
                        label = { Text(strings.currentPassword) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass, onValueChange = { newPass = it },
                        label = { Text(strings.newPassword) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirm, onValueChange = { confirm = it },
                        label = { Text(strings.confirmPassword) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        when {
                            newPass.length < 8 -> error = strings.passwordTooShort
                            newPass != confirm -> error = strings.passwordMismatch
                            current.isEmpty() -> error = strings.fillAll
                            else -> {
                                busy = true
                                error = null
                                state.scope.launch {
                                    try {
                                        state.api.request(
                                            "POST", "/api/v1/auth/change-password",
                                            JSONObject()
                                                .put("currentPassword", current)
                                                .put("newPassword", newPass)
                                                .put(
                                                    "refreshToken",
                                                    state.session?.refreshToken ?: ""
                                                )
                                        )
                                        showChangePassword = false
                                        state.toast(strings.passwordChanged)
                                    } catch (e: ApiException) {
                                        error = if (e.code == 404) {
                                            strings.changePasswordUnsupported
                                        } else friendlyError(e, strings)
                                    } catch (e: Exception) {
                                        error = friendlyError(e, strings)
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showChangePassword = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    deleteBackup?.let { backup ->
        ConfirmDialog(
            title = strings.backupDeleteTitle,
            body = "${backup.name}\n\n${strings.backupDeleteBody}",
            confirmLabel = strings.delete,
            strings = strings,
            onConfirm = {
                deleteBackup = null
                act {
                    val encoded = URLEncoder.encode(backup.key, "UTF-8")
                    state.api.request("DELETE", "/api/v1/backups/$encoded")
                }
            },
            onDismiss = { deleteBackup = null }
        )
    }

    if (confirmLogout) {
        ConfirmDialog(
            title = strings.logoutTitle,
            body = accountEmail,
            confirmLabel = strings.logout,
            strings = strings,
            onConfirm = {
                confirmLogout = false
                state.logout()
            },
            onDismiss = { confirmLogout = false }
        )
    }
}
