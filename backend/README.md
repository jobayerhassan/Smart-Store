# Smart Store backend

This folder contains the server-side database and AI services. The Android application remains Java source under `android/app/src/main/java/` in the five existing physical packages (`member1backend` through `member5core`). Data-access classes such as `StoreRepository`, `Http` and `Json` are in `member1backend`; the other application classes remain in their current package folders. These Java files are part of the Android OOP application and communicate with this backend. SQL and database seed files are stored in `database/`, while Supabase Edge Functions are stored in `functions/`. Do not move Java files into this backend folder.

The backend has **not been deployed to your Supabase account**. No privileged secret credentials are included. See `../docs/LIVE-SETUP-BN.md` for the step-by-step owner setup.

## Database deployment

1. Run `database/001-schema.sql` in Supabase SQL Editor.
2. Run `database/002-catalog.sql` for optional sample inventory. Review sample prices and stock before taking actual orders.
3. Run `database/004-admin-allowlist.sql` to pre-approve the configured admin email. It is safe to run before that Auth account exists; the first successful sign-in links the immutable Supabase user UUID. `database/003-set-owner.sql` remains only as a legacy fallback.
4. Configure Auth email templates/SMTP and Google OAuth. Google Cloud's authorised redirect URI is the Supabase provider callback; Supabase Auth's additional redirect URL for the Android app is `bd.edu.smartstore://login-callback`.
5. Create/verify accounts normally. New accounts are `CUSTOMER` unless their authenticated email is present in the private staff allowlist. The Android client cannot submit or change its own role.
6. Deploy `functions/smart-assistant/index.ts` and `functions/scan-shopping-list/index.ts`, configure the existing `GEMINI_API_KEY` secret, and turn off the gateway's legacy JWT verification for both functions. Each function explicitly validates the bearer token with Supabase Auth. The assistant's authenticated `GET` health check does not call Gemini or consume AI quota.

## Security and data contract

- Private tables live in `store_private`, with RLS enabled and no grants to `anon` or `authenticated`. Do not add this schema to exposed API schemas.
- Only `store_snapshot`, `store_mutate`, `store_ai_quota` and the limited boolean `is_store_admin` helper are exposed. Security-definer functions use an empty search path and qualify table names.
- Reads/mutations derive the account from `auth.uid()`. Clients cannot choose another account ID or assign an administrator role. `staff_allowlist` is private; a pre-approved email is linked to its Supabase UUID server-side on first sign-in.
- Product price and availability are checked server-side. Checkout locks stock in a consistent order and records an account-scoped idempotency key. Failed checkout rolls back all stock changes. Cancellation restores stock once.
- Orders use cash on delivery: NEW → CONFIRMED → PACKING → OUT_FOR_DELIVERY → DELIVERED. Customers can cancel NEW/CONFIRMED orders. Delivered revenue is not a payment-provider settlement report.
- Product images are intentionally public; uploads/changes/deletes require the owner. The `product-images` bucket allows JPEG, PNG and WebP up to 5 MB. Do not upload private customer documents.
- The AI quota is 10 calls per account/day and 100 per project/day (database timezone). This is an application safeguard, not a guarantee of Gemini provider capacity. A failed provider request still counts.
- Gemini receives the user's question and an allowlist of public catalog fields, not profile, address or order data. Free-tier provider data-use terms apply to the question. Do not include private information in prompts.
- No online payment gateway, courier API, SMS service or guaranteed background push delivery is claimed.

## API

`POST /rest/v1/rpc/store_snapshot` returns profile, catalog, categories, banners, cart, wishlist, addresses, orders, pantry, settings and owner-only reports.

`POST /rest/v1/rpc/store_mutate` takes `{ "action": "cart.set", "payload": { "product_id": 1, "quantity": 2 } }`. Supported actions are explicit branches in `database/001-schema.sql`; no dynamic client-supplied SQL is executed.

`POST /functions/v1/smart-assistant` takes `{ "message": "Suggest groceries within 500 BDT" }` and returns `{ "reply": "..." }`.

`POST /functions/v1/scan-shopping-list` takes an authenticated base64 JPEG/PNG/WebP image and returns extracted shopping-list text as `{ "text": "..." }`. Android uses it only as an OCR fallback after on-device text recognition.

## Testing

`tests/backend.test.cjs` runs SQL using PGlite (embedded PostgreSQL) with minimal test fixtures for Supabase Auth/Storage. Install `@electric-sql/pglite@0.3.14` in `.tools/backend-test`, then run `node backend/tests/backend.test.cjs` from the repository root. These tests verify permissions, account isolation, atomic checkout, retry/cancel idempotency, order transitions and quotas. They do not replace a live Supabase Auth/SMTP/Storage/Gemini integration check.

## Capacity

This version loads the catalog in a single snapshot and renders product cards 12 at a time. Images are fetched asynchronously with bounded memory and disk caches. It is suitable for a small store catalog. Orders are limited to the latest 200 per snapshot. A large production catalog should add server-side pagination, order search and image variants before growing substantially.

Official references: [Supabase Auth](https://supabase.com/docs/guides/auth/passwords), [email templates](https://supabase.com/docs/guides/auth/auth-email-templates), [Edge Function secrets](https://supabase.com/docs/guides/functions/secrets), [Gemini pricing](https://ai.google.dev/gemini-api/docs/pricing).
