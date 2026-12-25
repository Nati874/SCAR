# SCAR database design and migration policy

## Current scope

The current relational model persists:

| Tables | Purpose |
| --- | --- |
| `people`, `students`, `instructors`, `admins` | Person identity and role-specific records. `people` is the parent row; role rows use the same `user_id`. |
| `account_credentials` | One password hash per person, keyed by `user_id`. |
| `rooms` | Rooms, laboratories, and lecture rooms, distinguished by `room_type`; a laboratory may have one responsible instructor. |
| `equipment` | Equipment and computer records, distinguished by `equipment_type`; an optional `room_id` assigns equipment to a room. |
| `reservations` | One person books either one room or one equipment item for a time interval, with check-in/check-out/cancellation status. |
| `reservation_events` | Append-only actor, action, timestamp, and before/after state records for reservation lifecycle changes. |
| `fault_reports` | A person reports a fault against one room or one equipment item, with details, lifecycle status, and timestamps. |

The person, room, and equipment mappings follow the current JPA inheritance model. `docs/schema/model_tables.sql` is the pre-Flyway V1 baseline fixture; later schema versions live in the migration directory.

## Schema ownership

Flyway versioned migrations are the source of truth for creating and evolving database structures. Hibernate validates the migrated schema and must not silently update it. Keep the documented SQL and integration tests aligned with the migrations.

`V1__baseline_core_schema.sql` describes the existing seven-table schema for new installations. V2 adds core checks and indexes; V3 creates reservations; V4 creates fault reports; V5 adds an optional responsible instructor to laboratories only; V6 adds reservation audit events. Existing local databases created before Flyway is introduced must be backed up and explicitly baselined at version `1`; do not run the V1 create-table migration over them or discard/recreate their data. The opt-in `legacy-db-baseline` Spring profile enables that one-time baseline. Use it only after confirming the database contains the expected existing SCAR tables, then restart without that profile. Never enable automatic baselining for an unknown or production database.

For an existing local database, stop the application and back up the complete H2 database files first. From the project root, activate `legacy-db-baseline` for one startup (`$env:SPRING_PROFILES_ACTIVE = "legacy-db-baseline"` in PowerShell, then run the backend). After Flyway records baseline version 1 successfully, stop the application, clear that environment variable (`Remove-Item Env:SPRING_PROFILES_ACTIVE`), and restart normally. This profile marks the existing schema as V1; it does not create missing legacy tables or repair schema drift. If Flyway or JPA validation fails, restore the backup and investigate instead of deleting the database.

For every migration, verify both a clean database and an upgrade from a copy of the previous schema. Migrations should be additive and forward-only; investigate existing rows before adding constraints that could reject them.

## Reservation rules derived from the proposal

- A reservation targets exactly one room or one equipment item; equipment reservations represent computer/workstation seats.
- Store campus-local date/time values, matching the existing `TimeSlot` type and single-campus scope.
- Statuses are `RESERVED`, `CHECKED_IN`, `CHECKED_OUT`, and `CANCELLED`; only reserved/in-use bookings block a time interval.
- Use half-open intervals `[start, end)`, so back-to-back bookings do not conflict. Detect overlap with `existing.start < requested.end && existing.end > requested.start`.
- Database checks protect valid ranges, status values, and the one-target rule. Preventing concurrent overlapping inserts requires a transactional application-level resource lock; an overlap query alone is not a concurrency guarantee.
- The reservation service locks the resource row before checking overlap and inserting/rescheduling, serializing local booking changes per resource.

## Fault-report rules selected for implementation

- Each report is submitted by one person and targets exactly one room or one equipment item.
- Details are required and nonblank. Timestamps record reporting, last update, and resolution in campus-local time.
- Statuses are `OPEN`, `IN_PROGRESS`, and `RESOLVED`. Open reports may move to in-progress or resolved; in-progress reports may be resolved. Resolved reports are terminal.
- These are explicit implementation choices where the proposal did not settle resource optionality or lifecycle details; revisit them if the product requirements differ.

## Decisions still to confirm

- V5 models one optional responsible instructor per laboratory. If the requirement is multiple instructors or time-bounded assignments, use a separate assignment entity in a later migration.
- Which deployment database (if any) must be supported beyond the current H2 local/test setup.

## Local configuration and backup

- The default `local` profile stores H2 under `./data/scardb`; set `SCAR_DB_FILE` to change the file location, and `SCAR_DB_USERNAME` / `SCAR_DB_PASSWORD` to set credentials. Keep this database on the local machine, not a network share. Spring starts in non-web mode; the application does not listen for LAN or internet clients.
- The `test` profile uses an in-memory H2 database. The legacy baseline profile is opt-in and includes the local profile; only activate it for one startup after taking a backup.
- SQL initialization, SQL statement logging, the H2 web console, and web application mode are disabled by default; Flyway applies migrations and Hibernate validates mappings.
- For a backup, close SCAR first and copy the H2 database file(s) from the configured location to a protected backup directory. To restore, keep SCAR closed, preserve the current files separately, restore the backup to the configured path, then start the application and confirm Flyway/JPA validation succeeds.
