# Validation record — 19 November 2026

This record describes checks actually executed on the supplied project. It separates host-side Android simulation from testing on an emulator or physical phone.

## Executed checks

| Check | Actual result | Scope |
| --- | --- | --- |
| `:app:assembleDebug` | PASS | App sources/resources compiled and debug APK packaged |
| `:app:testDebugUnitTest` | PASS — **24 tests**, zero failures/errors/skips | JUnit + MockWebServer; Robolectric API 35 for Android-dependent database/preferences/Compose tests |
| `:app:lintDebug` | PASS — **0 errors, 0 warnings** | Android lint on the final configuration, including explicit backup/data-extraction rules |
| `:app:assembleDebugAndroidTest` | PASS | Instrumentation test APK compiled and packaged; this is not a device test run |
| APK signature | PASS | Android Build Tools `apksigner verify`; APK Signature Scheme v2, appropriate for the API 26 minimum |
| Bundled output questions | PASS — **21** | `python3 scripts/verify_cpp_examples.py` compiled original snippets with `g++ -std=c++20` and checked output against both expected text and answer keys |
| Complete lesson examples | PASS — **6** | Six examples in `Topics.kt` compiled and ran; reviewed outputs in topic order: `12`, `6`, `16`, `15`, `12`, `8` |
| Live content endpoints | PASS — **6 HTTP 200** | `python3 scripts/check_online_sources.py`; response details/time in [ONLINE_SOURCE_CHECK.json](ONLINE_SOURCE_CHECK.json) |

Final Gradle result: **BUILD SUCCESSFUL**. The final verification after adding Android backup exclusions completed all four tasks together.

Build environment: Linux, Gradle 8.13, JDK 21.0.13.1, AGP 8.13.2, Kotlin 2.0.21, compile/target SDK 36, Build Tools 35.0.0. Dependencies came from the upstream Google Maven and Maven Central artifacts using a temporary environment cache. Environment-specific SDK paths and repository overrides are excluded from the source package.

## Host test breakdown

| Suite | Passed | Behaviour covered |
| --- | ---: | --- |
| LearningRulesTest | 8 | Bilingual bank validity, latest attempts with tied/backwards timestamps, accuracy, completion count, difficulty/topic/review selection, invalid answers |
| RepositoryTest | 7 | One active session; first answer preserved on repeated submission; cannot skip unanswered items or submit another question; early-ending statistics; cache preservation/deletion; successful review resolution; close/reopen a file database with position and submitted answers intact |
| ChallengeSourceTest | 5 | Correct request path and attribution; rate limits; missing/unavailable services; blank/HTML rejection; bounded ordinary and chunked bodies |
| PreferenceStoreTest | 1 | All four settings read back through another DataStore facade |
| ComposeFlowTest | 3 | Tab/lesson navigation, marking a lesson read, Chinese language switch, disabled submission before selection, answer/explanation/finish/statistics flow, deletion only after confirmation |
| **Total** | **24** | All executed, no skipped cases |

The structured export of final Gradle JUnit outcomes, task list and debug APK hash is [validation/host-tests.json](validation/host-tests.json). The lint HTML report is [validation/lint-results-debug.html](validation/lint-results-debug.html). Full generated JUnit HTML reports can be regenerated at `app/build/reports/tests/testDebugUnitTest/`.

An initial host screenshot attempt using Compose PixelCopy timed out. The GUI harness now uses a native view/canvas render suitable for Robolectric, and all three GUI interaction tests passed. This was a test-environment capture issue; the final outcome above comes from the complete rerun.

## UI rendering reviewed

The host-rendered English home, learning list and practice screens were inspected. Chinese settings/statistics were also rendered during GUI testing. These images show the real Compose components under Robolectric, **not a phone or emulator session**. System bars in the actual `MainActivity` still need device review.

- [Home render](screenshots/home.png)
- [Learning list render](screenshots/learn.png)
- [Practice render](screenshots/practice.png)

## Checks still requiring a real device or emulator

`connectedDebugAndroidTest` was **not run**. Physical-device/emulator navigation, full process restoration, rotation, HTTPS-to-cache behaviour inside the installed app, TalkBack, 200% text size, tablet/landscape layouts and OEM backup/transfer behaviour remain manual checks. The endpoint check was from the build host; it is not evidence of connectivity on the student's network.

Use [MANUAL_CHECKLIST.md](MANUAL_CHECKLIST.md) to record actual device/version, date, observations and screenshots. Do not label these remaining checks as passed until they have been performed. Host tests and compilation do not establish learning effectiveness or complete accessibility.
