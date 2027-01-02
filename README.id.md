<div align="center">

  <img src="branding/awd-disposable-mail-logo.svg" width="112" height="112" alt="Logo Awd Disposable Mail" />

  <h1>Awd Disposable Mail untuk Android</h1>

  <p>
    <strong>Klien native Jetpack Compose untuk server alias email &amp; inbox sementara self-hosted milikmu.</strong>
  </p>

  <p>
    <a href="https://github.com/putuwahyu29/awd-disposable-mail-android/actions/workflows/android-ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/putuwahyu29/awd-disposable-mail-android/android-ci.yml?branch=main&style=flat-square&label=CI" alt="Status CI" /></a>
    <a href="https://github.com/putuwahyu29/awd-disposable-mail-android/releases/latest"><img src="https://img.shields.io/github/v/release/putuwahyu29/awd-disposable-mail-android?style=flat-square&color=0ea5e9" alt="Rilis Terbaru" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square" alt="Lisensi MIT" /></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.0.21" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  </p>

  <p>
    <a href="README.md">English</a> · <strong>Bahasa Indonesia</strong>
  </p>

  <p>
    <a href="#fitur">Fitur</a> •
    <a href="#arsitektur">Arsitektur</a> •
    <a href="#instalasi">Instalasi</a> •
    <a href="#mulai-menggunakan">Mulai Menggunakan</a> •
    <a href="#keamanan--privasi">Keamanan</a> •
    <a href="#pengembangan-lokal">Pengembangan</a> •
    <a href="#cicd--rilis">Rilis</a>
  </p>

</div>

---

## Ringkasan

**Awd Disposable Mail untuk Android** adalah aplikasi Android client native resmi untuk [Awd Disposable Mail](https://github.com/putuwahyu29/awd-disposable-mail) — layanan alias email dan email sementara open-source yang mengutamakan privasi, berjalan di atas **Cloudflare Workers, D1, R2, Hono, dan React**.

Aplikasi ini murni sebagai klien: **tidak ada alamat server yang di-hardcode**. Seluruh email tetap berada di server milikmu, dan aplikasi berkomunikasi langsung lewat REST API (`/api/v1`) dengan sesi terenkripsi menggunakan Android Keystore.

> **Hanya Baca & Kelola Email Masuk:** Sama seperti dashboard web, aplikasi ini berfokus pada menerima, membaca, dan mengelola alias serta email sementara. Fitur kirim atau balas email memang tidak didukung.

---

## Fitur

| Bagian | Kemampuan |
| :--- | :--- |
| **Alur Awal Dua Langkah** | Verifikasi alamat server HTTPS milikmu (`/health`) terlebih dahulu, lalu masuk menggunakan email dan kata sandi akunmu. |
| **Menu Alias & Email Sementara** | Menu **Alias** untuk alias permanen dan menu **Email Sementara** untuk alamat sementara aktif lengkap dengan inbox terpilih di halaman yang sama. |
| **Pembuatan Alamat Fleksibel** | Buat alamat **Acak** atau **Kustom** (prefix pilihan). Alias permanen memilih alamat penerusan; email sementara mendukung durasi 15 menit, 1 jam, 24 jam, atau 7 hari. |
| **Pembaca Email Aman** | Indikator belum dibaca, tampilan teks polos atau HTML terisolasi (JavaScript mati, gambar eksternal diblokir default), serta daftar lampiran. |
| **Pengaturan Lengkap** | Info akun & server, ganti kata sandi, sesi aktif, passkey terdaftar, alamat penerusan, webhook, serta buat/unduh backup database. |
| **Notifikasi Email Baru** | Pengecekan berkala lewat WorkManager (~tiap 15 menit) dengan notifikasi deep-link yang langsung membuka pesan terkait. *(Bukan push real-time.)* |
| **Cek Pembaruan Terverifikasi** | Cek GitHub Releases saat aplikasi dibuka, harian di latar belakang, dan manual di Pengaturan. Memverifikasi ukuran file dan checksum SHA-256 sebelum membuka installer sistem. |
| **Log Diagnostik Aman** | Mencatat crash dan kegagalan latar belakang di perangkat (**Pengaturan → Diagnostik**). Otomatis menyamarkan URL, email, token Bearer, kata sandi, dan secret. |
| **Dua Bahasa & Tema** | Antarmuka Bahasa Indonesia & Inggris, Material 3, tema Sistem / Terang / Gelap, dan kunci aplikasi biometrik opsional. |

---

## Arsitektur

```mermaid
flowchart LR
    A["Aplikasi Android<br/>(Kotlin + Jetpack Compose)"] -->|"HTTPS /api/v1<br/>Bearer JWT (AES-256-GCM)"| B["Server Awd Disposable Mail<br/>(Cloudflare Workers + Hono)"]
    B --> C["Database D1<br/>(Alias, Metadata, Sesi)"]
    B --> D["Penyimpanan R2<br/>(Raw Mail &amp; Lampiran)"]
    A -->|"Cek Pembaruan (GET)<br/>APK Terverifikasi SHA-256"| E["GitHub Releases"]
```

- **Penyimpanan Lokal:** Token sesi dienkripsi dengan **AES-256-GCM** menggunakan kunci di **Android Keystore**. Backup cloud dan transfer perangkat dinonaktifkan (`allowBackup="false"`).
- **Keamanan Jaringan:** HTTPS diwajibkan untuk semua server jarak jauh melalui `network_security_config.xml`. HTTP cleartext hanya diizinkan untuk pengujian lokal (`localhost` / `127.0.0.1`).
- **Tugas Latar Belakang:** Polling email baru (`PollWorker`) dan pengecekan pembaruan harian (`UpdateWorker`) berjalan lewat `WorkManager` saat jaringan tersedia.

---

## Instalasi

### Unduh APK Rilis (Signed)

1. Buka halaman [Releases](https://github.com/putuwahyu29/awd-disposable-mail-android/releases).
2. Unduh APK rilis signed terbaru (`AwdMail-v<versi>.apk`).
3. Izinkan pemasangan aplikasi dari browser atau pengelola file jika diminta Android.
4. Buka aplikasi lalu hubungkan server milikmu.

**Kebutuhan:**
- **Android 8.0 (API 26)** atau lebih baru.
- Server [Awd Disposable Mail](https://github.com/putuwahyu29/awd-disposable-mail) aktif beserta akun terdaftar.

> [!NOTE]
> Hanya **APK rilis signed** yang dipublikasikan di GitHub Releases. Play Protect mungkin menampilkan peringatan untuk aplikasi dari luar Google Play — hal ini normal untuk distribusi langsung lewat GitHub.

### Opsional: Verifikasi Integritas APK

Bandingkan digest SHA-256 pada halaman rilis GitHub dengan berkas yang kamu unduh:

```bash
sha256sum AwdMail-v1.0.0.apk
```

---

## Mulai Menggunakan

1. **Hubungkan Server:** Masukkan alamat server (contoh: `https://mail.domainkamu.com`). Aplikasi akan memvalidasi endpoint `/health` (`{"status":"ok"}`) sebelum lanjut.
2. **Masuk:** Login menggunakan email dan kata sandi akun di server tersebut.
3. **Tambahkan Alamat Penerusan (Opsional):** Sebelum membuat alias permanen, tambahkan minimal satu alamat tujuan di **Pengaturan → Alamat Penerusan**.

> [!TIP]
> Sebagian fitur seperti logout sisi server, ganti kata sandi, dan daftar lampiran membutuhkan versi server terbaru. Pada server versi lama, alur inti tetap berjalan dan endpoint yang belum tersedia dijelaskan dengan ramah.

---

## Keamanan & Privasi

- **Tanpa Telemetri:** Tidak ada SDK analytics, pelacakan, atau server pihak ketiga. Aplikasi hanya menghubungi server yang kamu masukkan serta GitHub Releases (untuk cek pembaruan).
- **Sesi Terenkripsi:** Token disimpan terenkripsi via Android Keystore (`AES/GCM/NoPadding`, kunci 256-bit) dan dihapus saat logout atau sesi tidak valid (`401`).
- **HTML Email Terisolasi:** `WebView` berjalan dengan `javaScriptEnabled = false`, `domStorageEnabled = false`, `allowFileAccess = false`, `allowContentAccess = false`, dan `blockNetworkLoads = true` sampai pengguna memilih memuat gambar secara manual.
- **Pembaruan Fail-Closed:** Unduhan APK wajib cocok ukuran berkasnya **dan** memiliki digest SHA-256 valid dari GitHub Releases sebelum installer Android dijalankan.
- **Log Crash Tersanitasi:** Sistem diagnostik otomatis menyamarkan URL, alamat email, token `Bearer`, serta nilai `password`/`secret`/`token` sebelum disimpan lokal.

### Izin Aplikasi

| Izin | Fungsi |
| :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Menghubungi server milikmu dan mengecek pembaruan di GitHub Releases. |
| `POST_NOTIFICATIONS` *(Android 13+)* | Menampilkan notifikasi email baru dan pembaruan aplikasi. |
| `USE_BIOMETRIC` | Kunci aplikasi opsional dengan sidik jari, wajah, atau kredensial perangkat. |
| `REQUEST_INSTALL_PACKAGES` | Membuka installer sistem Android untuk pembaruan APK yang sudah terverifikasi. |
| `WRITE_EXTERNAL_STORAGE` *(Android 8–9 saja)* | Menyimpan unduhan backup database ke folder `Downloads` pada API 26–28 (`maxSdkVersion="28"`). |

Untuk melaporkan kerentanan keamanan secara privat, silakan baca [SECURITY.md](SECURITY.md).

---

## Struktur Proyek

```text
.
├── .github/
│   ├── ISSUE_TEMPLATE/          # Form laporan kendala & permintaan fitur
│   ├── workflows/android-ci.yml # Workflow unit test, build debug & rilis signed
│   ├── CODEOWNERS
│   ├── dependabot.yml
│   └── pull_request_template.md
├── app/
│   ├── build.gradle.kts         # Konfigurasi Android & Compose (Version Catalog)
│   ├── proguard-rules.pro       # Aturan keep R8 yang ketat & terarah
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/awd/disposablemail/
│       │   │   ├── Api.kt            # Klien REST, refresh token & penyimpanan Keystore
│       │   │   ├── Common.kt         # Komponen UI bersama & tema Material 3
│       │   │   ├── CreateScreen.kt   # Pembuatan alias & email sementara (Acak/Kustom)
│       │   │   ├── Diagnostics.kt    # Penangkap crash, sanitasi log & layar Diagnostik
│       │   │   ├── HomeScreen.kt     # Halaman Alias & Email Sementara + kelola alias
│       │   │   ├── InboxScreen.kt    # Daftar inbox, pembaca HTML aman & simpan unduhan
│       │   │   ├── MainActivity.kt   # State aplikasi, navigasi, biometrik & izin
│       │   │   ├── Models.kt         # Model data, parser & fungsi validasi
│       │   │   ├── Onboarding.kt     # Alur hubungkan server & login dua langkah
│       │   │   ├── PollWorker.kt     # Polling latar belakang berkala & notifikasi
│       │   │   ├── SettingsScreen.kt # Akun, keamanan, penerusan, webhook & backup
│       │   │   ├── Strings.kt        # Teks dua bahasa (Indonesia & Inggris)
│       │   │   └── UpdateChecker.kt  # Cek rilis GitHub, verifikasi SHA-256 & installer
│       │   └── res/                  # Ikon, tema & konfigurasi XML jaringan/backup
│       └── test/java/com/awd/disposablemail/
│           └── ModelsTest.kt         # Unit test logika inti & sanitasi diagnostik
├── branding/
│   └── awd-disposable-mail-logo.svg
├── docs/                        # Catatan rilis tiap versi
├── gradle/
│   ├── libs.versions.toml       # Manajemen versi dependensi terpusat
│   └── wrapper/                 # Gradle 8.9 wrapper
├── CHANGELOG.md
├── CODE_OF_CONDUCT.md
├── CONTRIBUTING.md
├── LICENSE
├── README.md
├── README.id.md
├── SECURITY.md
└── THIRD_PARTY_NOTICES.md
```

---

## Pengembangan Lokal

### Prasyarat

- **JDK 17+**
- **Android SDK 35** (`platforms;android-35`, `build-tools;35.0.0`)

### Build & Jalankan Unit Test

```bash
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

### Build Rilis Signed (Lokal)

Tetapkan keempat environment variable signing sebelum menjalankan `assembleRelease`:

```bash
export ANDROID_KEYSTORE_PATH=/path/ke/release.jks
export ANDROID_KEYSTORE_PASSWORD=...
export ANDROID_KEY_ALIAS=...
export ANDROID_KEY_PASSWORD=...

./gradlew assembleRelease --no-daemon
```

Tanpa variabel tersebut di komputer lokal, `assembleRelease` akan memakai kunci debug hanya untuk keperluan pengujian. Pada CI (`CI=true`), build rilis menolak berjalan tanpa secret lengkap.

---

## CI/CD & Rilis

- **Pengecekan CI:** Setiap push dan pull request ke `main` menjalankan `./gradlew testDebugUnitTest assembleDebug --no-daemon` lewat [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml).
- **Tag Rilis:** APK rilis signed hanya dibuat dari tag yang cocok dengan `v<versionName>` (misal `v1.0.0`):
  1. Naikkan `versionCode` dan `versionName` di [`app/build.gradle.kts`](app/build.gradle.kts).
  2. Tambahkan catatan rilis di `docs/release-notes-v<versi>.md` dan perbarui [`CHANGELOG.md`](CHANGELOG.md).
  3. Push tag `v<versi>`.
- **GitHub Secrets Wajib:**
  - `ANDROID_KEYSTORE_BASE64`
  - `ANDROID_KEYSTORE_PASSWORD`
  - `ANDROID_KEY_ALIAS`
  - `ANDROID_KEY_PASSWORD`
- **Output Rilis:** Diverifikasi dengan `apksigner verify --print-certs` lalu diterbitkan sebagai `AwdMail-v<versi>.apk`.

---

## Pemecahan Masalah

- **Cek server gagal:** Pastikan server menggunakan `https://` dan mengembalikan `{"status":"ok"}` pada `/health` (untuk pengembangan lokal, `http://localhost:<port>` dan `http://127.0.0.1:<port>` diizinkan).
- **Notifikasi tidak muncul:** Beberapa antarmuka Android membatasi proses latar belakang secara ketat. Pastikan pengoptimalan baterai tidak mematikan Awd Disposable Mail. Ingat pengecekan berjalan sekitar tiap 15 menit (bukan push instan).
- **Aplikasi crash atau bermasalah:** Buka **Pengaturan → Diagnostik** untuk menyalin atau membagikan log tersanitasi saat membuka laporan kendala.

---

## Kontribusi & Lisensi

Kontribusi, laporan bug, dan permintaan fitur sangat diterima! Silakan baca [CONTRIBUTING.md](CONTRIBUTING.md) dan [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) sebelum mengirim pull request. Jangan pernah menyertakan secret, keystore, alamat server pribadi, atau APK hasil build ke dalam commit Git.

- **Penulis & Pengelola:** Agus Wahyu Dupayana ([@putuwahyu29](https://github.com/putuwahyu29))
- **Server Pendamping:** [putuwahyu29/awd-disposable-mail](https://github.com/putuwahyu29/awd-disposable-mail)
- **Lisensi:** [MIT License](LICENSE) · Lihat [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) untuk lisensi pustaka pihak ketiga.
