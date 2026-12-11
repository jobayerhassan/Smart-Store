> এখানে `admin@example.com` ও `YOUR_PROJECT_REF` নমুনা হিসেবে দেওয়া হয়েছে। নিজের স্টোরের অনুমোদিত ইমেইল ও Supabase project reference ব্যবহার করুন।

# Smart Store 2.1.0 — Final Integration Status

## Source-side কাজ সম্পন্ন

- Supabase Project URL configured: `https://YOUR_PROJECT_REF.supabase.co`
- Supabase Publishable Key configured in `android/store-config.properties`
- Email/password authentication preserved
- Google OAuth button + Android callback implemented
- OAuth callback: `bd.edu.smartstore://login-callback`
- Access/refresh token persistence uses Android Keystore-backed `SecureSession`
- Expired access token automatically refreshes with the refresh token
- One login page is used for customer/admin
- Backend staff allowlist pre-approves `admin@example.com` as `ADMIN`
- Admin authorization is based on authenticated Supabase UUID + backend role, not an Android hard-coded email check
- New normal users remain `CUSTOMER`
- Server-side admin mutations remain protected
- System Status checks Supabase, Auth, database RPC, Google provider and Gemini Edge Function
- Gemini is routed through Supabase Edge Function; no Gemini secret is stored in the Android app

## Dashboard-only কাজ — একবার করতে হবে

### 1. Supabase SQL
Supabase Dashboard → SQL Editor → run:

`backend/database/000-DEPLOY-ALL.sql`

Equivalent separate order:
1. `backend/database/001-schema.sql`
2. `backend/database/002-catalog.sql`
3. `backend/database/004-admin-allowlist.sql`

### 2. Google Login
Google Cloud OAuth Web Client redirect URI:

`https://YOUR_PROJECT_REF.supabase.co/auth/v1/callback`

Supabase → Authentication → Providers → Google:
- Enable Google
- Enter Google Client ID
- Enter Google Client Secret

Supabase → Authentication → URL Configuration → Additional Redirect URLs:

`bd.edu.smartstore://login-callback`

### 3. Gemini AI
Deploy `backend/functions/smart-assistant/index.ts` as the `smart-assistant` Supabase Edge Function.

Configure Edge Function secrets:
- `GEMINI_API_KEY`
- `GEMINI_MODEL`
- `STORE_PUBLISHABLE_KEY`

Do not put the Gemini key in Android source.

## Build
Open `SmartStore/android` in Android Studio and use JDK 17.

Windows commands:

`gradlew.bat :app:testDebugUnitTest :app:lintRelease :app:assembleRelease`

APK output:

`app/build/outputs/apk/release/app-release.apk`

## Required live verification

1. Customer email/password login → Customer Home
2. Admin email/password login → Admin Dashboard
3. Customer Google login → Customer Home
4. `admin@example.com` Google login → Admin Dashboard
5. Close/reopen app → session restored
6. Logout → session cleared
7. Customer admin mutation → denied
8. System Status → database/auth connected
9. Gemini assistant → works after Edge Function deploy

## Important
A Supabase publishable key cannot execute SQL migrations, configure Google Client Secret, or create Edge Function secrets. Those actions require the project owner's authenticated Supabase/Google dashboard session. No service-role/database/Gemini/Google secret has been added to this source package.
