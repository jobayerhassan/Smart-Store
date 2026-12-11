# Database files

This directory contains the SQL database source and sample seed data for Smart Store. These files are server-side database assets, not Android Java source files.

## Deployment order

1. `001-schema.sql` — tables, access policies, RPC functions and database rules.
2. `002-catalog.sql` — optional sample catalog, categories and banners. Review sample prices and stock before real orders.
3. `004-admin-allowlist.sql` — approved staff email setup.

For a single deployment, run `000-DEPLOY-ALL.sql`, which bundles steps 1–3. `003-set-owner.sql` is retained only as a legacy single-owner fallback.

`catalog.json` is the generated sample catalog source used by the generator. The Android preview asset is separately copied to `android/app/src/main/assets/catalog.json`.

To regenerate the catalog and SQL seed, run `node scripts/generate-catalog.cjs` from the repository root.

## Existing database upgrades

- `005-planner-saved-lists.sql`: optional Planner Saved Lists backend; see `docs/PLANNER-UPGRADE.md`.
- `006-family-catalog-seed.sql`: standalone non-destructive catalog expansion. Run it separately on the existing schema; review sample prices and stock first. See `docs/CATALOG-UPGRADE.md`.
- `family-catalog-seed.json`: data source for the expanded family catalog. The original catalog generator is legacy and does not include this expansion.

- `007-catalog-quality.sql`: apply after the family seed for revised descriptions, selected reference photo URLs and guarded demo price updates. See `docs/CATALOG-QUALITY-UPDATE.md`.

- `010-admin-operations.sql`: dedicated admin operations, private financial tables, guarded stock changes and admin query/mutation RPCs. Apply manually on the existing store schema. It does not re-seed the catalog or replace customer RPC definitions. Existing configured stores need only this new migration for the admin phase. See `docs/ADMIN-GUIDE-BN.md` and `docs/ADMIN-API.md`. The historical `000-DEPLOY-ALL.sql` bundle does not include this upgrade.
