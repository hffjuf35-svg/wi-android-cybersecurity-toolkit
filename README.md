# wi — Android Cybersecurity Toolkit

A rootless Android network-diagnostics and defensive security toolkit for HONOR / MagicOS and compatible Android devices.

## Implemented in this repository

- Native Kotlin + Jetpack Compose + Material 3 app, MVVM ViewModel, and Room event history.
- Cyberpunk dark dashboard with actual ConnectivityManager, LinkProperties, and NetworkInterface data.
- DNS A/AAAA lookup with measured duration and CNAME queries on Android 10+.
- Bounded TCP connection checks for private IPv4 targets only (maximum 8 ports per run).
- Conservative reachability discovery on the current private IPv4 /24 (ICMP filtering can hide devices).
- HTTPS certificate inspection using the platform trust store and hostname verification.
- HTTP security-header inspection using a non-mutating HEAD request.
- Visible launcher-app permission audit, respecting Android package visibility.
- Local event log with search, severity filters, CSV and PDF sharing.
- English / Arabic interface with LTR / RTL layout and built-in defensive learning notes.

## Explicit limitations

- CNAME uses the Android 10+ raw DNS resolver; Android 8/9 report CNAME unavailable.
- Wi-Fi SSID/BSSID visibility is restricted on modern Android and may appear unavailable.
- LAN discovery relies on ICMP reachability; many devices and networks block it.
- Application visibility is limited to launcher apps exposed through the declared package query. It does not use QUERY_ALL_PACKAGES.
- Foreground device-wide traffic counters and a live chart use TrafficStats. Per-app traffic and VPN packet metadata are not implemented. The local lab is a four-question offline quiz, not a vulnerable-app environment. PDF reports include up to 170 characters per event; CSV retains full event messages.
- No HTTPS decryption, credential collection, background surveillance, exploit testing, spoofing, brute force, or Wi-Fi disruption is implemented.

## Build

Requirements: Android Studio with JDK 17, Android SDK 35, and Gradle 8.9.

The workflow generates and persists the official Gradle Wrapper JAR if it is missing. After the wrapper is present:

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Expected debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions and APK artifacts

- Push to `main`, a version tag (`vX.Y.Z`), or manual `workflow_dispatch` runs validation, unit tests, lint, and the debug build.
- Debug APK artifact: `wi-debug-apk` (file name `wi-debug.apk`).
- If all four signing secrets are configured, CI also builds and uploads `wi-release.apk` as `wi-release-apk`.
- A version tag publishes a GitHub Release with the generated APK assets.
- Required signing secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`. Never commit keystores or passwords.

## Install on HONOR / MagicOS

1. Download `wi-debug.apk` from a successful Actions run.
2. Open the APK on the phone and allow installation from that source if Android asks.
3. Install and launch **wi**.
4. Keep network tests restricted to devices and websites you own or are authorized to assess.

The app targets Android 8.0 (API 26) and requires no root. HONOR-specific behavior must be verified on the actual model and MagicOS release; emulator builds are not proof of physical-device compatibility.

## Privacy

No account, backend, analytics, or telemetry is required. Scan history remains in the local Room database. Internet access is used only when the user starts DNS, TCP, TLS, or HTTP diagnostics.

See [SECURITY.md](SECURITY.md) and [docs/PROJECT_SPEC.md](docs/PROJECT_SPEC.md).

## License

No open-source license has been selected. Standard copyright restrictions apply.
