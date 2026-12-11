# Repository verification

This import uses the supplied Home 5 (Android 2.3.3, versionCode 27) source and the existing GitHub history. It retains the existing project license, working app structure, and public demo catalog. Expanded product data, photo seed data, and local client configuration are kept in the source archive. Historical Home screenshots are still available under `android/docs/v2/`.

| Check | Result |
| --- | --- |
| Android resources | AAPT2 compile and resource link against SDK 35 passed. |
| Android Java | All 52 application source files compiled with Java 17 language/target flags against SDK 35 and the AndroidX and ML Kit APIs. |
| Planner | 18 checks passed in `scripts/planner/PlannerSmoke.java`, including pantry expiry, unit normalization, insufficient stock, fresh purchase scheduling, and Kacchi scaling. |
| Backend | 16 PGlite database fixture checks passed for the base schema. |
| Gemini integration | 12 mocked Edge Function checks passed across chat and structured recipes. |
| UML | PlantUML generated the five SVGs. Each printable diagram was rendered and inspected. |

The Android compile check uses the SDK tools directly. The full Gradle and Robolectric suite, APK build, device run, live keys, and production checkout were outside these checks. The repository update applies no live SQL and publishes no app release.

## Re-run the tests

From the repository root, use Node.js 24 for the existing backend fixture tests.

~~~sh
npm install --prefix .tools/backend-test --ignore-scripts @electric-sql/pglite@0.3.14
node --test backend/tests/*
~~~

From `android/` with the Android SDK available, run `./gradlew testDebugUnitTest` or `gradlew.bat testDebugUnitTest` on Windows. The Home 5 guide lists visual and functional checks for a phone or emulator.
