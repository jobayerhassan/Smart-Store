# Earlier v2 workload estimate

For current file ownership and Git branches, see the [five-member guide](../MEMBER_TASKS.md). The A–E table below records the original planning estimate.

Five equal work packages of 20 points. Points measure estimated workload, not numbers of screens.

| Member | Work package | Points | Main files | Acceptance evidence |
| --- | --- | ---: | --- | --- |
| A | Login/register/verification/reset (8), profile/address/contact (8), accessibility checks (4) | 20 | `AccountScreens`, `SecureSession` | Valid/invalid login, password reset, saved addresses isolated across users |
| B | Home/banner/shortcuts (7), category/subcategory/filter/search (8), image loading/UI polish (5) | 20 | `screens/catalog`, `Ui`, `StoreImage` | Every shortcut/category opens correct products; small-phone screenshots |
| C | Cart/checkout (8), orders/reorder/cancel (8), stock/concurrency tests (4) | 20 | `OrderScreens`, checkout branches of SQL, backend tests | Price cannot be forged, retries do not duplicate, cancellations restore stock |
| D | Admin product/image/inventory (8), banners/settings (5), owner access/reporting (7) | 20 | `AdminScreens`, owner SQL, admin mutation branches | Customer denied; owner edits visible to another phone |
| E | AI/quota/pantry/budget (9), GitHub updates (4), packaging/documentation/integration (7) | 20 | `PlannerScreen`, Edge Function, `UpdateChecker`, scripts/docs | AI uses server key, quota works, new signed release prompts an update |

Shared rules: never exchange secrets in source/ZIP; work on separate feature files; agree RPC payloads before changing them; test one another's flows. Rotate review responsibilities A→B→C→D→E→A. Merge only after the owning pair verifies the affected flow. No one should work directly on the same SQL function concurrently without coordinating.

The user requested equal task distribution; these assignments do not assume previously mentioned people are still on the team.
