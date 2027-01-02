package com.awd.disposablemail

/** Teks antarmuka Indonesia/Inggris. */
class L(val lang: String) {
    private fun t(id: String, en: String) = if (lang == "en") en else id

    val appName = "Awd Disposable Mail"
    val tagline = t("Alias email & email sementara", "Email aliases & disposable email")
    val serverAddress = t("Alamat server", "Server address")
    val serverHint = "https://mail.domainanda.com"
    val serverHelp = t(
        "Alamat server Awd Disposable Mail Anda (self-hosted).",
        "Your Awd Disposable Mail server address (self-hosted)."
    )
    val email = "Email"
    val password = t("Kata sandi", "Password")
    val login = t("Masuk", "Sign in")
    val loggingIn = t("Masuk…", "Signing in…")
    val invalidServer = t(
        "Alamat server tidak valid. Gunakan alamat https, contoh https://mail.domainanda.com",
        "Invalid server address. Use an https address, e.g. https://mail.yourdomain.com"
    )
    val serverUnreachable = t(
        "Server tidak terjangkau. Periksa alamat server dan koneksi internet.",
        "Server unreachable. Check the server address and your connection."
    )
    val notDisposableServer = t(
        "Alamat itu terjangkau, tetapi tidak menjawab sebagai server Awd Disposable Mail.",
        "That address is reachable, but does not respond as an Awd Disposable Mail server."
    )
    val invalidCredentials = t("Email atau kata sandi salah.", "Wrong email or password.")
    val serverActive = t("Server aktif", "Server is active")
    val checkingServer = t("Mengecek server…", "Checking server…")
    val checkServer = t("Cek server", "Check server")
    val serverInactive = t(
        "Server tidak aktif atau bukan server Awd Disposable Mail.",
        "Server is not active or is not an Awd Disposable Mail server."
    )
    val fillAll = t("Isi alamat server, email, dan kata sandi.", "Fill in server address, email, and password.")

    val home = t("Beranda", "Home")
    val create = t("Buat", "Create")
    val settings = t("Pengaturan", "Settings")
    val searchAlias = t("Cari alias…", "Search aliases…")
    val filterAll = t("Semua", "All")
    val permanent = t("Permanen", "Permanent")
    val disposable = t("Sementara", "Disposable")
    val active = t("Aktif", "Active")
    val inactive = t("Nonaktif", "Inactive")
    val expired = t("Kedaluwarsa", "Expired")
    val emails = t("email", "emails")
    val unread = t("belum dibaca", "unread")
    val noAlias = t("Belum ada alias.", "No aliases yet.")
    val noAliasHint = t(
        "Buat alias permanen atau email sementara untuk mulai menerima email.",
        "Create a permanent alias or a disposable address to start receiving email."
    )
    val noSearchResult = t("Tidak ada alias yang cocok.", "No matching aliases.")
    val copy = t("Salin", "Copy")
    val copied = t("Alamat disalin", "Address copied")
    val activate = t("Aktifkan", "Activate")
    val deactivate = t("Nonaktifkan", "Deactivate")
    val editForwarding = t("Kelola alias", "Manage alias")
    val delete = t("Hapus", "Delete")
    val cancel = t("Batal", "Cancel")
    val save = t("Simpan", "Save")
    val retry = t("Coba lagi", "Retry")
    val refresh = t("Muat ulang", "Refresh")
    val summaryPermanent = t("Alias permanen aktif", "Active permanent aliases")
    val summaryDisposable = t("Sesi aktif", "Active sessions")
    val summaryUnread = t("Email belum dibaca", "Unread emails")
    val summaryTotal = t("Total email", "Total emails")
    val deleteAliasTitle = t("Hapus alias ini?", "Delete this alias?")
    val deleteAliasBody = t(
        "Alias dan semua email di dalamnya akan dihapus permanen.",
        "The alias and all emails in it will be permanently deleted."
    )
    val forwardingTo = t("Forwarding ke", "Forwards to")
    val forwardingOptional = t("Forwarding (opsional)", "Forwarding (optional)")
    val forwardingHelp = t(
        "Kosongkan untuk menonaktifkan forwarding. Email tetap tersimpan di inbox alias.",
        "Leave empty to disable forwarding. Email is still stored in the alias inbox."
    )

    val createTitle = t("Buat alias baru", "Create a new alias")
    val quickDisposable = t("Email sementara cepat", "Quick disposable email")
    val quickDisposableHelp = t(
        "Alamat acak yang aktif selama durasi pilihan, lalu kedaluwarsa otomatis.",
        "A random address that stays active for the chosen duration, then expires automatically."
    )
    val duration = t("Durasi", "Duration")
    val createDisposable = t("Buat email sementara", "Create disposable email")
    val permanentAlias = t("Alias permanen", "Permanent alias")
    val permanentHelp = t(
        "Alamat kustom yang tetap aktif sampai Anda nonaktifkan atau hapus.",
        "A custom address that stays active until you deactivate or delete it."
    )
    val prefix = t("Nama alias (prefix)", "Alias name (prefix)")
    val prefixHelp = t(
        "3–64 karakter: huruf, angka, titik, atau tanda hubung.",
        "3–64 characters: letters, numbers, dots, or hyphens."
    )
    val invalidPrefix = t("Nama alias tidak valid.", "Invalid alias name.")
    val invalidForwarding = t("Alamat forwarding tidak valid.", "Invalid forwarding address.")
    val createPermanent = t("Buat alias permanen", "Create permanent alias")
    val createdTitle = t("Alias berhasil dibuat", "Alias created")
    val openInbox = t("Buka inbox", "Open inbox")
    val done = t("Selesai", "Done")

    val inbox = "Inbox"
    val noMessages = t("Belum ada email masuk.", "No incoming email yet.")
    val noSubject = t("(tanpa subjek)", "(no subject)")
    val loadMore = t("Muat lebih banyak", "Load more")
    val from = t("Dari", "From")
    val to = t("Ke", "To")
    val subject = t("Subjek", "Subject")
    val attachments = t("Lampiran", "Attachments")
    val download = t("Unduh", "Download")
    val downloaded = t("Tersimpan di Downloads", "Saved to Downloads")
    val downloadFailed = t("Unduhan gagal", "Download failed")
    val deleteMessageTitle = t("Hapus email ini?", "Delete this email?")
    val deleteMessageBody = t("Email akan dihapus permanen.", "The email will be permanently deleted.")
    val loadImages = t("Muat gambar", "Load images")
    val imagesBlocked = t("Gambar eksternal diblokir", "External images blocked")

    val account = t("Akun", "Account")
    val server = "Server"
    val changePassword = t("Ganti kata sandi", "Change password")
    val currentPassword = t("Kata sandi saat ini", "Current password")
    val newPassword = t("Kata sandi baru", "New password")
    val confirmPassword = t("Ulangi kata sandi baru", "Repeat new password")
    val passwordTooShort = t(
        "Kata sandi baru minimal 8 karakter dengan huruf besar, huruf kecil, angka, dan karakter khusus.",
        "New password needs at least 8 characters with uppercase, lowercase, a number, and a special character."
    )
    val passwordMismatch = t("Ulangi kata sandi tidak sama.", "Repeated password does not match.")
    val passwordChanged = t("Kata sandi berhasil diganti.", "Password changed.")
    val changePasswordUnsupported = t(
        "Server Anda belum mendukung ganti kata sandi dari aplikasi. Perbarui server (patch terbaru) lalu coba lagi.",
        "Your server does not support changing the password from the app yet. Update the server (latest patch) and try again."
    )
    val sessions = t("Sesi aktif", "Active sessions")
    val currentSession = t("Sesi ini", "This session")
    val revoke = t("Cabut", "Revoke")
    val revokeOthers = t("Cabut sesi lain", "Revoke other sessions")
    val lastActive = t("Terakhir aktif", "Last active")
    val forwardingAddresses = t("Alamat Penerusan", "Forwarding Addresses")
    val addForwarding = t("Tambah alamat penerusan", "Add forwarding address")
    val webhooks = "Webhook"
    val webhookHelp = t(
        "Server mengirim POST JSON ke URL https ini setiap ada email masuk.",
        "The server sends a JSON POST to this https URL whenever email arrives."
    )
    val addWebhook = t("Tambah webhook", "Add webhook")
    val appearance = t("Preferensi", "Preferences")
    val theme = t("Tema", "Theme")
    val themeSystem = t("Sistem", "System")
    val themeLight = t("Terang", "Light")
    val themeDark = t("Gelap", "Dark")
    val language = t("Bahasa", "Language")
    val security = t("Keamanan", "Security")
    val biometricLock = t("Kunci biometrik", "Biometric lock")
    val biometricHelp = t(
        "Minta sidik jari/wajah saat membuka aplikasi.",
        "Require fingerprint/face when opening the app."
    )
    val biometricUnavailable = t(
        "Biometrik tidak tersedia di perangkat ini.",
        "Biometrics are not available on this device."
    )
    val unlockTitle = t("Buka Awd Disposable Mail", "Unlock Awd Disposable Mail")
    val unlockSubtitle = t("Verifikasi untuk melanjutkan", "Verify to continue")
    val unlock = t("Buka kunci", "Unlock")
    val notifications = t("Notifikasi", "Notifications")
    val polling = t("Periksa email baru berkala", "Check for new email periodically")
    val pollingHelp = t(
        "Diperiksa kira-kira tiap 15 menit di latar belakang. Bukan real-time; notifikasi langsung butuh FCM di server.",
        "Checked roughly every 15 minutes in the background. Not real-time; instant notifications need FCM on the server."
    )
    val logout = t("Keluar", "Sign out")
    val logoutTitle = t("Keluar dari akun ini?", "Sign out of this account?")
    val version = t("Versi", "Version")
    val add = t("Tambah", "Add")
    val emptyList = t("Belum ada.", "None yet.")
    val unknownError = t("Terjadi kesalahan. Coba lagi.", "Something went wrong. Try again.")
    val sessionExpired = t("Sesi berakhir. Silakan masuk lagi.", "Session expired. Please sign in again.")
    // --- Alur awal dua langkah & navigasi baru ---
    val stepServerTitle = t("Hubungkan server", "Connect your server")
    val stepServerHelp = t(
        "Masukkan alamat server Awd Disposable Mail Anda. Aplikasi akan mengecek servernya dulu sebelum Anda masuk.",
        "Enter your Awd Disposable Mail server address. The app checks the server first, before you sign in."
    )
    val stepOf = t("Langkah", "Step")
    val continueLabel = t("Lanjut", "Continue")
    val changeServer = t("Ganti server", "Change server")
    val serverConnected = t("Terhubung ke", "Connected to")
    val signInTitle = t("Masuk ke akun Anda", "Sign in to your account")
    val signInHelp = t(
        "Gunakan email dan kata sandi akun di server ini.",
        "Use the email and password of your account on this server."
    )
    val serverCheckHintIdle = t(
        "Contoh: mail.domainanda.com — https ditambahkan otomatis.",
        "Example: mail.yourdomain.com — https is added automatically."
    )
    val serverUnreachableHint = t(
        "Periksa ejaan alamat, pastikan server sudah ter-deploy, dan koneksi internet aktif. Lalu coba lagi.",
        "Check the spelling, make sure the server is deployed, and that you are online. Then try again."
    )
    val notServerHint = t(
        "Alamat terjangkau tetapi tidak menjawab sebagai server Awd Disposable Mail. Pastikan alamatnya menunjuk ke Worker Awd Disposable Mail.",
        "The address is reachable but does not respond as an Awd Disposable Mail server. Make sure it points to the Awd Disposable Mail Worker."
    )
    val invalidServerHint = t(
        "Gunakan alamat https tanpa path, contoh https://mail.domainanda.com",
        "Use an https address without a path, e.g. https://mail.yourdomain.com"
    )
    val fillEmailPassword = t("Isi email dan kata sandi.", "Fill in your email and password.")
    val invalidEmail = t("Alamat email tidak valid.", "Invalid email address.")
    val tooManyAttempts = t(
        "Terlalu banyak percobaan masuk. Tunggu beberapa menit lalu coba lagi.",
        "Too many sign-in attempts. Wait a few minutes and try again."
    )
    val showPassword = t("Tampilkan kata sandi", "Show password")
    val hidePassword = t("Sembunyikan kata sandi", "Hide password")

    val tabAliases = t("Alias", "Aliases")
    val createDisposableShort = t("Email sementara", "Disposable email")
    val statsTotalAliases = t("Alias aktif", "Active aliases")
    val statsReceived = t("Total Pesan", "Total Messages")
    val statsForwarded = t("Diteruskan", "Forwarded")
    val statsBlocked = t("Diblokir", "Blocked")
    val statsReplied = t("Dibalas", "Replied")
    val openInboxLabel = t("Buka kotak masuk", "Open inbox")

    val passkeys = "Passkey"
    val passkeyHelp = t(
        "Passkey terdaftar untuk akun ini. Menambah passkey baru dilakukan dari dashboard web server Anda.",
        "Passkeys registered for this account. Adding a new passkey is done from your server's web dashboard."
    )
    val passkeyNone = t("Belum ada passkey terdaftar.", "No passkeys registered yet.")
    val passkeyAdded = t("Ditambahkan", "Added")
    val backup = t("Backup database", "Database backup")
    val backupHelp = t(
        "Buat dan unduh backup database server. Restore dilakukan dari dashboard web demi keamanan.",
        "Create and download a server database backup. Restoring is done from the web dashboard for safety."
    )
    val backupCreate = t("Buat backup", "Create backup")
    val backupCreating = t("Membuat backup…", "Creating backup…")
    val backupCreated = t("Backup berhasil dibuat.", "Backup created.")
    val backupNone = t("Belum ada backup.", "No backups yet.")
    val backupDeleteTitle = t("Hapus backup ini?", "Delete this backup?")
    val backupDeleteBody = t(
        "Berkas backup akan dihapus dari server.",
        "The backup file will be deleted from the server."
    )
    val about = t("Tentang", "About")
    val aboutBody = t(
        "Client Android untuk server Awd Disposable Mail Anda: alias permanen dan email sementara, langsung dari HP.",
        "Android client for your Awd Disposable Mail server: permanent aliases and disposable email, right from your phone."
    )
    val accountAndServer = t("Akun", "Account")
    val mailSettings = t("Email", "Mail")
    val loading = t("Memuat…", "Loading…")
    val today = t("Hari ini", "Today")
    val yesterday = t("Kemarin", "Yesterday")
    val earlier = t("Sebelumnya", "Earlier")

    val notifPermissionTitle = t("Aktifkan notifikasi email baru?", "Enable new-email notifications?")
    val notifPermissionBody = t(
        "Awd Disposable Mail memeriksa email baru kira-kira tiap 15 menit dan memberi tahu Anda bila ada yang masuk. Anda bisa mematikannya kapan saja di Pengaturan.",
        "Awd Disposable Mail checks for new email roughly every 15 minutes and notifies you when something arrives. You can turn it off anytime in Settings."
    )
    val notifEnable = t("Aktifkan", "Enable")
    val notifLater = t("Nanti", "Later")
    val notifPermissionGranted = t("Izin notifikasi aktif", "Notification permission granted")
    val notifPermissionDenied = t(
        "Izin notifikasi belum diberikan, jadi email baru tidak akan diberitahukan.",
        "Notification permission is not granted, so new email will not be announced."
    )
    val notifScheduleFailed = t(
        "Notifikasi belum bisa diaktifkan di perangkat ini. Coba lagi, atau periksa izin notifikasi aplikasi di pengaturan Android.",
        "Notifications could not be enabled on this device. Try again, or check the app notification permission in Android settings."
    )
    val updateScheduleFailed = t(
        "Pengecekan pembaruan berkala belum bisa diaktifkan di perangkat ini.",
        "Periodic update checks could not be enabled on this device."
    )
    val newEmailNotifTitle = t("Email baru di Awd Disposable Mail", "New email in Awd Disposable Mail")
    fun newEmailNotifBody(count: Int) =
        if (lang == "en") "$count new email(s) received" else "$count email baru masuk"

    // --- Dua menu seperti web: Alias | Email Sementara | Pengaturan ---
    val tabTemp = t("Email Sementara", "Temp")
    val aliasPageTitle = t("Email Aktif", "Active Aliases")
    val aliasPageSubtitle = t(
        "Kelola alamat routing dan pantau volume email masuk.",
        "Manage your routing addresses and monitor incoming volume."
    )
    val createAlias = t("Buat Alias", "Create Alias")
    val noPermanentAliasYet = t("Belum ada alias", "No aliases yet")
    val noPermanentAliasHint = t(
        "Buat alias pertama untuk memulai",
        "Create your first alias to get started"
    )
    val tempPageTitle = t("Email Sementara", "Temp Mail")
    val tempNoSession = t("Tidak ada sesi aktif", "No active sessions")
    val tempNoSessionHint = t(
        "Buat alamat email sementara",
        "Generate a temporary email address"
    )
    val tempGenerate = t("Buat Email Sementara", "Generate Temporary Email")
    val tempNew = t("Email Sementara Baru", "New Temporary Email")
    val tempNoEmails = t("Belum ada email masuk", "No email yet")
    val tempNoEmailsHint = t(
        "Salin alamat di atas dan gunakan untuk mendaftar. Email yang masuk akan tampil di sini.",
        "Copy the address above and use it to sign up. Incoming email will appear here."
    )
    val activeAddress = t("Alamat aktif", "Active address")
    val otherSessions = t("Sesi lain", "Other sessions")
    val manageTemp = t("Kelola", "Manage")
    val inboxTitle = t("Kotak masuk", "Inbox")
    val tempSessions = t("Sesi aktif", "Active sessions")
    val deleteTempTitle = t("Hapus email sementara ini?", "Delete this temp email?")
    val searchTemp = t("Cari email sementara…", "Search temporary email…")
    val createRandom = t("Acak", "Random")
    val createCustom = t("Kustom", "Custom")
    val createPrefix = t("Prefix email", "Email prefix")
    val createForwarding = t("Alamat penerusan", "Forwarding address")
    val createNoForwarding = t(
        "Tambahkan alamat penerusan di Pengaturan terlebih dahulu.",
        "Add a forwarding address in Settings first."
    )
    val goToSettings = t("Buka Pengaturan", "Open Settings")
    val createSubmit = t("Simpan Alias", "Save Alias")
    val createSaving = t("Menyimpan...", "Saving...")
    val randomHelpPermanent = t(
        "Alamat dibuatkan acak oleh server dan diteruskan ke alamat penerusan pilihan Anda.",
        "The server generates a random address that forwards to your chosen forwarding address."
    )
    val customHelpPermanent = t(
        "Tentukan sendiri nama aliasnya, lalu pilih alamat penerusannya.",
        "Choose the alias name yourself, then pick its forwarding address."
    )
    val randomHelpTemp = t(
        "Alamat sementara dibuatkan acak oleh server selama durasi pilihan.",
        "The server generates a random temporary address for the chosen duration."
    )
    val customHelpTemp = t(
        "Tentukan sendiri nama email sementaranya selama durasi pilihan.",
        "Choose the temporary email name yourself for the chosen duration."
    )
    fun createdToast(address: String) =
        if (lang == "en") "$address created" else "$address dibuat"
    val manageAlias = t("Kelola alias", "Manage alias")
    val manageSaveAlias = t("Simpan Alias", "Save Alias")
    val manageDeleteAlias = t("Hapus Alias", "Delete Alias")
    val manageDeleteDisposable = t("Hapus Disposable", "Delete Disposable")
    val forwardingActive = t("Penerusan Aktif", "Forwarding Active")
    val forwardingPaused = t("Penerusan Dijeda", "Forwarding Paused")
    val aliasActiveLabel = t("Email Aktif", "Alias Active")
    val aliasInactiveLabel = t("Alias Nonaktif", "Alias Disabled")
    val viewInbox = t("Lihat Inbox", "View Inbox")
    val statsHandled = t("Ditangani", "Handled")

    // --- Pembaruan dari GitHub Releases ---
    val updateAvailable = t("Pembaruan tersedia", "Update available")
    val updateCurrent = t("Versi saat ini", "Current version")
    val updateLater = t("Nanti", "Later")
    val updateDownloadInstall = t("Unduh & pasang", "Download & install")
    val updateDownloading = t("Mengunduh pembaruan…", "Downloading update…")
    val updateDownloadFailed = t("Unduhan gagal", "Download failed")
    val updateInstallPermission = t(
        "Izinkan Awd Disposable Mail memasang aplikasi dari sumber ini, lalu tekan Unduh & pasang lagi.",
        "Allow Awd Disposable Mail to install apps from this source, then tap Download & install again."
    )
    val updateAutoCheck = t("Cek pembaruan otomatis", "Check for updates automatically")
    val updateAutoCheckHelp = t(
        "Diperiksa saat aplikasi dibuka dan berkala harian dari rilis GitHub.",
        "Checked when the app opens and daily in the background from GitHub releases."
    )
    val updateCheckNow = t("Cek pembaruan", "Check for updates")
    val updateChecking = t("Mengecek pembaruan…", "Checking for updates…")
    val updateUpToDate = t(
        "Sudah versi terbaru.",
        "You are on the latest version."
    )
    val updateNoRelease = t(
        "Belum ada rilis pembaruan di GitHub.",
        "No update release on GitHub yet."
    )
    val diagnostics = t("Diagnostik", "Diagnostics")
    val diagnosticsHelp = t(
        "Log crash dan kegagalan terakhir yang tersimpan di perangkat ini. Log tidak memuat kata sandi, token, alamat server, atau isi email. Salin atau bagikan log ini saat melaporkan kendala.",
        "The last crash and failure log stored on this device. The log contains no password, token, server address, or email content. Copy or share it when reporting a problem."
    )
    val diagnosticsEmpty = t(
        "Belum ada log. Bila aplikasi crash, lognya akan tersimpan di sini dan bisa dibuka sesudah aplikasi dibuka lagi.",
        "No log yet. If the app crashes, its log is stored here and can be opened after reopening the app."
    )
    val diagnosticsRowHelp = t(
        "Lihat, salin, atau bagikan log crash terakhir",
        "View, copy, or share the last crash log"
    )
    val copiedLog = t("Log disalin", "Log copied")
    val share = t("Bagikan", "Share")
    val diagnosticsShareSubject = t(
        "Log diagnostik Awd Disposable Mail",
        "Awd Disposable Mail diagnostics log"
    )
    val diagnosticsCleared = t("Log dihapus", "Log deleted")
    val updateUnreachable = t(
        "Tidak bisa menghubungi GitHub. Periksa koneksi internet lalu coba lagi.",
        "Could not reach GitHub. Check your connection and try again."
    )
    val back = t("Kembali", "Back")
}
