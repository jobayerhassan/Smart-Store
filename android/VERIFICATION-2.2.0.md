# Smart Store Android 2.2.0 — implementation verification

## Source-level checks completed in this package

- Application ID remains `bd.edu.smartstore`; OAuth deep link remains `bd.edu.smartstore://login-callback`.
- Android version is `versionCode 23`, `versionName 2.2.0`.
- All 25 Android XML resources parse successfully.
- Java source delimiter/syntax-structure check passed across all 31 Java source files.
- TypeScript syntax check for both Edge Functions passed; only the expected local `Deno` global typing is absent outside Supabase/Deno.
- No `GEMINI_API_KEY`, database password, service-role key or Google client secret was added to Android source.
- Existing Supabase/Google/session/admin/customer code was preserved; the scanner uses existing `cart.set` server validation rather than bypassing the backend.

## Added/changed flow checks in source

- Home: notification bell, signed-in name, search + one Scan List action, 3-second swipeable carousel, categories, conditional Buy Again, complete product cards.
- Profile: My Orders, Addresses, Wishlist, Account Information, Help & Support; Notifications are not duplicated in Profile.
- Scan List: camera/gallery, temporary FileProvider URI, local ML Kit OCR, common Bangla alias matching, optional authenticated Gemini vision fallback, review/quantity/remove/unmatched UI, Add All to Cart.
- Bottom navigation remains Home / Categories / Planner / Cart / Profile. Scan List uses a focused full-height screen and Back returns to Home.

## Live checks still required on the owner's computer/account

This environment does not contain an Android SDK/platform/build-tools installation, so a real Gradle APK build and emulator/physical-phone test could not be executed here. In Android Studio, open `android/`, sync dependencies, run `:app:testDebugUnitTest`, then build/install. Deploy the new `scan-shopping-list` Edge Function to enable the Gemini Bangla/handwriting fallback.
