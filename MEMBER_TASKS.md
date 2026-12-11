# সদস্যভিত্তিক কাজ, Java Class ও GitHub Workflow

এই নথিতে Smart Store Android OOP project-এর **চূড়ান্ত logical ownership** নির্ধারণ করা হয়েছে। Project Java 17 ব্যবহার করে; Android `namespace` ও `applicationId` হলো `bd.edu.smartstore`।

**গুরুত্বপূর্ণ: logical member ownership এবং physical Java package folder এক জিনিস নয়।** Package-private method, test dependency ও বর্তমান build structure অক্ষত রাখতে কোনো `.java` file এক physical folder থেকে অন্য folder-এ সরানো যাবে না। নিচের প্রতিটি link বর্তমান archive-এর প্রকৃত file location দেখায়; file-এর owner হলো এই নথিতে উল্লেখ করা Member।

মোট **৩৪টি main Java file + ৪টি Java test file = ৩৮টি project Java file**। Generated `BuildConfig.java` build output; এটি দলের ৩৮টি maintained source/test file-এর অংশ নয়।

## চূড়ান্ত পাঁচ সদস্যের দায়িত্ব

| সদস্য | দায়িত্ব | ফাইল সংখ্যা | প্রস্তাবিত Git branch |
|---|---|---:|---|
| Member 1 — Project Head | Core Backend Engine, Role-Based Store Admin Dashboard & Account Management | ৮ | `feature/member-01-project-head` |
| Member 2 | Authentication, Onboarding, Offline Preview & Eco-Wallet | ৭ | `feature/member-02-auth-onboarding` |
| Member 3 | Storefront UI, Dynamic Expiry Pricing, Filtering & Alerts | ৭ | `feature/member-03-storefront-alerts` |
| Member 4 | Smart Planner AI, Family Budget, Cart Concurrency & Orders | ৮ | `feature/member-04-planner-orders` |
| Member 5 | Core App Host, Interface Abstraction, Theme & Custom Graphics Engine | ৮ | `feature/member-05-core-ui` |
| **Total** | **৩৪ main + ৪ test** | **৩৮** | |

## Member 1 — Project Head (৮টি ফাইল)

**দায়িত্ব:** Core Backend Engine, Role-Based Store Admin Dashboard & Account Management.

| Java file | বর্তমান physical location |
|---|---|
| `AccountScreens.java` | [member2account/AccountScreens.java](android/app/src/main/java/member2account/AccountScreens.java) |
| `AdminScreens.java` | [member2account/AdminScreens.java](android/app/src/main/java/member2account/AdminScreens.java) |
| `StoreRepository.java` | [member1backend/StoreRepository.java](android/app/src/main/java/member1backend/StoreRepository.java) |
| `SuperShopCatalog.java` | [member1backend/SuperShopCatalog.java](android/app/src/main/java/member1backend/SuperShopCatalog.java) |
| `SecureSession.java` | [member1backend/SecureSession.java](android/app/src/main/java/member1backend/SecureSession.java) |
| `Http.java` | [member1backend/Http.java](android/app/src/main/java/member1backend/Http.java) |
| `Json.java` | [member1backend/Json.java](android/app/src/main/java/member1backend/Json.java) |
| `AuthRepositoryTest.java` | [test/member1backend/AuthRepositoryTest.java](android/app/src/test/java/member1backend/AuthRepositoryTest.java) |

**OOP concepts:** Repository Pattern, Role-Based Access Control (RBAC), Encapsulation, Interface Abstraction (`Transport`, `KeyProvider`), Exception Inheritance (`Http.Failure`).

## Member 2 — Authentication, Onboarding, Offline Preview & Eco-Wallet (৭টি ফাইল)

| Java file | বর্তমান physical location |
|---|---|
| `LoginScreen.java` | [member2account/LoginScreen.java](android/app/src/main/java/member2account/LoginScreen.java) |
| `LoginHero.java` | [member2account/LoginHero.java](android/app/src/main/java/member2account/LoginHero.java) |
| `LoginLogoView.java` | [member2account/LoginLogoView.java](android/app/src/main/java/member2account/LoginLogoView.java) |
| `OnboardingScreen.java` | [member2account/OnboardingScreen.java](android/app/src/main/java/member2account/OnboardingScreen.java) |
| `EcoWalletScreen.java` | [member2account/EcoWalletScreen.java](android/app/src/main/java/member2account/EcoWalletScreen.java) |
| `DemoStore.java` | [member1backend/DemoStore.java](android/app/src/main/java/member1backend/DemoStore.java) |
| `LoginFlowTest.java` | [test/member2account/LoginFlowTest.java](android/app/src/test/java/member2account/LoginFlowTest.java) |

**OOP concepts:** State Design Pattern (`ContainerState`: `IssuedState`, `ReturnedState`, `RefundedState`), Custom View Inheritance, Inner Classes (`OrbitalClusterView`).

## Member 3 — Storefront UI, Dynamic Expiry Pricing, Filtering & Alerts (৭টি ফাইল)

| Java file | বর্তমান physical location |
|---|---|
| `HomeScreen.java` | [member3catalog/HomeScreen.java](android/app/src/main/java/member3catalog/HomeScreen.java) |
| `HomeBannerCarousel.java` | [member3catalog/HomeBannerCarousel.java](android/app/src/main/java/member3catalog/HomeBannerCarousel.java) |
| `CategoriesScreen.java` | [member3catalog/CategoriesScreen.java](android/app/src/main/java/member3catalog/CategoriesScreen.java) |
| `CatalogScreen.java` | [member3catalog/CatalogScreen.java](android/app/src/main/java/member3catalog/CatalogScreen.java) |
| `ProductCards.java` | [member3catalog/ProductCards.java](android/app/src/main/java/member3catalog/ProductCards.java) |
| `NotificationsScreen.java` | [member2account/NotificationsScreen.java](android/app/src/main/java/member2account/NotificationsScreen.java) |
| `UpdateChecker.java` | [member1backend/UpdateChecker.java](android/app/src/main/java/member1backend/UpdateChecker.java) |

**OOP concepts:** Polymorphism, Comparator/Strategy Sorting, Observer-style Alerts, Async Threading.

## Member 4 — Smart Planner AI, Family Budget, Cart Concurrency & Orders (৮টি ফাইল)

| Java file | বর্তমান physical location |
|---|---|
| `PlannerScreen.java` | [member4shopping/PlannerScreen.java](android/app/src/main/java/member4shopping/PlannerScreen.java) |
| `RecipeToBasket.java` | [member4shopping/RecipeToBasket.java](android/app/src/main/java/member4shopping/RecipeToBasket.java) |
| `FamilyPlan.java` | [member4shopping/FamilyPlan.java](android/app/src/main/java/member4shopping/FamilyPlan.java) |
| `ShoppingListScreen.java` | [member4shopping/ShoppingListScreen.java](android/app/src/main/java/member4shopping/ShoppingListScreen.java) |
| `CartScreen.java` | [member4shopping/CartScreen.java](android/app/src/main/java/member4shopping/CartScreen.java) |
| `OrderScreens.java` | [member4shopping/OrderScreens.java](android/app/src/main/java/member4shopping/OrderScreens.java) |
| `ShoppingListMatcherTest.java` | [test/member4shopping/ShoppingListMatcherTest.java](android/app/src/test/java/member4shopping/ShoppingListMatcherTest.java) |
| `StoreV2Test.java` | [test/member5core/StoreV2Test.java](android/app/src/test/java/member5core/StoreV2Test.java) |

**OOP concepts:** Object Composition (`Order`, `PlanItem`, `Need`, `RecipeDef`), Strategy Pattern (`SubstitutionPolicy`), Concurrency/Threading.

## Member 5 — Core App Host, Interface Abstraction, Theme & Custom Graphics Engine (৮টি ফাইল)

| Java file | বর্তমান physical location |
|---|---|
| `StoreActivity.java` | [member5core/StoreActivity.java](android/app/src/main/java/member5core/StoreActivity.java) |
| `ScreenHost.java` | [member5core/ScreenHost.java](android/app/src/main/java/member5core/ScreenHost.java) |
| `ThemeManager.java` | [member5core/ThemeManager.java](android/app/src/main/java/member5core/ThemeManager.java) |
| `Lang.java` | [member5core/Lang.java](android/app/src/main/java/member5core/Lang.java) |
| `Ui.java` | [member5core/Ui.java](android/app/src/main/java/member5core/Ui.java) |
| `ArtView.java` | [member5core/ArtView.java](android/app/src/main/java/member5core/ArtView.java) |
| `CategoryArt.java` | [member5core/CategoryArt.java](android/app/src/main/java/member5core/CategoryArt.java) |
| `StoreImage.java` | [member5core/StoreImage.java](android/app/src/main/java/member5core/StoreImage.java) |

**OOP concepts:** Pure Interface Abstraction (`ScreenHost`), UI Component Factory (`Ui`), Singleton/Strategy (`ThemeManager`), Custom Canvas View Inheritance (`ArtView`, `CategoryArt`).

## Physical package structure — অপরিবর্তনীয়

বর্তমান source file-গুলো এই পাঁচটি physical folder-এ থাকবে:

- `android/app/src/main/java/member1backend/`
- `android/app/src/main/java/member2account/`
- `android/app/src/main/java/member3catalog/`
- `android/app/src/main/java/member4shopping/`
- `android/app/src/main/java/member5core/`

কিছু file-এর logical owner তার physical folder-এর নামের member number থেকে আলাদা। উদাহরণ: `AccountScreens.java` ও `AdminScreens.java` Member 1-এর দায়িত্ব, কিন্তু বর্তমান physical folder `member2account`; `DemoStore.java` Member 2-এর দায়িত্ব, কিন্তু physical folder `member1backend`। এটি ইচ্ছাকৃত compatibility arrangement। **কোনো Java file সরাবেন না বা package declaration পরিবর্তন করবেন না।**

Supabase SQL ও Edge Functions Java package-এর অংশ নয়। এগুলো `backend/database/` এবং `backend/functions/`-এ থাকবে।

## GitHub workflow

একটি shared repository ব্যবহার করুন। প্রত্যেক সদস্য নিজের logical ownership অনুযায়ী branch তৈরি করবেন; branch name physical package folder-এর নামের সঙ্গে এক হতে হবে না।

```sh
git switch main
git pull --ff-only origin main
git switch -c feature/member-01-project-head
git status --short
git add <your-changed-files>
git diff --cached
git commit -m "Describe the change"
git push -u origin HEAD
```

Pull request-এ সংশ্লিষ্ট Java file, test result এবং documentation update উল্লেখ করুন। অন্য সদস্যের physical package-এ থাকা নিজের logical-owner file edit করার সময়ও বর্তমান path-ই ব্যবহার করুন।
