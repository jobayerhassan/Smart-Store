# Smart Store - Planner upgrade / handover

Base: user-supplied Smart-Store-App (2).zip, app version 2.3.0. Planner scope only. Customer Home, catalog, admin, checkout, login and navigation outside Planner are unchanged. The source ZIP excludes old build/cache outputs; no new APK or AAB was built. Existing local/store configuration files are preserved from the input ZIP.

## Implemented

- Shared pure Java `PlannerEngine`, abstract `GroceryPlanner`, and concrete `RecipePlanner` / `HouseholdPlanner`; old duplicate planner entry points delegate to the same UI.
- Custom dish AI recipe mode, seven deterministic editable offline recipes including Kacchi Biryani; manual entry fallback; per-serving scaling and strict ingredient-only JSON validation.
- Family Essentials for 1-20 people, 1-60 days (7/15/30 shortcuts), optional food/protein/dairy, personal care, soap/body wash, dishwashing bar/liquid, laundry, cleaning, baby and sanitary products. Food uses per-person estimates; household supplies use person/home rates. Three storage/shopping-frequency options split fresh items into dated batches.
- Complete My Pantry add/edit/consume/remove, g/kg/ml/L/pc/dozen normalization and date validation. Planner deducts available compatible pantry quantities once; dated pantry items must cover the batch's usage period, and undated perishables are not assumed usable for future batches. Undated shelf-stable items are assumed usable; verify their condition.
- Catalog matching is ingredient-name and unit compatible, not a broad subcategory guess. Uses actual listed pack/price/stock from the snapshot; reports exact shortages, round-up excess, today/later estimates and selected cost. Duplicate same-day ingredient needs coalesce. Fresh items prefer lower excess when available. Cart capacity accounts for existing cart packs. Budget selection can be adjusted, and the selected spend is checked before adding.
- Budget Rescue supports editable quantities, pantry, real catalog, selected pack quantities and add-to-cart. Freshness Basket shows all recorded pantry dates and links to family batch planning.
- Named saved plans: create, reopen/edit quantities and dates, remove completed requirements, duplicate, delete, recalculate prices/stock/pantry. Preview saves on-device; signed-in accounts use the new owner-scoped Supabase plan table/RPCs. No fake records or automatic purchases.
- Only today's selected packs can be added. Refreshes catalog and cart before one `cart.add_many` request, with a stable request ID within the review sheet. No automatic retry on an uncertain write; check the cart before retrying. Existing server stock constraints remain authoritative.
- Existing Planner dashboard layout and main navigation preserved; two access chips added (My Pantry, Saved Lists). Sheet scrolling/keyboard sizing, dismissal registration and dark-mode readability improved locally. No global UI redesign.

## Backend setup (review and apply manually)

1. Back up the database. In the existing project's SQL Editor, review and run **only** `backend/database/005-planner-saved-lists.sql` after the current database setup. This is an additive manual SQL script, not a replacement for `001-schema.sql` or `000-DEPLOY-ALL.sql`. It adds `public.smart_store_saved_plans` with owner-scoped RLS, explicit authenticated grants and four security-invoker RPCs. No existing data is deleted. Signed-in cloud list saving requires this script; preview list saving does not.
2. In the existing `smart-assistant` Edge Function, replace its `index.ts` with `backend/functions/smart-assistant/index.ts` and deploy. Keep the current Gemini environment secrets and model configuration. Retain the existing gateway/auth setup (the function verifies the bearer token with Auth). Do not put `GEMINI_API_KEY` or a service role secret into the Android project. Ordinary assistant requests still return `reply`; recipe mode returns validated `ingredients`. Preset/manual planning does not need Gemini.
3. Do not rerun the full catalog/schema scripts merely to install this upgrade. If another agent is changing the same backend, review and integrate their changes first. Do not overwrite an independently edited `StoreRepository.java` or `smart-assistant/index.ts`; use the supplied patch or merge the new methods/recipe branch.
4. Open the extracted `android` directory in Android Studio. Sync and build your APK locally. The original `local.properties` and publishable store config are retained; if the SDK path does not match your PC, let Android Studio repair it. No version bump or signing change was made.

## Verification actually performed

- Pure Java 17 compilation of the four Android-independent planner classes: passed.
- `scripts/planner/PlannerSmoke.java`: 18 targeted logic checks passed (unit conversion, matching, shortage, pantry expiration and single allocation, rounding, household groups, storage frequency, Kacchi scaling, invalid amounts, money precision).
- Java compiler syntax parse of all nine changed/new app Java files plus smoke harness: passed. This is not an Android compilation; Android SDK and runtime APIs were not linked.
- Strict TypeScript type check with a minimal Deno global declaration: passed.
- `backend/tests/planner-recipe.test.mjs`: five mocked edge-function checks passed (valid schema, invalid quantities, quota, auth, preserved normal assistant).
- No Gradle build, APK install, emulator, full test suite, production SQL application, live Gemini call, or live database query performed. The SQL script has been statically reviewed, not executed against PostgreSQL. Cloud list permissions must be tested with two accounts.

## Local manual acceptance checklist

- Login as a customer and open Planner. Verify all four existing tiles plus My Pantry and Saved Lists, including small-screen scrolling and keyboard.
- Add 1 kg rice, add a dated milk item and an expired item. Generate a recipe or family plan; verify pantry deduction, expired item exclusion, correct units, and edit/remove behavior.
- Recipe to Basket: Kacchi for five people; verify 600 g aromatic rice and 1.1 kg mutton in the offline estimate. Try an arbitrary dish after Edge Function deployment. Test AI unavailable/quota/network failure and manual fallback.
- Family Essentials: five people, 7/15/30 days; compare no refrigerator vs larger refrigerator; verify hand wash, soap/body wash, dishwashing bar/liquid and cleaning groups. Future dated batches must not enter today's cart.
- Edit requirements and budget. Test product unavailable, partial stock, mismatched units and existing cart quantity. Confirm selected packs and estimated cost; tap Add selected to cart, inspect actual cart and test a changed price/stock.
- Budget Rescue: use a low budget; selected subtotal must not exceed the entered limit. Verify manually reduced packs and unselected items.
- Saved Lists: create, rename/edit, duplicate, reopen after restart, delete, and test account A's lists cannot be read/modified by account B. Test without network; no success should be shown for an unconfirmed cloud write.
- Verify existing Home, Categories, Cart, order placement and admin screens remain functional; review the existing checkout migration version.

## Limitations / decisions

- Consumption and batch intervals are editable planning heuristics, not diet recommendations, verified shelf life or a physical refrigerator-capacity measurement. Actual pack rounding may create surplus; future estimates do not presume that perishable leftovers remain safe. Update the pantry before reopening future batches. The planner does not reserve stock or automatically schedule orders/reminders.
- The matcher uses a conservative name/alias + unit heuristic and actual catalog packs (not invented variant prices). If the live store lacks mutton, spices, a suitable smaller pack, household items, or a compatible unit, the plan shows the shortage; no catalog seed rewrite was performed.
- The basket selection is a priority-based heuristic, not a global cost/nutrition optimization. Prices are estimates until checkout, delivery is excluded, and saved plans store requirements rather than reserving stock. Completed requirements are removed manually; cart addition does not automatically update household pantry.
- An uncertain cart write is protected by a stable request ID while the same review remains open; after leaving the review or rotating the device, check the cart before submitting again. No automatic retry or guaranteed persistent idempotency across a lost review is claimed.
- AI requires valid live model credentials, remaining provider/quota allowance, deployed function and connectivity. No live AI or database integration was verified.
- SQL is additive and owner-scoped but must be reviewed/tested in the target project. The client-side 50-list limit and RPC limit are not a hard quota for direct authenticated table writes; RLS is the data isolation boundary.
- The full Android application build, UI behavior, database SQL execution and live cross-account security tests remain to be verified by the user.
