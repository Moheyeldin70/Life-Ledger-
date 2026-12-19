# LifeLedger Room Database Migrations

Schema exports are written by KSP to `app/schemas/com.example.data.local.LifeLedgerDatabase/<version>.json` (`exportSchema = true`).

## Policy
- **Never** run destructive `DELETE FROM` or `DROP TABLE` statements inside Room migrations.
- **Never** enable `fallbackToDestructiveMigration()` in production builds.
- Preserve all existing rows, primary key IDs, foreign relationships, and `updatedAt` timestamps on every upgrade path.
- Every new migration must have a Robolectric SQLite upgrade test verifying row preservation and column defaults.

## Version History

### v1 → v2 (`MIGRATION_1_2`)
- **Historical cause**: An earlier build ran `DELETE FROM` across all 11 core tables to clear prototype seed data.
- **Fix (v2.0)**: Replaced with a safe, non-destructive verification migration. Because v1 and v2 share identical table columns, all existing user records, IDs, and timestamps are preserved.

### v2 → v3 (`MIGRATION_2_3`)
- Added multi-currency columns (`primaryCurrency`, `secondaryCurrency` on `japan_expenses`; `currency` on `cashflow_entries`, `budget_rules`, `tutoring_sessions`).
- Added detailed habit columns (`timeStr`, `habitType`, `sourceOrWebsite` on `habit_logs`).
- Added media date columns (`startDate`, `finishDate` on `media_items`).
- Created `custom_tracker_tables` and `custom_tracker_rows`.

### v3 → v4 (`MIGRATION_3_4`)
- Created `goals`, `goal_milestones`, `goal_progress_logs`, and `trash_items`.

## Supported Upgrade Paths Tested
- `v1 → v4` (chained `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`)
- `v2 → v4` (chained `MIGRATION_2_3`, `MIGRATION_3_4`)
- `v3 → v4` (`MIGRATION_3_4`)
