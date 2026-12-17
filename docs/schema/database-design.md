# SCAR database design and migration policy

## Current scope

The current relational model persists:

| Tables | Purpose |
| --- | --- |
| `people`, `students`, `instructors`, `admins` | Person identity and role-specific records. `people` is the parent row; role rows use the same `user_id`. |
| `account_credentials` | One password hash per person, keyed by `user_id`. |
| `rooms` | Rooms, laboratories, and lecture rooms, distinguished by `room_type`. |
| `equipment` | Equipment and computer records, distinguished by `equipment_type`; an optional `room_id` assigns equipment to a room. |

This matches the current JPA inheritance mappings and `docs/schema/model_tables.sql`. Reservations and fault reports are not yet represented in the database. Those tables should be designed in a later change after their domain rules are checked against the project proposal; this baseline intentionally does not invent those rules.

## Schema ownership

Flyway versioned migrations are the source of truth for creating and evolving database structures. Hibernate validates the migrated schema and must not silently update it. Keep the documented SQL and integration tests aligned with the migrations.

`V1__baseline_core_schema.sql` describes the existing seven-table schema for new installations. Existing local databases created before Flyway is introduced must be backed up and explicitly baselined at version `1`; do not run the V1 create-table migration over them or discard/recreate their data. The opt-in `legacy-db-baseline` Spring profile enables that one-time baseline. Use it only after confirming the database contains the expected existing SCAR tables, then restart without that profile. Never enable automatic baselining for an unknown or production database.

For an existing local database, stop the application and back up the complete H2 database files first. From the project root, activate `legacy-db-baseline` for one startup (`$env:SPRING_PROFILES_ACTIVE = "legacy-db-baseline"` in PowerShell, then run the backend). After Flyway records baseline version 1 successfully, stop the application, clear that environment variable (`Remove-Item Env:SPRING_PROFILES_ACTIVE`), and restart normally. This profile marks the existing schema as V1; it does not create missing legacy tables or repair schema drift. If Flyway or JPA validation fails, restore the backup and investigate instead of deleting the database.

For every migration, verify both a clean database and an upgrade from a copy of the previous schema. Migrations should be additive and forward-only; investigate existing rows before adding constraints that could reject them.

## Decisions to confirm before reservation and fault-report migrations

- Which resource types may be reserved, and whether one reservation can target more than one resource.
- Time-zone convention and whether reservations store absolute instants or local campus times.
- Reservation lifecycle, cancellation rules, and how availability conflicts are prevented under concurrent requests.
- Fault-report lifecycle, required reporter/resource relationships, and whether reports can exist without an assigned resource.
- Which deployment database (if any) must be supported beyond the current H2 local/test setup.
