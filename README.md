<div align="center">
  <h1>◈ Smart Store</h1>
  <p><strong>Your everyday shop, with a little more care.</strong></p>
  <p>Native Android · Java 17 · Supabase · Gemini · Android 8.0+</p>
</div>

Smart Store 2.3.3 is a mobile supermarket project with a shared online catalog, customer accounts, protected owner controls and a shopping assistant. The welcome screen uses a cream/green XML layout, the existing Smart Store logo and a gently floating grocery basket. Google sign-in, secure role routing, persistent Supabase sessions and service-status checks are now implemented in the Android source; dashboard-side OAuth/database/AI deployment still needs the project owner. See [live setup](docs/LIVE-SETUP-BN.md).

Copy `android/store-config.example.properties` to `android/store-config.properties` and supply your own public client settings. Keep the local file out of Git.

## Get started

### Current update: Home 5 · version 2.3.3 (27)

Eco Wallet is back beside the notification bell as a compact header button. Home now selects different products across Buy again, real Deals, personal suggestions and themed category shelves. Shared product-ID and base-product/pack exclusions also apply to Explore more; an item shown above is not repeated in another Home shelf. Complete See all collections retain real pack variants and stay scoped through search/filter/reset.

The user's supplied supermarket screenshots informed the section layout. Smart Store retains its own white/green theme, original live banners and three-column cards. No competitor assets, prices, sales labels or campaigns were copied.

**Read [Home 5 guide — বাংলা](Home5-Guide-BN.md). No new SQL is required for this release.** If the previous Customer-Update.sql was already applied successfully, do not run it again for this Home change. Its prior Eco Wallet setup and catalog verification requirements remain; all SQL files are unchanged.

The full source includes the previous Admin UI 3, server-owned Eco ledger, planner/cart flows and merchant verification flags. Pending products keep their disclosure and disabled purchase control. Empty/sparse shelves do not get invented data or duplicate filler.

Version 2.3.3 has source/static and isolated selection validation only. No Gradle build, APK, emulator, live migration or device render verification was performed. Prior release guides remain in the archive as history.

- Find your Java classes, tests and Git branch in the [five-member guide — বাংলা](MEMBER_TASKS.md).
- Open **[android/](android/README.md)** in Android Studio with JDK 17 and build version 2.3.3.
- For a **new empty project only**, run `backend/database/000-DEPLOY-ALL.sql` in the target Supabase project, or run `001-schema.sql`, `002-catalog.sql` and `004-admin-allowlist.sql` from `backend/database/` in that order.
- Follow **[Live setup — বাংলা](docs/LIVE-SETUP-BN.md)** for Google OAuth and Gemini deployment.
- The login page supports email/password and Google OAuth; the server-side staff allowlist determines which account receives admin access.

Customer login no longer exposes an Explore preview entry. Existing internal preview classes are retained for architecture compatibility; signed-in customer flows use the real store. There is no public admin password or admin demo button.

<p align="center">
  <img src="android/docs/v2/02-home.png" alt="Home with search, offers and banner" width="30%" />
  <img src="android/docs/v2/03-categories.png" alt="Illustrated category grid" width="30%" />
  <img src="android/docs/v2/07-profile.png" alt="Customer profile" width="30%" />
</p>

The images above belong to an earlier release and do not show the current Home update. This update has no new device/emulator render verification.

## The experience

| Area | What is implemented |
| --- | --- |
| Home | Three-column product shelves without repeated product families, themed collections, original banners, real-history Buy again/refill, header Eco Wallet and planner tools |
| Categories | Eleven illustrated main categories, subcategories, collection banners, price filtering, sorting and brands |
| Shopping | Product detail, stock-aware quantities, favourites, complete price/discount cards, shopping-list OCR review and Add All to Cart |
| Accounts | Supabase registration, email-code confirmation, email/password sign-in, Google OAuth, secure persistent session, password recovery, profile and email changes |
| Address book | Home, Office and Other; complete manual addresses; edit/delete/default; no map |
| Checkout | Cash on delivery, saved address selection, server totals, atomic stock deduction and retry-safe orders |
| Orders | Customer history in Profile, cancellation/reorder and owner fulfillment statuses; active order updates surface through the Home notification bell |
| Owner workspace | Separate admin navigation; products/categories/photos; stock adjustments; suppliers/purchases/payments; orders/receipts/refunds; expenses; customer, stock and audit history; dated reports/CSV; banners and store settings. Requires manual admin migration. |
| Planner | Pantry expiry prompts, local budget suggestions and authenticated Gemini assistance through a Supabase Edge Function |
| Updates | New stable GitHub Releases offer an APK download; Android installation is user-confirmed |
| Status | Login-page cloud check plus signed-in System Status for Supabase/Auth/Database/Google/Gemini |
| Eco Wallet | Server-owned container deposits, verified-return credits and recorded payouts; requires the new migration |
| Performance | Background networking, bounded image caches and incremental compact product grids |

The original base seed includes **54 illustrative products, 11 main categories and 36 subcategories**; later family-catalog/photo upgrades are separate migrations retained in this archive. Replace sample prices, stock and images with your inventory before accepting actual orders. This project is not affiliated with Shwapno or Unilever.

## SQL filenames in the Catalog & Eco update

Some setup guides and in-app messages use the short filenames from the download. Each script is stored once in the repository. Use the matching file below if a guide names a short file. Do not apply both copies.

| Name in the download | Repository path |
|---|---|
| `SmartStore-Photos.sql` | [`backend/database/008-product-photo-batch1.sql`](backend/database/008-product-photo-batch1.sql) |
| `Photos.sql` | [`backend/database/009-product-photo-reference.sql`](backend/database/009-product-photo-reference.sql) |
| `Admin.sql` | [`backend/database/010-admin-operations.sql`](backend/database/010-admin-operations.sql) |
| `Admin-Repair.sql` | [`backend/database/011-admin-compatibility.sql`](backend/database/011-admin-compatibility.sql) |
| `Eco-Wallet.sql` | [`backend/database/012-eco-wallet.sql`](backend/database/012-eco-wallet.sql) |
| `Catalog-Readiness.sql` | [`backend/database/013-catalog-readiness.sql`](backend/database/013-catalog-readiness.sql) |

## Architecture and team work

The Android app uses Java 17 with namespace/application ID `bd.edu.smartstore`. Its maintained Java source and existing tests remain in five physical source folders: `member1backend`, `member2account`, `member3catalog`, `member4shopping` and `member5core`. The new admin files stay in the existing backend package. **These physical folders are not a one-to-one map of logical team ownership.** The five-member workload is recorded separately, with links to each file's actual path.

Do not move `.java` files between physical package folders or change their package declarations. Package-private methods and tests depend on the current structure. Supabase SQL and Edge Functions remain in `backend/`.

- [Project structure](docs/PROJECT-STRUCTURE.md): repository folders, package rules and clean-build guidance.
- [Code map](docs/CODE-MAP.md): feature ownership and each file's actual path.
- [OOP class map — বাংলা](docs/OOP-CLASS-MAP-BN.md): finalized member allocation and OOP concepts.
- [Member workload, class list and GitHub workflow](MEMBER_TASKS.md).
- [Requirements and acceptance checklist](docs/REQUIREMENTS-V2.md).
- [Backend](backend/README.md): permissions, API contract, quotas and deployment.
- [Database files](backend/database/README.md): SQL schema, seed data and deployment order.
- [Verification](android/VERIFICATION.md): actual checks and remaining live verification.

## Security and operating boundaries

Only accounts approved in the private backend staff allowlist (or legacy owner table) receive privileged access. The database checks authorisation on every mutation. Supabase Auth verifies passwords; Android Keystore encrypts persisted session tokens. The APK contains public client configuration, never service-role or Gemini keys.

Checkout uses server prices and transactions. AI assistant receives the question plus public catalog fields, excluding private profile/address/order data. The optional Scan List cloud fallback sends only the selected shopping-list image to the authenticated Gemini OCR Edge Function; clear English lists are attempted on-device first. Provider free quotas and data-use terms apply, and answers require review.

No payment gateway, courier API or guaranteed background push is integrated. Catalog snapshots suit a small store; the existing customer order snapshot is limited to the latest 200 orders. The new admin lists use server pagination. Custom SMTP is required for general customer email delivery. Live Supabase, SMTP, Gemini and physical-phone checks remain necessary after setup.

## Earlier versions

The earlier offline Android and Java Swing versions were separate projects. Existing v1 accounts require registration with Supabase to use online services.
