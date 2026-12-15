# Gimi Browser — build and static security check

## Build status
**Not compiled.** This environment has Java 21 but no Gradle executable and no Android SDK configured. Therefore no APK was produced and no claim of successful compilation is made.

## Static source checks
- [PASS] cleartext traffic disabled in manifest
- [PASS] file access disabled
- [PASS] content access disabled
- [PASS] mixed content blocked
- [PASS] third-party cookies disabled
- [PASS] cookies disabled
- [PASS] safe browsing guarded for supported Android versions
- [PASS] download requires explicit confirmation
- [PASS] downloads require HTTPS
- [PASS] PIN uses PBKDF2-HMAC-SHA256
- [PASS] constant-time PIN hash comparison
- [PASS] browser history/cache clearing implemented
- [PASS] no JavaScript bridge exposed
- [PASS] Android backup disabled

## Important limitations found
- The tracker blocklist is a small illustrative host list, not a maintained filter list. It will miss many trackers and can become outdated.
- Google Search receives the search query and network metadata such as IP address; the browser cannot make Google Search anonymous.
- The six-digit PIN is locally salted and PBKDF2-hashed, but production-grade hardening and independent review are still needed.
- Fingerprint/PIN lock flow has not been exercised on a physical Android device.
- Download prompts and site compatibility have not been tested on-device.
- WebView JavaScript is enabled for modern-site compatibility. Sites can still run scripts; no JavaScript bridge is exposed by this app.
- Clearing WebView state on pause/exit can sign websites out and may interrupt a page when the app is backgrounded.

## Required before personal daily use
1. Build with Android Studio and Android SDK Platform 35.
2. Run on the target phone and verify PIN, fingerprint, app resume, downloads, Google Search, and cookie/session clearing.
3. Replace the sample tracker list with a maintained content-blocking solution.
4. Run Android Lint, dependency vulnerability checks, and an independent security review.
