> এখানে `admin@example.com` ও `YOUR_PROJECT_REF` নমুনা হিসেবে দেওয়া হয়েছে। নিজের স্টোরের অনুমোদিত ইমেইল ও Supabase project reference ব্যবহার করুন।

# Smart Store 2.3.0 — Live Supabase / Google Login / Gemini Setup

এই source package-এ Android-side integration code এবং backend SQL প্রস্তুত করা হয়েছে। নিচের dashboard কাজগুলো project owner-কে নিজে করতে হবে, কারণ এগুলো Supabase/Google account permission ছাড়া client key দিয়ে করা যায় না।

## এই build-এ আগে থেকেই বসানো public client configuration

- Supabase Project URL: `https://YOUR_PROJECT_REF.supabase.co`
- Supabase Publishable Key: `<YOUR_SUPABASE_PUBLISHABLE_KEY>`
- Pre-approved Admin email: `admin@example.com`
- Android OAuth deep link: `bd.edu.smartstore://login-callback`

`service_role`, Supabase secret key, database password, Google Client Secret এবং `GEMINI_API_KEY` Android source-এ রাখা হয়নি।

## 1. Supabase database deploy

Supabase Dashboard → SQL Editor-এ এই order-এ Run করো:

1. `backend/database/001-schema.sql`
2. `backend/database/002-catalog.sql`
3. `backend/database/004-admin-allowlist.sql`

`004-admin-allowlist.sql` আগে থেকেই `admin@example.com`-কে `ADMIN` হিসেবে pre-approve করে। Account আগে না থাকলেও সমস্যা নেই। প্রথম successful login-এ backend authenticated email মিলিয়ে immutable Supabase user UUID link করবে। Normal signup কখনো client-side থেকে `ADMIN` role পাঠাতে পারে না।

`backend/database/003-set-owner.sql` শুধু পুরনো single-owner fallback; নতুন setup-এ 004 ব্যবহার করাই যথেষ্ট।

## 2. Email/password Auth

Supabase → Authentication → Providers → Email enabled রাখো। Production user-এর জন্য custom SMTP configure করা ভালো। Existing app signup, confirmation code, forgot password এবং secure saved session ব্যবহার করে।

## 3. Google Login

### Google Cloud

Google Auth Platform-এ OAuth Client তৈরি করো:

- Application type: **Web application**
- Authorized redirect URI: `https://YOUR_PROJECT_REF.supabase.co/auth/v1/callback`

Google থেকে Client ID + Client Secret পাবে। Secret Android app-এ দেবে না।

### Supabase

Supabase → Authentication → Providers → Google:

- Enable Google
- Google Client ID বসাও
- Google Client Secret বসাও

Supabase → Authentication → URL Configuration → Additional Redirect URLs-এ যোগ করো:

`bd.edu.smartstore://login-callback`

Android app-এর **Continue with Google** button Supabase browser OAuth flow খুলবে। Supabase callback শেষে app deep link দিয়ে access/refresh token session নেবে, `SecureSession`-এ encrypted session save করবে এবং role অনুযায়ী route করবে।

- `ADMIN` → Admin Dashboard
- অন্য user → Customer Home

## 4. Admin email কীভাবে কাজ করে

Backend private table `store_private.staff_allowlist`-এ admin email pre-approved। Android code email hard-code করে security decision নেয় না। Backend Auth user UUID + private role check করে।

Normal customer `admin.*` mutation call করলেও server-side `store_mutate()` deny করবে।

## 5. Gemini AI

Supabase Edge Function হিসেবে `backend/functions/smart-assistant/index.ts` এবং `backend/functions/scan-shopping-list/index.ts` deploy করো। দুই function-এর settings-এই legacy JWT verification off থাকবে, কারণ function দুটো নিজে `/auth/v1/user` দিয়ে bearer token verify করে।

Edge Function Secrets:

- `GEMINI_API_KEY` = নিজের Google AI Studio secret key
- `GEMINI_MODEL` = তোমার account-এ available model
- `STORE_PUBLISHABLE_KEY` = এই project-এর publishable key

`SUPABASE_URL` Supabase নিজে inject করে।

Android APK-তে Gemini key থাকবে না। App → Edge Function → Gemini flow ব্যবহার করবে। `smart-assistant`-এর authenticated `GET` request শুধু `available: true/false` health status দেয়; Gemini call বা AI quota consume করে না। `scan-shopping-list` camera/gallery list-এর জন্য optional Gemini vision OCR fallback; clear English lists আগে on-device OCR দিয়ে চেষ্টা করা হয়।

## 6. Connection check

Login screen-এ **Check cloud connection** tap করলে Supabase Auth settings endpoint-এ real request যাবে এবং Supabase + Google provider status দেখাবে।

Signed-in Profile → **System status** থেকে দেখা যাবে:

- Internet
- Supabase API
- Authentication
- Database RPC
- Google Login provider
- Gemini AI Edge Function

## 7. Build

Android Studio-তে `SmartStore/android` folder open করো। JDK 17 ব্যবহার করো।

Release version:

- applicationId: `bd.edu.smartstore`
- versionCode: `23`
- versionName: `2.3.0`

Build commands:

`gradlew.bat :app:testDebugUnitTest :app:lintRelease :app:assembleRelease`

APK output:

`android/app/build/outputs/apk/release/app-release.apk`

## 8. Required live tests

1. Email/password customer login → Customer Home
2. `admin@example.com` Email/password login → Admin Dashboard
3. Normal Google account → Customer Home
4. `admin@example.com` Google login → Admin Dashboard
5. App restart → saved session automatically restored
6. Expired access token → refresh token renews session
7. Customer calls admin mutation → backend rejects
8. Profile → System status shows Database Connected
9. Gemini Assistant works only after Edge Function secret/deploy
10. Scan List: camera/gallery → review → Add All to Cart; Bangla/handwriting fallback works after `scan-shopping-list` deploy
11. Banner auto-advances every 3 seconds and manual swipe resets the timer
12. Logout clears local encrypted session

## এখনও code দিয়ে করা সম্ভব নয় এমন dashboard-only কাজ

এই source package থেকে Supabase SQL execute, Google Client Secret configure, অথবা Gemini secret deploy করা যায় না, কারণ Publishable Key এসব privileged কাজের permission দেয় না। তাই উপরের dashboard steps একবার complete করতে হবে।
