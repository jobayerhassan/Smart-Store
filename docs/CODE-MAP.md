# Smart Store code map

The Android build reads `android/app/src/main/java/`. Module responsibilities and fully linked file lists are in [Member tasks](../MEMBER_TASKS.md).

| Feature | Entry point | Data and logic |
| --- | --- | --- |
| App lifecycle and role routing | [StoreActivity](../android/app/src/main/java/member5core/StoreActivity.java) | Uses [ScreenHost](../android/app/src/main/java/member5core/ScreenHost.java) for shared screen callbacks and [StoreRepository](../android/app/src/main/java/member1backend/StoreRepository.java) for snapshot/mutations. |
| Sign-in and session | [LoginScreen](../android/app/src/main/java/member2account/LoginScreen.java) | [AccountScreens](../android/app/src/main/java/member1backend/AccountScreens.java), [SecureSession](../android/app/src/main/java/member1backend/SecureSession.java) and Supabase Auth. |
| Product discovery | [HomeScreen](../android/app/src/main/java/member3catalog/HomeScreen.java), [CatalogScreen](../android/app/src/main/java/member3catalog/CatalogScreen.java) | [HomeMerchandising](../android/app/src/main/java/member3catalog/HomeMerchandising.java) selects distinct families. [ProductSearch](../android/app/src/main/java/member3catalog/ProductSearch.java) interprets catalog search queries. |
| Planning | [PlannerScreen](../android/app/src/main/java/member4shopping/PlannerScreen.java) | [GroceryPlanner](../android/app/src/main/java/member4shopping/GroceryPlanner.java), [PlannerEngine](../android/app/src/main/java/member4shopping/PlannerEngine.java), [saved plans SQL](../backend/database/005-planner-saved-lists.sql) and the [assistant function](../backend/functions/smart-assistant/index.ts). |
| Scan List | [ShoppingListScreen](../android/app/src/main/java/member4shopping/ShoppingListScreen.java) | On-device ML Kit, optional [cloud OCR fallback](../backend/functions/scan-shopping-list/index.ts), product match review. |
| Cart and order history | [CartScreen](../android/app/src/main/java/member4shopping/CartScreen.java), [OrderScreens](../android/app/src/main/java/member4shopping/OrderScreens.java) | [Core RPC](../backend/database/001-schema.sql) handles the transaction. [Catalog guard](../backend/database/013-catalog-readiness.sql) blocks unverified products when installed. |
| Admin | [AdminScreens](../android/app/src/main/java/member1backend/AdminScreens.java) | Inventory, order, operations and report screens use [admin RPCs](../backend/database/010-admin-operations.sql). |
| Eco Wallet | [EcoWalletScreen](../android/app/src/main/java/member2account/EcoWalletScreen.java) | [EcoWalletRepository](../android/app/src/main/java/member2account/EcoWalletRepository.java) routes interactions through [wallet RPCs](../backend/database/012-eco-wallet.sql). |

See [UML](UML.md) for the relationships and message order used in these features.
