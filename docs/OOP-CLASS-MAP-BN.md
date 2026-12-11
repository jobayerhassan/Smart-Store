# OOP Class Map — Smart Store

এই project-এর Android application Java 17 দিয়ে তৈরি। Android `namespace` ও `applicationId` হলো `bd.edu.smartstore`। Java source পাঁচটি বিদ্যমান physical package folder-এ রাখা আছে। পাঁচ সদস্যের **logical ownership** নিচে নির্ধারিত; logical owner এবং physical package folder-এর নাম সব ক্ষেত্রে এক নয়।

**কোনো `.java` file `member1backend` থেকে `member5core` বা অন্য physical folder-এ সরানো যাবে না।** Package-private method, package access এবং test dependency বর্তমান structure-এর ওপর নির্ভর করে। নিচের link-গুলো actual source location দেখায়।

## Finalized five-member Java workload

### Member 1 — Project Head (৮টি ফাইল)

**দায়িত্ব:** Core Backend Engine, Role-Based Store Admin Dashboard & Account Management.

| Java class/test | Actual physical source path |
|---|---|
| `AccountScreens` | [`member2account/AccountScreens.java`](../android/app/src/main/java/member2account/AccountScreens.java) |
| `AdminScreens` | [`member2account/AdminScreens.java`](../android/app/src/main/java/member2account/AdminScreens.java) |
| `StoreRepository` | [`member1backend/StoreRepository.java`](../android/app/src/main/java/member1backend/StoreRepository.java) |
| `SuperShopCatalog` | [`member1backend/SuperShopCatalog.java`](../android/app/src/main/java/member1backend/SuperShopCatalog.java) |
| `SecureSession` | [`member1backend/SecureSession.java`](../android/app/src/main/java/member1backend/SecureSession.java) |
| `Http` | [`member1backend/Http.java`](../android/app/src/main/java/member1backend/Http.java) |
| `Json` | [`member1backend/Json.java`](../android/app/src/main/java/member1backend/Json.java) |
| `AuthRepositoryTest` | [`test/member1backend/AuthRepositoryTest.java`](../android/app/src/test/java/member1backend/AuthRepositoryTest.java) |

**OOP concepts:** Repository Pattern, Role-Based Access Control (RBAC), Encapsulation, Interface Abstraction (`Transport`, `KeyProvider`), Exception Inheritance (`Http.Failure`).

### Member 2 — Authentication, Onboarding, Offline Preview & Eco-Wallet (৭টি ফাইল)

| Java class/test | Actual physical source path |
|---|---|
| `LoginScreen` | [`member2account/LoginScreen.java`](../android/app/src/main/java/member2account/LoginScreen.java) |
| `LoginHero` | [`member2account/LoginHero.java`](../android/app/src/main/java/member2account/LoginHero.java) |
| `LoginLogoView` | [`member2account/LoginLogoView.java`](../android/app/src/main/java/member2account/LoginLogoView.java) |
| `OnboardingScreen` | [`member2account/OnboardingScreen.java`](../android/app/src/main/java/member2account/OnboardingScreen.java) |
| `EcoWalletScreen` | [`member2account/EcoWalletScreen.java`](../android/app/src/main/java/member2account/EcoWalletScreen.java) |
| `DemoStore` | [`member1backend/DemoStore.java`](../android/app/src/main/java/member1backend/DemoStore.java) |
| `LoginFlowTest` | [`test/member2account/LoginFlowTest.java`](../android/app/src/test/java/member2account/LoginFlowTest.java) |

**OOP concepts:** State Design Pattern (`ContainerState`: `IssuedState`, `ReturnedState`, `RefundedState`), Custom View Inheritance, Inner Classes (`OrbitalClusterView`).

### Member 3 — Storefront UI, Dynamic Expiry Pricing, Filtering & Alerts (৭টি ফাইল)

| Java class | Actual physical source path |
|---|---|
| `HomeScreen` | [`member3catalog/HomeScreen.java`](../android/app/src/main/java/member3catalog/HomeScreen.java) |
| `HomeBannerCarousel` | [`member3catalog/HomeBannerCarousel.java`](../android/app/src/main/java/member3catalog/HomeBannerCarousel.java) |
| `CategoriesScreen` | [`member3catalog/CategoriesScreen.java`](../android/app/src/main/java/member3catalog/CategoriesScreen.java) |
| `CatalogScreen` | [`member3catalog/CatalogScreen.java`](../android/app/src/main/java/member3catalog/CatalogScreen.java) |
| `ProductCards` | [`member3catalog/ProductCards.java`](../android/app/src/main/java/member3catalog/ProductCards.java) |
| `NotificationsScreen` | [`member2account/NotificationsScreen.java`](../android/app/src/main/java/member2account/NotificationsScreen.java) |
| `UpdateChecker` | [`member1backend/UpdateChecker.java`](../android/app/src/main/java/member1backend/UpdateChecker.java) |

**OOP concepts:** Polymorphism, Comparator/Strategy Sorting, Observer-style Alerts, Async Threading.

### Member 4 — Smart Planner AI, Family Budget, Cart Concurrency & Orders (৮টি ফাইল)

| Java class/test | Actual physical source path |
|---|---|
| `PlannerScreen` | [`member4shopping/PlannerScreen.java`](../android/app/src/main/java/member4shopping/PlannerScreen.java) |
| `RecipeToBasket` | [`member4shopping/RecipeToBasket.java`](../android/app/src/main/java/member4shopping/RecipeToBasket.java) |
| `FamilyPlan` | [`member4shopping/FamilyPlan.java`](../android/app/src/main/java/member4shopping/FamilyPlan.java) |
| `ShoppingListScreen` | [`member4shopping/ShoppingListScreen.java`](../android/app/src/main/java/member4shopping/ShoppingListScreen.java) |
| `CartScreen` | [`member4shopping/CartScreen.java`](../android/app/src/main/java/member4shopping/CartScreen.java) |
| `OrderScreens` | [`member4shopping/OrderScreens.java`](../android/app/src/main/java/member4shopping/OrderScreens.java) |
| `ShoppingListMatcherTest` | [`test/member4shopping/ShoppingListMatcherTest.java`](../android/app/src/test/java/member4shopping/ShoppingListMatcherTest.java) |
| `StoreV2Test` | [`test/member5core/StoreV2Test.java`](../android/app/src/test/java/member5core/StoreV2Test.java) |

**OOP concepts:** Object Composition (`Order`, `PlanItem`, `Need`, `RecipeDef`), Strategy Pattern (`SubstitutionPolicy`), Concurrency/Threading.

### Member 5 — Core App Host, Interface Abstraction, Theme & Custom Graphics Engine (৮টি ফাইল)

| Java class | Actual physical source path |
|---|---|
| `StoreActivity` | [`member5core/StoreActivity.java`](../android/app/src/main/java/member5core/StoreActivity.java) |
| `ScreenHost` | [`member5core/ScreenHost.java`](../android/app/src/main/java/member5core/ScreenHost.java) |
| `ThemeManager` | [`member5core/ThemeManager.java`](../android/app/src/main/java/member5core/ThemeManager.java) |
| `Lang` | [`member5core/Lang.java`](../android/app/src/main/java/member5core/Lang.java) |
| `Ui` | [`member5core/Ui.java`](../android/app/src/main/java/member5core/Ui.java) |
| `ArtView` | [`member5core/ArtView.java`](../android/app/src/main/java/member5core/ArtView.java) |
| `CategoryArt` | [`member5core/CategoryArt.java`](../android/app/src/main/java/member5core/CategoryArt.java) |
| `StoreImage` | [`member5core/StoreImage.java`](../android/app/src/main/java/member5core/StoreImage.java) |

**OOP concepts:** Pure Interface Abstraction (`ScreenHost`), UI Component Factory (`Ui`), Singleton/Strategy (`ThemeManager`), Custom Canvas View Inheritance (`ArtView`, `CategoryArt`).

## OOP concepts in the project

### 1. Encapsulation
`StoreRepository` hides internal data-access and session-related implementation behind controlled methods. `SecureSession` encapsulates protected session-token handling. UI and feature classes use public methods instead of directly modifying another class's private state.

### 2. Abstraction
`ScreenHost` defines the operations that screens need without exposing the complete app-host implementation. `StoreRepository` abstracts HTTP transport and Supabase operations. Its `Transport` and `KeyProvider` interfaces allow implementations to be supplied without coupling callers to implementation details.

### 3. Inheritance
`StoreActivity` extends Android's `Activity`. Custom view classes such as `LoginHero`, `LoginLogoView`, `ArtView`, `CategoryArt` and `StoreImage` use Android view inheritance. `Http.Failure` extends `IOException`.

### 4. Polymorphism and State Design
`EcoWalletScreen` uses the `ContainerState` abstraction with `IssuedState`, `ReturnedState` and `RefundedState` implementations. The same state contract can provide different behaviour according to the container's current state. Sorting and alert behaviour also use strategy/comparator and observer-style patterns where implemented.

### 5. Composition
Planner, shopping and order features compose domain objects such as `Order`, `PlanItem`, `Need` and `RecipeDef`. `StoreActivity` coordinates the repository and screen classes rather than putting the entire application into one class.

### 6. Concurrency and asynchronous work
Background tasks keep network and data operations away from the Android UI thread. Cart and store operations use concurrency-aware coordination where required. Tests exercise important repository, list-matching and store behaviour.

## Logical ownership versus physical package folders

The five physical source folders remain:

- `android/app/src/main/java/member1backend/`
- `android/app/src/main/java/member2account/`
- `android/app/src/main/java/member3catalog/`
- `android/app/src/main/java/member4shopping/`
- `android/app/src/main/java/member5core/`

Some logical assignments intentionally cross those physical folders:

- Member 1 owns `AccountScreens.java` and `AdminScreens.java`, which remain in `member2account`.
- Member 2 owns `DemoStore.java`, which remains in `member1backend`.
- Member 3 owns `NotificationsScreen.java` in `member2account` and `UpdateChecker.java` in `member1backend`.
- Member 4 owns `StoreV2Test.java`, which remains in `member5core`.

These are logical workload assignments, not instructions to relocate code. Keep all package declarations, package-private access and test paths unchanged.

## Java application versus Supabase backend

| Location | Language | Purpose |
|---|---|---|
| `android/app/src/main/java/member1backend/` to `member5core/` | Java 17 | Android application classes |
| `android/app/src/test/java/` | Java | Android unit/instrumentation test sources |
| `backend/database/` | SQL | Database schema, migrations, policies and seed data |
| `backend/functions/` | TypeScript | Supabase Edge Functions |
| `backend/tests/` | JavaScript | Backend/Edge Function tests |

SQL and TypeScript are part of the overall backend, but they are not Java OOP classes. The Android Java backend client remains inside the Android application source tree.
