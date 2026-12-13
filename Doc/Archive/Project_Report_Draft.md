# HeritageQuest — Interactive Museum Artifact Explorer and Quiz App

Suailim Islam Sakif | ID 23101501 | Serial 41 | CSE489 | BRAC University

**Draft** — adapt to the instructor's official report template when provided. Do not present unverified tests as successful.

## Objective
Provide mobile access to curated historical artifact records and quiz-based learning; enhance exploration through interactive photographic panoramas rather than 3D modeling.

## Requirements
Registration/login; collection categories; artifact images and historical descriptions; image zoom; search; bookmarks; audio guides; multiple-choice quiz; scores/progress; admin artifact add/update. Proposed extension: native Google Street View. See the supplied wireframe and schema diagrams.

## Design and implementation
Native Kotlin Android activity and XML root layout; Firebase Authentication and Firestore shared catalog. Bundled JSON provides educational content offline. Local per-account preferences retain bookmarks and recent quiz attempts. Admin status derives from protected server-side role records; rules deny self-promotion. Google Maps SDK renders hosted panoramas in a separate activity; a local Pannellum option remains independent. TTS uses the device's English voice. Image decoding uses bounded sampling and a thumbnail memory cache.

## Testing
75 pure Kotlin checks passed; syntax parsing of 10 Kotlin/Kotlin DSL files passed; XML/JSON/JS syntax checks passed. Android, emulator rules, live accounts, image viewing and panorama tests remain pending as stated in Verification.md. Insert actual device and integration results here after running Acceptance_Checklist.md. Do not invent measurements.

## Challenges and limitations
External asset licensing/downloads, Google Maps billing and indoor coverage, restricted key setup, Firebase configuration, device testing, and cloud rules tests. Local progress is not cross-device; admin edits metadata with existing bundled images, not uploads. Rotation may return to home on native screens. No unrestricted 3D movement.

## Conclusion
The source candidate covers the intended application features. Final completion depends on building and testing on Android and confirming the proposed Street View implementation. Add actual verified results and screenshots after execution.

## References and AI declaration
See Resources.md and AI_Declaration.md. All AI prompts and documents must be included in /Doc as instructed.

## v1.2 demonstration fallback
Without cloud configuration, local registration/login and first-account demo admin use private device storage. No production identity service is claimed. Without a Maps key, an external Maps URL is offered. Update the final wireframe/schema and report to reflect the chosen deployment mode after testing.
