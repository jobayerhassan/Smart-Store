# Smart Store UML and system flows

These diagrams describe the Android 2.3.3 (Home 5) source and its Supabase modules. The [editable PlantUML files](uml/) use the same class and state names. The class views focus on central dependencies and show selected members.

## Use cases

![Two actors and Smart Store customer and administrator use cases](uml/actor-use-cases.svg)

## Android class diagram

![Android class diagram showing StoreActivity, ScreenHost, StoreRepository, SecureSession, Transport and feature screens](uml/app-classes.svg)

`StoreActivity` extends Android `Activity` and implements `ScreenHost`. It owns the repository and delegates to the customer or administrator screens. `StoreRepository` holds the authenticated snapshot and uses `SecureSession` and the `Transport` interface for encrypted token storage and HTTP.

## Smart Planner class diagram

![Planner class diagram showing GroceryPlanner, its two subclasses, PlannerDraft and PlannerEngine](uml/planner-classes.svg)

`GroceryPlanner.generate()` calls `populate()` in a concrete planner. `RecipePlanner` scales per-serving requirements. `HouseholdPlanner` uses the household inputs and shopping dates. `PlannerEngine` accepts requirements, eligible products, pantry records and a date to calculate coverage, packages, shortages and costs. `PlannerDraft` holds requirements for further editing or storage.

## Customer and admin workflow

~~~mermaid
flowchart TD
    A["Open app"] --> B["Sign in with Supabase Auth"]
    B --> C["Load authenticated store snapshot"]
    C --> D{"Backend role"}
    D -->|Customer| E["Home and catalog"]
    D -->|Admin| F["Admin dashboard"]
    E --> G["Browse, plan or scan"]
    G --> H["Review cart and address"]
    H --> I["Place COD order"]
    F --> J["Manage inventory and suppliers"]
    F --> K["Fulfil orders"]
    F --> L["Review reports and Eco returns"]
~~~

Catalog and planner estimates become cart selections after customer review. The admin workspace uses separate admin RPCs that verify access on the server.

## Checkout sequence

![Checkout sequence showing prior receipt, stock and price checks, transaction and error path](uml/checkout.svg)

`order.place` accepts the address ID, idempotency key, and expected basket and total. PostgreSQL checks the account and locks catalog rows before changing stock. When installed, the catalog-readiness trigger also checks merchant verification flags before insertion.

## Eco Wallet states

![Eco container state diagram showing ISSUED, RETURN_REQUESTED and CREDITED](uml/eco-states.svg)

`store_eco_mutate` handles issue, return request and verified credit. `eco_ledger` retains return credits and recorded payouts. Balance is computed from those entries.

## Selected database relationships

~~~mermaid
erDiagram
    AUTH_USERS ||--o| ACCOUNTS : owns
    AUTH_USERS ||--o{ ORDERS : places
    AUTH_USERS ||--o{ SAVED_PLANS : owns
    ACCOUNTS ||--o{ CART_RECEIPTS : holds
    ORDERS ||--o{ ECO_CONTAINERS : records
    ECO_CONTAINERS o|--o| ECO_RETURN_CREDIT : credits
    ADMIN_SUPPLIERS ||--o{ ADMIN_PURCHASES : supplies
    ADMIN_PURCHASES ||--o{ ADMIN_PURCHASE_PAYMENTS : receives
    CATALOG ||--o| ADMIN_PRODUCT_META : describes
    CATALOG ||--o{ ADMIN_STOCK_MOVEMENTS : records
~~~

`AUTH_USERS` is `auth.users`. `SAVED_PLANS` is `public.smart_store_saved_plans`. `ECO_RETURN_CREDIT` represents the return-credit subset of `store_private.eco_ledger`. `accounts.data` stores cart, addresses, wishlist and pantry as JSON. The order address and order lines are historical JSON snapshots, with the catalog product ID in each line.

## Source references

- [Code map](CODE-MAP.md) and [OOP notes in Bangla](OOP-CLASS-MAP-BN.md)
- [Core checkout and Auth SQL](../backend/database/001-schema.sql)
- [Saved plans SQL](../backend/database/005-planner-saved-lists.sql), [admin SQL](../backend/database/010-admin-operations.sql) and [eco ledger SQL](../backend/database/012-eco-wallet.sql)
