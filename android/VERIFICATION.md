# Smart Store 2.3.0 — Verification Record

## Project identity

- Android namespace/application ID: `bd.edu.smartstore`
- Java compatibility: Java 17
- Android version: `versionCode 24`, `versionName 2.3.0`
- Minimum SDK: 26
- Target/compile SDK: 35
- Gradle wrapper: 8.11.1
- Android Gradle Plugin: 8.9.2

## Checks performed on this cleaned source package

| Check | Result |
|---|---|
| ZIP integrity | Passed |
| Maintained Android main Java files | 34 found |
| Maintained Java test files | 4 found |
| `@author` headers | Present in all 38 Java source/test files |
| Java package declarations vs. physical folders | 0 mismatches |
| Android XML resources | 25 parsed; 0 XML errors |
| Smart Assistant Edge Function tests | 7 passed |
| Catalog generation | Passed; generated outputs match the checked-in catalog/SQL files |
| Generated/cache/IDE files in source ZIP | None |

The five physical Java package folders and every Java file path are preserved. Logical member ownership is documented separately in `MEMBER_TASKS.md`; do not move Java files to make folder numbers match member numbers.

## Backend test details

`backend/tests/ai.test.mjs` was run with Node.js 22.16.0 using `--experimental-strip-types`. All seven checks passed:

1. Missing bearer token rejected before network access.
2. Invalid authenticated user rejected before AI use.
3. Authenticated health check does not call Gemini.
4. Oversized question rejected.
5. Quota exhaustion prevents provider calls.
6. AI prompt uses catalog data and excludes private profile/address data and secrets.
7. Provider quota errors return a friendly fallback.

The catalog generator `scripts/generate-catalog.cjs` was run in a temporary copy. It generated 54 sample products, 47 categories, both catalog JSON outputs, the catalog SQL seed and the combined deployment SQL. Generated outputs matched the supplied files.

## Checks not performed in this cleanup environment

- Full Android Gradle build, Android unit tests and release lint were not run. A configured Android SDK/Gradle environment is required.
- `backend/tests/backend.test.cjs` was not run because its optional local PGlite dependency is not included in this source package.
- Live Supabase SQL deployment, Auth/SMTP, Google OAuth, Gemini secrets/functions and physical-device testing require the project owner's accounts/devices.

Run the Android checks locally from the `android/` folder after installing JDK 17 and the required Android SDK:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
```

For the backend SQL integration tests, install the documented PGlite dependency in `.tools/backend-test` and follow `backend/README.md`.

## Configuration and security

`android/store-config.properties` is intentionally excluded because it is a local build configuration file. Copy `android/store-config.example.properties` to `android/store-config.properties` on your own computer and set the public Supabase URL and publishable key. The real local file is ignored by Git.

Never add a Supabase secret/service-role key, database password, Gemini API key, Google Client Secret, signing keystore or private SSH key to this repository.
