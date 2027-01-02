package com.awd.disposablemail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * Dua halaman utama mengikuti versi web:
 * - Alias: hanya alias permanen + statistik + buat/kelola alias.
 * - Email Sementara: hanya sesi disposable aktif, alamat terpilih besar,
 *   dan inbox-nya di halaman yang sama.
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageTopBar(state: AppState, title: String, onRefresh: () -> Unit) {
    val strings = state.strings
    TopAppBar(
        title = {
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                state.session?.let {
                    Text(
                        it.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = onRefresh) {
                Icon(Icons.Filled.Refresh, contentDescription = strings.refresh)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

/** Ringkasan satu kartu, dua angka relevan, tanpa menduplikasi judul halaman. */
@Composable
private fun SummaryStrip(
    leftIcon: ImageVector,
    leftValue: String,
    leftLabel: String,
    rightIcon: ImageVector,
    rightValue: String,
    rightLabel: String,
    accent: Color,
) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SummaryMetric(leftIcon, leftValue, leftLabel, accent, Modifier.weight(1f))
            Box(
                Modifier.width(1.dp).height(42.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.width(18.dp))
            SummaryMetric(rightIcon, rightValue, rightLabel, accent, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryMetric(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = accent.copy(alpha = 0.16f)) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AliasesScreen(state: AppState) {
    val strings = state.strings
    var query by remember { mutableStateOf("") }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        if (state.aliases.isEmpty() && !state.aliasesLoading) state.loadAliases()
        while (true) {
            delay(30000)
            now = System.currentTimeMillis()
        }
    }

    // Halaman Alias web hanya berisi alias permanen.
    val aliases = aliasesOfType(state.aliases, "permanent")
    val filtered = aliases.filter { a ->
        query.isBlank() || a.address.contains(query.trim(), ignoreCase = true)
    }

    Column(Modifier.fillMaxSize()) {
        PageTopBar(state, strings.tabAliases) { state.loadAliases() }
        CenteredContent(Modifier.weight(1f)) {
            PullToRefreshBox(
                isRefreshing = state.aliasesLoading,
                onRefresh = { state.loadAliases() },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    // Padding bawah cukup agar FAB tidak menutupi kartu terakhir.
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item {
                        SummaryStrip(
                            leftIcon = Icons.Filled.AlternateEmail,
                            leftValue = aliases.count { it.isActive }.toString(),
                            leftLabel = strings.statsTotalAliases,
                            rightIcon = Icons.Filled.Inbox,
                            rightValue = aliases.sumOf { it.emailCount }.toString(),
                            rightLabel = strings.statsReceived,
                            accent = MaterialTheme.colorScheme.primary
                        )
                        val forwarded = aliases.sumOf { it.forwardedCount }
                        val blocked = aliases.sumOf { it.blockedCount }
                        if (forwarded > 0 || blocked > 0) {
                            Row(
                                Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (forwarded > 0) {
                                    StatusPill(
                                        "$forwarded ${strings.statsForwarded}",
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (blocked > 0) {
                                    StatusPill(
                                        "$blocked ${strings.statsBlocked}",
                                        MaterialTheme.colorScheme.errorContainer,
                                        MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                    if (aliases.size > 3) {
                        item {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text(strings.searchAlias) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Search, contentDescription = null)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (state.aliasesError != null) {
                        item {
                            ErrorBox(state.aliasesError!!, strings) { state.loadAliases() }
                        }
                    }
                    if (state.aliasesLoading && aliases.isEmpty()) {
                        item { LoadingBox() }
                    }
                    if (filtered.isEmpty() && !state.aliasesLoading) {
                        item {
                            if (aliases.isEmpty()) {
                                EmptyState(
                                    strings.noPermanentAliasYet,
                                    strings.noPermanentAliasHint,
                                    icon = Icons.Filled.AlternateEmail,
                                    actionLabel = strings.createAlias,
                                    onAction = {
                                        state.screen = Screen.Create("permanent")
                                    }
                                )
                            } else {
                                EmptyState(
                                    strings.noSearchResult,
                                    icon = Icons.Filled.Search
                                )
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { alias ->
                        AliasCard(state, alias, now)
                    }
                }
            }
        }
    }
}

@Composable
private fun AliasCard(state: AppState, alias: Alias, now: Long) {
    val strings = state.strings
    val context = LocalContext.current
    var showManage by remember { mutableStateOf(false) }
    val unread = state.unreadByAlias[alias.id] ?: 0

    Card(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clickable { state.screen = Screen.Inbox(alias.id) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = if (alias.isActive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.AlternateEmail,
                        contentDescription = null,
                        tint = if (alias.isActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    alias.address,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (alias.isActive) {
                        StatusPill(
                            strings.active,
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        StatusPill(
                            strings.inactive,
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (unread > 0) {
                        StatusPill(
                            "$unread ${strings.unread}",
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Text(
                        "${alias.emailCount} ${strings.emails}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                alias.forwardingAddress?.let { target ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Forward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            target,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Column {
                IconButton(onClick = {
                    copyToClipboard(context, alias.address, strings.copied)
                    state.toast(strings.copied)
                }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = strings.copy)
                }
                IconButton(onClick = { showManage = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = strings.manageAlias)
                }
            }
        }
    }

    if (showManage) {
        AliasManageSheet(state, alias, now) { showManage = false }
    }
}

/** Kelola alias seperti AliasManageSheet web. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AliasManageSheet(state: AppState, alias: Alias, now: Long, onClose: () -> Unit) {
    val strings = state.strings
    val context = LocalContext.current
    var forwarding by remember(alias.id) {
        mutableStateOf(alias.forwardingAddress ?: "")
    }
    var forwardingEnabled by remember(alias.id) {
        mutableStateOf(alias.forwardingEnabled)
    }
    var aliasActive by remember(alias.id) { mutableStateOf(alias.isActive) }
    var fwdOptions by remember(alias.id) { mutableStateOf<List<String>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(alias.id) {
        if (!alias.isDisposable) {
            try {
                val json = state.api.request("GET", "/api/v1/forwarding-addresses")
                fwdOptions = parseForwarding(json.optJSONArray("data") ?: JSONArray())
                    .map { it.email }
                if (forwarding.isBlank() && fwdOptions.isNotEmpty()) {
                    forwarding = fwdOptions.first()
                }
            } catch (e: Exception) {
                // Pilihan kosong: kolom teks bebas seperti web.
            }
        }
    }

    fun act(closeAfter: Boolean = false, block: suspend () -> Unit) {
        busy = true
        error = null
        state.scope.launch {
            try {
                block()
                state.loadAliases()
                if (closeAfter) onClose()
            } catch (e: Exception) {
                error = friendlyError(e, strings)
            } finally {
                busy = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                strings.settings.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                alias.address,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (aliasActive) strings.aliasActiveLabel
                    else strings.aliasInactiveLabel,
                    Modifier.weight(1f),
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = aliasActive,
                    enabled = !busy && alias.status != "expired",
                    onCheckedChange = { next ->
                        aliasActive = next
                        act {
                            state.api.request(
                                "PUT", "/api/v1/aliases/${alias.id}",
                                JSONObject().put(
                                    "status", if (next) "active" else "inactive"
                                )
                            )
                        }
                    }
                )
            }

            if (!alias.isDisposable) {
                if (fwdOptions.isEmpty()) {
                    OutlinedTextField(
                        value = forwarding,
                        onValueChange = { forwarding = it.lowercase() },
                        label = { Text(strings.createForwarding) },
                        placeholder = { Text("email@example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    ForwardingDropdown(
                        options = fwdOptions,
                        selected = forwarding,
                        label = strings.createForwarding
                    ) { forwarding = it }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (forwardingEnabled) strings.forwardingActive
                        else strings.forwardingPaused,
                        Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = forwardingEnabled,
                        enabled = !busy,
                        onCheckedChange = { next ->
                            forwardingEnabled = next
                            act {
                                state.api.request(
                                    "PUT", "/api/v1/aliases/${alias.id}",
                                    JSONObject().put("forwardingEnabled", next)
                                )
                            }
                        }
                    )
                }
            }

            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }

            OutlinedButton(
                onClick = {
                    copyToClipboard(context, alias.address, strings.copied)
                    state.toast(strings.copied)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(strings.copy)
            }
            OutlinedButton(
                onClick = {
                    onClose()
                    state.screen = Screen.Inbox(alias.id)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Filled.Inbox,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(strings.viewInbox)
            }
            if (!alias.isDisposable) {
                Button(
                    onClick = {
                        val value = forwarding.trim()
                        if (value.isNotEmpty() && !isValidEmail(value)) {
                            error = strings.invalidForwarding
                        } else {
                            act(closeAfter = true) {
                                state.api.request(
                                    "PUT", "/api/v1/aliases/${alias.id}",
                                    JSONObject()
                                        .put("forwardingAddress", value)
                                        .put("forwardingEnabled", forwardingEnabled)
                                )
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(strings.manageSaveAlias) }
            }
            OutlinedButton(
                onClick = { confirmDelete = true },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    if (alias.isDisposable) strings.manageDeleteDisposable
                    else strings.manageDeleteAlias,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = if (alias.isDisposable) strings.deleteTempTitle
            else strings.deleteAliasTitle,
            body = "${alias.address}\n\n${strings.deleteAliasBody}",
            confirmLabel = strings.delete,
            strings = strings,
            onConfirm = {
                confirmDelete = false
                act(closeAfter = true) {
                    state.api.request("DELETE", "/api/v1/aliases/${alias.id}")
                    if (state.selectedTempId == alias.id) state.selectedTempId = null
                }
            },
            onDismiss = { confirmDelete = false }
        )
    }

}

/** Dropdown alamat penerusan (ExposedDropdownMenu Material 3). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForwardingDropdown(
    options: List<String>,
    selected: String,
    label: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.material3.ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(
                    expanded = expanded
                )
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** Halaman Email Sementara seperti DisposablePage web. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisposableScreen(state: AppState) {
    val strings = state.strings
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var emails by remember { mutableStateOf<List<MessageMeta>>(emptyList()) }
    var loadingMail by remember { mutableStateOf(false) }
    var mailError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<Alias?>(null) }
    var manageAlias by remember { mutableStateOf<Alias?>(null) }

    // Hanya sesi aktif, seperti web.
    val active = activeDisposableAliases(state.aliases)
    val selected = active.firstOrNull { it.id == state.selectedTempId }
        ?: active.firstOrNull()
    val filtered = active.filter { a ->
        query.isBlank() || a.address.contains(query.trim(), ignoreCase = true)
    }

    fun loadEmails(alias: Alias) {
        loadingMail = true
        state.scope.launch {
            try {
                val json = state.api.request(
                    "GET", "/api/v1/aliases/${alias.id}/messages?page=1&perPage=50"
                )
                emails = parseMessages(json.optJSONArray("data") ?: JSONArray())
                    .map { if (it.aliasId.isBlank()) it.copy(aliasId = alias.id) else it }
                state.unreadByAlias[alias.id] = emails.count { !it.isRead }
                mailError = null
            } catch (e: Exception) {
                mailError = friendlyError(e, strings)
            } finally {
                loadingMail = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (state.aliases.isEmpty() && !state.aliasesLoading) state.loadAliases()
        while (true) {
            delay(30000)
            now = System.currentTimeMillis()
        }
    }
    LaunchedEffect(selected?.id) {
        emails = emptyList()
        selected?.let { loadEmails(it) }
    }

    Column(Modifier.fillMaxSize()) {
        PageTopBar(state, strings.tempPageTitle) {
            state.loadAliases()
            selected?.let { loadEmails(it) }
        }
        CenteredContent(Modifier.weight(1f)) {
            PullToRefreshBox(
                isRefreshing = state.aliasesLoading || loadingMail,
                onRefresh = {
                    state.loadAliases()
                    selected?.let { loadEmails(it) }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (state.aliasesError != null) {
                        item {
                            ErrorBox(state.aliasesError!!, strings) { state.loadAliases() }
                        }
                    }
                    if (state.aliasesLoading && active.isEmpty()) {
                        item { LoadingBox() }
                    } else if (active.isEmpty()) {
                        item {
                            EmptyState(
                                strings.tempNoSession,
                                strings.tempNoSessionHint,
                                icon = Icons.Filled.Timer,
                                actionLabel = strings.tempGenerate,
                                onAction = {
                                    state.screen = Screen.Create("disposable")
                                }
                            )
                        }
                    } else {
                        item {
                            SummaryStrip(
                                leftIcon = Icons.Filled.Timer,
                                leftValue = active.size.toString(),
                                leftLabel = strings.summaryDisposable,
                                rightIcon = Icons.Filled.Inbox,
                                rightValue = aliasesOfType(state.aliases, "disposable")
                                    .sumOf { it.emailCount }.toString(),
                                rightLabel = strings.summaryTotal,
                                accent = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (selected != null) {
                            item {
                                Card(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor =
                                            MaterialTheme.colorScheme.surfaceContainer
                                    ),
                                    elevation = CardDefaults.cardElevation(
                                        defaultElevation = 0.dp
                                    )
                                ) {
                                    Column(
                                        Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(
                                                strings.activeAddress,
                                                MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Spacer(Modifier.weight(1f))
                                            IconButton(
                                                onClick = { manageAlias = selected }
                                            ) {
                                                Icon(
                                                    Icons.Filled.MoreVert,
                                                    contentDescription = strings.manageTemp,
                                                    tint = MaterialTheme.colorScheme
                                                        .onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            selected.address,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        remainingMillis(selected.expiresAt, now)?.let { rem ->
                                            Row(
                                                verticalAlignment =
                                                    Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Filled.Schedule,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    formatRemaining(rem, strings.lang),
                                                    style = MaterialTheme.typography
                                                        .bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme
                                                        .onSurfaceVariant
                                                )
                                            }
                                            val createdMs =
                                                parseIsoToMillis(selected.createdAt)
                                            val expiresMs =
                                                parseIsoToMillis(selected.expiresAt)
                                            if (createdMs != null && expiresMs != null &&
                                                expiresMs > createdMs
                                            ) {
                                                LinearProgressIndicator(
                                                    progress = {
                                                        (rem.toFloat() /
                                                            (expiresMs - createdMs)
                                                                .toFloat())
                                                            .coerceIn(0f, 1f)
                                                    },
                                                    modifier = Modifier.fillMaxWidth()
                                                        .height(6.dp),
                                                    color = MaterialTheme.colorScheme
                                                        .primary,
                                                    trackColor = MaterialTheme
                                                        .colorScheme.surfaceContainerHighest
                                                )
                                            }
                                        }
                                        Row(
                                            horizontalArrangement =
                                                Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = {
                                                    copyToClipboard(
                                                        context, selected.address,
                                                        strings.copied
                                                    )
                                                    state.toast(strings.copied)
                                                },
                                                colors = androidx.compose.material3
                                                    .ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme
                                                            .colorScheme.primary,
                                                        contentColor = MaterialTheme
                                                            .colorScheme.onPrimary
                                                    ),
                                                modifier = Modifier.height(46.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.ContentCopy,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.size(6.dp))
                                                Text(strings.copy)
                                            }
                                            Spacer(Modifier.weight(1f))
                                            IconButton(
                                                onClick = {
                                                    confirmDelete = selected
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = strings.delete,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val otherSessions = filtered.filter { it.id != selected?.id }
                        if (otherSessions.isNotEmpty()) {
                            item {
                                Text(
                                    strings.otherSessions,
                                    Modifier.padding(
                                        start = 20.dp, end = 16.dp,
                                        top = 14.dp, bottom = 4.dp
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            item {
                                Card(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme
                                            .surfaceContainerLow
                                    ),
                                    elevation = CardDefaults.cardElevation(
                                        defaultElevation = 0.dp
                                    )
                                ) {
                                    Column {
                                        otherSessions.forEachIndexed { index, alias ->
                                            if (index > 0) {
                                                HorizontalDivider(
                                                    Modifier.padding(start = 64.dp),
                                                    color = MaterialTheme.colorScheme
                                                        .outlineVariant
                                                )
                                            }
                                            ListItem(
                                                modifier = Modifier.clickable {
                                                    state.selectedTempId = alias.id
                                                },
                                                colors = ListItemDefaults.colors(
                                                    containerColor = Color.Transparent
                                                ),
                                                headlineContent = {
                                                    Text(
                                                        alias.address,
                                                        fontWeight = FontWeight.SemiBold,
                                                        style = MaterialTheme.typography
                                                            .bodyLarge,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                supportingContent = {
                                                    Text(
                                                        remainingMillis(
                                                            alias.expiresAt, now
                                                        )?.let {
                                                            formatRemaining(
                                                                it, strings.lang
                                                            )
                                                        } ?: "",
                                                        style = MaterialTheme.typography
                                                            .bodySmall,
                                                        color = MaterialTheme.colorScheme
                                                            .onSurfaceVariant
                                                    )
                                                },
                                                leadingContent = {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme
                                                            .surfaceContainerHigh
                                                    ) {
                                                        Box(
                                                            Modifier.size(40.dp),
                                                            contentAlignment =
                                                                Alignment.Center
                                                        ) {
                                                            Icon(
                                                                Icons.Filled.Timer,
                                                                contentDescription = null,
                                                                tint = MaterialTheme
                                                                    .colorScheme
                                                                    .primary,
                                                                modifier = Modifier
                                                                    .size(20.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                trailingContent = {
                                                    IconButton(onClick = {
                                                        confirmDelete = alias
                                                    }) {
                                                        Icon(
                                                            Icons.Filled.Delete,
                                                            contentDescription =
                                                                strings.delete,
                                                            tint = MaterialTheme
                                                                .colorScheme.error
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (selected != null) {
                            item {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 16.dp, end = 8.dp,
                                            top = 12.dp, bottom = 4.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        strings.inboxTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { loadEmails(selected) }) {
                                        Icon(
                                            Icons.Filled.Refresh,
                                            contentDescription = strings.refresh
                                        )
                                    }
                                }
                            }
                            if (mailError != null) {
                                item {
                                    ErrorBox(mailError!!, strings) {
                                        loadEmails(selected)
                                    }
                                }
                            }
                            if (loadingMail && emails.isEmpty()) {
                                item { LoadingBox() }
                            } else if (emails.isEmpty() && mailError == null) {
                                item {
                                    Card(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme
                                                .surfaceContainerLow
                                        ),
                                        elevation = CardDefaults.cardElevation(
                                            defaultElevation = 0.dp
                                        )
                                    ) {
                                        EmptyState(
                                            strings.tempNoEmails,
                                            strings.tempNoEmailsHint,
                                            icon = Icons.Filled.Inbox
                                        )
                                    }
                                }
                            }
                            items(emails, key = { it.id }) { msg ->
                                MessageRow(state, msg, showAliasLabel = false) {
                                    state.screen = Screen.Message(
                                        selected.id, msg.id, origin = "temp"
                                    )
                                }
                                HorizontalDivider(
                                    Modifier.padding(start = 76.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { alias ->
        ConfirmDialog(
            title = strings.deleteTempTitle,
            body = alias.address,
            confirmLabel = strings.delete,
            strings = strings,
            onConfirm = {
                confirmDelete = null
                state.scope.launch {
                    try {
                        state.api.request("DELETE", "/api/v1/aliases/${alias.id}")
                        if (state.selectedTempId == alias.id) {
                            state.selectedTempId = null
                        }
                        state.loadAliases()
                    } catch (e: Exception) {
                        state.toast(friendlyError(e, strings))
                    }
                }
            },
            onDismiss = { confirmDelete = null }
        )
    }
    manageAlias?.let { alias ->
        AliasManageSheet(state, alias, now) { manageAlias = null }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)
@Composable
fun DurationChips(selected: Int, strings: L, onSelect: (Int) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        DISPOSABLE_DURATIONS.forEach { minutes ->
            FilterChip(
                selected = selected == minutes,
                onClick = { onSelect(minutes) },
                label = { Text(durationLabel(minutes, strings.lang)) }
            )
        }
    }
}
