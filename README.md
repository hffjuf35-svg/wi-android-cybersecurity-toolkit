# wi — Android Cybersecurity Toolkit

A rootless, bilingual Android cybersecurity and network-diagnostics toolkit with a Cyberpunk Neon interface, designed for HONOR phones and modern Android devices.

> **Status:** Repository bootstrap. Android application source code has not yet been added. The implementation specification and GitHub Actions APK workflow are prepared.

## Project goals

- Native Android application using Kotlin and Jetpack Compose.
- No root, bootloader unlocking, custom ROM, or privileged access required.
- Arabic (RTL) and English (LTR).
- Cyberpunk Neon dark visual identity.
- Real, permission-aware diagnostics—not fabricated dashboard data.
- Privacy-first local storage and explicit user consent.
- Defensive testing only on devices, networks, and websites the user owns or is authorized to assess.

## Planned tools

- Local network discovery and limited TCP connectivity checks.
- DNS lookup and response timing.
- Local/public IP classification and interface information.
- HTTPS/TLS certificate inspection and safe HTTP security-header checks.
- Android app permission auditing within package-visibility limits.
- Optional traffic metadata monitoring using supported Android APIs and, only with consent, Android VpnService.
- Local security event history and CSV/PDF export.
- Educational lab mode with safe, local practice exercises.

Android restrictions must be explained honestly. The app must not claim access to information that Android does not expose.

## Build

After the Android source and Gradle Wrapper are added:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Expected APK:

```
app/build/outputs/apk/debug/app-debug.apk
```

The GitHub Actions workflow at `.github/workflows/build-apk.yml` builds the debug APK when relevant Android/Gradle project files are pushed to `main`, and uploads it as a workflow artifact. It can also be run manually from the Actions tab. Pushing a version tag such as `v1.0.0` publishes the generated debug APK as a GitHub Release asset.

## Installation

Download the APK artifact from a successful GitHub Actions run (or from Releases for a version tag), transfer it to the HONOR phone, and install it. Android may ask you to allow installation from that source.

## Security and responsible use

See [SECURITY.md](SECURITY.md). Scanning must be restricted to authorized targets. No credential theft, brute force, exploitation, Wi-Fi disruption, spoofing, covert surveillance, or bypassing Android security controls.

## Project specification

See [docs/PROJECT_SPEC.md](docs/PROJECT_SPEC.md) for implementation requirements, UI design, modules, Android compatibility, privacy constraints, and delivery checklist.

## License

No open-source license has been selected yet. Until a license is added, standard copyright restrictions apply.
