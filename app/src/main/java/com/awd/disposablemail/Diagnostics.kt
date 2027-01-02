package com.awd.disposablemail

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Kelas Application: memasang pencatat crash sedini mungkin, termasuk
 *  crash di pekerjaan latar belakang (worker). */
class AwdMailApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Diagnostics.install(this)
    }
}

/**
 * Pencatatan log diagnostik di penyimpanan internal aplikasi.
 *
 * Crash yang tidak tertangkap disimpan (waktu, versi aplikasi,
 * perangkat/Android, stack trace) sebelum proses mati, jadi lognya bisa
 * dibuka lagi di Pengaturan > Diagnostik sesudah aplikasi dibuka ulang,
 * disalin, atau dibagikan untuk laporan kendala.
 *
 * Log tidak boleh memuat data pengguna: alamat email, URL server, dan
 * token disamarkan dari pesan exception sebelum disimpan. Kata sandi dan
 * isi email memang tidak pernah ditulis ke log.
 */
object Diagnostics {
    private const val FILE_NAME = "diagnostics-log.txt"
    private const val MAX_BYTES = 64 * 1024
    @Volatile private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                record(appContext, "CRASH (${thread.name})", throwable)
            } catch (e: Exception) {
                // Pencatatan tidak boleh menghalangi penanganan crash bawaan.
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    /** Catat satu kejadian (crash atau kegagalan yang tertangkap). */
    @Synchronized
    fun record(context: Context, label: String, throwable: Throwable) {
        try {
            val file = logFile(context)
            val entry = buildEntry(context, label, throwable)
            val existing = if (file.exists()) file.readText() else ""
            var combined = if (existing.isBlank()) entry else "$existing\n$entry"
            if (combined.toByteArray().size > MAX_BYTES) {
                // Simpan ekor log saja agar berkas tidak membengkak.
                combined = combined.takeLast(MAX_BYTES / 2)
                val cut = combined.indexOf("\n===")
                if (cut > 0) combined = combined.substring(cut + 1)
            }
            file.writeText(combined)
        } catch (e: Exception) {
            // Log gagal ditulis tidak boleh menjatuhkan aplikasi.
        }
    }

    fun read(context: Context): String = try {
        val file = logFile(context)
        if (file.exists()) file.readText().trim() else ""
    } catch (e: Exception) {
        ""
    }

    fun clear(context: Context) {
        try {
            logFile(context).delete()
        } catch (e: Exception) {
        }
    }

    private fun logFile(context: Context): File =
        File(context.applicationContext.filesDir, FILE_NAME)

    private fun buildEntry(context: Context, label: String, throwable: Throwable): String {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val version = try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${PackageInfoCompat.getLongVersionCode(info)})"
        } catch (e: Exception) {
            "?"
        }
        val stack = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }
            .toString().trim()
        return sanitize(
            """
            === $label ===
            Waktu: $time
            Aplikasi: Awd Disposable Mail $version
            Perangkat: ${Build.MANUFACTURER} ${Build.MODEL}
            Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
            $stack
            """.trimIndent()
        )
    }

    /** Samarkan data yang tidak boleh ikut terkirim dalam log. */
    internal fun sanitize(text: String): String = text
        .replace(Regex("https?://\\S+"), "<url>")
        .replace(
            Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"),
            "<email>"
        )
        .replace(Regex("(?i)Bearer\\s+\\S+"), "Bearer <token>")
        .replace(
            Regex("(?i)(password|kata sandi|token|secret)(\\s*[:=]\\s*)\\S+"),
            "$1$2<disamarkan>"
        )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(state: AppState) {
    val strings = state.strings
    val context = LocalContext.current
    var log by remember { mutableStateOf(Diagnostics.read(context)) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    strings.diagnostics,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = { state.screen = Screen.Settings }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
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
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    strings.diagnosticsHelp,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                if (log.isBlank()) {
                    Text(
                        strings.diagnosticsEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { copyToClipboard(context, log, strings.copiedLog) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(strings.copy) }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, strings.diagnosticsShareSubject)
                                    putExtra(Intent.EXTRA_TEXT, log)
                                }
                                context.startActivity(
                                    Intent.createChooser(intent, strings.share)
                                )
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(strings.share) }
                        OutlinedButton(
                            onClick = {
                                Diagnostics.clear(context)
                                log = ""
                                state.toast(strings.diagnosticsCleared)
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(strings.delete) }
                    }
                    Spacer(Modifier.height(16.dp))
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        SelectionContainer {
                            Text(
                                log,
                                modifier = Modifier.padding(14.dp),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
