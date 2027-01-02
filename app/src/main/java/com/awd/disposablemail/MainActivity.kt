package com.awd.disposablemail

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

sealed interface Screen {
    /** Langkah 1 alur awal: hubungkan + cek server. */
    data object ServerSetup : Screen
    /** Langkah 2 alur awal: masuk pada server yang sudah terhubung. */
    data class Login(val serverUrl: String) : Screen
    /** Menu web: Alias (hanya permanen), halaman awal sesudah login. */
    data object Aliases : Screen
    /** Menu web: Email Sementara (hanya disposable aktif + inbox terpilih). */
    data object Disposable : Screen
    /** Buat alias untuk satu jenis ("permanent" | "disposable"), seperti sheet web. */
    data class Create(val type: String) : Screen
    data object Settings : Screen
    /** Pengaturan > Diagnostik: log crash tersimpan. */
    data object Diagnostics : Screen
    data class Inbox(val aliasId: String) : Screen
    data class Message(
        val aliasId: String,
        val messageId: String,
        /** Asal layar: "inbox" (inbox per alias) atau "temp" (halaman Email Sementara). */
        val origin: String = "inbox",
    ) : Screen
}

class AppState(val activity: FragmentActivity) {
    val prefs = Prefs(activity)
    val secure = SecureStore(activity)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    var lang by mutableStateOf(prefs.language)
    val strings: L get() = L(lang)
    var themeMode by mutableStateOf(prefs.theme)

    var session by mutableStateOf<Session?>(secure.load())
    val api = ApiClient(secure, session) {
        // Dipanggil dari thread IO saat refresh gagal.
        scope.launch {
            session = null
            screen = initialAuthScreen()
            toast(strings.sessionExpired)
        }
    }

    var screen by mutableStateOf<Screen>(
        if (session != null) Screen.Aliases else initialAuthScreen()
    )

    var aliases by mutableStateOf<List<Alias>>(emptyList())
    var aliasesLoading by mutableStateOf(false)
    var aliasesError by mutableStateOf<String?>(null)
    val unreadByAlias = mutableStateMapOf<String, Int>()

    /** Email sementara yang sedang dipilih di halaman Email Sementara. */
    var selectedTempId by mutableStateOf<String?>(null)

    /** Tujuan deep link notifikasi (aliasId, messageId) yang menunggu dibuka,
     *  misalnya saat aplikasi masih terkunci biometrik. */
    var pendingDeepLink by mutableStateOf<Pair<String, String>?>(null)
    var lastForegroundRefresh: Long = 0L

    /** Layar awal tanpa sesi: langsung langkah masuk bila server terakhir
     *  sudah pernah terverifikasi, selain itu langkah hubungkan server. */
    fun initialAuthScreen(): Screen {
        val server = prefs.serverUrl
        return if (server.isNotBlank() && prefs.serverVerified) {
            Screen.Login(server)
        } else {
            Screen.ServerSetup
        }
    }

    init {
        // Tampilan awal dari cache selagi memuat dari server.
        try {
            if (prefs.cachedAliasesJson.isNotBlank()) {
                aliases = parseAliases(JSONArray(prefs.cachedAliasesJson))
            }
        } catch (e: Exception) {
            aliases = emptyList()
        }
    }

    /** Pesan snackbar Material yang sedang ditampilkan (null = tidak ada). */
    var snackbarMessage by mutableStateOf<String?>(null)

    fun toast(message: String) {
        snackbarMessage = message
    }

    fun aliasById(id: String): Alias? = aliases.firstOrNull { it.id == id }

    fun loadAliases(countUnread: Boolean = true) {
        if (session == null) return
        aliasesLoading = true
        scope.launch {
            try {
                val all = mutableListOf<Alias>()
                var page = 1
                var totalPages = 1
                while (page <= totalPages) {
                    val json = api.request("GET", "/api/v1/aliases?page=$page&perPage=100")
                    val data = json.optJSONArray("data") ?: JSONArray()
                    all += parseAliases(data)
                    totalPages = json.optJSONObject("pagination")?.optInt("totalPages", 1) ?: 1
                    page++
                }
                aliases = all
                aliasesError = null
                prefs.cachedAliasesJson = JSONArray().apply {
                    all.forEach { a ->
                        put(
                            org.json.JSONObject()
                                .put("id", a.id).put("prefix", a.prefix)
                                .put("domain", a.domain).put("type", a.type)
                                .put("status", a.status)
                                .put("forwardingAddress", a.forwardingAddress ?: org.json.JSONObject.NULL)
                                .put("forwardingEnabled", a.forwardingEnabled)
                                .put("expiresAt", a.expiresAt ?: org.json.JSONObject.NULL)
                                .put("createdAt", a.createdAt)
                                .put("emailCount", a.emailCount)
                                .put("handledCount", a.handledCount)
                                .put("forwardedCount", a.forwardedCount)
                                .put("repliedCount", a.repliedCount)
                                .put("blockedCount", a.blockedCount)
                        )
                    }
                }.toString()
                if (countUnread) countUnread(all)
            } catch (e: Exception) {
                if (session != null) aliasesError = friendlyError(e, strings)
            } finally {
                aliasesLoading = false
            }
        }
    }

    private fun countUnread(all: List<Alias>) {
        // Hitung belum dibaca dari halaman pertama tiap alias aktif.
        val targets = all.filter { it.isActive && it.emailCount > 0 }.take(30)
        scope.launch {
            for (alias in targets) {
                try {
                    val json = api.request(
                        "GET", "/api/v1/aliases/${alias.id}/messages?page=1&perPage=100"
                    )
                    val msgs = parseMessages(json.optJSONArray("data") ?: JSONArray())
                    unreadByAlias[alias.id] = msgs.count { !it.isRead }
                } catch (e: Exception) {
                    // Abaikan; ringkasan memakai data yang berhasil diambil.
                }
            }
        }
    }

    fun refreshAll() {
        loadAliases()
    }

    /** Pembaruan yang menunggu ditampilkan sebagai modal. */
    var updateInfo by mutableStateOf<UpdateChecker.UpdateInfo?>(null)
    var updateChecking by mutableStateOf(false)
    /** Hasil pengecekan manual untuk ditampilkan di Pengaturan. */
    var updateCheckMessage by mutableStateOf<String?>(null)

    /**
     * Cek pembaruan GitHub Releases. Otomatis: hanya bila sakelar aktif,
     * maksimal sekali per 6 jam, dan diam bila belum ada rilis/offline
     * atau versi itu sudah ditolak ("Nanti"). Manual selalu menampilkan
     * hasil, termasuk modal untuk versi yang pernah ditolak.
     */
    fun checkForUpdate(manual: Boolean = false, force: Boolean = false) {
        if (updateChecking) return
        val now = System.currentTimeMillis()
        if (!manual && !force) {
            if (!prefs.updateAutoCheck) return
            if (now - prefs.lastUpdateCheck < 6 * 3600_000L) return
        }
        updateChecking = true
        if (manual) updateCheckMessage = strings.updateChecking
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                UpdateChecker.check(currentVersionName(activity))
            }
            updateChecking = false
            when (result) {
                is UpdateChecker.Result.Available -> {
                    prefs.lastUpdateCheck = System.currentTimeMillis()
                    if (manual || force ||
                        result.info.version != prefs.dismissedUpdateVersion
                    ) {
                        updateInfo = result.info
                    }
                    if (manual) updateCheckMessage = null
                }
                is UpdateChecker.Result.UpToDate -> {
                    prefs.lastUpdateCheck = System.currentTimeMillis()
                    if (manual) updateCheckMessage = strings.updateUpToDate
                }
                UpdateChecker.Result.NoRelease -> {
                    prefs.lastUpdateCheck = System.currentTimeMillis()
                    if (manual) updateCheckMessage = strings.updateNoRelease
                }
                UpdateChecker.Result.Unreachable -> {
                    if (manual) updateCheckMessage = strings.updateUnreachable
                }
            }
        }
    }

    fun dismissUpdate(rememberDismissal: Boolean = true) {
        if (rememberDismissal) {
            updateInfo?.let { prefs.dismissedUpdateVersion = it.version }
        }
        updateInfo = null
    }

    /** Status izin notifikasi, diperbarui dari onRequestPermissionsResult. */
    var notifPermissionGranted by mutableStateOf(PollWorker.hasPermission(activity))

    /** Status switch notifikasi; cermin prefs agar UI ikut berubah bila
     *  penjadwalan gagal sesudah izin dijawab. */
    var pollingEnabled by mutableStateOf(prefs.pollingEnabled)

    fun updatePollingEnabled(enabled: Boolean) {
        pollingEnabled = enabled
        prefs.pollingEnabled = enabled
    }

    /**
     * Minta izin notifikasi lewat ActivityCompat dengan requestCode kecil.
     * JANGAN memakai rememberLauncherForActivityResult RequestPermission:
     * launcher itu menghasilkan requestCode di atas 16 bit bawah dan
     * FragmentActivity (dipakai untuk BiometricPrompt) menolaknya dengan
     * IllegalArgumentException "Can only use lower 16 bits for
     * requestCode" — crash saat mengaktifkan notifikasi.
     */
    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) {
            onNotificationPermissionResult(true)
            return
        }
        ActivityCompat.requestPermissions(
            activity,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            MainActivity.REQUEST_NOTIFICATION_PERMISSION
        )
    }

    /** Hasil izin notifikasi, diteruskan MainActivity.onRequestPermissionsResult. */
    fun onNotificationPermissionResult(granted: Boolean) {
        notifPermissionGranted = granted
        prefs.notifPermissionAsked = true
        // Jadwalkan sesudah izin diberikan, bukan bersamaan dengan
        // permintaan izin. Kegagalan tidak boleh menjatuhkan aplikasi.
        if (granted && prefs.pollingEnabled && !PollWorker.schedule(activity)) {
            updatePollingEnabled(false)
            toast(strings.notifScheduleFailed)
        }
    }

    fun onLoggedIn(s: Session) {
        session = s
        api.session = s
        prefs.serverUrl = s.serverUrl
        prefs.serverVerified = true
        prefs.lastPollCheck = 0L
        selectedTempId = null
        screen = Screen.Aliases
        if (prefs.pollingEnabled) PollWorker.schedule(activity)
        loadAliases()
    }

    fun logout() {
        scope.launch {
            api.logout()
            session = null
            aliases = emptyList()
            unreadByAlias.clear()
            selectedTempId = null
            prefs.cachedAliasesJson = ""
            PollWorker.cancel(activity)
            screen = initialAuthScreen()
        }
    }
}

class MainActivity : FragmentActivity() {
    companion object {
        /** RequestCode kecil (< 16 bit) untuk izin notifikasi. */
        const val REQUEST_NOTIFICATION_PERMISSION = 1001
    }

    private var locked by mutableStateOf(false)
    private var promptShowing = false
    private lateinit var state: AppState

    private fun handleDeepLink(intent: Intent?) {
        val aliasId = intent?.getStringExtra(PollWorker.EXTRA_ALIAS_ID)
        val messageId = intent?.getStringExtra(PollWorker.EXTRA_MESSAGE_ID)
        if (!aliasId.isNullOrBlank() && !messageId.isNullOrBlank()) {
            state.pendingDeepLink = aliasId to messageId
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::state.isInitialized) {
            handleDeepLink(intent)
            if (intent.getBooleanExtra(UpdateWorker.EXTRA_CHECK_UPDATE, false)) {
                state.checkForUpdate(force = true)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATION_PERMISSION &&
            ::state.isInitialized
        ) {
            val granted = grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            state.onNotificationPermissionResult(granted)
        }
    }

    override fun onResume() {
        super.onResume()
        // Kembali ke depan: segarkan inbox + badge, dibatasi agar tidak
        // membebani server (maksimal sekali per menit).
        if (::state.isInitialized && state.session != null) {
            val now = System.currentTimeMillis()
            if (now - state.lastForegroundRefresh > 60_000L) {
                state.lastForegroundRefresh = now
                state.refreshAll()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        state = AppState(this)
        handleDeepLink(intent)
        state.lastForegroundRefresh = System.currentTimeMillis()
        locked = state.session != null && state.prefs.biometricLock && biometricAvailable()
        // Pembaruan: worker harian + cek saat dibuka (dibatasi 6 jam).
        if (state.prefs.updateAutoCheck) UpdateWorker.schedule(this)
        val forceUpdateCheck =
            intent?.getBooleanExtra(UpdateWorker.EXTRA_CHECK_UPDATE, false) == true
        state.checkForUpdate(force = forceUpdateCheck)
        if (state.session != null && state.prefs.pollingEnabled) {
            // Kegagalan menjadwalkan polling tidak boleh menjatuhkan aplikasi.
            PollWorker.schedule(this)
        }
        setContent {
            AwdMailTheme(state) {
                Surface(
                    Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when {
                        locked -> LockScreen(state) { showBiometricPrompt() }
                        state.session == null -> when (val s = state.screen) {
                            is Screen.Login -> SignInScreen(state, s.serverUrl)
                            else -> ServerSetupScreen(state)
                        }
                        else -> MainShell(state)
                    }
                }
            }
            LaunchedEffect(locked) {
                if (locked) showBiometricPrompt()
            }
            if (!locked) {
                state.updateInfo?.let { info -> UpdateDialog(state, info) }
            }
            // Deep link notifikasi dibuka sesudah sesi ada dan kunci terbuka.
            LaunchedEffect(locked, state.session, state.pendingDeepLink) {
                val target = state.pendingDeepLink
                if (!locked && state.session != null && target != null) {
                    state.pendingDeepLink = null
                    if (state.aliases.isEmpty()) state.loadAliases()
                    val targetAlias = state.aliasById(target.first)
                    if (targetAlias?.isDisposable == true) {
                        state.selectedTempId = target.first
                    }
                    state.screen = Screen.Message(
                        target.first, target.second,
                        origin = if (targetAlias?.isDisposable == true) "temp" else "inbox"
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (::state.isInitialized && state.session != null &&
            state.prefs.biometricLock && !promptShowing && biometricAvailable()
        ) {
            locked = true
        }
    }

    fun biometricAvailable(): Boolean {
        val manager = BiometricManager.from(this)
        val authenticators = if (Build.VERSION.SDK_INT >= 30) {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        }
        return manager.canAuthenticate(authenticators) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun showBiometricPrompt() {
        if (promptShowing) return
        if (!biometricAvailable()) {
            locked = false
            return
        }
        promptShowing = true
        val strings = state.strings
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    promptShowing = false
                    locked = false
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    promptShowing = false
                    // Tetap terkunci; pengguna bisa menekan tombol Buka kunci.
                }
            }
        )
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(strings.unlockTitle)
            .setSubtitle(strings.unlockSubtitle)
        if (Build.VERSION.SDK_INT >= 30) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        prompt.authenticate(builder.build())
    }
}

@Composable
fun AwdMailTheme(state: AppState, content: @Composable () -> Unit) {
    val dark = when (state.themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFFA8C7FA),
            onPrimary = Color(0xFF0A2A5E),
            primaryContainer = Color(0xFF1B4B8F),
            onPrimaryContainer = Color(0xFFDCE9FF),
            secondary = Color(0xFFA9BCD4),
            onSecondary = Color(0xFF1C2A3D),
            secondaryContainer = Color(0xFF24344A),
            onSecondaryContainer = Color(0xFFD9E6F5),
            tertiary = Color(0xFFB7C9DE),
            onTertiary = Color(0xFF22303F),
            tertiaryContainer = Color(0xFF2C3542),
            onTertiaryContainer = Color(0xFFDCE6F2),
            background = Color(0xFF101216),
            onBackground = Color(0xFFE7EAF0),
            surface = Color(0xFF171A21),
            onSurface = Color(0xFFE7EAF0),
            surfaceVariant = Color(0xFF2E333E),
            onSurfaceVariant = Color(0xFFC2CAD6),
            surfaceDim = Color(0xFF101216),
            surfaceBright = Color(0xFF343A46),
            surfaceContainerLowest = Color(0xFF0B0D10),
            surfaceContainerLow = Color(0xFF1A1E26),
            surfaceContainer = Color(0xFF1F242E),
            surfaceContainerHigh = Color(0xFF2A303C),
            surfaceContainerHighest = Color(0xFF353C49),
            outline = Color(0xFF99A3B4),
            outlineVariant = Color(0xFF454D5C),
            error = Color(0xFFFFB4A8),
            onError = Color(0xFF5F130B),
            errorContainer = Color(0xFF7A271C),
            onErrorContainer = Color(0xFFF9DEDC),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF0B5ED7),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD8E6FB),
            onPrimaryContainer = Color(0xFF0A2A5E),
            secondary = Color(0xFF33567D),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFDCE8F5),
            onSecondaryContainer = Color(0xFF17365A),
            tertiary = Color(0xFF4A6076),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFE1EAF3),
            onTertiaryContainer = Color(0xFF24384C),
            background = Color(0xFFF7F9FC),
            onBackground = Color(0xFF171C24),
            surface = Color.White,
            onSurface = Color(0xFF171C24),
            surfaceVariant = Color(0xFFDFE6F0),
            onSurfaceVariant = Color(0xFF414E63),
            surfaceDim = Color(0xFFD9E0EA),
            surfaceBright = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF0F3F8),
            surfaceContainer = Color(0xFFEAF0F7),
            surfaceContainerHigh = Color(0xFFDFE8F3),
            surfaceContainerHighest = Color(0xFFD3DFEE),
            outline = Color(0xFF6E7B8F),
            outlineVariant = Color(0xFFC3CEDD),
            error = Color(0xFFB3261E),
            onError = Color.White,
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B),
        )
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        window.statusBarColor = colors.background.toArgb()
        window.navigationBarColor = colors.surface.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
    MaterialTheme(
        colorScheme = colors,
        typography = Typography(
            headlineMedium = TextStyle(
                fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold
            ),
            titleLarge = TextStyle(
                fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold
            ),
            titleMedium = TextStyle(
                fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold
            ),
            titleSmall = TextStyle(
                fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold
            ),
            bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
            bodyMedium = TextStyle(fontSize = 14.5.sp, lineHeight = 20.sp),
            bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
            labelLarge = TextStyle(
                fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold
            ),
            labelMedium = TextStyle(
                fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium
            ),
            labelSmall = TextStyle(
                fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold
            ),
        ),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(18.dp),
            extraLarge = RoundedCornerShape(24.dp),
        ),
        content = content
    )
}

@Composable
fun LockScreen(state: AppState, onUnlock: () -> Unit) {
    val strings = state.strings
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LogoMark(76)
        Spacer(Modifier.height(20.dp))
        Text(strings.appName, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(6.dp))
            Text(strings.unlockSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onUnlock,
            modifier = Modifier.height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text(strings.unlock) }
    }
}

@Composable
fun MainShell(state: AppState) {
    val strings = state.strings
    val screen = state.screen
    val topLevel = screen is Screen.Aliases || screen is Screen.Disposable ||
        screen is Screen.Settings
    val unreadPermanent = remember(state.aliases, state.unreadByAlias.values.toList()) {
        unreadForType(state.aliases, state.unreadByAlias, "permanent")
    }
    val unreadDisposable = remember(state.aliases, state.unreadByAlias.values.toList()) {
        unreadForType(state.aliases, state.unreadByAlias, "disposable")
    }

    // Izin notifikasi diminta sekali sesudah login pertama, dengan
    // penjelasan singkat lebih dulu. Ditolak pun aplikasi tetap jalan;
    // statusnya bisa diubah lagi di Pengaturan.
    var showNotifPermissionDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && state.prefs.pollingEnabled &&
            !state.prefs.notifPermissionAsked &&
            ContextCompat.checkSelfPermission(
                state.activity, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            showNotifPermissionDialog = true
        }
        if (state.aliases.isEmpty()) state.loadAliases()
    }

    if (showNotifPermissionDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                showNotifPermissionDialog = false
                state.prefs.notifPermissionAsked = true
            },
            icon = {
                Icon(
                    Icons.Filled.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text(strings.notifPermissionTitle) },
            text = { Text(strings.notifPermissionBody) },
            confirmButton = {
                Button(onClick = {
                    showNotifPermissionDialog = false
                    state.requestNotificationPermission()
                }) { Text(strings.notifEnable) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showNotifPermissionDialog = false
                    state.prefs.notifPermissionAsked = true
                }) { Text(strings.notifLater) }
            }
        )
    }

    BackHandler(enabled = !topLevel) {
        state.screen = when (screen) {
            is Screen.Message ->
                if (screen.origin == "temp") Screen.Disposable
                else Screen.Inbox(screen.aliasId)
            is Screen.Inbox ->
                if (state.aliasById(screen.aliasId)?.isDisposable == true) {
                    Screen.Disposable
                } else Screen.Aliases
            is Screen.Create ->
                if (screen.type == "disposable") Screen.Disposable else Screen.Aliases
            is Screen.Diagnostics -> Screen.Settings
            else -> Screen.Aliases
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            state.snackbarMessage = null
        }
    }

    Scaffold(
        // Tanpa ini Scaffold memberi padding status bar, lalu TopAppBar tiap
        // layar memberi inset status bar lagi -> jarak kosong dobel di atas
        // header. TopAppBar/NavigationBar menangani inset-nya sendiri.
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (topLevel) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    NavigationBarItem(
                        selected = screen is Screen.Aliases,
                        onClick = { state.screen = Screen.Aliases },
                        icon = {
                            BadgedBox(badge = {
                                if (unreadPermanent > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                                        Text(if (unreadPermanent > 99) "99+" else "$unreadPermanent")
                                    }
                                }
                            }) {
                                Icon(
                                    Icons.Filled.AlternateEmail,
                                    contentDescription = strings.tabAliases
                                )
                            }
                        },
                        label = { Text(strings.tabAliases) }
                    )
                    NavigationBarItem(
                        selected = screen is Screen.Disposable,
                        onClick = { state.screen = Screen.Disposable },
                        icon = {
                            BadgedBox(badge = {
                                if (unreadDisposable > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                                        Text(
                                            if (unreadDisposable > 99) "99+"
                                            else "$unreadDisposable"
                                        )
                                    }
                                }
                            }) {
                                Icon(
                                    Icons.Filled.Timer,
                                    contentDescription = strings.tabTemp
                                )
                            }
                        },
                        label = { Text(strings.tabTemp) }
                    )
                    NavigationBarItem(
                        selected = screen is Screen.Settings,
                        onClick = { state.screen = Screen.Settings },
                        icon = {
                            Icon(Icons.Filled.Settings, contentDescription = strings.settings)
                        },
                        label = { Text(strings.settings) }
                    )
                }
            }
        },
        floatingActionButton = {
            when (screen) {
                is Screen.Aliases -> FloatingActionButton(
                    onClick = { state.screen = Screen.Create("permanent") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Filled.Add, contentDescription = strings.createAlias) }
                is Screen.Disposable -> FloatingActionButton(
                    onClick = { state.screen = Screen.Create("disposable") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Filled.Add, contentDescription = strings.tempGenerate) }
                else -> {}
            }
        }
    ) { padding ->
        Surface(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screen"
            ) { current ->
                when (current) {
                    is Screen.Aliases -> AliasesScreen(state)
                    is Screen.Disposable -> DisposableScreen(state)
                    is Screen.Create -> CreateScreen(state, current.type)
                    is Screen.Settings -> SettingsScreen(state)
                    is Screen.Diagnostics -> DiagnosticsScreen(state)
                    is Screen.Inbox -> InboxScreen(state, current.aliasId)
                    is Screen.Message -> MessageScreen(
                        state, current.aliasId, current.messageId, current.origin
                    )
                    is Screen.ServerSetup -> ServerSetupScreen(state)
                    is Screen.Login -> SignInScreen(state, current.serverUrl)
                }
            }
        }
    }
}
