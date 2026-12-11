# Database files

This directory contains the SQL database source and sample seed data for Smart Store. These files are server-side database assets, not Android Java source files.

## Deployment order

1. `001-schema.sql` — tables, access policies, RPC functions and database rules.
2. `002-catalog.sql` — optional sample catalog, categories and banners. Review sample prices and stock before real orders.
3. `004-admin-allowlist.sql` — approved staff email setup.

For a single deployment, run `000-DEPLOY-ALL.sql`, which bundles steps 1–3. `003-set-owner.sql` is retained only as a legacy single-owner fallback.

`catalog.json` is the generated sample catalog source used by the generator. The Android preview asset is separately copied to `android/app/src/main/assets/catalog.json`.

To regenerate the catalog and SQL seed, run `node scripts/generate-catalog.cjs` from the repository root.
