# Backend progress

## Status

### Local campus service verification, 27 December 2026

Verified the populated staging database in a separate process using opt-in SampleCampusVerifyIT (-Dscar.verifyCampus=true) on Java 21 before installing data/scardb.mv.db. All checks passed (1/1 test, 0 failures/errors):

- FacilityService returned all 64 rooms (24 lecture rooms, 40 labs across 5 buildings), 16 assigned labs, and 4 available unassigned instructors.
- AdminCatalog loaded 40 lab locations, 204 equipment items, and 110 reservations across the 3-week history / 2-week upcoming window.
- ReservationAuditService returned 228 append-only lifecycle events across paged queries.
- FaultReportService returned all 32 admin fault reports with valid status/resolution constraints.
- InstructorCatalog, ReservationService, and FaultReportService returned assigned labs, booking histories, and fault reports cleanly for the featured student and instructor accounts.

### Current local verification, 27 December 2026

The local sample sign-in work is complete. A separate process reopened the prepared H2 file and verified all 106 accounts through the authentication service before installation. All six administrators reached normal authentication, had directory and audit access and saw 106 people. The 80 students and 20 instructors reached the password-change requirement. They did not receive administrator permissions. Verification did not consume a temporary password.

**How to sign in.** Use the normal SCAR login window. The private directory in `data/sample-people.txt` pairs each account with its synthetic email. The sample uses predictable initial credentials for local demonstrations only. Keep this file outside Git. Do not reuse these credentials in another environment. The isolated admin preview cannot read these accounts.

**Finished.** Role-based JavaFX dashboards connect to authentication, room and equipment management, laboratory assignments, reservations, reservation history, analytics, fault reports, CSV imports and report export. Administrators can reset passwords. Students and instructors must replace temporary credentials before receiving a session.

**Verification on Java 21.** The working tree passed 66 Maven tests with JavaFX enabled, the three dashboard integration tests, the database-copy check and both opt-in sample checks. The working tree included existing local changes to the laboratory classification, migration checks and reservation concurrency tests. Those changes are separate from the sample-data commits. These counts describe the tested workspace.

**Remaining.** The sample covers people only. Persistent rooms and equipment must be entered before demonstrating bookings. Test scaling, keyboard navigation and the packaged application on deployment machines. Resolve reservation approval, no-show and utilization policies before claiming operational readiness. Production deployment needs non-demo credentials and a separate database. The local backend does not send passwords by email.

### Earlier backend milestone

- **Overall estimate:** approximately 70% by scope after reservation history/analytics, fault-report workflows, and local configuration hardening; this remains a qualitative estimate, not a measured metric.
- **Current milestone:** Local backend services now cover rooms/labs, reservations, audit/history/analytics, and fault reports.
- **Verification:** Full Maven suite passes: 54 tests, 0 failures/errors. This includes the new password-change and administrator-reset service tests. Interactive JavaFX flows still need a manual smoke test.

The database progress note tracks schema/configuration work, not the whole backend. The backend now has persisted identity and credentials, salted PBKDF2 password hashes, role checks, facility/reservation/fault-report services, and migration and service tests. Remaining gaps are JavaFX workflow integration, realistic concurrency/end-to-end verification, and final business-policy decisions. REST endpoints and HTTP authentication are out of scope for the selected local-only architecture.

## Delivered

- Core identity, credential, room, equipment, and reservation persistence.
- Versioned Flyway migrations with Hibernate schema validation.
- `AuthService` login/registration logic, password hashing, and persisted-role permission checks.
- `FacilityService` operations and reservation overlap repository queries.
- Automated migration, repository, service, and application-context tests.
- JavaFX login integration: the login app starts a non-web Spring context, calls `AuthService.login` off the UI thread, distinguishes invalid credentials from backend failures, displays the persisted role and its authorized actions, and closes the Spring context when the app exits.
- Password management: signed-in users can change their password after verifying the current password; forgotten-password recovery requires an administrator to authenticate locally and set a temporary password. Both operations update only the PBKDF2 hash and clear supplied character arrays. No email/OTP recovery is configured for this local-only application.
- V5 adds an optional instructor foreign key for laboratory rows only; facility services let admins assign/unassign instructors and let authorized users list or retrieve rooms.
- `UserSession` retains the authenticated person in the local process, clears on application exit, and student/instructor roles now include the reservation permission.
- `ReservationService` implements room/equipment booking, rescheduling, cancellation, check-in/check-out, own-reservation listing, and slot-based availability. It rechecks persisted roles, enforces owner/admin access, and locks resources while checking overlapping active bookings.
- `ReservationEvent` and Flyway V6 append a timestamped actor/action plus before/after status and time snapshot for each reservation create or lifecycle change. Admin history is role-gated, filterable, and paginated; admin analytics summarize bookings by status and resource type over a requested time interval.
- `FaultReportService` lets students and instructors report a room/equipment issue and read their own reports; admins can filter reports by status and transition them through the existing lifecycle. Authorization uses the persisted role, and report status changes lock the report row.
- Local configuration now defaults to an in-process Spring application and file-backed H2 profile, disables SQL init/logging/H2 console, supports environment-configured local database location/credentials, and provides an isolated in-memory test profile.

## Contributor allocation and commit plan

The scope is local-only: JavaFX calls Spring services in-process with local H2. REST/LAN/internet work is excluded unless the requirement changes.

| Commit | Contributor | Backend scope |
| --- | --- | --- |
| 1 of 15 | `nardiye` | Add laboratory instructor assignment schema and mapping |
| 2 of 15 | `nardiye` | Add admin-gated lab assignment operations and tests |
| 3 of 15 | `nardiye` | Document room and lab workflows |
| 4 of 15 | `Nati874` | Add process-local authenticated session |
| 5 of 15 | `Nati874` | Connect JavaFX login to local session state |
| 6 of 15 | `Nati874` | Grant reservation permissions to students and instructors |
| 7 of 15 | `nardiye` | Add locking repositories and persisted-role permissions |
| 8 of 15 | `nardiye` | Implement transactional reservation workflows |
| 9 of 15 | `nardiye` | Apply reservations to resource availability |
| 10 of 15 | `nardiye` | Add reservation event schema and mappings |
| 11 of 15 | `nardiye` | Record reservation lifecycle events and admin history |
| 12 of 15 | `nardiye` | Add admin reservation analytics |
| 13 of 15 | `Nati874` | Implement fault-report workflows and role policy |
| 14 of 15 | `Nati874` | Harden local/test profiles and datasource settings |
| 15 of 15 | `Nati874` | Update progress and local setup documentation |

This assigns 9/15 commits (60%) to `nardiye` and 6/15 (40%) to `Nati874`. The same single push account is used for the published branch; commit authorship uses the specified contributor names and emails. Do not stage `docs/collaborators.txt` or generated `out/`.

## Earlier roadmap (superseded by the current verification)

1. Connect room, reservation, history, analytics, and fault-report operations to role-appropriate JavaFX screens.
2. Complete end-to-end and concurrency verification, including a real legacy-database backup-copy migration test.
3. Confirm longer-term policy choices for reservation approvals, no-shows, utilization hours, and fault-report resolution responsibilities.

## Progress log

- **2026-12-20 — Started login integration:** The UI previously performed only local input validation and displayed a placeholder. `AuthService.login` already checks persisted credentials and returns the persisted person's role.
- **2026-12-20 — Connected the login form:** The JavaFX app now starts a non-web Spring context and obtains `AuthService`; credential checks run off the UI thread, invalid credentials get a generic message, unexpected backend failures are logged and surfaced, instructor selection is checked against the persisted role, and the context closes with the UI. Verification is pending.
- **2026-12-20 — Verified login integration:** All 21 Maven tests pass. A JavaFX screenshot smoke test starts the app with an isolated in-memory H2 database, applies migrations, renders the login screen, and shuts down the Spring context. Invalid-credential UI behavior is backed by the existing `AuthServiceTest`; no default account is added.

## Historical notes

- Keep Flyway as the schema owner and Hibernate in validation mode.
- The login screen has an instructor checkbox; authenticated role must come from the persisted account, never from that UI selection.
- No default/test account is provisioned for interactive login; use an existing account in the local database.
- The JavaFX app calls Spring services directly in-process; do not add REST endpoints for the selected local-only scope.
- Fault-report backend operations are implemented; end-user/admin JavaFX screens and post-login navigation are still missing.
- The original proposal PDF was not text-extractable with the available local tools. Confirm unresolved fault-report and reservation policy details against the proposal.
- **2026-12-25 — Expanded the backend history to 15 commits:** Split each of the five feature batches into three focused commits, preserving all code and tests. The resulting author distribution is 9 commits for `nardiye` and 6 for `Nati874`.
- **2026-12-25 — Room and identity milestones:** Commits 1–3 add lab assignment; commits 4–6 add process-local session state and role permissions.
- **2026-12-25 — Reservation and audit milestones:** Commits 7–9 add reservation workflows and availability checks; commits 10–12 add reservation audit history and analytics.
- **2026-12-25 — Fault-report and configuration milestone:** Commits 13–15 add fault-report operations, local/test configuration, and progress/setup documentation. Full Maven suite passes with 52 tests. JavaFX navigation/screens remain separate follow-on work.
- **2026-12-27 — Login authorization and password recovery:** Successful login now opens an authenticated landing screen based on the saved account type, lists permissions resolved from the persisted role, and provides sign-out. Added verified current-password changes and administrator-authenticated recovery through the login link; backend services continue to enforce each permission. Full Maven suite passes with 54 tests; interactive JavaFX flows still need a manual smoke test.
