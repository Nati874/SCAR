# Front-end progress

## Current status

SCAR's current front end is a JavaFX desktop application. The dashboard look and feel is guided by `docs/ui_template/student_dashboard.png`; the login reference is `docs/ui_template/login_screen.png`. These images are design references, not a separate web front end.

| Area | Status | Notes |
| --- | --- | --- |
| Login screen | Done | JavaFX form calls the existing authentication service. The refreshed design uses `src/main/resources/images/login-sidebar-illustration.png` and `src/main/resources/images/login-sidebar-gradient.png`; its reference is `docs/ui_template/login_screen.png`. |
| Authenticated landing and sign out | Done | Successful login shows the persisted account role and backend-resolved permissions; Sign Out clears `UserSession` and returns to login. |
| Instructor dashboard home | Done | Instructor sign-in opens the Glacial Indifference dashboard. Its sidebar expands and contracts with an animation; the home view uses clearly labeled sample metrics and the supplied illustrations. |
| Student dashboard shell | Done | Sidebar navigation, toolbar, home/welcome content, sample reservation/status cards, and classroom illustration are in place. |
| My Reservations panel | In progress | Panel layout, sample reservation cards, summary counts, and All/Upcoming/Past filters are implemented. Values are preview-only and are not loaded from the backend. |
| Reserve a space | In progress | Filterable sample room/equipment catalog with date/time selection and session-only booking previews; no backend persistence. |
| Report a fault | In progress | Room/equipment selector, description validation, confirmation, and session-only preview history; not submitted to the backend. |
| Student profile | In progress | Editable session-only name/email preview with validation; not connected to an authenticated account or persistent profile. |
| Sign out | In progress | The authenticated login flow now clears `UserSession` and returns to login. The separate dashboard preview still has its own close-only confirmation. |
| Search | To do | Search rooms and equipment when the catalog is connected; the current toolbar only shows a not-yet-connected message. |
| Backend data and actions | To do | Replace dashboard samples with authenticated reservation, catalog, and fault-report data and connect supported actions. |
| UI verification | To do | Exercise navigation and common/empty/error states, keyboard access, smaller supported window sizes, and JavaFX startup in the target environment. |

## Login screen update

- The sidebar combines the uploaded transparent sign-in illustration with the uploaded blue-green gradient, stretches the background across the panel, and clips the inset panel to rounded corners. The SCAR wordmark sits beneath the artwork.
- The form uses Glacial Indifference and follows the uploaded reference's "Hello Again" / "Let's Get Started" hierarchy, with placeholder-only field labels and a Reset Password link. Email/password validation and authentication feedback remain; local recovery requires an administrator to authenticate and set a temporary password because this offline app has no email/OTP service.
- After successful authentication, the main application shows the person's persisted role and allowed actions, plus a verified current-password change flow. Sign Out clears the process-local session and returns to the login form.
- The SCAR wordmark uses the requested four-color sequence. Bodoni FLF is not bundled because its available license is personal-use only; the bundled Bodoni Moda face is an OFL-licensed Bodoni-style substitute.
- The login window is divided into equal-width columns, with the form centered in the right column and "Hello Again" set in the bundled Glacial Indifference Bold face.
- Right-side form content is center-aligned. The left panel has a small outer margin and rounded corners.
- The login page background uses the dashboard's specified `#F3F5F9` main-section color.
- `docs/ui_template/login_screen.png` contains the uploaded complete login design reference; the two sidebar source images are stored in `src/main/resources/images/`.

## Delivered in the student dashboard

- The home screen is implemented; other navigation items were initially placeholder previews.
- The home classroom illustration has been refreshed from the supplied image. `docs/ui_template/student_dashboard.png` records the new dashboard design reference.
- The dashboard frame matches the sidebar's navy, while its inset main panel uses `#F3F5F9` with rounded corners.
- Reserve offers resource-type filtering, sample room/equipment cards, validated date/time selection, and a session-only preview reservation that appears in My Reservations.
- Report Fault has room/equipment selection, a validated issue description, animated confirmation feedback, and session-only report history; submissions are not sent to facilities staff.
- Profile presents the student preview identity and allows validated display-name/email edits for the current dashboard session.
- Log out presents an animated confirmation with stay/close actions; closing exits the preview app and does not claim to clear an authenticated session.
- The My Reservations panel now shows upcoming, completed, and cancelled sample reservations, including resource, location, date/time, and status.
- All, Upcoming, and Past filters update the visible list. Summary counts are derived from the same sample records.
- Sample content is explicitly labeled so it is not mistaken for persisted user data. The panel does not claim to create, cancel, or modify actual reservations.

## Instructor dashboard home

- Instructor sign-in opens the role-specific home screen with an animated expandable/collapsible navy sidebar, coral active state, `#F3F5F9` content surface, and Glacial Indifference typography.
- The home screen contains an illustrative schedule, sample summary counts, and quick-access links. These values are preview-only and are not loaded from the backend.
- Supplied illustrations are stored in `src/main/resources/images/` as `instructor-maintenance.png`, `instructor-time-management.png`, `instructor-chemistry-lab.png`, and `instructor-secure-data.png`.
- Other instructor sidebar destinations are placeholders for the follow-up section work.

## Front-end roadmap

1. Confirm the dashboard template and supported window-size/accessibility expectations.
2. Complete the reservation panel states and connect it to authenticated backend data and actions when those contracts are available.
3. Implement the space catalog and reservation flow using the backend's availability and reservation rules.
4. Implement profile and fault-report screens alongside their agreed backend capabilities.
5. Connect authenticated users to the role-appropriate reservation, facility, history, analytics, and fault-report screens.
6. Connect toolbar search, loading/empty/error feedback, and user-facing validation to real data.
7. Verify end-to-end flows and update this document as features are delivered.

## Progress updates

- **2026-12-22:** Added a sample-data My Reservations panel with summary counts and All/Upcoming/Past filters. Backend persistence and reservation actions are not connected.
- **2026-12-26:** Updated the JavaFX login screen with the uploaded gradient sidebar and illustration, refreshed sign-in content/layout, and documented the new image assets and reference.
- **2026-12-26:** Centered the right-side login controls, moved field names into placeholders, replaced Instructor with Reset Password, and applied Glacial Indifference. Minimized the sidebar margin and applied the four requested wordmark colors; used the OFL-licensed Bodoni Moda font as a redistributable Bodoni-style substitute.
- **2026-12-27:** Split the login window into equal left/right columns and applied the explicit bold font face to "Hello Again."
- **2026-12-27:** Center-aligned the right-side form content and inset the full-bleed sidebar artwork within a subtly rounded panel.
- **2026-12-27:** Matched the login page background to the dashboard's `#F3F5F9` main-section color.
- **2026-12-27:** Replaced the home classroom illustration and refreshed the student-dashboard design reference.
- **2026-12-27:** Connected successful login to a role-aware authenticated landing screen; added persisted permission display, sign-out to login, current-password change, and administrator-verified local password recovery. The 54-test Maven suite passes; visual and interactive login-flow smoke testing remains.
- **2026-12-27:** Matched the dashboard frame to the sidebar, updated the main surface color, and added a rounded inset panel.
- **2026-12-27:** Added the Reserve section's filterable sample catalog, booking-time validation, and session-only reservation preview flow.
- **2026-12-27:** Added the Report Fault section's location selector, description validation, confirmation feedback, and session-only history.
- **2026-12-27:** Added the Profile section with validated, session-only display-name and email edits.
- **2026-12-27:** Replaced the Log out placeholder with an animated stay-or-close confirmation for the dashboard preview.
- **2026-12-27:** Added the instructor dashboard home, animated sidebar, supplied illustrations, and role-aware sign-in routing. The remaining instructor sections are reserved for follow-up work.
