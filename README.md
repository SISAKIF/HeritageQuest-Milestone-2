# HeritageQuest — full-feature source candidate (v1.2)
Interactive Museum Artifact Explorer and Quiz App

**Suailim Islam Sakif | 23101501 | CSE489 | Serial 41 | BRAC University**

## Start here
This source candidate extends the Milestone 2 Kotlin/Android project. All ten original feature areas have code paths, plus a native Google Street View screen. It is **not a tested APK or a production release**. 75 standalone Kotlin checks passed; 10 Kotlin/Kotlin DSL files parsed successfully; XML, JSON and JavaScript syntax checks passed. Android compilation, device tests, live Firebase, Firestore emulator tests, Google indoor panorama coverage and image downloads are unverified. See `Doc/Verification.md`.

- Milestone 2 (50%): due 5 December 2026, 11:59 PM. Registration/login plus 2–3 additional working features; 5–8 minute video.
- Final (40%): due 18 December 2026, 11:59 PM. Code, report, wireframe/schema diagrams, 8–10 minute video; cover implementation and challenges.
- Submit Git source publicly or grant access to `rahman9909`. Include complete AI records under `/Doc`.

## Fastest start on Windows (v1.2)
Extract the ZIP, open `HeritageQuest` and double-click `BUILD_AND_INSTALL.bat`. Android Studio with a compatible JDK and SDK, internet access and accepted SDK licenses are prerequisites. The script attempts to download missing resources, generate the verified Gradle wrapper, run unit tests and lint, build the debug APK, and install it if exactly one authorized Android device/emulator is connected. It logs to `build-output.log`; if successful the APK is copied to `build/delivery/HeritageQuest-debug.apk`. The script has not been run on Windows here. If the SDK is missing, or downloads fail, it reports the problem rather than claiming a complete build.

**Without Firebase credentials:** registration/login now use a device-only demo account with a salted PBKDF2-HMAC-SHA256 password verifier, private local storage and a separate account ID. The first registered account is a local demo administrator; later accounts are ordinary members. Local catalog edits are shared only on that installation. No email verification, password reset, shared cloud data, or production security is claimed in this mode. Use a disposable test password. Adding real Firebase configuration selects the cloud mode, with no automatic migration of local accounts. Minimum supported Android version is now API 26 (Android 8).

**Without Maps credentials:** the Street View screen can open an external Google Maps panorama near The Met without an API key. This is not native in-app Street View and does not establish indoor coverage. Native integration remains available when a restricted key is configured. Real artifact images and optional panorama resources are still downloaded from their sources during setup; no fake images are included.

## 1. Windows setup (manual alternative)
Extract to `C:\Projects\HeritageQuest` (the directory containing `settings.gradle.kts`). Install Android Studio from https://developer.android.com/studio . In SDK Manager install Android SDK API 35, Build Tools 35.0.0, platform tools, and an API 35 Google Play emulator (or connect an Android 8+ device with Google Play services). Configure the Gradle JDK to JDK 17 or a supported Studio bundled JDK.

In PowerShell in the project root:

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
powershell -NoProfile -ExecutionPolicy Bypass -File .\setup-milestone-assets.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\setup-gradle.ps1
```

Adjust paths if installed elsewhere. The first script downloads the actual two Met public-domain images only when the API confirms rights; do not ignore failures. Optional Armenian panorama assets and Pannellum vendor files are fetched with `setup-assets.ps1`; this is separate from Google Maps. Run `verify-assets.ps1` to check every catalog image and use `-IncludeOfflineTour` for the optional Pannellum files as well. External resource downloads were blocked by DNS in the authoring environment. Do not claim image/zoom or local panorama features work until files exist and are tested. See `Doc/Resources.md` for exact source links.

The Gradle script validates the distribution checksum and generates the wrapper (8.11.1). Android Gradle Plugin 8.9.2, Kotlin 2.1.20, Firebase BOM 33.16.0, Maps SDK 19.2.0 and compile SDK 35 are pinned for continuity, not claimed to be the latest. The wrapper binary is not included yet; commit the generated wrapper to Git.

## 2. Firebase (required for real accounts and admin)
1. Create a project at https://console.firebase.google.com/ and add Android app `com.example.heritagequest`.
2. Download `google-services.json` into `app/`. It is ignored by Git. Rebuild after configuring it.
3. Enable Authentication > Sign-in method > Email/Password. Register a test user through the app. Sign out, sign back in, and verify the user appears in Firebase Authentication. Test invalid credentials and password-reset request.
4. Create Cloud Firestore in production mode. Publish `backend/firestore.rules` in Firestore > Rules (do not use permissive test rules). For a separate curator test account, copy its Firebase Auth UID and create `admins/{UID}` in the Firebase console with field `role: admin`. Users cannot self-promote; only an operator with console privileges may provision admin. Relaunch/sign in again to refresh admin status. Test with a normal user and an admin separately.
5. Cloud records store metadata and a path to an existing bundled image; arbitrary image upload is outside scope. Empty image is allowed for a new text-only artifact. Bookmarks and up to 200 recent quiz attempts are stored per account on that device; no cross-device synchronization.

## 3. Google Street View (no 3D modeling)
In Google Cloud Console enable Maps SDK for Android and configure billing. See official setup: https://developers.google.com/maps/documentation/android-sdk/get-api-key . Create an Android-restricted key (package `com.example.heritagequest`, SHA-1 for the signing certificate) and restrict the API to Maps SDK for Android. Set quota/budget alerts; alerts are not hard spending caps. Never publish an unrestricted key or service-account credential. The key is embedded in an APK at build time and must be restricted even though the local file is ignored.

Copy `secrets.properties.example` to `secrets.properties`, and replace `NOT_CONFIGURED` with your restricted key. Obtain SHA-1 from Android Studio Gradle signingReport or ` .\gradlew.bat signingReport`. Rebuild. Open 360° Google Street View from the home screen. The Met coordinates are a museum-location preset, not a verified indoor panorama. Enter a verified indoor panorama ID (obtain from a supported Google Street View viewpoint, not invented). Alternatively search near coordinates; that can return outdoor imagery. Tap Load panorama, rotate, zoom, and follow arrows if available. The app does not auto-request imagery. Google attribution stays visible. If coverage is unavailable, try another museum viewpoint or use the distinct offline panoramic tour with properly licensed assets. Do not claim a successful indoor integration until demonstrated. No free-walking 3D or unsupported Google image extraction/caching is used.

## 4. Build and test
Open the project in Android Studio, sync, then run in PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Expected APK path if successful: `app/build/outputs/apk/debug/app-debug.apk`. Install/run in Android Studio. Follow `Doc/Acceptance_Checklist.md` for the live test matrix, not just the 75 logic checks. The `.github/workflows/android.yml` workflow can attempt the same build/test/lint on a GitHub-hosted runner when pushed, in device-only demo mode unless configured locally. A CI build does not establish live Firebase or Street View operation. It has not been run here.

For Firestore emulator security tests install Node.js 22 and JDK 21, then in `backend/` run `npm install` and `npm test`. This uses demo-heritagequest locally (not production). Fourteen tests cover unauthenticated reads, normal/admin roles, self-promotion, field validation and default-deny. These are written, not executed here. See https://firebase.google.com/docs/rules/unit-tests .

## 5. Source map
- `MainActivity.kt`: authentication, collection browsing/search, bounded image decoding and thumbnail cache, zoom, bookmarks, TTS, quizzes, progress, admin editing and optional local panorama.
- `StreetViewActivity.kt`: native Google Street View with lifecycle forwarding, coordinate validation, loading/error states and key checks.
- `MilestoneLogic.kt` and `checks/MilestoneLogicTest.kt`: pure validation, scoring, filters, image sampling and tests.
- `catalog.json`: four seed records; Japanese/Greek items are separate digital collections from the Armenian museum. No fabricated image placement.
- `backend/`: Firestore rules and emulator tests.
- `Doc/`: wireframe, schema, acceptance matrix, resource references, test logs, report draft, video plans, and AI declaration/prompt record (student must complete prior prompt export and verify).

## 6. Submission
Demonstrate only verified features. For Milestone 2, prioritize real registration/login, collections, artifact detail and search or bookmarks; add zoom only when images load. For final, verify all feature areas and document real limitations. Commit generated wrapper, source, licensed assets and `/Doc`, not secrets or passwords. The official final-report template has not been supplied; `Doc/Project_Report_Draft.md` must be adapted to it. No video has been recorded; the video plans are scripts for your real demonstration. Read `Doc/Verification.md` for the release gates before claiming completion.
