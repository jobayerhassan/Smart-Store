# Smart Store team ownership

এই দায়িত্বগুলো active Android source এবং পূর্বের Git contribution অনুযায়ী সাজানো। সদস্যের নাম ও ক্রম দল যে তালিকা দিয়েছে তা অনুসরণ করে। Shared SQL, RPC এবং app-shell change দুই সংশ্লিষ্ট owner মিলে review করবেন।

| Member | Name | Responsibility | Active package |
| --- | --- | --- | --- |
| 1 | Jobayer Hossen | Project lead, backend, accounts and admin | [`member1backend`](android/app/src/main/java/member1backend) |
| 2 | Isthiak Inan | Sign-in, onboarding, and Eco Wallet | [`member2account`](android/app/src/main/java/member2account) |
| 3 | Nafisa | Storefront and product discovery | [`member3catalog`](android/app/src/main/java/member3catalog) |
| 4 | Tafhim Hossain | Planning, OCR, cart and customer orders | [`member4shopping`](android/app/src/main/java/member4shopping) |
| 5 | Nowshad Islam | App host, navigation and shared UI | [`member5core`](android/app/src/main/java/member5core) |

The packages contain 52 main Java source files. Test ownership follows the behavior covered.

[Branch, review and merge workflow](CONTRIBUTING.md)

## Module responsibilities

### Member 1 · Jobayer Hossen

**Deliverable** Own Supabase Auth integration, session/transport, customer-profile API and the administrator workspace. Coordinate database migrations and the release.

**Acceptance** Customer cannot call admin RPCs. Admin can edit a product, record purchases, and check stock or audit records. Verify duplicate receipt and stock consistency.

**Review with** Tafhim for order RPCs, Isthiak for Auth and wallet

**Current classes** [`AccountScreens`](android/app/src/main/java/member1backend/AccountScreens.java), [`AdminCharts`](android/app/src/main/java/member1backend/AdminCharts.java), [`AdminDesign`](android/app/src/main/java/member1backend/AdminDesign.java), [`AdminInventoryScreens`](android/app/src/main/java/member1backend/AdminInventoryScreens.java), [`AdminManageScreen`](android/app/src/main/java/member1backend/AdminManageScreen.java), [`AdminOperationsScreens`](android/app/src/main/java/member1backend/AdminOperationsScreens.java), [`AdminOrderScreens`](android/app/src/main/java/member1backend/AdminOrderScreens.java), [`AdminReceipt`](android/app/src/main/java/member1backend/AdminReceipt.java), [`AdminScreens`](android/app/src/main/java/member1backend/AdminScreens.java), [`AdminUi`](android/app/src/main/java/member1backend/AdminUi.java), [`Http`](android/app/src/main/java/member1backend/Http.java), [`Json`](android/app/src/main/java/member1backend/Json.java), [`SecureSession`](android/app/src/main/java/member1backend/SecureSession.java), [`StoreRepository`](android/app/src/main/java/member1backend/StoreRepository.java), [`SuperShopCatalog`](android/app/src/main/java/member1backend/SuperShopCatalog.java)

### Member 2 · Isthiak Inan

**Deliverable** Own login UI, confirmation/recovery entry points, onboarding, internal preview and the Eco Wallet customer/admin companion views. Pair with the backend owner on wallet authorization.

**Acceptance** Verify successful and failed sign-in, session restore, own-account wallet visibility and the issue → return request → verified credit flow.

**Review with** Jobayer for Auth and the Eco ledger, Nowshad for navigation

**Current classes** [`DemoStore`](android/app/src/main/java/member2account/DemoStore.java), [`EcoWalletRepository`](android/app/src/main/java/member2account/EcoWalletRepository.java), [`EcoWalletScreen`](android/app/src/main/java/member2account/EcoWalletScreen.java), [`LoginHero`](android/app/src/main/java/member2account/LoginHero.java), [`LoginLogoView`](android/app/src/main/java/member2account/LoginLogoView.java), [`LoginScreen`](android/app/src/main/java/member2account/LoginScreen.java), [`OnboardingScreen`](android/app/src/main/java/member2account/OnboardingScreen.java)

### Member 3 · Nafisa

**Deliverable** Own Home shelves, category collections, cards, favorites presentation, product search, notifications, and GitHub update checks.

**Acceptance** Verify unique product families on Home, real pack choices in See all, collection scope after clearing filters, accurate prices, and a small-screen layout.

**Review with** Nowshad for rendering, Tafhim for Add to cart

**Current classes** [`CatalogScreen`](android/app/src/main/java/member3catalog/CatalogScreen.java), [`CategoriesScreen`](android/app/src/main/java/member3catalog/CategoriesScreen.java), [`CompactProductGrid`](android/app/src/main/java/member3catalog/CompactProductGrid.java), [`HomeBannerCarousel`](android/app/src/main/java/member3catalog/HomeBannerCarousel.java), [`HomeContent`](android/app/src/main/java/member3catalog/HomeContent.java), [`HomeMerchandising`](android/app/src/main/java/member3catalog/HomeMerchandising.java), [`HomeScreen`](android/app/src/main/java/member3catalog/HomeScreen.java), [`NotificationsScreen`](android/app/src/main/java/member3catalog/NotificationsScreen.java), [`ProductCards`](android/app/src/main/java/member3catalog/ProductCards.java), [`ProductSearch`](android/app/src/main/java/member3catalog/ProductSearch.java), [`UpdateChecker`](android/app/src/main/java/member3catalog/UpdateChecker.java)

### Member 4 · Tafhim Hossain

**Deliverable** Own Recipe to Basket, Family Essentials, Pantry, Budget Rescue, saved lists, Scan List, cart mutations and checkout/order UI. Pair with Jobayer on cart and checkout SQL.

**Acceptance** Review pantry deductions and shortages, OCR mismatches, stock/price conflicts, checkout retry and customer order visibility.

**Review with** Jobayer for database transactions, Nafisa for product selection

**Current classes** [`CartScreen`](android/app/src/main/java/member4shopping/CartScreen.java), [`FamilyPlan`](android/app/src/main/java/member4shopping/FamilyPlan.java), [`GroceryPlanner`](android/app/src/main/java/member4shopping/GroceryPlanner.java), [`HouseholdPlanner`](android/app/src/main/java/member4shopping/HouseholdPlanner.java), [`OrderScreens`](android/app/src/main/java/member4shopping/OrderScreens.java), [`PlannerDraft`](android/app/src/main/java/member4shopping/PlannerDraft.java), [`PlannerEngine`](android/app/src/main/java/member4shopping/PlannerEngine.java), [`PlannerScreen`](android/app/src/main/java/member4shopping/PlannerScreen.java), [`RecipePlanner`](android/app/src/main/java/member4shopping/RecipePlanner.java), [`RecipeToBasket`](android/app/src/main/java/member4shopping/RecipeToBasket.java), [`ShoppingListScreen`](android/app/src/main/java/member4shopping/ShoppingListScreen.java)

### Member 5 · Nowshad Islam

**Deliverable** Own activity lifecycle, ScreenHost, page routing, theme/language, art and image rendering, worker-to-UI integration and end-to-end UI test fixtures.

**Acceptance** Verify customer and admin navigation, lifecycle recovery, small screens and consistent image fallbacks.

**Review with** Isthiak for auth and wallet screens, Nafisa for Home

**Current classes** [`ArtView`](android/app/src/main/java/member5core/ArtView.java), [`CategoryArt`](android/app/src/main/java/member5core/CategoryArt.java), [`Lang`](android/app/src/main/java/member5core/Lang.java), [`ScreenHost`](android/app/src/main/java/member5core/ScreenHost.java), [`StoreActivity`](android/app/src/main/java/member5core/StoreActivity.java), [`StoreImage`](android/app/src/main/java/member5core/StoreImage.java), [`ThemeManager`](android/app/src/main/java/member5core/ThemeManager.java), [`Ui`](android/app/src/main/java/member5core/Ui.java)

## Cross-module changes

| Shared area | Primary review |
| --- | --- |
| `backend/database/001-schema.sql` and admin migrations | Jobayer with the owner of the affected workflow |
| Planner migration and Gemini recipe handling | Tafhim and Jobayer |
| Eco Wallet migration | Isthiak and Jobayer |
| `StoreActivity.java` routing and screen integration | Nowshad and the owner of the affected screen |
| Catalog metadata, search aliases and photo approvals | Nafisa and Jobayer |

Check Git history for historical authorship. This guide assigns maintenance responsibilities and test coverage.
