package com.awd.disposablemail

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Preferensi biasa (tema, bahasa, alamat server terakhir, cache). */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    var serverUrl: String
        get() = sp.getString("serverUrl", "") ?: ""
        set(v) = sp.edit().putString("serverUrl", v).apply()

    var theme: String // system | light | dark
        get() = sp.getString("theme", "system") ?: "system"
        set(v) = sp.edit().putString("theme", v).apply()

    var language: String // id | en
        get() = sp.getString("language", "id") ?: "id"
        set(v) = sp.edit().putString("language", v).apply()

    var biometricLock: Boolean
        get() = sp.getBoolean("biometricLock", false)
        set(v) = sp.edit().putBoolean("biometricLock", v).apply()

    var pollingEnabled: Boolean
        get() = sp.getBoolean("pollingEnabled", true)
        set(v) = sp.edit().putBoolean("pollingEnabled", v).apply()

    var lastPollCheck: Long
        get() = sp.getLong("lastPollCheck", 0L)
        set(v) = sp.edit().putLong("lastPollCheck", v).apply()

    var cachedAliasesJson: String
        get() = sp.getString("cachedAliases", "") ?: ""
        set(v) = sp.edit().putString("cachedAliases", v).apply()

    /** Server terakhir sudah pernah lolos cek /health; alur awal boleh
     *  langsung ke langkah masuk (dengan opsi ganti server). */
    var serverVerified: Boolean
        get() = sp.getBoolean("serverVerified", false)
        set(v) = sp.edit().putBoolean("serverVerified", v).apply()

    var lastEmail: String
        get() = sp.getString("lastEmail", "") ?: ""
        set(v) = sp.edit().putString("lastEmail", v).apply()

    /** Izin notifikasi sudah pernah diminta sesudah login pertama. */
    var notifPermissionAsked: Boolean
        get() = sp.getBoolean("notifPermissionAsked", false)
        set(v) = sp.edit().putBoolean("notifPermissionAsked", v).apply()

    /** Cek pembaruan otomatis (saat dibuka + berkala harian). */
    var updateAutoCheck: Boolean
        get() = sp.getBoolean("updateAutoCheck", true)
        set(v) = sp.edit().putBoolean("updateAutoCheck", v).apply()

    var lastUpdateCheck: Long
        get() = sp.getLong("lastUpdateCheck", 0L)
        set(v) = sp.edit().putLong("lastUpdateCheck", v).apply()

    /** Versi yang ditolak lewat tombol "Nanti"; modal tidak diulang
     *  untuk versi ini pada pengecekan berkala. */
    var dismissedUpdateVersion: String
        get() = sp.getString("dismissedUpdateVersion", "") ?: ""
        set(v) = sp.edit().putString("dismissedUpdateVersion", v).apply()
}

data class Session(
    val serverUrl: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String,
)

/**
 * Penyimpanan sesi terenkripsi AES-256-GCM dengan kunci di Android Keystore.
 * Token tidak pernah disimpan plaintext dan backup aplikasi dimatikan.
 */
class SecureStore(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("secure", Context.MODE_PRIVATE)

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun save(session: Session) {
        val json = JSONObject()
            .put("serverUrl", session.serverUrl)
            .put("email", session.email)
            .put("accessToken", session.accessToken)
            .put("refreshToken", session.refreshToken)
            .toString()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val data = cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        val combined = iv + data
        sp.edit().putString(
            "session",
            Base64.encodeToString(combined, Base64.NO_WRAP)
        ).apply()
    }

    fun load(): Session? {
        val encoded = sp.getString("session", null) ?: return null
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val iv = combined.copyOfRange(0, 12)
            val data = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            val json = JSONObject(String(cipher.doFinal(data), Charsets.UTF_8))
            Session(
                serverUrl = json.optString("serverUrl"),
                email = json.optString("email"),
                accessToken = json.optString("accessToken"),
                refreshToken = json.optString("refreshToken"),
            ).takeIf { it.serverUrl.isNotBlank() && it.accessToken.isNotBlank() }
        } catch (e: Exception) {
            null
        }
    }

    fun clear() {
        sp.edit().remove("session").apply()
    }

    companion object {
        private const val ALIAS = "awd_mail_session_key"
    }
}

class ApiException(val code: Int, val errorCode: String?, message: String) :
    Exception(message)

class NetworkException(message: String) : Exception(message)

/**
 * Client REST untuk API /api/v1 server Awd Disposable Mail.
 * Menangani refresh token otomatis sekali saat 401.
 */
class ApiClient(
    private val secureStore: SecureStore,
    @Volatile var session: Session?,
    private val onSessionExpired: () -> Unit = {},
) {
    private val refreshMutex = Mutex()

    val serverUrl: String get() = session?.serverUrl ?: ""

    private fun userAgent(): String =
        "AwdDisposableMail/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE}; ${Build.MODEL})"

    private data class RawResponse(val code: Int, val body: String)

    private fun rawRequest(
        baseUrl: String,
        method: String,
        path: String,
        body: JSONObject?,
        accessToken: String?,
    ): RawResponse {
        val conn = URL(baseUrl + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", userAgent())
            if (accessToken != null) {
                conn.setRequestProperty("Authorization", "Bearer $accessToken")
            }
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return RawResponse(code, text)
        } catch (e: IOException) {
            throw NetworkException(e.message ?: "network error")
        } finally {
            conn.disconnect()
        }
    }

    private fun parseOrThrow(resp: RawResponse): JSONObject {
        val json = try {
            if (resp.body.isBlank()) JSONObject() else JSONObject(resp.body)
        } catch (e: Exception) {
            JSONObject()
        }
        if (resp.code !in 200..299 || json.optString("status") == "error") {
            val err = json.optJSONObject("error")
            throw ApiException(
                resp.code,
                err?.optString("code")?.ifBlank { null },
                err?.optString("message")?.ifBlank { null }
                    ?: "HTTP ${resp.code}"
            )
        }
        return json
    }

    /** Request terautentikasi dengan refresh otomatis sekali saat 401. */
    suspend fun request(method: String, path: String, body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val s = session ?: throw ApiException(401, "UNAUTHORIZED", "Not logged in")
            var resp = rawRequest(s.serverUrl, method, path, body, s.accessToken)
            if (resp.code == 401) {
                val refreshed = tryRefresh()
                if (refreshed != null) {
                    resp = rawRequest(refreshed.serverUrl, method, path, body, refreshed.accessToken)
                }
            }
            try {
                parseOrThrow(resp)
            } catch (e: ApiException) {
                if (e.code == 401) expireSession()
                throw e
            }
        }

    private suspend fun tryRefresh(): Session? = refreshMutex.withLock {
        val s = session ?: return null
        // Token mungkin sudah diperbarui request lain selama menunggu mutex.
        val current = secureStore.load()
        if (current != null && current.accessToken != s.accessToken) {
            session = current
            return current
        }
        return try {
            val resp = withContext(Dispatchers.IO) {
                rawRequest(
                    s.serverUrl, "POST", "/api/v1/auth/refresh",
                    JSONObject().put("refreshToken", s.refreshToken), null
                )
            }
            val data = parseOrThrow(resp).getJSONObject("data")
            val updated = s.copy(
                accessToken = data.optString("accessToken"),
                refreshToken = data.optString("refreshToken").ifBlank { s.refreshToken },
            )
            if (updated.accessToken.isBlank()) null else {
                secureStore.save(updated)
                session = updated
                updated
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun expireSession() {
        secureStore.clear()
        session = null
        onSessionExpired()
    }

    /** Cek /health server sebelum login. */
    suspend fun checkHealth(baseUrl: String): Boolean =
        healthStatus(baseUrl) == "active"

    /**
     * Status server untuk ditampilkan di layar login:
     * "active" bila /health membalas 2xx, "not_server" bila terjangkau
     * tetapi balasannya bukan 2xx, "unreachable" bila tidak terjangkau.
     */
    suspend fun healthStatus(baseUrl: String): String = withContext(Dispatchers.IO) {
        try {
            val resp = rawRequest(baseUrl, "GET", "/health", null, null)
            if (resp.code !in 200..299) {
                "not_server"
            } else {
                // Server Awd Disposable Mail membalas {"status":"ok"}; balasan 2xx lain
                // (halaman web biasa) dianggap bukan server Awd Disposable Mail.
                val ok = try {
                    JSONObject(resp.body).optString("status") == "ok"
                } catch (e: Exception) {
                    false
                }
                if (ok) "active" else "not_server"
            }
        } catch (e: NetworkException) {
            "unreachable"
        }
    }

    suspend fun login(baseUrl: String, email: String, password: String): Session =
        withContext(Dispatchers.IO) {
            val resp = rawRequest(
                baseUrl, "POST", "/api/v1/auth/login",
                JSONObject().put("email", email).put("password", password), null
            )
            val data = parseOrThrow(resp).getJSONObject("data")
            val s = Session(
                serverUrl = baseUrl,
                email = email,
                accessToken = data.optString("accessToken"),
                refreshToken = data.optString("refreshToken"),
            )
            if (s.accessToken.isBlank()) {
                throw ApiException(resp.code, null, "Token tidak diterima dari server")
            }
            secureStore.save(s)
            session = s
            s
        }

    /** Logout: panggil endpoint server bila ada, selalu bersihkan lokal. */
    suspend fun logout() {
        val s = session
        if (s != null) {
            try {
                withContext(Dispatchers.IO) {
                    rawRequest(
                        s.serverUrl, "POST", "/api/v1/auth/logout",
                        JSONObject().put("refreshToken", s.refreshToken), s.accessToken
                    )
                }
            } catch (e: Exception) {
                // Server lama belum punya endpoint logout; logout lokal tetap jalan.
            }
        }
        secureStore.clear()
        session = null
    }

    /** Unduh lampiran sebagai bytes; token hanya di header Authorization. */
    /** Unduh berkas terautentikasi (backup) sebagai bytes. */
    suspend fun downloadBytes(path: String): ByteArray =
        withContext(Dispatchers.IO) {
            val s = session ?: throw ApiException(401, "UNAUTHORIZED", "Not logged in")
            fun fetch(token: String): Pair<Int, ByteArray> {
                val conn = URL(s.serverUrl + path).openConnection() as HttpURLConnection
                try {
                    conn.connectTimeout = 15000
                    conn.readTimeout = 60000
                    conn.setRequestProperty("Authorization", "Bearer $token")
                    conn.setRequestProperty("User-Agent", userAgent())
                    val code = conn.responseCode
                    val bytes = if (code in 200..299) {
                        conn.inputStream.use { it.readBytes() }
                    } else {
                        conn.errorStream?.use { it.readBytes() } ?: ByteArray(0)
                    }
                    return code to bytes
                } catch (e: IOException) {
                    throw NetworkException(e.message ?: "network error")
                } finally {
                    conn.disconnect()
                }
            }
            var (code, bytes) = fetch(s.accessToken)
            if (code == 401) {
                val refreshed = tryRefresh()
                if (refreshed != null) {
                    val retry = fetch(refreshed.accessToken)
                    code = retry.first
                    bytes = retry.second
                }
            }
            if (code !in 200..299) {
                val msg = try {
                    JSONObject(String(bytes, Charsets.UTF_8))
                        .optJSONObject("error")?.optString("message")
                } catch (e: Exception) {
                    null
                }
                throw ApiException(code, null, msg?.ifBlank { null } ?: "HTTP $code")
            }
            bytes
        }
}
