package com.awd.disposablemail

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class Alias(
    val id: String,
    val prefix: String,
    val domain: String,
    val type: String, // permanent | disposable
    val status: String, // active | inactive | expired
    val forwardingAddress: String?,
    val forwardingEnabled: Boolean,
    val expiresAt: String?,
    val createdAt: String,
    val emailCount: Int,
    val handledCount: Int = 0,
    val forwardedCount: Int = 0,
    val repliedCount: Int = 0,
    val blockedCount: Int = 0,
) {
    val address: String get() = "$prefix@$domain"
    val isDisposable: Boolean get() = type == "disposable"
    val isActive: Boolean get() = status == "active"
}

data class MessageMeta(
    val id: String,
    val aliasId: String,
    val messageId: String,
    val from: String,
    val to: String,
    val subject: String,
    val receivedAt: String,
    val size: Long,
    val hasAttachments: Boolean,
    val attachmentCount: Int,
    val isSuspicious: Boolean,
    val suspiciousReason: String?,
    val isRead: Boolean,
)

data class AttachmentInfo(
    val id: String,
    val filename: String,
    val mimeType: String,
    val size: Long,
)

data class MessageDetail(
    val meta: MessageMeta,
    val html: String?,
    val text: String?,
    val attachments: List<AttachmentInfo>,
)

data class SessionInfo(
    val id: String,
    val deviceName: String?,
    val ipAddress: String?,
    val lastActive: String,
    val createdAt: String,
    val current: Boolean,
)

data class ForwardingAddress(val id: String, val email: String)

data class WebhookInfo(
    val id: String,
    val url: String,
    val createdAt: String,
    val failureCount: Int,
)

data class BackupInfo(
    val key: String,
    val name: String,
    val size: Long,
    val createdAt: String,
)

data class PasskeyInfo(
    val id: String,
    val deviceName: String?,
    val createdAt: String,
)

private fun JSONObject.strOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).ifBlank { null }

fun parseAlias(o: JSONObject): Alias = Alias(
    id = o.optString("id"),
    prefix = o.optString("prefix"),
    domain = o.optString("domain"),
    type = o.optString("type", "permanent"),
    status = o.optString("status", "active"),
    forwardingAddress = o.strOrNull("forwardingAddress"),
    forwardingEnabled = o.optBoolean("forwardingEnabled", true),
    expiresAt = o.strOrNull("expiresAt"),
    createdAt = o.optString("createdAt"),
    emailCount = o.optInt("emailCount", 0),
    handledCount = o.optInt("handledCount", 0),
    forwardedCount = o.optInt("forwardedCount", 0),
    repliedCount = o.optInt("repliedCount", 0),
    blockedCount = o.optInt("blockedCount", 0),
)

fun parseAliases(data: JSONArray): List<Alias> =
    (0 until data.length()).map { parseAlias(data.getJSONObject(it)) }

fun parseMessageMeta(o: JSONObject): MessageMeta = MessageMeta(
    id = o.optString("id"),
    aliasId = o.optString("aliasId"),
    messageId = o.optString("messageId"),
    from = o.optString("from"),
    to = o.optString("to"),
    subject = o.optString("subject"),
    receivedAt = o.optString("receivedAt"),
    size = o.optLong("size", 0),
    hasAttachments = o.optBoolean("hasAttachments", false),
    attachmentCount = o.optInt("attachmentCount", 0),
    isSuspicious = o.optBoolean("isSuspicious", false),
    suspiciousReason = o.strOrNull("suspiciousReason"),
    isRead = o.optBoolean("isRead", false),
)

fun parseMessages(data: JSONArray): List<MessageMeta> =
    (0 until data.length()).map { parseMessageMeta(data.getJSONObject(it)) }

fun parseMessageDetail(data: JSONObject): MessageDetail {
    val meta = parseMessageMeta(data.getJSONObject("metadata"))
    val body = data.optJSONObject("body") ?: JSONObject()
    val atts = data.optJSONArray("attachments") ?: JSONArray()
    val attachments = (0 until atts.length()).map {
        val a = atts.getJSONObject(it)
        AttachmentInfo(
            id = a.optString("id"),
            filename = a.optString("filename", "attachment"),
            mimeType = a.optString("mimeType", "application/octet-stream"),
            size = a.optLong("size", 0),
        )
    }
    return MessageDetail(
        meta = meta,
        html = body.strOrNull("html"),
        text = body.strOrNull("text"),
        attachments = attachments,
    )
}

fun parseSessions(data: JSONArray): List<SessionInfo> =
    (0 until data.length()).map {
        val o = data.getJSONObject(it)
        SessionInfo(
            id = o.optString("id"),
            deviceName = o.strOrNull("deviceName"),
            ipAddress = o.strOrNull("ipAddress"),
            lastActive = o.optString("lastActive"),
            createdAt = o.optString("createdAt"),
            current = o.optBoolean("current", false),
        )
    }

fun parseForwarding(data: JSONArray): List<ForwardingAddress> =
    (0 until data.length()).map {
        val o = data.getJSONObject(it)
        ForwardingAddress(o.optString("id"), o.optString("email"))
    }

fun parseWebhooks(data: JSONArray): List<WebhookInfo> =
    (0 until data.length()).map {
        val o = data.getJSONObject(it)
        WebhookInfo(
            id = o.optString("id"),
            url = o.optString("url"),
            createdAt = o.optString("createdAt"),
            failureCount = o.optInt("failureCount", 0),
        )
    }

fun parseBackups(data: JSONArray): List<BackupInfo> =
    (0 until data.length()).map {
        val o = data.getJSONObject(it)
        BackupInfo(
            key = o.optString("key"),
            name = o.optString("name").ifBlank { o.optString("key").substringAfterLast('/') },
            size = o.optLong("size", 0),
            createdAt = o.optString("createdAt"),
        )
    }.sortedByDescending { parseIsoToMillis(it.createdAt) ?: 0L }

fun parsePasskeys(data: JSONArray): List<PasskeyInfo> =
    (0 until data.length()).map {
        val o = data.getJSONObject(it)
        PasskeyInfo(
            id = o.optString("id"),
            deviceName = o.strOrNull("deviceName"),
            createdAt = o.optString("createdAt"),
        )
    }

/**
 * Gabungkan pesan dari banyak alias menjadi satu kotak masuk:
 * duplikat (aliasId+id sama) dibuang, urut terbaru lebih dulu.
 * Pesan tanpa tanggal valid ditaruh paling belakang.
 */
fun mergeInboxMessages(groups: List<List<MessageMeta>>): List<MessageMeta> =
    groups.flatten()
        .distinctBy { it.aliasId to it.id }
        .sortedWith(
            compareByDescending<MessageMeta> { parseIsoToMillis(it.receivedAt) ?: Long.MIN_VALUE }
                .thenByDescending { it.id }
        )

/** Nama tampilan pengirim: "Nama <a@b.com>" -> "Nama", selain itu alamatnya. */
fun senderDisplayName(from: String): String {
    val s = from.trim()
    val lt = s.indexOf('<')
    if (lt > 0) {
        val name = s.substring(0, lt).trim().trim('"')
        if (name.isNotEmpty()) return name
    }
    return s.removeSurrounding("<", ">").ifBlank { "-" }
}

/** Alamat email pengirim tanpa nama tampilan. */
fun senderAddress(from: String): String {
    val s = from.trim()
    val lt = s.indexOf('<')
    val gt = s.indexOf('>', lt + 1)
    return if (lt >= 0 && gt > lt) s.substring(lt + 1, gt).trim() else s
}

/** Inisial avatar dari nama/alamat pengirim (1-2 huruf). */
fun avatarInitials(from: String): String {
    val name = senderDisplayName(from)
    // Alamat email polos: cukup huruf pertama bagian lokalnya.
    if (name.contains("@") && !name.contains(" ")) {
        return name.substringBefore("@").take(1).uppercase().ifBlank { "?" }
    }
    val parts = name.split(Regex("[\\s._@-]+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

/** Indeks warna avatar yang stabil dari alamat pengirim. */
fun avatarColorIndex(from: String, paletteSize: Int): Int {
    if (paletteSize <= 0) return 0
    var hash = 0
    for (c in senderAddress(from).lowercase()) hash = hash * 31 + c.code
    return ((hash % paletteSize) + paletteSize) % paletteSize
}

/** Status langkah hubungkan server pada alur awal dua langkah. */
enum class ServerCheck { IDLE, INVALID, CHECKING, ACTIVE, NOT_SERVER, UNREACHABLE }

/**
 * Klasifikasi awal masukan alamat server sebelum cek jaringan:
 * kosong -> IDLE, tidak valid -> INVALID, siap dicek -> CHECKING
 * (dengan URL ternormalisasi di pasangan kedua).
 */
fun classifyServerInput(raw: String): Pair<ServerCheck, String?> {
    if (raw.isBlank()) return ServerCheck.IDLE to null
    val normalized = normalizeServerUrl(raw)
    return if (normalized == null) ServerCheck.INVALID to null
    else ServerCheck.CHECKING to normalized
}

/** Petakan hasil healthStatus() API ke status tampilan. */
fun serverCheckFromHealth(health: String): ServerCheck = when (health) {
    "active" -> ServerCheck.ACTIVE
    "unreachable" -> ServerCheck.UNREACHABLE
    else -> ServerCheck.NOT_SERVER
}

/**
 * Normalisasi alamat server yang diketik pengguna.
 * Menerima "mail.domain.com", "https://mail.domain.com/", dsb.
 * Mengembalikan null bila tidak valid. Hanya https yang diterima,
 * kecuali localhost/127.0.0.1 untuk pengujian lokal.
 */
fun normalizeServerUrl(raw: String): String? {
    var s = raw.trim()
    if (s.isEmpty()) return null
    if (!s.contains("://")) s = "https://$s"
    val uri = try {
        URI(s)
    } catch (e: Exception) {
        return null
    }
    val host = uri.host ?: return null
    if (host.isBlank() || !host.contains(".") && host != "localhost") return null
    val isLocal = host == "localhost" || host == "127.0.0.1"
    if (uri.scheme != "https" && !(isLocal && uri.scheme == "http")) return null
    if (uri.userInfo != null) return null
    val port = if (uri.port > 0) ":${uri.port}" else ""
    val path = (uri.path ?: "").trimEnd('/')
    // Path selain root tidak didukung: API server berada di root domain.
    if (path.isNotEmpty()) return null
    return "${uri.scheme}://$host$port"
}

fun parseIsoToMillis(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd HH:mm:ss",
    )
    for (p in patterns) {
        try {
            val fmt = SimpleDateFormat(p, Locale.US)
            if (p.endsWith("'Z'") || p == "yyyy-MM-dd HH:mm:ss") {
                fmt.timeZone = TimeZone.getTimeZone("UTC")
            }
            return fmt.parse(iso)?.time
        } catch (e: Exception) {
            // coba pola berikutnya
        }
    }
    return null
}

/** Sisa masa aktif dalam milidetik; null bila permanen/tidak diketahui. */
fun remainingMillis(expiresAt: String?, nowMillis: Long): Long? {
    val exp = parseIsoToMillis(expiresAt) ?: return null
    return exp - nowMillis
}

/** Teks sisa waktu ringkas, mis. "2j 15m", "3 hari", "kedaluwarsa". */
fun formatRemaining(remainingMs: Long, lang: String): String {
    if (remainingMs <= 0) return if (lang == "en") "expired" else "kedaluwarsa"
    val minutes = remainingMs / 60000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        days >= 2 -> if (lang == "en") "$days days left" else "sisa $days hari"
        days == 1L -> {
            val h = hours % 24
            if (lang == "en") "1 day ${h}h left" else "sisa 1 hari ${h}j"
        }
        hours >= 1 -> {
            val m = minutes % 60
            if (lang == "en") "${hours}h ${m}m left" else "sisa ${hours}j ${m}m"
        }
        minutes >= 1 -> if (lang == "en") "${minutes}m left" else "sisa ${minutes} menit"
        else -> if (lang == "en") "less than a minute" else "kurang dari semenit"
    }
}

/** Waktu relatif ringkas untuk daftar pesan. */
fun formatRelativeTime(iso: String?, nowMillis: Long, lang: String): String {
    val t = parseIsoToMillis(iso) ?: return ""
    val diff = nowMillis - t
    val minutes = diff / 60000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        diff < 60000 -> if (lang == "en") "just now" else "baru saja"
        minutes < 60 -> if (lang == "en") "${minutes}m ago" else "${minutes} mnt lalu"
        hours < 24 -> if (lang == "en") "${hours}h ago" else "${hours} jam lalu"
        days < 7 -> if (lang == "en") "${days}d ago" else "${days} hari lalu"
        else -> formatDate(t, lang)
    }
}

fun formatDate(millis: Long, lang: String): String {
    val locale = if (lang == "en") Locale.ENGLISH else Locale("id", "ID")
    return SimpleDateFormat("d MMM yyyy, HH:mm", locale).format(Date(millis))
}

fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

/** Pilihan durasi email sementara persis versi web. */
val DISPOSABLE_DURATIONS = listOf(15, 60, 1440, 10080)

fun durationLabel(minutes: Int, lang: String): String = when (minutes) {
    15 -> if (lang == "en") "15 minutes" else "15 menit"
    60 -> if (lang == "en") "1 hour" else "1 jam"
    360 -> if (lang == "en") "6 hours" else "6 jam"
    1440 -> if (lang == "en") "24 hours" else "24 jam"
    4320 -> if (lang == "en") "3 days" else "3 hari"
    10080 -> if (lang == "en") "7 days" else "7 hari"
    else -> "$minutes ${if (lang == "en") "minutes" else "menit"}"
}

fun isValidPrefix(prefix: String): Boolean {
    if (prefix.length < 3 || prefix.length > 64) return false
    if (!prefix.matches(Regex("[A-Za-z0-9.\\-]+"))) return false
    if (prefix.first() in ".-" || prefix.last() in ".-") return false
    if (prefix.contains("..") || prefix.contains("--")) return false
    return true
}

fun isValidEmail(email: String): Boolean {
    val s = email.trim()
    val at = s.lastIndexOf('@')
    if (at <= 0 || at == s.length - 1) return false
    val domain = s.substring(at + 1)
    return domain.contains(".") && !s.contains(" ") &&
        domain.matches(Regex("[A-Za-z0-9.\\-]+"))
}

/** Pisahkan alias per jenis seperti dua menu web: Alias dan Email Sementara. */
fun aliasesOfType(aliases: List<Alias>, type: String): List<Alias> =
    aliases.filter { it.type == type }

/** Halaman Email Sementara web hanya menampilkan sesi yang masih aktif. */
fun activeDisposableAliases(aliases: List<Alias>): List<Alias> =
    aliases.filter { it.isDisposable && it.isActive }

/** Total belum dibaca untuk satu jenis alias (badge menu). */
fun unreadForType(
    aliases: List<Alias>,
    unreadByAlias: Map<String, Int>,
    type: String,
): Int = aliasesOfType(aliases, type).sumOf { unreadByAlias[it.id] ?: 0 }

/**
 * Payload buat alias persis CreateAliasSheet web:
 * - mode Acak: tanpa prefix (server yang membuatkan);
 * - mode Kustom: prefix pilihan pengguna sendiri (dinormalisasi huruf kecil);
 * - alias permanen: forwardingAddress wajib dari daftar alamat penerusan;
 * - email sementara: duration dalam menit.
 */
fun buildCreateAliasPayload(
    type: String,
    custom: Boolean,
    prefix: String,
    forwardingAddress: String?,
    durationMinutes: Int?,
): JSONObject {
    val body = JSONObject().put("type", type)
    if (custom) body.put("prefix", prefix.trim().lowercase())
    if (type == "permanent") {
        body.put("forwardingAddress", forwardingAddress?.trim().orEmpty())
    }
    if (type == "disposable" && durationMinutes != null) {
        body.put("duration", durationMinutes)
    }
    return body
}

/** HTML email memuat gambar eksternal (http/https) yang diblokir awal. */
fun hasRemoteImages(html: String): Boolean =
    Regex("""(?i)<img[^>]+src\s*=\s*["']https?://""").containsMatchIn(html)

/**
 * HTML sederhana (tanpa gambar, tabel, gaya, atau latar eksplisit) cukup
 * ditampilkan sebagai teks bertema aplikasi, bukan kotak putih WebView.
 */
fun isSimpleHtml(html: String): Boolean {
    val lower = html.lowercase()
    return listOf(
        "<img", "<table", "style=", "bgcolor", "background", "<iframe",
        "<video", "<form", "<button",
    ).none { lower.contains(it) }
}

/** Nama pengirim hanya ditampilkan bila beda dari alamatnya. */
fun senderNameIfDistinct(from: String): String? {
    val name = senderDisplayName(from)
    return name.takeIf {
        it.isNotBlank() && !it.equals(senderAddress(from), ignoreCase = true)
    }
}
