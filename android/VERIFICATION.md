# Smart Store 2.0.1 verification

Updated **30 September 2026 (Asia/Dhaka)**. Local toolchain: Windows, JDK 17, Gradle 8.11.1, Android Gradle Plugin 8.9.2, Android SDK 35 and Node 24.

| Check | Result |
| --- | --- |
| Release APK assembly | Passed; non-debuggable |
| Latest login/auth/navigation checks | 25 distinct tests passed across the combined run and focused rerun |
| Unchanged legacy Android tests | 32 passed in the preceding full run |
| PostgreSQL backend checks | 16 previously passed using PGlite with Auth/Storage fixtures; backend unchanged |
| AI Edge Function checks | 6 previously passed with mocked authentication/provider responses; function unchanged |
| Release lint | 0 errors, 39 advisory warnings |
| APK signature | Verified; same certificate as the previous local APK |
| APK metadata | bd.edu.smartstore; versionCode 21; versionName 2.0.1; min SDK 26; target SDK 35 |
| Launcher | bd.edu.smartstore.ui.StoreActivity |
| Preservation audit | Existing ArtView logo, StoreRepository, Http and AccountScreens unchanged during the reference redesign |

## Current login evidence

The current 25 tests comprise LoginFlowTest (11), AuthRepositoryTest (9) and StoreV2Test (5). The combined run passed auth/navigation and 10 login tests. The animation test was then made deterministic by advancing the actual animator play time; the final run passed all 11 login tests. The production animation was not disabled or replaced to satisfy that test. No real network or account credentials were used.

Coverage includes missing/invalid credentials, wrong-password handling, clearing incomplete sessions after initial store-loading failure, retained input on request failure, retry without duplicate submissions, recovery/signup routing, password visibility, exclusion of passwords from saved activity state, configuration changes, registration-dialog failure/retry, email confirmation resend and preserved customer navigation. The Google UI explicitly reports unavailability and cannot manufacture an authenticated or preview session.

Native-view renders cover a 411 x 891 phone and a 360 x 640 phone. The small screen scrolls to all controls without horizontal overflow. The main form contains no demo-login controls. `docs/v2/01-login.png`, `11-login-small.png` and `12-login-small-scrolled.png` are real Robolectric native-graphics renders, not an image-generation mockup or phone screenshots. The newly generated basket is only one image asset inside the real XML layout.

The motion test checks that the welcome artwork uses repeating animation, changes its visible translation at an intermediate play time, and cancels when the view detaches. Real device frame pacing still requires physical-phone verification.

## Previous coverage retained

The 32 unchanged legacy Android tests cover the earlier local store, planner, account access, navigation and checkout. Together with the current 25 there are 57 distinct passing Android tests across these runs; they are not all claimed as one latest invocation.

Backend tests cover permissions, account isolation, server prices, checkout retry idempotency, stock rollback/restoration, order transitions and AI quotas. Edge Function tests validate bearer handling, prompt limits, quota enforcement, private-data exclusion and provider-limit responses.

## Reproduce

From the repository root with JDK 17 and Android SDK 35 configured:

```powershell
.\scripts\build-android.ps1 -Test
```

From `android`, run:

```powershell
.\gradlew.bat assembleRelease testDebugUnitTest lintRelease
```

For the focused set, use `testDebugUnitTest --tests member2account.LoginFlowTest --tests member1backend.AuthRepositoryTest --tests member5core.StoreV2Test`. Tests write renders to `app/build/visual-login/` and `app/build/visual-v2/`.

## Remaining checks and limits

- No physical phone or emulator installation was tested. Package and certificate match the previous local APK, but actual installation, keyboard, vendor behavior and accessibility services require device checks.
- The owner's live Supabase, SMTP and Gemini configuration remains external and untested. See `../docs/SETUP-BN.md`.
- Google OAuth was not implemented before this visual change. The requested Google button reports that it is not available. Provider configuration and an Android OAuth implementation are still required; see `../docs/LOGIN-REDESIGN.md`.
- Existing customer/admin roles and post-login routes are preserved. No backend or navigation replacement was introduced for the reference design.
- No GitHub push, release publication, live payment gateway, courier integration or silent installation was performed.
- The non-debuggable release retains the previous privately held debug signing identity for compatible local updates. Keys are not included in the deliverables.
- Lint advisories concern localization, layout direction, custom views and other polish. No baseline suppresses errors. Screens outside login retain existing limitations, including forms/filter state that may reset and small-store catalog snapshots.

The deliverable ZIP excludes private configuration, signing keys, databases, SDKs and build caches. SHA-256 checksums accompany the APK and ZIP.
