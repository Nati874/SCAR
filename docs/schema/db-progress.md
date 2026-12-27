# Database progress

## Status

### Local campus fixture preparation, 27 December 2026

Prepared a reproducible, personal-data-free campus generator in 	ools/prepare_sample_campus.py to populate data/sample-campus.json (gitignored) on top of the 106 local demo identities. The fixture covers one 4-floor Lecture Hall Building (24 lecture rooms), five 4-floor Lab Buildings (40 labs spanning Computing, Biology, Chemistry, Electronics, and Fabrication), 204 room-matched equipment and computer items, 16 lab-to-instructor assignments (leaving 4 unassigned instructors), 110 non-overlapping reservations across the past 3 weeks through the next 2 weeks, and 32 realistic fault reports.

Run python tools/prepare_sample_campus.py from the project root to regenerate data/sample-campus.json. No names, IDs, emails, or database files are written to Git.

### Populated local campus database, 27 December 2026

Populated and validated a disposable staging copy (data/scar-sample-stage.mv.db) via opt-in SampleCampusIT (-Dscar.buildCampus=true) before backing up the prior roster-only database to data/scardb-before-campus-20261227.mv.db and installing the verified file to data/scardb.mv.db.

| Entity | Count | Notes |
| --- | ---: | --- |
| Lecture rooms | 24 | Lecture Hall Building, Floors 1-4 (6 per floor) |
| Laboratories | 40 | 5 lab buildings (Computing, Biology, Chemistry, Electronics, Fabrication), Floors 1-4 (2 per floor) |
| Equipment & computers | 204 | Type-matched per room/lab; realistic AVAILABLE / OCCUPIED / UNDER_MAINTENANCE mix |
| Lab assignments | 16 / 40 | 16 instructors assigned; 4 remain available for assignment demos |
| Reservations | 110 | Past 3 weeks to next 2 weeks; CHECKED_OUT, CHECKED_IN, RESERVED, CANCELLED, RESCHEDULED |
| Reservation audit events | 228 | Append-only lifecycle events with before/after snapshots |
| Fault reports | 32 | OPEN, IN_PROGRESS, and RESOLVED; maintenance-linked items match UNDER_MAINTENANCE status |

The offline pre-campus snapshot is kept at data/scardb-before-campus-20261227.mv.db. Both database files stay outside Git.

### Local sample preparation, 27 December 2026

The local H2 file had no people, credentials or operational records to clear. An offline backup was verified against the original before loading. The workbook contained 241 distinct names. After excluding the six administrators by first and second name, a reproducible sample assigned 80 names to students and 20 to instructors. The supplied six administrators are separate. Emails, birth dates, student years and majors are fictitious.

Run `python tools/prepare_sample_people.py PATH_TO_XLSX` with the six tab-separated administrator ID and name pairs on standard input. The script reads column B, skips the header and writes a private local directory under `data/`. It refuses to overwrite an existing directory file. Never commit this file or the source workbook.

### Verified local database, 27 December 2026

The sample data task is complete. The normal local database is `data/scardb.mv.db`. The JavaFX preview still uses disposable data. The source roster, private directory, database and backup are excluded from Git. The database must remain local because these demo credentials are predictable.

| Role | People | First sign-in |
| --- | ---: | --- |
| Student | 80 | Password change required |
| Instructor | 20 | Password change required |
| Administrator | 6 | Normal sign-in |
| Total | 106 | 106 distinct emails and 106 salted password hashes |

All 100 selected names and the six supplied administrator name and ID pairs matched the persisted rows. Birth dates are synthetic. No rooms, reservations, equipment or reports were added as part of this people-only import.

**Reproduction on an isolated machine**

1. Prepare `data/sample-people.txt` as described above. Keep the directory private and use only disposable data.
2. With H2 closed, copy an empty SCAR database to `data/scar-sample-stage.mv.db`. Keep an independent backup. The builder checks the staging URL and refuses a nonempty people table.
3. Run `mvn "-Dtest=SampleDatabaseIT" "-Dscar.buildSample=true" test` on Java 21. Flyway validates the staging copy. The 106 rows and credentials load in one transaction.
4. Run `mvn "-Dtest=SampleLoginIT" "-Dscar.verifySample=true" test` separately to check the persisted accounts. Before installing the closed staging copy, verify that the destination is unchanged from its backup. Keep the backup for rollback.

The verified pre-import snapshot is `data/scardb-before-roster-20261227.mv.db`. Restoring it replaces the demo accounts and all later changes. No automatic reset runs at startup.

### Earlier schema milestone

- **Roadmap:** All 21 listed schema/configuration items are implemented and pushed; the latest implementation batch includes `1d70624`. The five earlier pending SQL tracker items are reconciled below.
- **Estimated completion:** schema ~95%, configuration ~90%, combined ~93%. Scope-based estimates, not measured metrics; legacy database backup-copy verification remains.
- **Verification:** Full Maven test suite passes: 52 tests, 0 failures/errors, using the available Java 21 runtime with Java 17 compilation. Java 27 is beyond the current Byte Buddy version's supported class-file level and fails Mockito setup in `ReservationServiceTest`.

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
16. Add reservation audit event schema and integrity tests — implemented in V6; included in the current backend batch.
17. Add explicit local H2 profile and disable console by default — implemented in the current backend batch.
18. Isolate in-memory test profile — implemented in the current backend batch.
19. Externalize connection settings — implemented for local H2 file path and credentials.
20. Disable implicit SQL initialization; make demo data opt-in if needed — implemented; no seed data is enabled.
21. Document setup, migration, backup/restore, and recovery — documented in `database-design.md`.

## Earlier SQL todo reconciliation

These five tracker entries were still marked pending, but their implementation and tests are already on `origin/main`:

| Tracker item | Verified outcome | Existing commit |
| --- | --- | --- |
| `db-16-local-profile` | File-backed H2 local profile; console disabled by default | `bf529ad` |
| `db-17-test-profile` | Isolated in-memory H2 test profile with Flyway | `bf529ad` |
| `db-18-env-settings` | `SCAR_DB_FILE`, `SCAR_DB_USERNAME`, and `SCAR_DB_PASSWORD` supported | `bf529ad` |
| `db-19-demo-data` | SQL initialization disabled; no default/demo seed data is loaded | `bf529ad` |
| `db-20-operations-docs` | Migration, profile, backup, and restore guidance documented | `1d70624` |

The additional reservation event schema is V6 in `caf1cbc`; the earlier laboratory instructor assignment is V5 in `1ba318f`.

Earlier reservation-decision documentation is in `0bdae00` (Guluma14). Commits 1-5 (`c2d8804`, `578eead`, `ed37f52`, `698d2ea`, `820bc10`) are pushed. Commits 4 and 5 were re-attributed from Gech1010 to Guluma14; their former IDs were `77302a5` and `6261456`. Descendant commit IDs were rewritten while preserving their file trees and original author/committer identities. Commit 2 followed commit 1 by 20m37s; commit 3 followed commit 2 by 39m49s, exceeding the requested 15m interval; commits 4 and 5 followed by 10m43s and 10m21s. The unrelated `4699afa` UI commit was preserved between commits 2 and 3.

## Current schema and configuration

- **10 application tables:** `people`, `students`, `instructors`, `admins`, `account_credentials`, `rooms`, `equipment`, `reservations`, `fault_reports`, and `reservation_events`. Flyway also creates its internal history table.
- **14 declared foreign keys:** 5 in V1, 3 in V3, 3 in V4, 1 in V5, and 2 in V6.
- Flyway V1-V8 own the schema. V7 added first-login password state and optimistic credential versioning. V8 added optional room capacity and features. Hibernate validates it. Repository and application tests use Flyway migrations. The separate `model_tables.sql` test remains only as the seven-table pre-Flyway legacy fixture.
- V6 stores append-only reservation lifecycle events with actor, timestamp, and before/after state snapshots; indexes support chronological admin history and filtering by reservation or actor.
- H2 is file-backed by default; `legacy-db-baseline` is opt-in. SQL initialization, SQL logging, H2 console, and web mode are disabled by default. The local test fixture is opt-in and does not ship with the database or personal data.

## Fault-report implementation decisions

- A report requires one reporting person and exactly one affected room or equipment item.
- Required nonblank details; campus-local `reported_at`, `updated_at`, and optional `resolved_at`.
- Statuses: `OPEN`, `IN_PROGRESS`, `RESOLVED`; resolved reports are terminal. These lifecycle/resource choices are documented implementation assumptions and should be confirmed against final product requirements.

## Historical commit/push schedule for items 11-15

1. Completed and pushed: `c2d8804`, fault-report model/status, V4 migration, lifecycle/constraint coverage, and the design decisions.
2. Completed and pushed 20 minutes after commit 1: `578eead`, repository and persistence coverage.
3. Completed and pushed at 17:57:23, 39m49s after commit 2 (the requested 15m interval was exceeded): `ed37f52`, schema-contract and Flyway-backed mapping tests.
4. Completed and pushed at 18:08:06, 10m43s after commit 3: `698d2ea` (formerly `77302a5`), application-startup verification of V4 and the fault-report repository.
5. Completed and pushed after the requested 10-minute wait: `820bc10` (formerly `6261456`), final 15/20 status, remaining work, test result, and commit timing.

Commits 1-3 use `Gech1010 <gechtujuba2@gmail.com>`; commits 4-5 now use `Guluma14 <guluma.h.kitila@gmail.com>`. GitHub push authentication uses the cached `Nati874` account. Do not stage unrelated worktree files.

## Remaining risks

- Utilization percentages are intentionally not reported until operating hours, capacity, and time-zone policy are defined.
- The local V8 backup passed a migration and validation check on a disposable copy. A pre-Flyway fixture passed the legacy upgrade test. Validate any other legacy database on a separate copy before rollout.
- Confirm deployment database requirements before production configuration.

## Reservation audit addition (historical V6 results)

- Implemented in the current backend work batch: Flyway V6, append-only event model/repository, admin-filtered/paginated audit reads, and status/resource-type count summaries.
- Migration verification expects six fresh-database migrations and five migrations after legacy baseline V1; all 52 Maven tests pass.
- Local/test profiles, environment-configured file location/credentials, safe startup defaults, and backup/restore notes were added in the current backend batch.
