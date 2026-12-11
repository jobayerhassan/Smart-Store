# Smart Store

Smart Store is a native Android grocery shopping and store-management project for an Object-Oriented Programming lab. Customers browse live products, plan purchases, and place cash-on-delivery orders. Store staff manage the catalog, stock, fulfillment, and store records through an authenticated admin workspace.

**Current source** 2.3.3 (27) · Java 17 · Android SDK 35 · Supabase PostgreSQL and Auth · Gemini Edge Functions

## Features

| Area | What you can do |
| --- | --- |
| Home and catalog | Browse themed shelves, deals and collections. Home suppresses repeated product families while See all retains pack choices. |
| Smart Planner | Review scaled Recipe to Basket or Family Essentials plans, deduct usable pantry quantities, flag shortages, and save lists. |
| Scan List | Review OCR matches, unresolved items, and quantities before adding selected products to the cart. |
| Checkout and orders | Select an address, review the final price and place a cash-on-delivery order. The server validates stock and prevents a retry from placing the same order twice. |
| Eco Wallet | Request a container return, see verified credits, and view recorded payouts. Staff verify returns through the admin workspace. |
| Admin workspace | Manage products, inventory, suppliers, purchases, expenses, fulfillment, reports, and audit history. |

## Open and run

1. Open `android/` in Android Studio with JDK 17 and Android SDK 35. The minimum device version is Android 8.0 (API 26).
2. Copy `android/store-config.example.properties` to `android/store-config.properties` and enter your Supabase URL and **publishable** key. Keep the local file out of Git.
3. Set up the database, Auth, and optional Gemini features using the [database installation guide](backend/database/README.md) and [বাংলা live setup](docs/LIVE-SETUP-BN.md). Check the deployment history before applying optional upgrades to an existing project.
4. Use Android Studio **Run** with a device or emulator. To run the Android JVM suite, use `./gradlew testDebugUnitTest` from `android/` or `gradlew.bat testDebugUnitTest` on Windows.

Payment is cash on delivery. The wallet records payouts already made through an external method. Store records and product data come from your own Supabase project. The repository includes the existing sample catalog for preview. The expanded catalog and photo seed data remain in the project archive and Supabase. Demo rows require merchant review before sale.

## Architecture and project documentation

| Document | Contents |
| --- | --- |
| [UML and system flows](docs/UML.md) | Java class relationships, customer/admin flow, checkout sequence, Eco Wallet states, and database relationships |
| [Member tasks](MEMBER_TASKS.md) | Named ownership for each Java package, main tasks, acceptance checks and reviewers |
| [Contribution workflow](CONTRIBUTING.md) | Branches, coordinated SQL changes, tests and pull requests |
| [Code map](docs/CODE-MAP.md) | Entry points, paths and backend boundaries |
| [Backend](backend/README.md) | Auth, RPC conventions, Edge Functions, and local tests |
| [Home 5 guide](Home5-Guide-BN.md) | Version 2.3.3 behavior and device verification checklist |
| [Verification](docs/REPOSITORY-VERIFICATION.md) | Checks run for this repository update and remaining checks |

`android/app/src/main/java/` and `android/app/src/test/java/` are the Android build's source sets. `backend/database/` owns the SQL source. The top-level `src/` preserves earlier team submissions. Existing screenshots in `android/docs/v2/` show earlier versions.

## Team

| Member | Name | Area |
| --- | --- | --- |
| 1 | Jobayer Hossen | Project lead, backend and admin operations |
| 2 | Isthiak Inan | Sign-in experience, account onboarding, and Eco Wallet |
| 3 | Nafisa | Home, catalog, search, and storefront alerts |
| 4 | Tafhim Hossain | Planner, Scan List, cart, checkout, and orders |
| 5 | Nowshad Islam | App host, navigation, shared UI, theme, and graphics |

Licensed under the [GNU General Public License included in this repository](LICENSE.txt).
