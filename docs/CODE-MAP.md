# Smart Store — Code Map

Open `android/` in Android Studio. The Android application uses Java 17, namespace/application ID `bd.edu.smartstore`, and five existing physical Java package folders.

**Logical team ownership is not the same as physical package location.** The source paths below are the actual paths in this project. Do not move `.java` files between `member1backend` through `member5core`; package-private access and tests depend on the current structure. The finalized logical ownership and Git workflow are in [`MEMBER_TASKS.md`](../MEMBER_TASKS.md).

## Feature map

| Area | Actual source file(s) | Logical owner | What the code owns |
|---|---|---|---|
| App host, lifecycle & navigation | [`StoreActivity.java`](../android/app/src/main/java/member5core/StoreActivity.java), [`ScreenHost.java`](../android/app/src/main/java/member5core/ScreenHost.java) | Member 5 | App lifecycle, bottom navigation, screen host contract, screen switching and shared app coordination |
| Shared UI, theme & language | [`Ui.java`](../android/app/src/main/java/member5core/Ui.java), [`ThemeManager.java`](../android/app/src/main/java/member5core/ThemeManager.java), [`Lang.java`](../android/app/src/main/java/member5core/Lang.java) | Member 5 | UI component factory/helpers, theme strategy and English/Bangla language support |
| Custom graphics & images | [`ArtView.java`](../android/app/src/main/java/member5core/ArtView.java), [`CategoryArt.java`](../android/app/src/main/java/member5core/CategoryArt.java), [`StoreImage.java`](../android/app/src/main/java/member5core/StoreImage.java) | Member 5 | Custom Canvas drawings, category artwork and bounded/background image loading |
| Authentication & onboarding | [`LoginScreen.java`](../android/app/src/main/java/member2account/LoginScreen.java), [`LoginHero.java`](../android/app/src/main/java/member2account/LoginHero.java), [`LoginLogoView.java`](../android/app/src/main/java/member2account/LoginLogoView.java), [`OnboardingScreen.java`](../android/app/src/main/java/member2account/OnboardingScreen.java) | Member 2 | Login, onboarding, registration and login visuals |
| Account, profile & admin dashboard | [`AccountScreens.java`](../android/app/src/main/java/member2account/AccountScreens.java), [`AdminScreens.java`](../android/app/src/main/java/member2account/AdminScreens.java) | Member 1 | Account management, role-based admin workspace and store administration screens |
| Eco-wallet & offline preview | [`EcoWalletScreen.java`](../android/app/src/main/java/member2account/EcoWalletScreen.java), [`DemoStore.java`](../android/app/src/main/java/member1backend/DemoStore.java) | Member 2 | Eco-wallet state behaviour and local preview data |
| Storefront & catalog | [`HomeScreen.java`](../android/app/src/main/java/member3catalog/HomeScreen.java), [`HomeBannerCarousel.java`](../android/app/src/main/java/member3catalog/HomeBannerCarousel.java), [`CategoriesScreen.java`](../android/app/src/main/java/member3catalog/CategoriesScreen.java), [`CatalogScreen.java`](../android/app/src/main/java/member3catalog/CatalogScreen.java), [`ProductCards.java`](../android/app/src/main/java/member3catalog/ProductCards.java) | Member 3 | Home dashboard, banners, categories, product search/filter/sort and product cards |
| Dynamic alerts & updates | [`NotificationsScreen.java`](../android/app/src/main/java/member2account/NotificationsScreen.java), [`UpdateChecker.java`](../android/app/src/main/java/member1backend/UpdateChecker.java) | Member 3 | Store alerts/notifications UI and GitHub release update checks |
| Backend client & account security | [`StoreRepository.java`](../android/app/src/main/java/member1backend/StoreRepository.java), [`Http.java`](../android/app/src/main/java/member1backend/Http.java), [`Json.java`](../android/app/src/main/java/member1backend/Json.java), [`SecureSession.java`](../android/app/src/main/java/member1backend/SecureSession.java), [`SuperShopCatalog.java`](../android/app/src/main/java/member1backend/SuperShopCatalog.java) | Member 1 | Supabase Auth/RPC, HTTPS transport, JSON boundary, secure session storage and built-in catalog |
| Planner & family budget | [`PlannerScreen.java`](../android/app/src/main/java/member4shopping/PlannerScreen.java), [`FamilyPlan.java`](../android/app/src/main/java/member4shopping/FamilyPlan.java), [`RecipeToBasket.java`](../android/app/src/main/java/member4shopping/RecipeToBasket.java) | Member 4 | Planner AI UI, family budget/needs and recipe-to-basket composition |
| Shopping list, cart & orders | [`ShoppingListScreen.java`](../android/app/src/main/java/member4shopping/ShoppingListScreen.java), [`CartScreen.java`](../android/app/src/main/java/member4shopping/CartScreen.java), [`OrderScreens.java`](../android/app/src/main/java/member4shopping/OrderScreens.java) | Member 4 | OCR list review/matching, cart operations, checkout and order history/fulfilment |

## Test files and logical owners

| Test file | Actual path | Logical owner |
|---|---|---|
| `AuthRepositoryTest.java` | [`android/app/src/test/java/member1backend/AuthRepositoryTest.java`](../android/app/src/test/java/member1backend/AuthRepositoryTest.java) | Member 1 |
| `LoginFlowTest.java` | [`android/app/src/test/java/member2account/LoginFlowTest.java`](../android/app/src/test/java/member2account/LoginFlowTest.java) | Member 2 |
| `ShoppingListMatcherTest.java` | [`android/app/src/test/java/member4shopping/ShoppingListMatcherTest.java`](../android/app/src/test/java/member4shopping/ShoppingListMatcherTest.java) | Member 4 |
| `StoreV2Test.java` | [`android/app/src/test/java/member5core/StoreV2Test.java`](../android/app/src/test/java/member5core/StoreV2Test.java) | Member 4 |

## Backend and build locations

| Area | Actual location | Purpose |
|---|---|---|
| Database schema/migrations | [`backend/database/`](../backend/database/) | SQL schema, permissions, seed data and deployment scripts |
| Supabase Edge Functions | [`backend/functions/`](../backend/functions/) | Server-side TypeScript functions, including AI and OCR endpoints |
| Backend tests | [`backend/tests/`](../backend/tests/) | JavaScript tests for backend functions |
| Catalog generator | [`scripts/generate-catalog.cjs`](../scripts/generate-catalog.cjs) | Generate the Android catalog asset and SQL seed from catalog data |
| Android configuration | [`android/app/build.gradle`](../android/app/build.gradle) | Java 17 compatibility, namespace, application ID and dependencies |
| Build scripts | [`scripts/build-android.ps1`](../scripts/build-android.ps1), [`Build-Android.cmd`](../Build-Android.cmd) | Android build and packaging |

## Data flow

Screen → `StoreActivity` worker/lifecycle coordination → `StoreRepository` → Supabase Auth/RPC → PostgreSQL.

Planner AI → authenticated Supabase Edge Function → public catalog context → Gemini → answer.

Scan List → on-device OCR → catalog matcher → user review → cart. When local OCR is insufficient, the authenticated `scan-shopping-list` Edge Function can provide a cloud OCR fallback.

## Physical package rule

The logical owner column above follows the finalized five-member workload. The path column always shows the file's real, unchanged physical location. In particular, `AccountScreens.java` and `AdminScreens.java` are logically Member 1 but remain under `member2account`; `DemoStore.java` is logically Member 2 but remains under `member1backend`; `NotificationsScreen.java` is logically Member 3 but remains under `member2account`; and `StoreV2Test.java` is logically Member 4 but remains under `member5core`.

Do not move files or change their `package` declarations to make the folder names look like the logical ownership list.
