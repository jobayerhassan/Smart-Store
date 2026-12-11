# Team workflow

Use the existing repository and make each task reviewable on its own branch. [Member ownership and acceptance checks](MEMBER_TASKS.md) identify the primary reviewer for the affected code.

## Open a task and branch

1. Describe the customer or administrator behavior, affected files, and expected result in an issue or pull request.
2. Run `git fetch origin` and branch from the latest `origin/main`. Use `feature/member-02-wallet-history`, `fix/member-03-collection-search`, or a short name for the actual change.
3. Edit the active source under `android/` or `backend/`. Discuss a shared file such as `StoreActivity.java`, an RPC, or a migration with its owner before changing its public contract.

## Verify and submit

1. Check the diff and run the tests relevant to the change. Use the checks in the member guide. For customer-facing Android changes capture a short recording or screenshots after a build on an emulator or phone.
2. Commit only related changes. A descriptive subject such as `Fix saved-plan quantities after pantry refresh` makes the history easy to scan.
3. Push the task branch and open a pull request to `main`. Include scope, test results, setup or data changes, and remaining verification. Use the pull request template.
4. Ask the owner of the affected module to review. If a change crosses Android and Supabase, review both sides against the same RPC payload and error behavior. Keep GitHub review and live deployments separate.
5. After review, merge the pull request. Pull the new `main` before starting the next task.

For database changes name the target migration file and test it against a disposable database first. Product seed files carry demo data. Use a reproducible migration and keep public keys, local SDK paths, secrets and signing files outside the commit. Record an APK in GitHub Releases only when the build and installation were verified.
