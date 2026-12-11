# Family catalog expansion - Smart Store

This is a data-only expansion of the existing `store_private.catalog` and `store_private.content` category records. No schema, RLS policy, auth data, orders or account balances are changed. It is based on the Planner Updated ZIP, so the previous planner implementation is retained. Source-only work; no APK build, remote push, or live database operation was performed.

## Data scope

- 1,078 new stock-bearing SKUs, covering 944 distinct product names (additional packs are separate SKUs).
- 14 top-level categories, 52 subcategories, including every original category and all existing customer department routes.
- With the original 54-row seed, the expected total is 1,132 products. The actual live count may differ, since existing equivalent items are skipped and additional existing products are preserved.
- Each new item includes a stable SKU, display name, separate pack size, category, subcategory, starter price, stock setting, description, and storage guidance. Common items have Bangla search names.
- Generic starter catalog: prices, pack sizes and stock are not verified supplier inventory or current market prices. Initial stock is demonstration data. Review real stock, prices, brands, labels, and images before commercial use. No real product photo URLs were supplied; existing category/artwork fallbacks are used.

## Install on the existing Supabase project

1. Back up the database or export the existing catalog and category content. Verify that `store_private.catalog` and `store_private.content` match `001-schema.sql`.
2. Review `backend/database/006-family-catalog-seed.sql` in Supabase SQL Editor. The default `INSERT INTO ss_family_config VALUES (TRUE);` is for university demo stock. Change TRUE to FALSE before first run for a real store; new rows will then start at zero stock. Prices are still sample prices and must be reviewed before enabling real sales.
3. Run only this new SQL file. Do NOT rerun the original full deployment or reset the database. The script uses a transaction, retains all existing IDs/prices/stock, appends missing category IDs, advances a lagging identity sequence if necessary, and skips equivalent name+pack pairs or existing SKUs.
4. Review the two final count queries, then refresh or sign out and back in to the app. Do not assume the actual live count until the query returns it. Admin can update the real price/stock/photo for each item. Rerunning the seed does not overwrite previously inserted rows, including their stock.
5. Build this updated Android source locally to expose all 14 departments, exact category filters, and the improved planner matching. If your existing APK already uses the snapshot RPC, the new products also become searchable after the SQL seed and refresh without a new APK, but the old category rail has only 11 departments.
6. If the previous Planner Upgrade has not yet been deployed, follow its separate instructions in `docs/PLANNER-UPGRADE.md` for Saved Lists and custom AI Recipe. No need to redeploy the Edge Function solely for this catalog seed.

## Code changes

- `CategoriesScreen.java`: retain the department rail and right panel; include all 14 departments, exact category/subcategory routes, honest counts, and avoid unrelated fallback items.
- `CatalogScreen.java`: read complete subcategory chips from the snapshot; filter by exact subcategory IDs rather than substring guesses.
- `StoreActivity.java`: keep live price authoritative and disable client-only pack pricing in live mode; pack sizes are independent catalog IDs. Remove fabricated crossed-out MRP and unsupported "Most Picked" label when no sales are recorded.
- `PlannerEngine.java`: avoid confusing coconut milk with animal milk, spring onion with onion, sweet potatoes/snacks with potato, nigella with cumin, prepared/offal products with standard recipe ingredients, etc.
- `SuperShopCatalog.java`: do not fabricate rating/expiry metadata for the expanded local preview seed. Existing legacy guest-only items are still merged for compatibility with prior preview IDs; preview count can therefore exceed the live seed count.
- `android/app/src/main/assets/catalog.json`: expanded local preview asset (separate high IDs; not valid live IDs).
- Three category vector assets for newly visible department rails.
- `backend/database/family-catalog-seed.json`: source data for the expansion; original 002/000 and original catalog.json preserved. Do not run the legacy catalog generator over the expanded preview asset, since it generates only the older starter catalog.

## Verification

- 26 targeted catalog-planner checks passed: 12 five-person/30-day household configurations (three storage options, soap/body wash, dish bar/liquid, including diapers and sanitary pads), seven built-in recipes for five people, unique fixture IDs, and incompatible ingredient checks.
- 18 earlier Planner regression checks passed.
- Java 17 syntax parsing passed for changed Java sources; XML resource parsing and consistency of the SQL embedded JSON, preview asset, and source seed checked.
- SQL statements were inspected, and repeated-insertion rules were simulated against original seed data. Actual PostgreSQL execution is NOT verified because no local PostgreSQL server was available; no live project was accessed. APK compilation/runtime, checkout, live Supabase execution, supplier verification and real market prices remain unverified.
- Existing general-purpose AI chat still sends at most 150 in-stock catalog rows. Recipe mode generates ingredient requirements and matches locally against the full catalog. General AI retrieval for the expanded catalog is a separate improvement.

For the test harness, compile only the pure Java `PlannerEngine`, `GroceryPlanner`, `RecipePlanner`, `HouseholdPlanner` and `scripts/catalog/CatalogPlannerSmoke.java` using Java 17, then run `member4shopping.CatalogPlannerSmoke scripts/catalog/catalog-test-fixture.tsv`. The fixture IDs are for local verification only.
