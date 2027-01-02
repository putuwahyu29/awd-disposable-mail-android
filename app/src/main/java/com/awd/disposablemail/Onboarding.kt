package com.awd.disposablemail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Alur awal dua langkah:
 * 1) Hubungkan server — alamat dimasukkan, dicek /health, Lanjut hanya
 *    aktif sesudah server terbukti aktif.
 * 2) Masuk — email + kata sandi pada server yang sudah terhubung.
 */

@Composable
private fun OnboardingScaffold(
    state: AppState,
    step: Int,
    content: @Composable () -> Unit,
) {
    val strings = state.strings
    CenteredContent {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LogoMark(76)
            Spacer(Modifier.height(16.dp))
            Text(
                strings.appName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                strings.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            // Indikator langkah 1-2
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepDot(active = step >= 1, done = step > 1, number = "1")
                Surface(
                    color = if (step > 1) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(width = 36.dp, height = 3.dp)
                ) {}
                StepDot(active = step >= 2, done = false, number = "2")
                Spacer(Modifier.size(4.dp))
                Text(
                    "${strings.stepOf} $step/2",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(20.dp))
            content()
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = {
                    state.lang = "id"; state.prefs.language = "id"
                }) {
                    Text(
                        "Indonesia",
                        fontWeight = if (state.lang == "id") FontWeight.Bold
                        else FontWeight.Normal
                    )
                }
                TextButton(onClick = {
                    state.lang = "en"; state.prefs.language = "en"
                }) {
                    Text(
                        "English",
                        fontWeight = if (state.lang == "en") FontWeight.Bold
                        else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun StepDot(active: Boolean, done: Boolean, number: String) {
    Surface(
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(28.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (done) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    number,
                    color = if (active) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Langkah 1: masukkan alamat server, cek, baru lanjut. */
@Composable
fun ServerSetupScreen(state: AppState) {
    val strings = state.strings
    var server by remember { mutableStateOf(state.prefs.serverUrl) }
    var check by remember { mutableStateOf(ServerCheck.IDLE) }
    var normalized by remember { mutableStateOf<String?>(null) }

    fun runCheck(raw: String) {
        val (initial, url) = classifyServerInput(raw)
        check = initial
        normalized = url
        if (initial == ServerCheck.CHECKING && url != null) {
            state.scope.launch {
                val result = serverCheckFromHealth(state.api.healthStatus(url))
                // Abaikan hasil bila alamat sudah diubah selama pengecekan.
                if (normalizeServerUrl(server) == url) {
                    check = result
                    if (result == ServerCheck.ACTIVE) {
                        state.prefs.serverUrl = url
                        state.prefs.serverVerified = true
                    }
                }
            }
        }
    }

    // Cek otomatis sesudah alamat selesai diketik (atau saat layar dibuka
    // dengan alamat terakhir), supaya status selalu jujur.
    LaunchedEffect(server) {
        if (server.isBlank()) {
            check = ServerCheck.IDLE
            normalized = null
        } else {
            delay(650)
            runCheck(server)
        }
    }

    OnboardingScaffold(state, step = 1) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    strings.stepServerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    strings.stepServerHelp,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = server,
                    onValueChange = { server = it },
                    label = { Text(strings.serverAddress) },
                    placeholder = { Text(strings.serverHint) },
                    leadingIcon = { Icon(Icons.Filled.Dns, contentDescription = null) },
                    singleLine = true,
                    isError = check == ServerCheck.INVALID ||
                        check == ServerCheck.NOT_SERVER ||
                        check == ServerCheck.UNREACHABLE,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { runCheck(server) }),
                    modifier = Modifier.fillMaxWidth()
                )
                ServerStatusRow(check, strings)
                Button(
                    onClick = {
                        val url = normalized ?: normalizeServerUrl(server)
                        if (url != null && check == ServerCheck.ACTIVE) {
                            state.prefs.serverUrl = url
                            state.prefs.serverVerified = true
                            state.screen = Screen.Login(url)
                        }
                    },
                    enabled = check == ServerCheck.ACTIVE,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(strings.continueLabel, style = MaterialTheme.typography.titleSmall)
                }
                if (check != ServerCheck.ACTIVE && server.isNotBlank()) {
                    TextButton(
                        onClick = { runCheck(server) },
                        enabled = check != ServerCheck.CHECKING,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.checkServer) }
                }
            }
        }
    }
}

@Composable
private fun ServerStatusRow(check: ServerCheck, strings: L) {
    when (check) {
        ServerCheck.IDLE -> StatusLine(
            icon = null,
            text = strings.serverCheckHintIdle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ServerCheck.CHECKING -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(
                strings.checkingServer,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ServerCheck.ACTIVE -> StatusLine(
            icon = Icons.Filled.CloudDone,
            text = strings.serverActive,
            color = MaterialTheme.colorScheme.primary,
            bold = true
        )
        ServerCheck.INVALID -> StatusLine(
            icon = Icons.Filled.Error,
            text = strings.invalidServerHint,
            color = MaterialTheme.colorScheme.error
        )
        ServerCheck.NOT_SERVER -> StatusLine(
            icon = Icons.Filled.CloudOff,
            text = strings.notServerHint,
            color = MaterialTheme.colorScheme.error
        )
        ServerCheck.UNREACHABLE -> StatusLine(
            icon = Icons.Filled.CloudOff,
            text = strings.serverUnreachableHint,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun StatusLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    text: String,
    color: Color,
    bold: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Langkah 2: masuk dengan email + kata sandi pada server terhubung. */
@Composable
fun SignInScreen(state: AppState, serverUrl: String) {
    val strings = state.strings
    var email by remember { mutableStateOf(state.prefs.lastEmail) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun doLogin() {
        when {
            email.isBlank() || password.isEmpty() -> error = strings.fillEmailPassword
            !isValidEmail(email.trim()) -> error = strings.invalidEmail
            else -> {
                busy = true
                error = null
                state.scope.launch {
                    try {
                        val s = state.api.login(
                            serverUrl, email.trim().lowercase(), password
                        )
                        password = ""
                        state.prefs.lastEmail = s.email
                        state.onLoggedIn(s)
                    } catch (e: ApiException) {
                        error = when {
                            e.code == 401 -> strings.invalidCredentials
                            e.code == 429 -> strings.tooManyAttempts
                            else -> friendlyError(e, strings)
                        }
                    } catch (e: Exception) {
                        error = friendlyError(e, strings)
                    } finally {
                        busy = false
                    }
                }
            }
        }
    }

    OnboardingScaffold(state, step = 2) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    strings.signInTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    strings.signInHelp,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Chip server terhubung + ganti server
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                strings.serverConnected,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                serverUrl,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { state.screen = Screen.ServerSetup }) {
                            Text(strings.changeServer)
                        }
                    }
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.email) },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(strings.password) },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { doLogin() }),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Filled.VisibilityOff
                                else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) strings.hidePassword
                                else strings.showPassword
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            error!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = { doLogin() },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(strings.loggingIn)
                    } else {
                        Text(strings.login, style = MaterialTheme.typography.titleSmall)
                    }
                }
                TextButton(
                    onClick = { state.screen = Screen.ServerSetup },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(strings.changeServer)
                }
            }
        }
    }
}
