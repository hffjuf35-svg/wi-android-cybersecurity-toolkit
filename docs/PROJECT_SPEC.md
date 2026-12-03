# wi — Implementation Specification

## Product identity

- Name: **wi**
- Product: Android cybersecurity and network-diagnostics toolkit
- UI: Cyberpunk Neon Dark
- Languages: Arabic and English; Arabic must be true RTL, English true LTR
- Target devices: HONOR phones running Android/MagicOS, plus standard Android devices
- Root: never required
- Suggested stack: Kotlin, Jetpack Compose, Material 3, MVVM, coroutines, Room
- Minimum OS: Android 8.0 / API 26 unless a dependency requires a documented adjustment
- Target/compile SDK: latest stable supported by the selected Android Gradle Plugin at implementation time

## Design system

- Background: #080D16
- Primary cyan: #00E5FF
- Neon green: #00E58A
- Purple accent: #8057FF
- Amber warnings and red critical alerts
- Subtle glow, glass-like cards, restrained scanning animations, clean typography, responsive phone layouts
- Animations must be battery-conscious and respect reduced-motion preferences where practical
- Dashboard metrics must be real measurements or explicitly labelled unavailable/demo; never fabricate live data

## Navigation

Bottom navigation:
1. Dashboard
2. Network
3. Security
4. Applications
5. Settings

Every tool screen must include description, permission rationale, idle/loading/success/empty/error states, results, and a clear stop/cancel action for long-running work.

## Functional modules

### 1. Dashboard
Show actual network state, available local network details, DNS/resolver information when accessible, measured latency, monitoring state, recent local security events, and shortcuts. Distinguish unavailable information from zero values.

### 2. Local network discovery
- Operate only on a user-selected local network and require an explicit start action.
- Discover hosts using conservative, bounded techniques supported by Android.
- Show IP, hostname/vendor only when genuinely resolved, and availability status.
- Apply concurrency limits, timeouts, cancellation, and rate limits.
- Do not scan public IP ranges or arbitrary third-party networks.

### 3. TCP connectivity checker
- Connection-based checks only; no stealth, evasion, exploitation, or service attack.
- Restrict targets to user-authorized hosts, preferably private LAN addresses by default.
- Allow a small user-selected list of ports, with conservative concurrency and timeouts.
- Results: reachable/open, refused/closed, timeout/unknown. Do not mislabel timeouts as closed.
- Provide progress, cancellation, and export.

### 4. DNS analyzer
- A/AAAA and CNAME lookups where supported.
- Resolver details and measured response time.
- History, timeout/error states, and clear explanation of results.
- No DNS tunnelling, covert channels, or manipulation.

### 5. IP and interface information
- Local IPv4/IPv6 addresses and interface details where Android exposes them.
- Private/public classification.
- Do not infer geolocation or expose precise location without a separate explicit user request and permission.

### 6. HTTPS/TLS certificate checker
- Inspect certificate subject, issuer, validity dates, hostname match, chain validation, and negotiated TLS details when available.
- Preserve platform certificate validation. Never disable trust checks or silently accept invalid certificates.

### 7. Safe HTTP security-header inspector
- Only user-entered URLs; use safe GET/HEAD requests and avoid state-changing methods.
- Report HTTPS availability and headers such as HSTS, CSP, X-Content-Type-Options, X-Frame-Options, Referrer-Policy, and Permissions-Policy.
- Give educational explanations and remediation suggestions.
- No exploit payloads, authentication attacks, crawling at scale, or destructive tests.

### 8. Android application permission auditor
- Use PackageManager and supported package visibility APIs.
- Explain that Android 11+ limits visibility of installed packages; declare only justified package queries.
- Display accessible apps and declared permissions, highlighting sensitive permission groups.
- Do not claim to know whether an app is actively using a permission unless a supported API provides that evidence.
- Do not secretly inspect or upload app data.

### 9. Optional network traffic metadata monitor
- Use NetworkStatsManager only with required permissions/availability and explain its limitations.
- If per-app metadata capture is implemented, use Android VpnService only after clear user consent and a visible foreground notification.
- Keep processing on-device; do not decrypt HTTPS, intercept credentials, read message contents, or upload traffic.
- Clearly explain that VpnService creates a local VPN session and may conflict with another VPN.

### 10. Security event history
- Store records locally with Room.
- Search, filter, timestamps, and delete-all control.
- CSV/PDF export with user-initiated share/save.
- No analytics or remote telemetry by default.

### 11. Learning and local lab
- Teach TCP/IP, DNS, ports, HTTP headers, TLS, Android permissions, and defensive security.
- Use local-only simulated examples or intentionally vulnerable training apps that the user installs and controls.
- Never connect lab exercises to third-party targets.

## Permissions and privacy

- Request permissions just in time, with a plain-language rationale.
- Request only permissions required by an enabled feature.
- Never request root, accessibility, device-admin, SMS, contacts, microphone, camera, or location permissions without a clearly justified feature (these are not required for the planned core scope).
- Keep scan history on-device by default.
- No accounts, remote backend, analytics, or telemetry required for core functionality.
- Provide a privacy page and data deletion controls.

## HONOR / MagicOS compatibility

- Use public Android APIs; do not depend on vendor-private APIs.
- Handle runtime permissions and Android version differences.
- Handle Wi-Fi SSID/BSSID restrictions and location-related permission rules honestly.
- Handle battery optimization and background execution limits without asking the user to disable protections by default.
- Test on emulator and, if available, a real HONOR device.
- Do not claim device testing unless it was actually performed.

## Quality requirements

- Modular, maintainable Kotlin code.
- MVVM, repositories, coroutines, and clear separation of UI and data/network layers.
- Input validation, timeouts, cancellation, bounded concurrency, and robust exception handling.
- Unit tests for parsers, classification, and core business logic.
- UI tests for navigation, language switching, and permission/error states.
- Accessibility labels, adequate contrast, and RTL verification.
- No fake scan results and no non-functional buttons.

## GitHub and APK delivery

- Keep the full Android Studio project in this repository on branch `main`.
- Include Gradle Wrapper files and a reproducible Gradle build.
- Keep `.github/workflows/build-apk.yml` working.
- CI must run unit tests and `assembleDebug`, then upload the generated APK as an artifact.
- Version tags `vX.Y.Z` should publish the generated debug APK as a GitHub Release asset.
- A signed production release may be added only after configuring GitHub Secrets for a signing keystore. Never commit keystores or passwords.
- Final response must provide the repository URL, workflow run URL, APK artifact/release URL, build result, and HONOR installation steps.
- Never claim an APK was built or tested unless the workflow/device confirms it.
