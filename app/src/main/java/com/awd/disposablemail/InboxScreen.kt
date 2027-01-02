package com.awd.disposablemail

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

/** Baris pesan ala aplikasi email Material: avatar, pengirim, subjek, waktu. */
@Composable
fun MessageRow(
    state: AppState,
    msg: MessageMeta,
    showAliasLabel: Boolean,
    onClick: () -> Unit,
) {
    val strings = state.strings
    val now = System.currentTimeMillis()
    val alias = if (showAliasLabel) state.aliasById(msg.aliasId) else null
    ListItem(
        modifier = Modifier.clickable { onClick() },
        colors = ListItemDefaults.colors(
            containerColor = if (msg.isRead) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        leadingContent = { AvatarCircle(msg.from, 44) },
        headlineContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    senderDisplayName(msg.from),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (msg.isRead) FontWeight.Normal else FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!msg.isRead) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(9.dp)
                    ) {}
                    Spacer(Modifier.size(8.dp))
                }
                Text(
                    formatRelativeTime(msg.receivedAt, now, strings.lang),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (msg.isRead) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary,
                    fontWeight = if (msg.isRead) FontWeight.Normal else FontWeight.Bold
                )
            }
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    msg.subject.ifBlank { strings.noSubject },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (msg.isRead) FontWeight.Normal else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (alias != null) {
                        StatusPill(
                            alias.address,
                            if (alias.isDisposable) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            if (alias.isDisposable) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                    if (msg.hasAttachments) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.AttachFile,
                                contentDescription = strings.attachments,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${msg.attachmentCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    )
}

private fun dayGroupLabel(iso: String, strings: L): String {
    val t = parseIsoToMillis(iso) ?: return strings.earlier
    val cal = Calendar.getInstance()
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    cal.timeInMillis = t
    return when {
        t >= today.timeInMillis -> strings.today
        t >= today.timeInMillis - 24 * 3600_000L -> strings.yesterday
        else -> strings.earlier
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(state: AppState, aliasId: String) {
    val strings = state.strings
    val alias = state.aliasById(aliasId)
    var messages by remember(aliasId) { mutableStateOf<List<MessageMeta>>(emptyList()) }
    var loading by remember(aliasId) { mutableStateOf(false) }
    var error by remember(aliasId) { mutableStateOf<String?>(null) }
    var page by remember(aliasId) { mutableIntStateOf(1) }
    var totalPages by remember(aliasId) { mutableIntStateOf(1) }

    fun load(reset: Boolean) {
        val targetPage = if (reset) 1 else page + 1
        loading = true
        state.scope.launch {
            try {
                val json = state.api.request(
                    "GET", "/api/v1/aliases/$aliasId/messages?page=$targetPage&perPage=30"
                )
                val list = parseMessages(json.optJSONArray("data") ?: JSONArray())
                    .map { if (it.aliasId.isBlank()) it.copy(aliasId = aliasId) else it }
                messages = if (reset) list else messages + list
                page = targetPage
                totalPages = json.optJSONObject("pagination")?.optInt("totalPages", 1) ?: 1
                error = null
                state.unreadByAlias[aliasId] = messages.count { !it.isRead }
            } catch (e: Exception) {
                error = friendlyError(e, strings)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(aliasId) { load(true) }


    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(strings.inbox, fontWeight = FontWeight.Bold)
                    alias?.let {
                        Text(
                            it.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = {
                    state.screen = if (alias?.isDisposable == true) {
                        Screen.Disposable
                    } else Screen.Aliases
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
            },
            actions = {
                if (alias != null) CopyButton(alias.address, strings) { state.toast(it) }
                IconButton(onClick = { load(true) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = strings.refresh)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
        CenteredContent(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize()) {
                PullToRefreshBox(
                    isRefreshing = loading,
                    onRefresh = { load(true) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        if (error != null) {
                            item { ErrorBox(error!!, strings) { load(true) } }
                        }
                        if (loading && messages.isEmpty()) {
                            item { LoadingBox() }
                        }
                        if (messages.isEmpty() && !loading && error == null) {
                            item {
                                EmptyState(
                                    strings.noMessages,
                                    icon = Icons.Filled.Inbox
                                )
                            }
                        }
                        items(messages, key = { it.id }) { msg ->
                            MessageRow(state, msg, showAliasLabel = false) {
                                state.screen = Screen.Message(aliasId, msg.id)
                            }
                            HorizontalDivider(
                                Modifier.padding(start = 76.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                        if (page < totalPages) {
                            item {
                                Box(
                                    Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedButton(
                                        onClick = { load(false) },
                                        enabled = !loading
                                    ) { Text(strings.loadMore) }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageScreen(
    state: AppState,
    aliasId: String,
    messageId: String,
    origin: String = "inbox",
) {
    val strings = state.strings
    val context = LocalContext.current
    val alias = state.aliasById(aliasId)
    var detail by remember(messageId) { mutableStateOf<MessageDetail?>(null) }
    var loading by remember(messageId) { mutableStateOf(true) }
    var error by remember(messageId) { mutableStateOf<String?>(null) }
    var showHtml by remember(messageId) { mutableStateOf(false) }
    var loadImages by remember(messageId) { mutableStateOf(false) }
    var headerExpanded by remember(messageId) { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val bg = MaterialTheme.colorScheme.background
    val darkTheme = (0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue) < 0.5f

    fun back() {
        state.screen = if (origin == "temp") Screen.Disposable else Screen.Inbox(aliasId)
    }

    fun load() {
        loading = true
        state.scope.launch {
            try {
                val json = state.api.request(
                    "GET", "/api/v1/aliases/$aliasId/messages/$messageId"
                )
                detail = parseMessageDetail(json.getJSONObject("data"))
                // HTML sederhana tampil sebagai teks bertema aplikasi;
                // HTML kaya (tabel/gambar/gaya) tampil di WebView.
                showHtml = detail?.html?.let { !isSimpleHtml(it) } == true
                loadImages = false
                error = null
                val current = state.unreadByAlias[aliasId] ?: 0
                if (current > 0) state.unreadByAlias[aliasId] = current - 1
            } catch (e: Exception) {
                error = friendlyError(e, strings)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(messageId) { load() }

    val d = detail
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {},
            navigationIcon = {
                IconButton(onClick = { back() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
            },
            actions = {
                if (d != null) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = strings.delete)
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            if (showHtml && d.html?.let { hasRemoteImages(it) } == true &&
                                !loadImages
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.loadImages) },
                                    onClick = {
                                        loadImages = true
                                        menuOpen = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(strings.delete) },
                                onClick = {
                                    menuOpen = false
                                    confirmDelete = true
                                }
                            )
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
        CenteredContent(Modifier.weight(1f)) {
            when {
                loading -> LoadingBox()
                error != null -> ErrorBox(error!!, strings) { load() }
                d != null -> {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            d.meta.subject.ifBlank { strings.noSubject },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        // Header pengirim ringkas ala aplikasi email umum.
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { headerExpanded = !headerExpanded }
                        ) {
                            AvatarCircle(d.meta.from, 40)
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                val name = senderNameIfDistinct(d.meta.from)
                                Text(
                                    name ?: senderAddress(d.meta.from),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${strings.to.lowercase()}: ${d.meta.to}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (headerExpanded) 3 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (headerExpanded) {
                                    if (name != null) {
                                        Text(
                                            "${strings.from}: ${senderAddress(d.meta.from)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    parseIsoToMillis(d.meta.receivedAt)?.let {
                                        Text(
                                            formatDate(it, strings.lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Text(
                                formatRelativeTime(
                                    d.meta.receivedAt,
                                    System.currentTimeMillis(),
                                    strings.lang
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                if (headerExpanded) Icons.Filled.ExpandLess
                                else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Isi email menyatu dengan tema, tinggi mengikuti isi.
                        if (showHtml && d.html != null) {
                            if (hasRemoteImages(d.html) && !loadImages) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        strings.imagesBlocked,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { loadImages = true }) {
                                        Text(strings.loadImages)
                                    }
                                }
                            }
                            SafeHtmlView(
                                html = d.html,
                                darkTheme = darkTheme,
                                loadImages = loadImages
                            )
                        } else {
                            Text(
                                d.text ?: d.html?.let { stripHtml(it) } ?: "",
                                style = MaterialTheme.typography.bodyLarge,
                                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
                            )
                        }

                        if (d.attachments.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                "${strings.attachments} (${d.attachments.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            d.attachments.forEach { att ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        Modifier.padding(
                                            horizontal = 12.dp, vertical = 8.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Filled.AttachFile,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.size(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                att.filename,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${att.mimeType} · ${formatSize(att.size)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (d.meta.hasAttachments) {
                            Text(
                                "${strings.attachments}: ${d.meta.attachmentCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = strings.deleteMessageTitle,
            body = strings.deleteMessageBody,
            confirmLabel = strings.delete,
            strings = strings,
            onConfirm = {
                confirmDelete = false
                state.scope.launch {
                    try {
                        state.api.request(
                            "DELETE", "/api/v1/aliases/$aliasId/messages/$messageId"
                        )
                        state.loadAliases()
                        back()
                    } catch (e: Exception) {
                        state.toast(friendlyError(e, strings))
                    }
                }
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

/**
 * HTML email kaya di WebView aman: JavaScript mati, jaringan diblokir
 * sampai pengguna memilih Muat gambar, tinggi mengikuti isi (diukur
 * sesudah halaman selesai), dan latar menyatu tema aplikasi kecuali
 * email menentukan latarnya sendiri.
 */
@Composable
private fun SafeHtmlView(html: String, darkTheme: Boolean, loadImages: Boolean) {
    val context = LocalContext.current
    var heightDp by remember(html) { mutableIntStateOf(120) }
    val explicitBackground = remember(html) {
        val lower = html.lowercase()
        lower.contains("bgcolor") || lower.contains("background:")
    }
    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = false
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.blockNetworkLoads = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                isVerticalScrollBarEnabled = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url?.toString() ?: return true
                        if (url.startsWith("https://") || url.startsWith("http://") ||
                            url.startsWith("mailto:")
                        ) {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                )
                            } catch (e: Exception) {
                                // Tidak ada aplikasi pembuka; abaikan.
                            }
                        }
                        return true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        view?.post {
                            val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                                view.width, android.view.View.MeasureSpec.EXACTLY
                            )
                            val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                                0, android.view.View.MeasureSpec.UNSPECIFIED
                            )
                            view.measure(widthSpec, heightSpec)
                            val density = view.resources.displayMetrics.density
                            val measured = (view.measuredHeight / density).toInt()
                            if (measured > 0) {
                                heightDp = measured.coerceIn(48, 4000)
                            }
                        }
                    }
                }
            }
        },
        update = { webView ->
            val key = "${html.hashCode()}|$darkTheme|$loadImages"
            if (webView.tag != key) {
                webView.tag = key
                webView.settings.blockNetworkLoads = !loadImages
                val textColor = if (explicitBackground) "#111111"
                else if (darkTheme) "#e6e8eb" else "#1c1e21"
                val bodyBackground = if (explicitBackground) "#ffffff"
                else "transparent"
                val wrapped = """
                    <html><head>
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <style>
                      body { font-family: sans-serif; font-size: 15px;
                             line-height: 1.55; margin: 0; padding: 4px 0;
                             word-wrap: break-word; color: $textColor;
                             background: $bodyBackground; }
                      img { max-width: 100%; height: auto; }
                      table { max-width: 100%; }
                      a { color: #4c8dff; }
                    </style></head><body>$html</body></html>
                """.trimIndent()
                webView.loadDataWithBaseURL(null, wrapped, "text/html", "UTF-8", null)
            }
        }
    )
}

fun stripHtml(html: String): String =
    html.replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</p>"), "\n\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()

fun saveToDownloads(context: Context, filename: String, mimeType: String, bytes: ByteArray) {
    val safeName = filename.replace(Regex("[/\\\\]"), "_").ifBlank { "attachment" }
    if (Build.VERSION.SDK_INT >= 29) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, safeName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("MediaStore insert failed")
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
            ?: throw IllegalStateException("Cannot open output")
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    } else {
        @Suppress("DEPRECATION")
        val dir = Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_DOWNLOADS
        )
        dir.mkdirs()
        File(dir, safeName).writeBytes(bytes)
    }
}
