# Contributing to wi

Thanks for helping improve wi.

## Before opening a change

- Read [docs/PROJECT_SPEC.md](docs/PROJECT_SPEC.md) and [SECURITY.md](SECURITY.md).
- Keep features compatible with rootless Android and public Android APIs.
- Explain Android permission requirements and version limitations.
- Keep all network testing explicitly authorized, bounded, and non-destructive.
- Do not add telemetry, remote data collection, credential capture, exploit code, stealth, or security bypasses.

## Development

1. Use the Gradle Wrapper included in the project.
2. Run unit tests: `./gradlew testDebugUnitTest`.
3. Build the debug APK: `./gradlew assembleDebug`.
4. Verify Arabic RTL and English LTR layouts.
5. Include tests for new parsing and security-classification logic.

## Pull requests

Describe the user problem, implementation, permissions added, Android versions tested, and screenshots for UI changes. Do not claim physical HONOR-device testing unless it was performed.
