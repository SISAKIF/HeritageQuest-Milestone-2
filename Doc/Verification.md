# Verification and release gates — 8 December 2026

| Check | Actual status |
|---|---|
| Standalone Kotlin logic suite | PASS — 75/75, executed using kotlinc and Java; see JVM_Test_Results.txt |
| Kotlin and Kotlin DSL parsing | PASS — 10 files, zero syntax errors, compiler PSI only, not semantic type checking |
| XML, JSON, JS syntax and catalog provenance fields | PASS — see Static_Check_Results.txt |
| Firestore security emulator (14 test cases) | NOT RUN — dependencies/emulator unavailable |
| Android Gradle compile, lint, APK packaging | NOT RUN — SDK/Gradle absent; dl.google.com DNS failed |
| CI workflows | ADDED, NOT RUN — require repository push |
| External images and Pannellum resource download | BLOCKED — DNS/network failure; catalog images absent |
| Firebase live registration/login/admin | NOT RUN — project-specific configuration required |
| Native Google Street View | SOURCE ADDED; NOT RUN — key, billing, Google Play services, imagery required; indoor coverage unconfirmed |
| Device/UI/zoom/TTS/quiz/progress | NOT RUN — Android device/emulator unavailable |
| Performance | Bounded bitmap downsampling, 12 MiB thumbnail cache, bookmark lookup per render, capped recent attempt history implemented; actual latency, memory and frame rate unmeasured |

No successful APK, full integration, security certification, or performance benchmark is claimed. Source may still contain Android-specific type, dependency or runtime issues. The earlier prototype's local panorama scene calibration is unverified. Instructor approval of the updated Street View approach has not been independently confirmed. Existing milestone diagrams document logical design; they do not establish successful implementation. The official final report template has not been supplied.

Release gates: asset check, Gradle build/test/lint, emulator security tests, physical Android acceptance matrix, verified indoor Street View viewpoint (or instructor-approved offline fallback), complete prompt disclosure, instructor-accessible Git repository, and recorded video. Mark each only after observing a real successful result.

## v1.2 update
- Added device-only account storage with salted password verification, account-specific sessions and local admin editing. JVM logic is tested with an in-memory storage adapter; Android SharedPreferences wiring and UI are not tested.
- Added external Maps URL fallback, not an embedded panorama; link behavior and indoor coverage are not tested.
- Added Windows build launcher. Windows PowerShell and Android tooling are absent here, so the launcher is unexecuted.
- SDK/Gradle/Met/Wikimedia resources cannot be retrieved here. No APK or signed app is included.
- Previous milestone diagrams are retained as historical design documents. They do not show the new device-only fallback; document this change in final diagrams.
