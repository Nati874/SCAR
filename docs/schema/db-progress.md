# Database progress

## Status

- **Roadmap:** 10/20 items implemented (50%). Items 1–5 are pushed; items 6–10 are committed locally and not pushed.
- **Estimated completion:** schema ~70%, configuration ~60%, combined ~65%. These are scope-based estimates, not measured metrics; the combined figure reflects the remaining reservation, fault-report, testing, and configuration work.
- **Verification:** full Maven test suite passes: 21 tests, 0 failures/errors.

## Delivered

Items 1–5 are on `main` and `origin/main`:

1. Define database scope and schema decisions — `93a6492`
2. Add Flyway — `167fb02`
3. Baseline the existing core schema — `8620c98`
4. Test fresh and legacy migrations — `da352c2`
5. Validate the migrated schema at application startup — `08f7155`

Items 6–10 are in five local commits, not pushed. The first three were authored/committed as Guluma14; the last two as Gech1010:

6. Harden core constraints/indexes — V2; `84fad98`, “Make the core tables a bit safer” (Guluma14).
7. Model reservation lifecycle — entity and status; `ba0c518`, “Add reservations to the database” (Guluma14).
8. Add reservation migration — V3; `ba0c518` (Guluma14).
9. Add repository/persistence coverage — half-open room/equipment overlap queries; `6daf689`, “Check for clashing reservations” (Gech1010).
10. Verify integrity/lifecycle rules — migration, lifecycle, overlap, and checked-in/checked-out coverage; commits `ba0c518`, `6daf689`, and this handoff commit (Gech1010).

Other reservation decision notes from the proposal: `0bdae00` (Guluma14, “Clarify the reservation rules”).

## Current database setup

- Flyway owns the schema; V1 is the seven-table pre-reservation baseline, V2 hardens core tables, and V3 adds reservations.
- Hibernate uses `ddl-auto=validate`. H2 is file-backed by default; legacy databases require the explicit `legacy-db-baseline` profile after backup and verification.
- SQL initialization is still always enabled and the H2 console is enabled. Explicit local/test profiles, environment-based connection settings, and safe defaults remain to be done.

## Remaining roadmap

11. Model fault reports.
12. Add V4 fault-report migration.
13. Add fault-report repository and persistence tests.
14. Verify JPA mappings against the migration chain.
15. Use Flyway as the test schema source.
16. Add an explicit local H2 profile and disable console access by default.
17. Isolate the in-memory test database.
18. Externalize connection settings; do not commit credentials.
19. Disable implicit SQL initialization; make demo data opt-in if needed.
20. Document setup, migration, backup/restore, and recovery.

## Decisions and outstanding checks

- Confirmed from the proposal: one booking targets one room or one computer/workstation; use campus-local `LocalDateTime`; only reserved/in-use states block; cancelled and checked-out bookings do not block; half-open intervals permit back-to-back bookings.
- Overlap queries do not prevent concurrent booking races. A booking service must use a transactional resource lock before claiming concurrency safety.
- Fault-report lifecycle/relationships and the deployment database are still open decisions.
- No physical `data/scardb` was available. Legacy-row preservation and migration tests used an in-memory fixture, so audit and test a backup copy of any real legacy database before rollout. V2 constraints may reject pre-existing out-of-scope values.
