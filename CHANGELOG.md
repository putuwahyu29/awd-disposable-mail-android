# Changelog

All notable changes to Awd Disposable Mail (Android) are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and versions follow [Semantic Versioning](https://semver.org/).

## [1.0.0] - 2027-01-02

### Added
- Two-step onboarding: verify your self-hosted HTTPS server (`/health`) first, then sign in with email and password. No server address is hardcoded.
- Dedicated **Alias** and **Temp** workflows matching the web dashboard, plus inline inbox preview for active disposable addresses.
- Random and Custom prefix address creation for permanent aliases (with forwarding target) and disposable addresses (15m, 1h, 24h, 7d durations).
- Per-alias inboxes with unread indicators, safe plain-text or sandboxed HTML email reading (JavaScript disabled, remote images blocked by default), and attachment listing.
- Full settings: account & server, password change, active sessions, registered passkeys, forwarding addresses, webhooks, database backup create/download, theme, language, biometric lock, and notifications.
- Periodic background email notifications via WorkManager (~every 15 minutes) with deep-link support.
- In-app update checker against GitHub Releases with fail-closed SHA-256 verification and size validation before launching the system installer.
- On-device privacy-safe diagnostics log (**Settings > Diagnostics**) that automatically redacts URLs, email addresses, Bearer tokens, passwords, and secrets.
- Bilingual UI (Bahasa Indonesia & English), Material 3, System/Light/Dark themes, and optional biometric app lock.
- Android 8–9 download storage permission (`WRITE_EXTERNAL_STORAGE` with `maxSdkVersion="28"`) and `network_security_config.xml` (HTTPS enforced globally; `localhost`/`127.0.0.1` permitted for local development).
- Gradle Version Catalog (`gradle/libs.versions.toml`), `BuildConfig.VERSION_NAME`, executable `gradlew` wrapper used directly in CI, targeted R8 keep rules, and hardened release signing guard on CI.
