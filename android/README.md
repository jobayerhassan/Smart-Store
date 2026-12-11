# Smart Store Android 2.3.0

Open this folder in **Android Studio**, select **JDK 17**, sync Gradle and build the app module. Android 8.0+, compile/target SDK 35, Gradle 8.11.1 and Android Gradle Plugin 8.9.2.

The implementation of the launcher is `member5core.StoreActivity`, logically owned by Member 5. The manifest keeps `bd.edu.smartstore.ui.StoreActivity` as its launcher alias. The [member guide](../MEMBER_TASKS.md) records logical ownership separately from the five physical Java package folders and links to each file's actual path. Do not move Java files between those folders.

## Build

Run `gradlew.bat :app:assembleRelease` and `gradlew.bat :app:testDebugUnitTest :app:lintRelease`.

From the repository root, `Build-Android.cmd` runs build and checks. You can also run the Gradle wrapper from this folder. APK: `app/build/outputs/apk/release/app-release.apk`.

The release variant is not debuggable. It preserves the existing installation key through the Gradle debug signing configuration. Back up that private key to issue compatible updates; no keystore is included in the ZIP. Configure your own release identity before wider public launch.

## Configuration

For a new Git clone, copy `store-config.example.properties` to `store-config.properties` and set the following values.

- STORE_URL: HTTPS Supabase project URL.
- STORE_PUBLISHABLE_KEY: public sb_publishable_... client key.
- UPDATE_REPOSITORY: public GitHub owner/repository.

The unconfigured app offers preview and connection setup through the welcome screen's ⋮ menu. Normal sign-in shows only email/password, forgot password and account creation. Verification follows signup or an unconfirmed-email response. A customer APK should have the public connection values built in; its welcome page has no build-options menu. Never put a database password, service-role/secret key or Gemini key here.

Deploy the backend and configure authentication emails before online use. See [Bengali setup](../docs/LIVE-SETUP-BN.md), [backend](../backend/README.md), [code map](../docs/CODE-MAP.md) and [team tasks](../MEMBER_TASKS.md).


## Supabase + Google sign-in

The ZIP includes only `store-config.example.properties`; the local `store-config.properties` file is intentionally excluded and git-ignored. Copy the example file, enter the public Supabase Project URL and Publishable Key locally, then build. Email/password Auth remains supported. Google OAuth now uses the Android deep link `bd.edu.smartstore://login-callback`; enable Google in Supabase Auth and add that value to Additional Redirect URLs before testing. The login flow stores only Supabase session tokens through `SecureSession`; Google passwords and client secrets are never stored in the app.

The pre-approved admin email is provisioned server-side by `backend/database/004-admin-allowlist.sql`, not by an Android email comparison. See `../docs/LIVE-SETUP-BN.md`.

## Compatibility

- Package bd.edu.smartstore; versionCode 24; versionName 2.3.0.
- v1 SQLite files remain intact; accounts are not automatically migrated online.
- Old MainActivity is not exported and is not the launcher.
- Private-data backup remains disabled.
- Preview data stays separate from cloud account data.
- Background networking, bounded image caches, incremental cards and reduced-animation support.

See [verification](VERIFICATION.md).



## Shopping List Scanner (2.2.0)

Home exposes a single **Scan List** action beside search. Camera/gallery images are first processed with bundled on-device ML Kit text recognition. The detected lines are matched against the current Supabase catalog, reviewed with quantity controls, and only added after the customer taps **Add All to Cart**.

For difficult handwriting or Bangla, the app can fall back to the authenticated `scan-shopping-list` Supabase Edge Function. Deploy `../backend/functions/scan-shopping-list/index.ts` with JWT gateway verification OFF. It uses the existing `GEMINI_API_KEY` Edge Function secret and never embeds that key in Android. If the cloud scanner is not deployed, the local OCR flow still works for readable Latin-script lists.
