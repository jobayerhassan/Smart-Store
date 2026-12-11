# Smart Store Android 2.1.0 - Integration Verification

## Implemented in source

- Supabase Project URL and publishable client key wired through `android/store-config.properties`.
- Real Supabase settings health request before saving manually entered configuration.
- Email/password auth preserved.
- Google OAuth browser flow added with Android callback `bd.edu.smartstore://login-callback`.
- Supabase OAuth session persisted through the existing `SecureSession` and refresh-token flow.
- Role-based post-login routing added for ADMIN vs customer UI.
- Server-side `staff_allowlist` + `store_role()` bootstrap added; the pre-approved admin email is linked to the authenticated Supabase UUID on login.
- Existing admin mutations continue to be authorized server-side through `is_store_admin()`.
- Authenticated, non-billable AI health endpoint added to the existing Supabase Edge Function.
- System Status UI added for Internet, Supabase, Auth, Database, Google provider, and Gemini availability.

## Automated checks completed here

- `backend/tests/ai.test.mjs`: **7 PASS** using Node's TypeScript stripping flag.
- All Android XML resources: parsed successfully (**24 XML files, 0 XML parse errors**).
- Modified Java sources: static `javac` parse smoke-check found no Java syntax diagnostics; Android/Gradle dependencies are not available in this execution environment, so this is not a full Android compilation.
- Secret scan: no real Supabase secret/service-role, database password, Google Client Secret, or Gemini API key was added. A deliberately fake `sb_secret_...` string remains in an existing negative unit test.

## Not executable from this environment

- Full Android Gradle build/test: Gradle/dependency downloads are unavailable here.
- Supabase live network verification: DNS/network access to the supplied Supabase host is unavailable here.
- Supabase SQL deployment, Google Provider Client ID/Secret setup, and Gemini secret/function deployment require the project owner's Supabase/Google dashboard privileges and cannot be performed with a publishable key.

Use `docs/LIVE-SETUP-BN.md` for the exact remaining dashboard steps and live test checklist.
