# Database setup

Smart Store uses a Supabase PostgreSQL project. These files are manual inputs for the project owner. Run them against a test project before changing a live store.

## New project

1. Run [001-schema.sql](001-schema.sql) for the base schema, storage policies, auth helpers and customer RPCs.
2. Optionally run [002-catalog.sql](002-catalog.sql) for illustrative products and category data. Review inventory and prices before use.
3. Review the allowlist in [004-admin-allowlist.sql](004-admin-allowlist.sql) and authorize only the intended staff account. The historical base bundle [000-DEPLOY-ALL.sql](000-DEPLOY-ALL.sql) combines these steps.
4. Apply the modules you intend to use from the upgrade table below. The base bundle excludes these modules.

## Upgrade files

| File | Applies to |
| --- | --- |
| [005-planner-saved-lists.sql](005-planner-saved-lists.sql) | Saved planner lists with account-level access. |
| [010-admin-operations.sql](010-admin-operations.sql) | Admin product, inventory, purchase, expense, receipt, order and report RPCs. Includes helper compatibility for fresh installs. |
| [011-admin-compatibility.sql](011-admin-compatibility.sql) | Helper repair for older 010 installations. |
| [012-eco-wallet.sql](012-eco-wallet.sql) | Server verification of Eco container returns and wallet ledger. Requires the base schema. |
| [013-catalog-readiness.sql](013-catalog-readiness.sql) | Guards new checkout against unverified products and invalid stock/prices. |

In an older installation that already has the Admin module, the root [Customer-Update.sql](../../Customer-Update.sql) bundles 011–013. Choose either the bundle or the individual files. **Home 5 has no new database migration.** The optional expanded catalog and photo seed files are distributed with the supplied Home 5 archive. The public repository includes the original demo seed. Existing store data is read from Supabase.

See [Live setup in Bangla](../../docs/LIVE-SETUP-BN.md) for Auth and Edge Function configuration. Run the backend tests against local fixtures before touching live data.
