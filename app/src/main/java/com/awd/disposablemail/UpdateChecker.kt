package com.awd.disposablemail

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Pengecekan pembaruan dari GitHub Releases repo Android
 * (repo Android: putuwahyu29/awd-disposable-mail-android).
 * Bila repo/rilis belum ada atau offline, pengecekan otomatis diam saja.
 */
object UpdateChecker {
    const val REPO = "putuwahyu29/awd-disposable-mail-android"
    private const val API_URL =
        "https://api.github.com/repos/$REPO/releases/latest"
    private val USER_AGENT = "AwdDisposableMail/${BuildConfig.VERSION_NAME} (Android)"

    data class UpdateInfo(
        val version: String,
        val tag: String,
        val notes: String,
        val assetName: String,
        val assetSize: Long,
        val downloadUrl: String,
        val digest: String?,
    )

    sealed class Result {
        /** Ada versi lebih baru dari [currentVersion]. */
        data class Available(val info: UpdateInfo) : Result()
        /** Rilis terbaru tidak lebih baru. */
        data class UpToDate(val latestVersion: String) : Result()
        /** Repo/rilis belum ada (404). */
        object NoRelease : Result()
        object Unreachable : Result()
    }

    fun check(currentVersion: String): Result {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            }
            when (conn.responseCode) {
                200 -> {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    parseLatestRelease(body, currentVersion) ?: Result.Unreachable
                }
                404 -> Result.NoRelease
                else -> Result.Unreachable
            }
        } catch (e: Exception) {
            Result.Unreachable
        } finally {
            conn?.disconnect()
        }
    }

    /** Unduh APK dengan progres; verifikasi ukuran + SHA-256 digest GitHub. */
    fun download(
        context: Context,
        info: UpdateInfo,
        onProgress: (Float) -> Unit,
    ): File {
        require(info.downloadUrl.startsWith("https://")) { "URL unduhan tidak aman" }
        val dir = File(context.cacheDir, "apks").apply { mkdirs() }
        val safeName = info.assetName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(dir, safeName)
        val tmp = File(dir, "$safeName.part")
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/octet-stream")
            }
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            val total = if (info.assetSize > 0) info.assetSize
            else conn.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var lastPct = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val pct = (downloaded * 100 / total).toInt()
                            if (pct != lastPct) {
                                lastPct = pct
                                onProgress(pct / 100f)
                            }
                        } else {
                            onProgress(-1f)
                        }
                    }
                }
            }
            if (info.assetSize > 0 && downloaded != info.assetSize) {
                tmp.delete()
                throw IllegalStateException("Ukuran unduhan tidak cocok")
            }
            val expected = info.digest
                ?.removePrefix("sha256:")
                ?.lowercase()
                ?.takeIf { it.length == 64 }
                ?: run {
                    tmp.delete()
                    throw IllegalStateException("Checksum SHA-256 tidak tersedia")
                }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (actual != expected) {
                tmp.delete()
                throw IllegalStateException("Checksum SHA-256 tidak cocok")
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            onProgress(1f)
            return target
        } catch (e: Exception) {
            tmp.delete()
            throw e
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Pasang APK lewat dialog sistem. Mengembalikan false bila izin
     * "install unknown apps" belum diberikan (pengguna diarahkan ke
     * pengaturan izin aplikasi ini).
     */
    fun install(context: Context, file: File): Boolean {
        if (Build.VERSION.SDK_INT >= 26 &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }
}

/** Bandingkan versi "1.2.3" (awalan v diabaikan). >0 bila a lebih baru. */
fun compareVersions(a: String, b: String): Int {
    fun parts(v: String): List<Int> = v.trim().removePrefix("v").removePrefix("V")
        .substringBefore("-")
        .split(".")
        .map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
    val pa = parts(a)
    val pb = parts(b)
    for (i in 0 until maxOf(pa.size, pb.size)) {
        val x = pa.getOrElse(i) { 0 }
        val y = pb.getOrElse(i) { 0 }
        if (x != y) return x.compareTo(y)
    }
    return 0
}

/** Bersihkan markdown catatan rilis menjadi teks polos yang enak dibaca. */
fun cleanReleaseNotes(markdown: String): String {
    val lines = markdown.lines().map { raw ->
        var line = raw.trimEnd()
        line = line.replace(Regex("^#{1,6}\\s+"), "")
        line = line.replace(Regex("^\\s*[-*+]\\s+"), "• ")
        line = line.replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
        line = line.replace(Regex("__([^_]+)__"), "$1")
        line = line.replace(Regex("\\*([^*]+)\\*"), "$1")
        line = line.replace(Regex("`([^`]+)`"), "$1")
        line = line.replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
        line = line.replace(Regex("^>\\s?"), "")
        line
    }
    return lines.joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
        .take(4000)
}

/** Pilih asset APK: pola AwdMail-v<version>.apk, selain itu .apk pertama. */
fun selectApkAsset(
    assets: List<Triple<String, Long, String>>,
    digests: List<String?>,
    version: String,
): Int {
    val preferred = "AwdMail-v$version.apk"
    val exact = assets.indexOfFirst { it.first.equals(preferred, ignoreCase = true) }
    if (exact >= 0) return exact
    return assets.indexOfFirst { it.first.lowercase().endsWith(".apk") }
}

/** Parse respons releases/latest; null bila tidak terbaca/tidak ada APK. */
fun parseLatestRelease(json: String, currentVersion: String): UpdateChecker.Result? {
    return try {
        val obj = JSONObject(json)
        val tag = obj.optString("tag_name")
        if (tag.isBlank()) return null
        val version = tag.trim().removePrefix("v").removePrefix("V")
        if (compareVersions(version, currentVersion) <= 0) {
            return UpdateChecker.Result.UpToDate(version)
        }
        val assetsJson = obj.optJSONArray("assets") ?: return null
        val assets = mutableListOf<Triple<String, Long, String>>()
        val digests = mutableListOf<String?>()
        for (i in 0 until assetsJson.length()) {
            val a = assetsJson.getJSONObject(i)
            assets += Triple(
                a.optString("name"),
                a.optLong("size"),
                a.optString("browser_download_url")
            )
            digests += a.optString("digest").takeIf { it.isNotBlank() }
        }
        val index = selectApkAsset(assets, digests, version)
        if (index < 0) return UpdateChecker.Result.UpToDate(version)
        val asset = assets[index]
        if (!asset.third.startsWith("https://")) return null
        UpdateChecker.Result.Available(
            UpdateChecker.UpdateInfo(
                version = version,
                tag = tag,
                notes = cleanReleaseNotes(
                    if (obj.isNull("body")) "" else obj.optString("body")
                ),
                assetName = asset.first,
                assetSize = asset.second,
                downloadUrl = asset.third,
                digest = digests[index]
            )
        )
    } catch (e: Exception) {
        null
    }
}

/** Pengecekan pembaruan berkala harian di latar belakang. */
class UpdateWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (!prefs.updateAutoCheck) return Result.success()
        val current = currentVersionName(applicationContext)
        return try {
            when (val result = UpdateChecker.check(current)) {
                is UpdateChecker.Result.Available -> {
                    prefs.lastUpdateCheck = System.currentTimeMillis()
                    if (result.info.version != prefs.dismissedUpdateVersion) {
                        notifyUpdate(applicationContext, result.info, prefs.language)
                    }
                    Result.success()
                }
                is UpdateChecker.Result.UpToDate,
                UpdateChecker.Result.NoRelease -> {
                    prefs.lastUpdateCheck = System.currentTimeMillis()
                    Result.success()
                }
                UpdateChecker.Result.Unreachable -> Result.retry()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val CHANNEL_ID = "app_update"
        const val EXTRA_CHECK_UPDATE = "extra_check_update"
        private const val WORK_NAME = "awd_mail_update_check"
        private const val NOTIF_ID = 2000

        fun schedule(context: Context): Boolean = try {
            val request = PeriodicWorkRequestBuilder<UpdateWorker>(1, TimeUnit.DAYS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            PollWorker.workManager(context).enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request
            )
            true
        } catch (e: Exception) {
            android.util.Log.w("AwdMail", "Gagal menjadwalkan cek pembaruan", e)
            Diagnostics.record(context, "Gagal menjadwalkan cek pembaruan", e)
            false
        }

        fun cancel(context: Context): Boolean = try {
            PollWorker.workManager(context).cancelUniqueWork(WORK_NAME)
            true
        } catch (e: Exception) {
            android.util.Log.w("AwdMail", "Gagal membatalkan cek pembaruan", e)
            Diagnostics.record(context, "Gagal membatalkan cek pembaruan", e)
            false
        }

        private fun notifyUpdate(
            context: Context,
            info: UpdateChecker.UpdateInfo,
            lang: String,
        ) {
            if (!PollWorker.hasPermission(context)) return
            if (Build.VERSION.SDK_INT >= 26) {
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        if (lang == "en") "App updates" else "Pembaruan aplikasi",
                        NotificationManager.IMPORTANCE_DEFAULT
                    )
                )
            }
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_CHECK_UPDATE, true)
            }
            val pending = PendingIntent.getActivity(
                context, NOTIF_ID, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val title = if (lang == "en") {
                "Update available: v${info.version}"
            } else {
                "Pembaruan tersedia: v${info.version}"
            }
            val body = if (lang == "en") {
                "Tap to see what's new and install the update."
            } else {
                "Ketuk untuk melihat perubahan dan memasang pembaruan."
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(NOTIF_ID, notification)
            } catch (e: SecurityException) {
                // Izin notifikasi dicabut; abaikan.
            }
        }
    }
}

fun currentVersionName(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
        ?: BuildConfig.VERSION_NAME
} catch (e: Exception) {
    BuildConfig.VERSION_NAME
}

/** Modal pembaruan Material 3: versi, catatan rilis, unduh & pasang. */
@Composable
fun UpdateDialog(state: AppState, info: UpdateChecker.UpdateInfo) {
    val strings = state.strings
    var downloading by remember(info.version) { mutableStateOf(false) }
    var progress by remember(info.version) { mutableFloatStateOf(0f) }
    var error by remember(info.version) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!downloading) state.dismissUpdate() },
        icon = {
            Icon(
                Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("${strings.updateAvailable} v${info.version}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${strings.updateCurrent} v${currentVersionName(state.activity)}" +
                        "  →  v${info.version}" +
                        if (info.assetSize > 0) {
                            " · ${formatSize(info.assetSize)}"
                        } else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (info.notes.isNotBlank()) {
                    Column(
                        Modifier
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            info.notes,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (downloading) {
                    if (progress >= 0f) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "${strings.updateDownloading} ${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text(
                            strings.updateDownloading,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !downloading,
                onClick = {
                    downloading = true
                    error = null
                    progress = 0f
                    state.scope.launch {
                        try {
                            val file = withContext(Dispatchers.IO) {
                                UpdateChecker.download(state.activity, info) { p ->
                                    state.activity.runOnUiThread { progress = p }
                                }
                            }
                            val launched = UpdateChecker.install(state.activity, file)
                            if (launched) {
                                state.dismissUpdate(rememberDismissal = false)
                            } else {
                                error = strings.updateInstallPermission
                            }
                        } catch (e: Exception) {
                            error = "${strings.updateDownloadFailed}: " +
                                (e.message ?: strings.unknownError)
                        } finally {
                            downloading = false
                        }
                    }
                }
            ) { Text(strings.updateDownloadInstall) }
        },
        dismissButton = {
            TextButton(
                enabled = !downloading,
                onClick = { state.dismissUpdate() }
            ) { Text(strings.updateLater) }
        }
    )
}
