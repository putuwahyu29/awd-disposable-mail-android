package com.awd.disposablemail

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray

/**
 * Buat alias persis CreateAliasSheet web, untuk satu jenis:
 * pilihan Acak/Kustom di kedua jenis; mode Kustom mengisi prefix sendiri;
 * alias permanen memilih alamat penerusan dari daftar Pengaturan (wajib);
 * email sementara memilih durasi 15 menit/1 jam/24 jam/7 hari.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(state: AppState, type: String) {
    val strings = state.strings
    val isDisposable = type == "disposable"
    var custom by remember { mutableStateOf(false) } // false=Acak, true=Kustom
    var prefix by remember { mutableStateOf("") }
    var forwarding by remember { mutableStateOf("") }
    var fwdOptions by remember { mutableStateOf<List<String>>(emptyList()) }
    var fwdLoaded by remember { mutableStateOf(isDisposable) }
    var duration by remember { mutableStateOf(1440) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val domain = state.aliases.firstOrNull()?.domain

    LaunchedEffect(Unit) {
        if (!isDisposable) {
            try {
                val json = state.api.request("GET", "/api/v1/forwarding-addresses")
                fwdOptions = parseForwarding(json.optJSONArray("data") ?: JSONArray())
                    .map { it.email }
                if (fwdOptions.isNotEmpty()) forwarding = fwdOptions.first()
            } catch (e: Exception) {
                error = friendlyError(e, strings)
            } finally {
                fwdLoaded = true
            }
        }
    }

    fun back() {
        state.screen = if (isDisposable) Screen.Disposable else Screen.Aliases
    }

    fun submit() {
        when {
            custom && !isValidPrefix(prefix.trim().lowercase()) ->
                error = strings.invalidPrefix
            !isDisposable && forwarding.isBlank() ->
                error = strings.createNoForwarding
            else -> {
                busy = true
                error = null
                state.scope.launch {
                    try {
                        val body = buildCreateAliasPayload(
                            type = type,
                            custom = custom,
                            prefix = prefix,
                            forwardingAddress = forwarding,
                            durationMinutes = duration
                        )
                        val json = state.api.request("POST", "/api/v1/aliases", body)
                        val created = parseAlias(json.getJSONObject("data"))
                        state.toast(strings.createdToast(created.address))
                        if (isDisposable) state.selectedTempId = created.id
                        state.loadAliases()
                        back()
                    } catch (e: Exception) {
                        error = friendlyError(e, strings)
                    } finally {
                        busy = false
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    if (isDisposable) strings.tempGenerate else strings.createAlias,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = { back() }) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null
                    )
                }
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
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isDisposable) Icons.Filled.Timer
                                else Icons.Filled.AlternateEmail,
                                contentDescription = null,
                                tint = if (isDisposable) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                if (isDisposable) strings.tempPageTitle
                                else strings.permanentAlias,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            when {
                                isDisposable && custom -> strings.customHelpTemp
                                isDisposable -> strings.randomHelpTemp
                                custom -> strings.customHelpPermanent
                                else -> strings.randomHelpPermanent
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Acak / Kustom seperti web
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !custom,
                                onClick = { custom = false; error = null },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = 0, count = 2
                                )
                            ) { Text(strings.createRandom) }
                            SegmentedButton(
                                selected = custom,
                                onClick = { custom = true; error = null },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = 1, count = 2
                                )
                            ) { Text(strings.createCustom) }
                        }

                        if (custom) {
                            OutlinedTextField(
                                value = prefix,
                                onValueChange = { prefix = it.lowercase() },
                                label = { Text(strings.createPrefix) },
                                placeholder = { Text("shop-alerts") },
                                suffix = { if (domain != null) Text("@$domain") },
                                supportingText = {
                                    Text(
                                        if (prefix.isNotBlank() && domain != null) {
                                            "${prefix.trim().lowercase()}@$domain"
                                        } else strings.prefixHelp
                                    )
                                },
                                isError = prefix.isNotBlank() &&
                                    !isValidPrefix(prefix.trim().lowercase()),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (!isDisposable) {
                            when {
                                !fwdLoaded -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        Modifier.size(20.dp), strokeWidth = 2.dp
                                    )
                                    Text(strings.loading)
                                }
                                fwdOptions.isEmpty() -> {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement =
                                                Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Warning,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme
                                                    .onTertiaryContainer
                                            )
                                            Text(
                                                strings.createNoForwarding,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme
                                                    .onTertiaryContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { state.screen = Screen.Settings },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(strings.goToSettings) }
                                }
                                else -> ForwardingDropdown(
                                    options = fwdOptions,
                                    selected = forwarding,
                                    label = strings.createForwarding
                                ) { forwarding = it }
                            }
                        }

                        if (isDisposable) {
                            Text(
                                strings.duration,
                                style = MaterialTheme.typography.labelLarge
                            )
                            DurationChips(duration, strings) { duration = it }
                        }

                        if (error != null) {
                            ErrorBox(error!!, strings)
                        }

                        Button(
                            onClick = { submit() },
                            enabled = !busy &&
                                (isDisposable || forwarding.isNotBlank()) &&
                                (!custom || prefix.isNotBlank()),
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(strings.createSaving)
                            } else {
                                Text(strings.createSubmit)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
