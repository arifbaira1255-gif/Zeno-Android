# Zeno — Android

An Android app with an animated welcome screen and in-app ad units rendered in a
WebView.

- **Package:** `com.aurevia.adsapp`
- **minSdk 24** (Android 7.0+) · **targetSdk 34**
- **Signed release APK** built by GitHub Actions

## What it does

1. **Welcome screen** (`WelcomeActivity`) — animated entry: glow ring expands, logo
   pops in with overshoot, title and subtitle slide up, progress bar fades in, then
   the main screen opens after 2.4 s. Pure `View` animation, no external libraries.
2. **Main screen** (`MainActivity`) — hosts `assets/ads.html` in a `WebView` with
   JavaScript, DOM storage and **third-party cookies** enabled.

## How the ads are loaded

The ad markup is served from a local asset over an **https origin**
(`https://appassets.androidplatform.net/assets/ads.html`) using
`WebViewAssetLoader`. This matters: ad networks check the page origin, and a
`file://` page is rejected by most of them.

The five units are loaded **sequentially**, not all at once. Two of them
(`bicea.org/22/...`) read a global `atOptions` object; loading them together would
let the second overwrite the first before its script reads it.

| # | Unit | Source |
|---|---|---|
| 1 | Native banner | `bicea.org/21/e6e9c2814a49945f3d0d9f4b76d0c08e` |
| 2 | Partner | `afders.org/1/5def068d4aac03c9f48ea0ba9278c0c3` |
| 3 | Banner 468×60 | `bicea.org/22/5c84e88ee9dfa3f7a610bc0b60379879` |
| 4 | Sponsored | `bicea.org/14/0ea1a76b1449b9d7bfe8230d7518941a` |
| 5 | Banner 728×90 | `bicea.org/22/b3ec88261ec09247c405b18128b59740` |

The original snippet, exactly as supplied, is kept verbatim in
`app/src/main/assets/original-snippet.html`.

### Per-unit load reporting

`ads.html` measures each slot after the network settles (iframe height, `<img>`
presence, or non-empty content) and reports through a `@JavascriptInterface`
bridge (`ZenoBridge`). The header shows which unit loaded and which did not, and a
toast summarises `N of 5 ad units loaded`.

## Build

### GitHub Actions (recommended)

Push to `main` or run the workflow manually:

**Actions → Build Release APK → Run workflow**

The workflow:

1. sets up JDK 17 and Gradle 8.7
2. generates the Gradle wrapper
3. verifies `keystore/release.jks` is present
4. runs `./gradlew :app:assembleRelease`
5. verifies the APK with `apksigner --print-certs` and `zipalign -c`
6. uploads the APK as a build artifact
7. publishes a GitHub Release `v1.0.0` with the APK attached

### Locally

```bash
# Android Studio: File → Open → this folder → Build → Build Bundle(s)/APK(s) → Build APK(s)
# or, with the Android SDK and Gradle installed:
gradle :app:assembleRelease
```

The APK lands in `app/build/outputs/apk/release/`.

## Signing

`keystore/release.jks` is committed so that every build is signed with the **same**
certificate. A per-run debug key would change the certificate on every build, and
Android refuses to install an update whose signature differs.

| | |
|---|---|
| Alias | `zeno` |
| Store / key password | `zenoRelease2026` |
| Algorithm | RSA 2048, SHA256withRSA |
| Validity | 30 years (to 2056) |
| SHA-256 | `48:52:A2:6D:8C:A9:B0:83:D0:2D:31:46:7A:2C:6A:59:16:B5:D2:17:42:04:CD:5E:3B:EF:20:14:CC:8C:9E:2B` |

> **Note:** the keystore and its password are in a public repository. That is fine
> for a personal app, but anyone can sign an APK that Android will accept as an
> update to this one. If you ever publish on Google Play, move the keystore into
> repository secrets and read it from there in the workflow.

## Scope

Ads appear **only inside the app's own screen**. Nothing is injected into the
notification bar, the status bar, or any other app.
