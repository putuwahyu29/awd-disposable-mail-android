<div align="center">

  <img src="branding/awd-disposable-mail-logo.svg" width="112" height="112" alt="Awd Disposable Mail Logo" />

  <h1>Awd Disposable Mail for Android</h1>

  <p>
    <strong>Native Jetpack Compose client for your self-hosted email alias &amp; disposable inbox server.</strong>
  </p>

  <p>
    <a href="https://github.com/putuwahyu29/awd-disposable-mail-android/actions/workflows/android-ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/putuwahyu29/awd-disposable-mail-android/android-ci.yml?branch=main&style=flat-square&label=CI" alt="CI Status" /></a>
    <a href="https://github.com/putuwahyu29/awd-disposable-mail-android/releases/latest"><img src="https://img.shields.io/github/v/release/putuwahyu29/awd-disposable-mail-android?style=flat-square&color=0ea5e9" alt="Latest Release" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square" alt="MIT License" /></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.0.21" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  </p>

  <p>
    <strong>English</strong> · <a href="README.id.md">Bahasa Indonesia</a>
  </p>

  <p>
    <a href="#features">Features</a> •
    <a href="#architecture">Architecture</a> •
    <a href="#installation">Installation</a> •
    <a href="#getting-started">Getting Started</a> •
    <a href="#security--privacy">Security</a> •
    <a href="#development">Development</a> •
    <a href="#cicd--releases">Releases</a>
  </p>

</div>

---

## Overview

**Awd Disposable Mail for Android** is the official native Android client for [Awd Disposable Mail](https://github.com/putuwahyu29/awd-disposable-mail) — an open-source, privacy-first email alias and disposable inbox service built on **Cloudflare Workers, D1, R2, Hono, and React**.

The app is strictly a client: **no server URL is hardcoded**. All email stays on your own server, and the app communicates directly over its REST API (`/api/v1`) with Android Keystore-backed session encryption.

> **Read & Manage Only:** Just like the web dashboard, this app focuses on receiving, reading, and managing incoming email aliases and disposable addresses. Sending or replying to email is intentionally not supported.

---

## Features

| Area | Capabilities |
| :--- | :--- |
| **Two-Step Onboarding** | Verify your self-hosted HTTPS server (`/health`) first, then sign in with your account email and password. |
| **Alias & Temp Workflows** | Dedicated **Alias** tab for permanent aliases and **Temp** tab for active disposable addresses with an inline inbox preview. |
| **Flexible Address Creation** | Generate **Random** or **Custom** prefix addresses. Permanent aliases choose a forwarding target; disposable addresses support 15m, 1h, 24h, or 7d lifetimes. |
| **Safe Email Reader** | Unread indicators, clean plain-text or sandboxed HTML rendering (JavaScript disabled, remote images blocked by default), and attachment listing. |
| **Account & Server Settings** | Profile/server management, password change, active session revocation, passkey list, forwarding addresses, webhooks, and database backup creation/download. |
| **Periodic Notifications** | Background checks via WorkManager (~every 15 minutes) with deep-link notifications that open the exact message. *(Not real-time push.)* |
| **Verified In-App Updates** | Checks GitHub Releases on launch, daily in the background, and manually in Settings. Verifies download size and SHA-256 digest before handing off to the system installer. |
| **Privacy-Safe Diagnostics** | On-device crash and background failure log (**Settings → Diagnostics**). Automatically redacts URLs, emails, Bearer tokens, passwords, and secrets before saving. |
| **Localization & Design** | Full English & Bahasa Indonesia UI, Material 3, System / Light / Dark themes, and optional biometric app lock. |

---

## Architecture

```mermaid
flowchart LR
    A["Android App<br/>(Kotlin + Jetpack Compose)"] -->|"HTTPS /api/v1<br/>Bearer JWT (AES-256-GCM)"| B["Your Awd Disposable Mail Server<br/>(Cloudflare Workers + Hono)"]
    B --> C["D1 Database<br/>(Aliases, Metadata, Sessions)"]
    B --> D["R2 Storage<br/>(Raw Mail &amp; Attachments)"]
    A -->|"Update Check (GET)<br/>SHA-256 Verified APK"| E["GitHub Releases"]
```

- **Local Storage:** Session tokens are encrypted with **AES-256-GCM** using a hardware-backed/system **Android Keystore** key. App cloud backup and device transfer are disabled (`allowBackup="false"`).
- **Network Security:** HTTPS is strictly enforced for all remote servers via `network_security_config.xml`. Cleartext HTTP is only permitted for local development (`localhost` / `127.0.0.1`).
- **Background Work:** Periodic inbox polling (`PollWorker`) and daily update checks (`UpdateWorker`) run via `WorkManager` with network constraints.

---

## Installation

### Download Signed APK

1. Open the [Releases](https://github.com/putuwahyu29/awd-disposable-mail-android/releases) page.
2. Download the latest signed APK (`AwdMail-v<version>.apk`).
3. Allow installation from your browser or file manager if prompted by Android.
4. Open the app and connect your server.

**Requirements:**
- **Android 8.0 (API 26)** or newer.
- A running [Awd Disposable Mail](https://github.com/putuwahyu29/awd-disposable-mail) server with an active account.

> [!NOTE]
> Only **signed release APKs** are published on GitHub Releases. Play Protect may display a generic warning for apps installed outside Google Play — this is expected for direct GitHub distribution.

### Optional: Verify APK Integrity

You can verify the SHA-256 digest shown on the GitHub Release page against your downloaded file:

```bash
sha256sum AwdMail-v1.0.0.apk
```

---

## Getting Started

1. **Connect Server:** Enter your server base URL (e.g., `https://mail.yourdomain.com`). The app validates `/health` (`{"status":"ok"}`) before proceeding.
2. **Sign In:** Log in using the email and password registered on your server.
3. **Add Forwarding Address (Optional):** Before creating permanent aliases, add at least one forwarding target in **Settings → Forwarding Addresses**.

> [!TIP]
> Features such as server-side logout, password change, and attachment listing require the latest server release. Against older servers, core inbox flows keep working and unavailable endpoints are explained gracefully.

---

## Security & Privacy

- **Zero Telemetry:** No analytics, tracking SDKs, or third-party servers. The app only contacts the server you configure and GitHub Releases (for update checks).
- **Encrypted Sessions:** Tokens are stored encrypted via Android Keystore (`AES/GCM/NoPadding`, 256-bit key) and wiped on logout or unrecoverable `401`.
- **Sandboxed HTML Mail:** `WebView` runs with `javaScriptEnabled = false`, `domStorageEnabled = false`, `allowFileAccess = false`, `allowContentAccess = false`, and `blockNetworkLoads = true` until the user explicitly chooses to load images.
- **Fail-Closed Updates:** In-app APK downloads must match both the expected file size and a valid SHA-256 digest from GitHub Releases before the Android package installer is invoked.
- **Sanitized Crash Logs:** Diagnostics strip URLs, email addresses, `Bearer` tokens, and `password`/`secret`/`token` values before storing logs locally.

### Permissions

| Permission | Purpose |
| :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Communicate with your server and check GitHub Releases for updates. |
| `POST_NOTIFICATIONS` *(Android 13+)* | Show periodic new-email and app-update notifications. |
| `USE_BIOMETRIC` | Optional fingerprint/face/device-credential app lock. |
| `REQUEST_INSTALL_PACKAGES` | Launch the Android system installer for verified in-app updates. |
| `WRITE_EXTERNAL_STORAGE` *(Android 8–9 only)* | Save downloaded database backups to `Downloads` on API 26–28 (`maxSdkVersion="28"`). |

To report a security vulnerability privately, please see [SECURITY.md](SECURITY.md).

---

## Project Structure

```text
.
├── .github/
│   ├── ISSUE_TEMPLATE/          # Bug report & feature request forms
│   ├── workflows/android-ci.yml # Unit tests, debug build & signed release workflow
│   ├── CODEOWNERS
│   ├── dependabot.yml
│   └── pull_request_template.md
├── app/
│   ├── build.gradle.kts         # Android & Compose configuration (Version Catalog)
│   ├── proguard-rules.pro       # Targeted R8 keep rules
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/awd/disposablemail/
│       │   │   ├── Api.kt            # REST client, token refresh & Keystore session store
│       │   │   ├── Common.kt         # Shared UI components & theme
│       │   │   ├── CreateScreen.kt   # Random / Custom alias & temp address creation
│       │   │   ├── Diagnostics.kt    # Crash handler, sanitizer & Diagnostics screen
│       │   │   ├── HomeScreen.kt     # Alias & Temp screens + management sheet
│       │   │   ├── InboxScreen.kt    # Inbox list, safe HTML reader & download helper
│       │   │   ├── MainActivity.kt   # App state, navigation, biometric lock & permissions
│       │   │   ├── Models.kt         # Data models, parsers & validation helpers
│       │   │   ├── Onboarding.kt     # Two-step server connect & login flow
│       │   │   ├── PollWorker.kt     # Periodic background polling & notifications
│       │   │   ├── SettingsScreen.kt # Account, security, forwarding, webhooks & backups
│       │   │   ├── Strings.kt        # Bilingual strings (Indonesian & English)
│       │   │   └── UpdateChecker.kt  # GitHub Releases check, SHA-256 verify & installer
│       │   └── res/                  # Icons, themes & network/backup XML configs
│       └── test/java/com/awd/disposablemail/
│           └── ModelsTest.kt         # Unit tests for core logic & log sanitization
├── branding/
│   └── awd-disposable-mail-logo.svg
├── docs/                        # Release notes per version
├── gradle/
│   ├── libs.versions.toml       # Centralized dependency versions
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

## Development

### Prerequisites

- **JDK 17+**
- **Android SDK 35** (`platforms;android-35`, `build-tools;35.0.0`)

### Build & Run Tests

```bash
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

### Signed Release Build (Local)

Set the four signing environment variables before running `assembleRelease`:

```bash
export ANDROID_KEYSTORE_PATH=/path/to/release.jks
export ANDROID_KEYSTORE_PASSWORD=...
export ANDROID_KEY_ALIAS=...
export ANDROID_KEY_PASSWORD=...

./gradlew assembleRelease --no-daemon
```

Without these variables locally, `assembleRelease` falls back to debug signing for local testing only. On CI (`CI=true`), missing secrets cause the build to remain unsigned / fail the release check.

---

## CI/CD & Releases

- **CI Checks:** Every push and pull request targeting `main` runs `./gradlew testDebugUnitTest assembleDebug --no-daemon` via [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml).
- **Release Tagging:** Signed releases are only built for tags matching `v<versionName>` (e.g., `v1.0.0`):
  1. Bump `versionCode` and `versionName` in [`app/build.gradle.kts`](app/build.gradle.kts).
  2. Add release notes at `docs/release-notes-v<version>.md` and update [`CHANGELOG.md`](CHANGELOG.md).
  3. Push the tag `v<version>`.
- **Required GitHub Secrets:**
  - `ANDROID_KEYSTORE_BASE64`
  - `ANDROID_KEYSTORE_PASSWORD`
  - `ANDROID_KEY_ALIAS`
  - `ANDROID_KEY_PASSWORD`
- **Artifact Output:** Verified with `apksigner verify --print-certs` and published as `AwdMail-v<version>.apk`.

---

## Troubleshooting

- **Server check fails:** Make sure your server uses `https://` and returns `{"status":"ok"}` at `/health` (for local development, `http://localhost:<port>` and `http://127.0.0.1:<port>` are allowed).
- **Notifications not arriving:** Android restricts background work aggressively on some OEM skins. Ensure battery optimization allows background activity for Awd Disposable Mail. Remember polling runs roughly every 15 minutes (not instant push).
- **App crashes or background issues:** Open **Settings → Diagnostics** to copy or share the sanitized crash log when opening a bug report.

---

## Contributing & License

Contributions, bug reports, and feature requests are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) before opening a pull request. Never commit secrets, keystores, personal server URLs, or compiled APKs.

- **Author & Maintainer:** Agus Wahyu Dupayana ([@putuwahyu29](https://github.com/putuwahyu29))
- **Companion Server:** [putuwahyu29/awd-disposable-mail](https://github.com/putuwahyu29/awd-disposable-mail)
- **License:** [MIT License](LICENSE) · See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for open-source library notices.
