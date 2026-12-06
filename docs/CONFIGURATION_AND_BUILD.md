# Configuration, Signing & Build Guide

This guide covers everything required to configure, test, sign, and run both the **Android app (`:app`)** and the **Firebase Cloud Functions backend (`backend/`)**.

---

## 1. Prerequisites

- **JDK:** 17 (`compileOptions` & `kotlinOptions` target Java 17)
- **Android SDK:** Compile SDK `35`, Min SDK `26`, Build-Tools `35+`
- **Gradle:** `8.9` (configured via `gradle/libs.versions.toml`)
- **Node.js:** `20+` (for TypeScript compilation and Firebase Functions)
- **Firebase CLI:** Required only if running local emulators or deploying Cloud Functions

---

## 2. Android Local Configuration

Create `local.properties` in the repository root (gitignored):

```properties
sdk.dir=C\:\\Users\\YOUR_USER\\AppData\\Local\\Android\\Sdk
```

Gradle memory and Kotlin defaults are configured in [`gradle.properties`](../gradle.properties):

```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

---

## 3. Release Signing Configuration (`app/build.gradle.kts`)

Release builds enable R8 code minification and resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) using [`app/proguard-rules.pro`](../app/proguard-rules.pro).

Signing credentials are read from **either** a gitignored `keystore.properties` file in the repo root **or** CI environment variables:

| Source | `storeFile` | `storePassword` | `keyAlias` | `keyPassword` |
| --- | --- | --- | --- | --- |
| `keystore.properties` | `storeFile=signing/moc-release.jks` | `storePassword=...` | `keyAlias=moc_release` | `keyPassword=...` |
| Environment Variables | `MOC_KEYSTORE_PATH` | `MOC_KEYSTORE_PASSWORD` | `MOC_KEY_ALIAS` | `MOC_KEY_PASSWORD` |

Notes:
- `app/build.gradle.kts` strips any leading UTF-8 BOM (`\uFEFF`) when reading `keystore.properties`.
- If neither `keystore.properties` nor env vars are present, `assembleDebug` and unit tests still succeed without errors; if `keystore.properties` is present but malformed/missing its keystore file, the build fails immediately.
- **Never commit** `*.jks`, `*.keystore`, `signing/`, or `keystore.properties` to Git (all are blocked in [`.gitignore`](../.gitignore)).

### Generating a Keystore

```bash
mkdir -p signing
keytool -genkeypair -v \
  -keystore signing/moc-release.jks \
  -storetype PKCS12 \
  -alias moc_release \
  -keyalg RSA -keysize 2048 -validity 10000
```

---

## 4. Verification & Packaging Commands

```bash
# 1. Verify all 327 strings and 2 plurals exist in EN + 7 required locales (VI, FR, ZH-CN, ZH-TW, JA, NL-BE, DE)
gradle checkTranslationCompleteness

# 2. Run Debug and Release JVM unit tests (24 test cases total)
gradle testDebugUnitTest testReleaseUnitTest

# 3. Build Debug APK
gradle assembleDebug

# 4. Build signed Release APK + Play Store AAB
gradle assembleRelease bundleRelease

# 5. Verify APK v2 signature
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

Build outputs:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Signed Release APK: `app/build/outputs/apk/release/app-release.apk` (also published to `releases/Moc-v2.0.0-release.apk`)
- Signed Release Bundle: `app/build/outputs/bundle/release/app-release.aab`

---

## 5. Email Backend Configuration (`backend/`)

Project configuration lives in [`backend/.firebaserc`](../backend/.firebaserc) (`moc-calendar-hoai-2026`) and [`backend/firebase.json`](../backend/firebase.json) (`functions: 5001`, `firestore: 8080`, `ui: 4000`, `127.0.0.1`).

### Environment Variables (`backend/functions/.env`)
Copy [`backend/functions/.env.example`](../backend/functions/.env.example) to `backend/functions/.env` (gitignored):

```env
GMAIL_SENDER_USER=your-sender@gmail.com
GMAIL_APP_PASSWORD=xxxx xxxx xxxx xxxx
MOC_FROM_EMAIL=your-sender@gmail.com
# Optional: set when SendGrid is used instead of Gmail SMTP
# SENDGRID_API_KEY=SG.xxx
# Optional: HTTPS base URL to generate 1-click unsubscribe links
MOC_FUNCTIONS_BASE_URL=https://us-central1-moc-calendar-hoai-2026.cloudfunctions.net
```

### Option A — Run Locally (No Blaze Billing Required)

```bash
cd backend/functions
npm install
npm run build
cd ..
firebase emulators:start --only functions
```

- Uses `LocalJsonDataStore` (`backend/functions/local_db.json`) automatically when Firestore Emulator is not running (useful on JDK 17 hosts where Firestore Emulator cannot run).
- Functions Emulator URL on host: `http://127.0.0.1:5001/moc-calendar-hoai-2026/us-central1`
- Inside an **Android Emulator running a Debug build**, paste this into **Mốc -> More -> Settings -> Cloud Functions URL**:
  `http://10.0.2.2:5001/moc-calendar-hoai-2026/us-central1`

### Option B — Deploy to Firebase Cloud (Blaze Plan)

```bash
cd backend/functions
npm install
npm run build
cd ..
firebase deploy --only functions
```

Then set your production `https://REGION-PROJECT.cloudfunctions.net` URL inside the Release Android app's **Settings**.
