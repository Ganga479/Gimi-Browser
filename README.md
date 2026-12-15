# Gimi Browser (Android source project)

A starter Android WebView browser project with a black/white UI, Google search, PIN setup and biometric unlock, HTTPS-only navigation, Safe Browsing, third-party cookies disabled, a small built-in tracker-host blocklist, no browsing-history feature, and confirmation before downloads.

## Build
1. Install Android Studio (Giraffe or newer) and Android SDK Platform 35.
2. Open this folder in Android Studio.
3. Add the AndroidX Biometric dependency to `app/build.gradle`:
   `implementation 'androidx.biometric:biometric:1.2.0-alpha05'`
4. Sync Gradle, then Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Install the resulting debug APK on your Android phone.

## Important privacy/security limitations
- This is starter source, not a compiled or security-audited APK.
- Google Search is not anonymous: Google may receive the query, IP address, and other request metadata. Google account sign-in can associate activity with an account.
- WebView cannot guarantee zero tracking. The included tracker blocklist is illustrative and incomplete; it is not a full filter engine.
- The app does not save a browser history by design, disables cookies, and clears WebView cache/session data when paused or closed. Some websites may not work or may sign you out.
- Fingerprint authentication uses AndroidX Biometric. The six-digit fallback PIN is salted and PBKDF2-hashed locally, but a production release should protect app secrets with Android Keystore and undergo independent security review.
- For production use, update dependencies, add a maintained content-blocking engine, test download handling, and complete a privacy/security review.


## Build APK from an Android phone (cloud build)
This project includes a GitHub Actions workflow at `.github/workflows/android.yml`.
1. Create a GitHub account or sign in at github.com.
2. Create a new repository (public or private) and upload the contents of this ZIP to the repository root.
3. Open the repository's **Actions** tab and select **Build Gimi Browser APK**.
4. Tap **Run workflow** if it has not started automatically after the upload.
5. When the run finishes successfully, open the run, find **Artifacts**, and download `gimi-browser-debug-apk`.
6. Extract the artifact ZIP and install `app-debug.apk` on your Android phone. Android may ask you to allow installation from that browser/file manager.

The GitHub Actions workflow builds a debug APK in GitHub's cloud. It has not been run or verified yet. Do not install APKs from unknown repositories; use only your own repository.
