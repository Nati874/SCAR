# Database progress

## Status

- **Roadmap:** 15/20 items implemented (75%). Items 1-10 and all code for items 11-15 are pushed; this commit closes the five-commit progress sequence. Items 16-20 remain.
- **Estimated completion:** schema ~90%, configuration ~60%, combined ~75%. Scope-based estimates, not measured metrics.
- **Verification:** full Maven test suite passes: 27 tests, 0 failures/errors.

## Roadmap

1. Define schema scope and decisions — pushed, `93a6492`.
2. Add Flyway — pushed, `167fb02`.
3. Baseline the existing core schema — pushed, `8620c98`.
4. Test fresh and legacy migrations — pushed, `da352c2`.
5. Validate migrated schema at startup — pushed, `08f7155`.
6. Harden core constraints/indexes — pushed, V2, `84fad98` (Guluma14).
7. Model reservation lifecycle — pushed, `ba0c518` (Guluma14).
8. Add reservation migration — pushed, V3, `ba0c518` (Guluma14).
9. Add repository and reservation persistence coverage — pushed, `6daf689` (Gech1010).
10. Verify reservation integrity/lifecycle — pushed, `d4d5e6e` (Gech1010).
11. Model fault-report lifecycle — pushed, `c2d8804`.
12. Add V4 fault-report migration — pushed, `c2d8804`.
13. Add fault-report repository and persistence tests — pushed, `578eead`.
14. Verify mappings, foreign keys, discriminators, and schema contract — pushed, `ed37f52`.
15. Use Flyway as the test schema source; remove test-only Hibernate `create-drop` — pushed, `ed37f52`.
16. Add explicit local H2 profile and disable console by default — pending.
17. Isolate in-memory test profile — pending.
18. Externalize connection settings — pending.
19. Disable implicit SQL initialization; make demo data opt-in if needed — pending.
20. Document setup, migration, backup/restore, and recovery — pending.

Earlier reservation-decision documentation is in `0bdae00` (Guluma14). Commits 1-4 (`c2d8804`, `578eead`, `ed37f52`, `77302a5`) are pushed. Commit 2 followed commit 1 by 20m37s; commit 3 followed commit 2 by 39m49s, exceeding the requested 15m interval; commit 4 followed commit 3 by 10m43s. The unrelated `4699afa` UI commit was preserved between commits 2 and 3. The final progress-report commit is scheduled 10 minutes after commit 4.

## Current schema and configuration

- **9 application tables:** `people`, `students`, `instructors`, `admins`, `account_credentials`, `rooms`, `equipment`, `reservations`, and `fault_reports`. Flyway also creates its internal history table.
- **11 declared foreign keys:** 5 in V1, 3 in V3, and 3 in V4.
- Flyway V1-V4 own the schema; Hibernate validates it. Repository and application tests use Flyway migrations. The separate `model_tables.sql` test remains only as the seven-table pre-Flyway legacy fixture.
- H2 is file-backed by default; `legacy-db-baseline` is opt-in. SQL initialization is still always enabled and the H2 console is enabled. No source seed script/sample dataset exists.

## Fault-report implementation decisions

- A report requires one reporting person and exactly one affected room or equipment item.
- Required nonblank details; campus-local `reported_at`, `updated_at`, and optional `resolved_at`.
- Statuses: `OPEN`, `IN_PROGRESS`, `RESOLVED`; resolved reports are terminal. These lifecycle/resource choices are documented implementation assumptions and should be confirmed against final product requirements.

## Requested commit/push schedule for items 11-15

1. Completed and pushed: `c2d8804`, fault-report model/status, V4 migration, lifecycle/constraint coverage, and the design decisions.
2. Completed and pushed 20 minutes after commit 1: `578eead`, repository and persistence coverage.
3. Completed and pushed at 17:57:23, 39m49s after commit 2 (the requested 15m interval was exceeded): `ed37f52`, schema-contract and Flyway-backed mapping tests.
4. Completed and pushed at 18:08:06, 10m43s after commit 3: `77302a5`, application-startup verification of V4 and the fault-report repository.
5. Completed and pushed after the requested 10-minute wait: final 15/20 status, remaining work, test result, and commit timing.

Use `Gech1010 <gechtujuba2@gmail.com>` for each commit. GitHub push authentication currently uses the cached `Nati874` account. Update this report after each wave; do not stage unrelated worktree files.

## Remaining risks

- Reservation overlap checks do not prevent concurrent booking races; a transactional resource lock is still needed before claiming concurrency safety.
- No physical `data/scardb` was available for audit. Test legacy migration against a backup copy before rollout; V2 constraints may reject pre-existing out-of-scope values.
- Confirm deployment database requirements before production configuration.
