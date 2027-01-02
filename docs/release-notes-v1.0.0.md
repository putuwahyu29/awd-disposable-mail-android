Awd Disposable Mail v1.0.0 adalah rilis perdana repositori baru yang telah diaudit dan distandarkan.

## Fitur Utama

- **Alur awal dua langkah:** verifikasi server HTTPS (`/health`) milikmu sendiri lalu masuk dengan email dan kata sandi (tanpa alamat server hardcoded).
- **Menu Alias & Email Sementara:** pengelolaan alias permanen dan alamat sementara (15 menit, 1 jam, 24 jam, 7 hari) dengan mode Acak/Kustom.
- **Inbox & pembaca email aman:** indikator belum dibaca, tampilan teks polos atau HTML terisolasi (JavaScript mati, gambar eksternal diblokir default), serta daftar lampiran.
- **Pengaturan lengkap:** akun, ganti kata sandi, sesi aktif, passkey, alamat penerusan, webhook, backup database, tema, bahasa, dan kunci biometrik.
- **Notifikasi berkala & cek pembaruan aman:** polling ~15 menit via WorkManager serta pembaruan dari GitHub Releases dengan verifikasi ukuran + SHA-256 wajib (fail-closed).
- **Log diagnostik privat:** pencatatan crash yang otomatis menyamarkan URL, email, token, kata sandi, dan secret.
- **Standarisasi proyek:** Gradle Version Catalog, `./gradlew` di CI, `BuildConfig.VERSION_NAME`, aturan R8 terarah, `network_security_config.xml`, dan izin unduhan API 26–28.

## Catatan Pemasangan

Butuh Android 8.0 (API 26) atau lebih baru dan server Awd Disposable Mail aktif beserta akunnya. APK ditandatangani kunci rilis resmi.

---

Awd Disposable Mail v1.0.0 is the initial release of the newly audited and standardized repository.

## Key Features

- **Two-step onboarding:** verify your self-hosted HTTPS server (`/health`) first, then sign in with email and password (no hardcoded server address).
- **Alias & Temp workflows:** manage permanent aliases and disposable addresses (15m, 1h, 24h, 7d) with Random or Custom prefixes.
- **Safe email reader:** unread indicators, plain-text or sandboxed HTML rendering (JavaScript disabled, remote images blocked by default), and attachment listing.
- **Full settings:** account, password change, active sessions, passkeys, forwarding addresses, webhooks, database backups, theme, language, and biometric lock.
- **Notifications & verified updates:** ~15-minute WorkManager polling and GitHub Releases updates with fail-closed size and SHA-256 verification.
- **Privacy-safe diagnostics:** on-device crash logs that automatically redact URLs, email addresses, tokens, passwords, and secrets.
- **Project standards:** Gradle Version Catalog, `./gradlew` in CI, `BuildConfig.VERSION_NAME`, targeted R8 keep rules, `network_security_config.xml`, and API 26–28 download permission.

## Installation Notes

Requires Android 8.0 (API 26) or newer and a running Awd Disposable Mail server with an account. Signed with the official release key.
