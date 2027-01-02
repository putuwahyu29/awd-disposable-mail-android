package com.awd.disposablemail

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Pemeriksaan email baru berkala (minimum 15 menit, batas WorkManager).
 * Ini polling, bukan notifikasi real-time; push langsung memerlukan FCM
 * di server. Email yang sudah pernah diberitahukan tidak diulang:
 * patokannya waktu pemeriksaan terakhir (lastPollCheck).
 */
class PollWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (!prefs.pollingEnabled) return Result.success()
        val secure = SecureStore(applicationContext)
        val session = secure.load() ?: return Result.success()
        val api = ApiClient(secure, session)

        return try {
            val aliasesJson = api.request("GET", "/api/v1/aliases?page=1&perPage=100")
            val aliases = parseAliases(aliasesJson.optJSONArray("data") ?: return Result.success())
            val since = prefs.lastPollCheck
            val now = System.currentTimeMillis()
            if (since == 0L) {
                // Pemeriksaan pertama hanya jadi patokan, tanpa notifikasi.
                prefs.lastPollCheck = now
                return Result.success()
            }
            val fresh = mutableListOf<Pair<Alias, MessageMeta>>()
            for (alias in aliases.filter { it.isActive }) {
                val msgs = api.request(
                    "GET", "/api/v1/aliases/${alias.id}/messages?page=1&perPage=20"
                )
                val list = parseMessages(msgs.optJSONArray("data") ?: continue)
                for (m in list) {
                    val t = parseIsoToMillis(m.receivedAt) ?: continue
                    if (t > since) {
                        fresh += alias to
                            if (m.aliasId.isBlank()) m.copy(aliasId = alias.id) else m
                    }
                }
            }
            prefs.lastPollCheck = now
            if (fresh.isNotEmpty()) {
                val sorted = fresh.sortedByDescending {
                    parseIsoToMillis(it.second.receivedAt) ?: 0L
                }
                notifyNewEmails(applicationContext, sorted, prefs.language)
            }
            Result.success()
        } catch (e: ApiException) {
            if (e.code == 401) Result.success() else Result.retry()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val CHANNEL_ID = "new_email"
        const val GROUP_KEY = "awd_disposable_mail_new_email"
        const val EXTRA_ALIAS_ID = "extra_alias_id"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
        private const val WORK_NAME = "awd_mail_poll"
        private const val SUMMARY_ID = 1000

        /**
         * WorkManager normalnya diinisialisasi App Startup lewat
         * WorkManagerInitializer di manifest. Bila inisialisasi itu tidak
         * berjalan (mis. manifest hasil merge build manual tidak lengkap),
         * getInstance melempar IllegalStateException dan dulu menjatuhkan
         * aplikasi saat pengguna mengaktifkan notifikasi di Pengaturan.
         * Di sini inisialisasi manual jadi cadangan, dan semua kegagalan
         * penjadwalan dilaporkan sebagai false, tidak pernah crash.
         */
        @Synchronized
        fun workManager(context: Context): WorkManager {
            val appContext = context.applicationContext
            return try {
                WorkManager.getInstance(appContext)
            } catch (e: IllegalStateException) {
                WorkManager.initialize(
                    appContext, Configuration.Builder().build()
                )
                WorkManager.getInstance(appContext)
            }
        }

        fun schedule(context: Context): Boolean = try {
            ensureChannel(context, Prefs(context).language)
            val request = PeriodicWorkRequestBuilder<PollWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            workManager(context).enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request
            )
            true
        } catch (e: Exception) {
            android.util.Log.w("AwdMail", "Gagal menjadwalkan polling", e)
            Diagnostics.record(context, "Gagal menjadwalkan notifikasi", e)
            false
        }

        fun cancel(context: Context): Boolean = try {
            workManager(context).cancelUniqueWork(WORK_NAME)
            true
        } catch (e: Exception) {
            android.util.Log.w("AwdMail", "Gagal membatalkan polling", e)
            Diagnostics.record(context, "Gagal membatalkan notifikasi", e)
            false
        }

        fun hasPermission(context: Context): Boolean =
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

        /** Channel "Email baru": bunyi/getar mengikuti pengaturan sistem. */
        fun ensureChannel(context: Context, lang: String) {
            if (Build.VERSION.SDK_INT < 26) return
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                if (lang == "en") "New email" else "Email baru",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = if (lang == "en") {
                    "Notifications for new email in Awd Disposable Mail"
                } else {
                    "Notifikasi email baru di Awd Disposable Mail"
                }
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        private fun deepLinkIntent(
            context: Context,
            aliasId: String?,
            messageId: String?,
            requestCode: Int,
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (aliasId != null) putExtra(EXTRA_ALIAS_ID, aliasId)
                if (messageId != null) putExtra(EXTRA_MESSAGE_ID, messageId)
            }
            return PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        /**
         * Notifikasi per email (maksimal 5 ditampilkan satu-satu) dalam satu
         * grup + ringkasan. Judul = pengirim, isi = subjek, label = alias tujuan.
         * Ketuk membuka pesan terkait langsung.
         */
        fun notifyNewEmails(
            context: Context,
            fresh: List<Pair<Alias, MessageMeta>>,
            lang: String,
        ) {
            if (!hasPermission(context)) return
            ensureChannel(context, lang)
            val strings = L(lang)
            val manager = NotificationManagerCompat.from(context)
            fresh.take(5).forEach { (alias, msg) ->
                val title = senderDisplayName(msg.from)
                val text = msg.subject.ifBlank { strings.noSubject }
                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setSubText(alias.address)
                    .setStyle(
                        NotificationCompat.BigTextStyle()
                            .bigText(text)
                            .setSummaryText(alias.address)
                    )
                    .setCategory(NotificationCompat.CATEGORY_EMAIL)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setGroup(GROUP_KEY)
                    .setContentIntent(
                        deepLinkIntent(
                            context, alias.id, msg.id,
                            (alias.id + msg.id).hashCode()
                        )
                    )
                    .setAutoCancel(true)
                    .build()
                try {
                    manager.notify((alias.id + msg.id).hashCode(), notification)
                } catch (e: SecurityException) {
                    // Izin notifikasi dicabut di tengah jalan; abaikan.
                }
            }
            if (fresh.size > 1) {
                val summary = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(strings.newEmailNotifTitle)
                    .setContentText(strings.newEmailNotifBody(fresh.size))
                    .setStyle(
                        NotificationCompat.InboxStyle().also { style ->
                            fresh.take(5).forEach { (alias, msg) ->
                                style.addLine(
                                    "${senderDisplayName(msg.from)}: " +
                                        msg.subject.ifBlank { strings.noSubject } +
                                        " (${alias.address})"
                                )
                            }
                            style.setSummaryText(strings.newEmailNotifBody(fresh.size))
                        }
                    )
                    .setCategory(NotificationCompat.CATEGORY_EMAIL)
                    .setGroup(GROUP_KEY)
                    .setGroupSummary(true)
                    .setContentIntent(deepLinkIntent(context, null, null, SUMMARY_ID))
                    .setAutoCancel(true)
                    .build()
                try {
                    manager.notify(SUMMARY_ID, summary)
                } catch (e: SecurityException) {
                    // Izin notifikasi dicabut di tengah jalan; abaikan.
                }
            }
        }

        /** Notifikasi contoh dari Pengaturan. */
    }
}
