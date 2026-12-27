# Front-end progress

## Current status

SCAR's current front end is a JavaFX desktop application. The dashboard look and feel is guided by `docs/ui_template/student_dashboard.png`; the login reference is `docs/ui_template/login_screen.png`. These images are design references, not a separate web front end.

- **Overall estimate:** approximately 60% of the scoped front-end experience is implemented; this is a qualitative feature-scope estimate, not a measured metric.
- **Verification:** all 44 Java sources compile; all 57 existing tests pass with the bundled Java 21 runtime. Interactive JavaFX flows and accessibility/responsive checks remain to be smoke-tested.

| Area | Status | Notes |
| --- | --- | --- |
| Login screen | Done | JavaFX form calls the existing authentication service. The refreshed design uses `src/main/resources/images/login-sidebar-illustration.png` and `src/main/resources/images/login-sidebar-gradient.png`; its reference is `docs/ui_template/login_screen.png`. |
| Authenticated landing and sign out | Done | Successful login shows the persisted account role and backend-resolved permissions; Sign Out clears `UserSession` and returns to login. |
| Instructor dashboard home | Done | Instructor sign-in opens the Glacial Indifference dashboard matching `Instructor.pdf`. It features an animated expandable/collapsible sidebar (`Home`, `Report Fault`, `Issue History`, `Reservation`, `My reserve`, `My room`, `Sign out`), `#2A3748` frame, `#F3F5F9` rounded main surface, hero section with `Go to Room`, and three `#FF7A7A` action cards (`Check Equipments`, `Schedule`, `Report`) using the supplied illustrations. |
| Student dashboard shell | Done | Sidebar navigation, toolbar, home/welcome content, sample reservation/status cards, and classroom illustration are in place. |
| My Reservations panel | Connected | Status filters and dated cards include cancel, reschedule, check-in and check-out actions for eligible bookings. |
| Reserve a space | Connected | Time-specific availability, type filters, confirmation and persisted room and equipment bookings. |
| Report a fault | Done for students | Loads persisted room/equipment choices, submits through `FaultReportService`, and displays the student's report history; the standalone preview remains session-only. |
| Student profile | In progress | Editable session-only name/email preview with validation; not connected to an authenticated account or persistent profile. |
| Sign out | Done for authenticated flow | Clears `UserSession` and returns to login; the separate dashboard preview still has its own close-only confirmation. |
| Search | Connected for students | Press Enter to open Reserve. Filter the available catalog by name, type or location as you type. |
| Backend data and actions | In progress | Student reservation, facility-availability, and fault-report flows are connected; instructor/admin workflow screens and remaining account data are not. |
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

- The home screen, reservation history/booking, and fault-report student flows are implemented; profile editing remains session-only and instructor sections are still previews.
- The home classroom illustration has been refreshed from the supplied image. `docs/ui_template/student_dashboard.png` records the new dashboard design reference.
- The dashboard frame matches the sidebar's navy, while its inset main panel uses `#F3F5F9` with rounded corners.
- Reserve loads room/equipment availability for the selected time, validates the requested interval, and persists student bookings; the standalone preview constructor retains its labeled sample flow.
- Report Fault loads persisted facilities, validates issue details, submits through the backend, and refreshes the student's saved report history; the standalone preview constructor retains its labeled session-only flow.
- Profile presents the student preview identity and allows validated display-name/email edits for the current dashboard session.
- Authenticated Log out clears the session and returns to login; the separate preview app keeps its animated stay/close confirmation.
- The authenticated My Reservations panel shows persisted reservation details and status; the standalone preview uses sample upcoming, completed, and cancelled reservations.
- All, Upcoming, and Past filters update the visible list. Authenticated summary counts derive from saved reservations; preview counts derive from sample records.
- Preview content is explicitly labeled so it is not mistaken for persisted user data. The authenticated UI creates reservations but does not yet expose cancellation, rescheduling, check-in, or check-out actions.

## Instructor dashboard home

- Instructor sign-in opens the role-specific home screen aligned with the `Instructor.pdf` layout: `#2A3748` outer background, `#F3F5F9` rounded main panel, `#FF7A7A` action cards, `Bodoni Moda` wordmark, and explicit `Glacial Indifference` regular/bold faces.
- The sidebar smoothly animates between expanded and collapsed states (width, label fade, and rotating chevron in the white circular toggle button) and lists `Home`, `Report Fault`, `Issue History`, `Reservation`, `My reserve`, `My room`, and `Sign out`.
- The top-right toolbar provides an underlined search input (with honest not-yet-connected feedback), a settings icon button, and a circular initials avatar.
- The home screen includes the greeting hero (`Welcome <firstName>!`, subtitle, copy, and `Go to Room` button) with `instructor-secure-data.png`, plus three coral feature cards (`Check Equipments`, `Schedule`, `Report`) backed by `instructor-chemistry-lab.png`, `instructor-time-management.png`, and `instructor-maintenance.png`.
- All five non-home sidebar destinations and `Settings` render styled placeholders ready to be implemented section by section.
- `InstructorDashboardApp` supports `--name`, `--section`, `--collapsed`, and `--screenshot` preview flags for visual verification.

## Front-end roadmap

1. Confirm the dashboard template and supported window-size/accessibility expectations.
2. Complete reservation loading/empty/error states and connect lifecycle actions such as cancellation and rescheduling.
3. Finish the student space catalog and reservation flow, including end-to-end UI verification.
4. Persist student profile changes and complete remaining fault-report UI states.
5. Connect instructor/admin users to role-appropriate reservation, facility, history, analytics, and fault-report screens.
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
- **2026-12-27:** Aligned the instructor dashboard home layout, sidebar items, active pill styling, toolbar, bold Glacial Indifference typography, vertical fit, and four supplied illustrations with `Instructor.pdf`, and added preview flags (`--name`, `--section`, `--collapsed`) for expanded/collapsed screenshot checks.
- **2026-12-27:** Connected authenticated students to persisted reservation history, time-slot availability and bookings, facility choices, and fault-report submission/history. Updated status estimates and verified all Java sources compile and all 57 tests pass on Java 21; interactive JavaFX verification remains.
- **2026-12-27:** Added illustrated student section headers using the existing campus artwork, with distinct preview labels for standalone launches. Preview individual screens with `--section=reserve`, `reservations`, `report_fault`, `profile` or `log_out` on StudentDashboardApp. Kept the home layout intact.
- **2026-12-27:** Connected search to time-specific availability, added same-day future slots, booking confirmation, dated reservation cards, status filters and persisted reschedule, cancel, check-in and check-out actions. Home and reservation queries now run on background tasks.
- **2026-12-27:** Compiled the booking changes and inspected Reserve and My Reservations at 900 × 680 in the standalone JavaFX preview. Shortened the type filter and adjusted field widths to keep the selected option visible.
