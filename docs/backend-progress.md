# Backend progress

## Status

- **Overall estimate:** approximately 45% by scope after the first room-management milestone; this remains a qualitative estimate.
- **Current milestone:** Room listing/detail and lab-only instructor assignment implemented; first contributor batch is ready to commit.
- **Verification:** Targeted facility, migration, mapping, and application tests pass.

The database progress note tracks schema/configuration work, not the whole backend. The backend already has persisted identity and credentials, salted PBKDF2 password hashes, role checks in `AuthService`, facility services, reservation entities/repositories, and migration and service tests. The main gaps are end-to-end application workflows, REST endpoints, reservation orchestration, HTTP identity/authorization, fault reports, and deployment-safe configuration.

## Delivered

- Core identity, credential, room, equipment, and reservation persistence.
- Versioned Flyway migrations with Hibernate schema validation.
- `AuthService` login/registration logic, password hashing, and persisted-role permission checks.
- `FacilityService` operations and reservation overlap repository queries.
- Automated migration, repository, service, and application-context tests.
- JavaFX login integration: the login app starts a non-web Spring context, calls `AuthService.login` off the UI thread, distinguishes invalid credentials from backend failures, checks the instructor selection against the persisted role, and closes the Spring context when the app exits.
- V5 adds an optional instructor foreign key for laboratory rows only; facility services let admins assign/unassign instructors and let authorized users list or retrieve rooms.

## Contributor allocation and commit plan

The scope is local-only: JavaFX calls Spring services in-process with local H2. REST/LAN/internet work is excluded unless the requirement changes.

| Commit | Contributor | Backend scope |
| --- | --- | --- |
| 1 of 5 | `nardiye` | Complete: room list/detail operations and instructor assignment restricted to laboratories; targeted tests pass |
| 2 of 5 | `Nati874` | Local authenticated session and role-aware application access |
| 3 of 5 | `nardiye` | Reservation service: booking, lifecycle, authorization, availability, and conflict prevention |
| 4 of 5 | `nardiye` | Reservation audit events, admin history, and local analytics |
| 5 of 5 | `Nati874` | Fault-report service/UI integration, local configuration hardening, and final verification/documentation |

This assigns 3/5 commits (60%) to `nardiye` and 2/5 (40%) to `Nati874`. Use one authenticated GitHub push account at a time; keep pushes at least 5 and at most 20 minutes apart. Use the specified contributor names/emails as commit identities. Do not stage `docs/collaborators.txt` or generated `out/`.

## Remaining roadmap

1. Add authenticated session state and post-login navigation to role-appropriate application screens.
2. Implement transactional reservation workflows, including availability and concurrency-safe conflict prevention.
3. Decide whether REST endpoints are required for non-desktop clients; if so, add DTO-based APIs, input validation, consistent error handling, and API documentation.
4. Enforce role permissions throughout authenticated application operations; the current JavaFX login verifies credentials but does not yet establish a reusable session.
5. Confirm fault-report lifecycle and relationships, then add the entity, migration, repository, service, and endpoints.
6. Add explicit local/test profiles, isolated tests, externalized datasource settings, safe SQL initialization/H2 console defaults, and operational documentation.
7. Complete end-to-end, concurrency, migration-upgrade, authorization, and legacy-database backup-copy verification.

## Progress log

- **2026-12-20 — Started login integration:** The UI previously performed only local input validation and displayed a placeholder. `AuthService.login` already checks persisted credentials and returns the persisted person's role.
- **2026-12-20 — Connected the login form:** The JavaFX app now starts a non-web Spring context and obtains `AuthService`; credential checks run off the UI thread, invalid credentials get a generic message, unexpected backend failures are logged and surfaced, instructor selection is checked against the persisted role, and the context closes with the UI. Verification is pending.
- **2026-12-20 — Verified login integration:** All 21 Maven tests pass. A JavaFX screenshot smoke test starts the app with an isolated in-memory H2 database, applies migrations, renders the login screen, and shuts down the Spring context. Invalid-credential UI behavior is backed by the existing `AuthServiceTest`; no default account is added.

## Notes

- Keep Flyway as the schema owner and Hibernate in validation mode.
- The login screen has an instructor checkbox; authenticated role must come from the persisted account, never from that UI selection.
- No default/test account is provisioned for interactive login; use an existing account in the local database.
- The JavaFX app calls `AuthService` directly; this work does not add a REST endpoint or a reusable authenticated session/dashboard transition.
- The original proposal PDF was not text-extractable with the available local tools. Confirm its fault-report requirements before implementing that feature.
- **2026-12-25 — Began contributor work split:** Assigned five local-only backend commits in a 3:2 ratio (`nardiye`/`Nati874`); first batch is laboratory instructor assignment and room workflows.
- **2026-12-25 — Completed first batch:** Added V5 lab assignment schema and admin-gated assign/unassign operations; schema prevents lecture-room assignments and rejects non-instructor references. Added room list/detail methods and migration/service/mapping coverage. Targeted verification passes; commit/push pending.
