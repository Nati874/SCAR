# Front-end progress

## Current status

SCAR's current front end is a JavaFX desktop application. The dashboard look and feel is guided by `docs/ui_template/student_dashboard.png`; the login reference is `docs/ui_template/login_screen.png`. These images are design references, not a separate web front end.

- **Student dashboard:** The planned student sections are connected. Remaining verification is listed in the roadmap.
- **Administrator dashboard:** User provisioning, reservation history, analytics, inventory, lab assignments and fault management are connected.
- **Verification:** The Java 21 build passed 64 tests with the instructor JavaFX test enabled. The separate admin integration test covers first sign-in for both roles. Keyboard accessibility and cross-size checks remain manual.

| Area | Status | Notes |
| --- | --- | --- |
| Login screen | Done | JavaFX form calls the existing authentication service. The refreshed design uses `src/main/resources/images/login-sidebar-illustration.png` and `src/main/resources/images/login-sidebar-gradient.png`; its reference is `docs/ui_template/login_screen.png`. |
| Authenticated landing and sign out | Done | Successful login shows the persisted account role and backend-resolved permissions; Sign Out clears `UserSession` and returns to login. |
| Instructor dashboard home | Done | Instructor sign-in opens the Glacial Indifference dashboard matching `Instructor.pdf`. It features an animated expandable/collapsible sidebar (`Home`, `Report Fault`, `Issue History`, `Reservation`, `My reserve`, `My room`, `Sign out`), `#2A3748` frame, `#F3F5F9` rounded main surface, hero section with `Go to Room`, and three `#FF7A7A` action cards (`Check Equipments`, `Schedule`, `Report`) using the supplied illustrations. |
| Instructor workflows | Connected | Assigned labs, searchable inventory, scheduling, personal reservation actions, reporting, issue tracking and verified password changes. |
| Student dashboard shell | Done | Authenticated home summaries, illustrated section headers, toolbar search and profile shortcuts. |
| My Reservations panel | Connected | Status filters and dated cards include cancel, reschedule, check-in and check-out actions for eligible bookings. |
| Reserve a space | Connected | Time-specific availability, type filters, confirmation and persisted room and equipment bookings. |
| Report a fault | Connected for students and instructors | Loads persisted room/equipment choices, submits through `FaultReportService`, and displays each user's report history. Instructor preview is read-only. |
| Student profile | Connected | Verified name and email updates, password changes and session refresh. |
| Sign out | Done for authenticated flow | Clears `UserSession` and returns to login; the separate dashboard preview still has its own close-only confirmation. |
| Search | Connected | Instructors press Enter to search the facility catalog. Students press Enter to open Reserve and filter availability by name, type or location. |
| Backend data and actions | Connected | Student, instructor and administrator screens use the Spring services. |
| UI verification | In progress | Student preview layouts checked at 900 × 680. Full keyboard and display scaling checks remain. |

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

- **Home** keeps the navy frame, classroom illustration, coral shortcut and summary cards. The illustration scales to fit narrow windows. The next reservation and counts come from the student's bookings and reports.
- **Reserve** shows available rooms and equipment for the selected date and half-hour times. The start must be in the future. Press Enter in the toolbar to open the catalog, then type to filter by name, category or location. Confirm a booking to open My Reservations.
- **My Reservations** shows dates, locations, time ranges and status badges. Filter by All, Upcoming, Checked in, Past or Cancelled. A reserved slot that has not ended allows rescheduling, cancellation and check-in. A checked-in booking allows check-out. The service verifies ownership and conflicting times.
- **Report Fault** shows a resource selector, description counter and newest-first report history. The form accepts 10 to 1000 characters. Reports show Open, In progress or Resolved.
- **Profile** displays student ID, major and year. First name, last name and sign-in email changes require the current password. Students can also change their password. The toolbar avatar and settings button both open this screen.
- **Log out** offers a choice to stay signed in or clear the session and return to login. The standalone preview closes without writing to the database.

### Student verification

Run `mvn "-Dtest=StudentDashboardIT" test` on a graphical desktop with Java 21. The test creates an isolated H2 database, signs a test student into the session and exercises the JavaFX controls. It starts after login. The default Maven suite includes `StudentProfileTest` for persistence, email uniqueness, invalid input and credential checks.

For design review, launch `StudentDashboardApp` with `--section=home`, `--section=reserve`, `--section=reservations`, `--section=report_fault`, `--section=profile` or `--section=log_out`. Add `--screenshot target/student.png` to capture the selected view. This preview uses session-only data. Use the normal login for persisted changes and password controls.

## Instructor dashboard

- Instructor sign-in opens the role-specific home screen aligned with the `Instructor.pdf` layout: `#2A3748` outer background, `#F3F5F9` rounded main panel, `#FF7A7A` action cards, `Bodoni Moda` wordmark, and explicit `Glacial Indifference` regular/bold faces.
- The sidebar smoothly animates between expanded and collapsed states (width, label fade, and rotating chevron in the white circular toggle button) and lists `Home`, `Report Fault`, `Issue History`, `Reservation`, `My reserve`, `My room`, and `Sign out`.
- The top-right toolbar provides an underlined search input (press Enter to search facilities), a settings icon button, and a circular initials avatar.
- The home screen includes the greeting hero (`Welcome <firstName>!`, subtitle, copy, and `Go to Room` button) with `instructor-secure-data.png`, plus three coral feature cards (`Check Equipments`, `Schedule`, `Report`) backed by `instructor-chemistry-lab.png`, `instructor-time-management.png`, and `instructor-maintenance.png`.
- My room shows assigned laboratories and their equipment. Settings shows account details and verifies the current password before changes.
- Reservation checks room, laboratory or equipment availability for a future same-day interval. My reserve filters by status and permits rescheduling, confirmed cancellation, check-in and check-out according to the saved state. The reservation service enforces ownership and conflicts.
- Report Fault submits room or equipment issues. Issue History filters the instructor's reports by maintenance status. Administration and utilization reports remain admin-only.
- `InstructorDashboardApp` supports `--name`, `--section`, `--collapsed`, and `--screenshot` preview flags for visual verification.

### Instructor section design

- The home layout stays unchanged. The other six pages use the bundled Glacial Indifference regular and bold faces, navy actions, coral focus indicators, soft coral or blue illustrated headers and white cards on the dashboard surface. Shared styles live in `src/main/resources/instructor-pages.css`.
- Reservation uses the supplied `images/Lesson-rafiki.png` with a single row for date and times. My reserve uses the time-management illustration. My room, Report Fault, Issue History and Settings reuse the lab, maintenance, study and secure-data illustrations.
- The list pages pair filters with headings and show status in labeled badges. Empty lists explain how to find or add records. Settings keeps field labels visible during entry and places the two new-password fields side by side.

### Instructor verification

Run `mvn "-Dtest=InstructorLoginIT" test` separately on a graphical desktop. It uses a hidden JavaFX stage with the real login form, Spring services and an isolated H2 instructor account. It checks invalid credentials, instructor routing, password validation, current-password verification, successful change, sign-out, cleared session and fields, old password rejection and sign-in with the new password.

Run `mvn "-Dscar.fx=true" test` on a JavaFX-capable desktop to include the control-level workflow test. The catalog assignment test runs by default. Both use the test profile with an isolated in-memory H2 database. The standalone dashboard preview is read-only. Open the main application with an instructor account for persisted changes.

The available design references were the existing instructor home, the layout notes above and the shared dashboard template. The separate `Instructor.pdf` referenced in earlier entries was absent from the repository.

## Administrator dashboard

Run `mvn javafx:run` and sign in as an existing administrator to manage persistent data. The **SCAR Admin Preview** configuration and `mvn javafx:run "-Djavafx.mainClass=com.scar.ui.AdminDashboardApp"` use a fresh in-memory database. Preview accounts disappear when the window closes. Password resets need the authenticated dashboard.

### Create accounts

Open **Users** and select **Create an account** for one student or instructor. For a batch, open **Import accounts from CSV**, select **Save template**, fill the file, then select **Choose CSV**. Use one account per line in UTF-8 with this header.

```csv
role,user_id,first_name,last_name,email,year,major,temporary_password
```

- Use `Student` with a positive academic year and major, or `Instructor` with both columns left empty. Keep the commas for empty columns. The [blank import template](account-import-template.csv) includes the required header. Preserve leading zeros in IDs.
- Use unique IDs and email addresses. Quote values containing commas and double embedded quotes. A malformed row or duplicate rolls back the whole import. Fix the reported row and retry.
- Set a unique temporary password of 12 to 1024 characters per account. The CSV contains readable passwords. Keep it private, deliver each password separately, and remove the file when no longer needed. SCAR does not send email.
- The first successful credential check opens a password form. A session starts only after the user chooses and confirms a different password. Cancelling leaves the temporary password in effect. **Reset password** requires the administrator's password and repeats this flow.
- Migration V7 leaves existing credentials unchanged until reset. V8 adds optional room capacity and features.

### Reports and facilities

**Overview > Dates** counts reservations by scheduled start date, including both selected dates. **History** filters recorded events by the date of the action, the acting user's ID, reservation number and event type. Bookings made before event logging began may have incomplete history. **History** and **Fault reports** export all matching pages to CSV.

**Rooms** includes seats and features. **Assignments** links an available instructor to a vacant laboratory. **Equipment** allows name, model and status edits. Removal requires confirmation and is blocked when a reservation or fault report references the equipment.

Run `mvn "-Dtest=AdminLoginIT" test` on a JavaFX desktop to exercise admin actions and first sign-in for both roles against isolated H2 data.

## Front-end roadmap

1. Check keyboard navigation, focus visibility and scaling at different desktop resolutions.
2. Test simultaneous bookings with separate accounts.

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
- **2026-12-27:** Passed the signed-in instructor to the dashboard. Added a read-only catalog projection to resolve lab assignments and equipment locations inside a transaction. Connected My room, facility filters, toolbar search and Settings with password confirmation, background loading, validation and error feedback. Preview uses labeled sample data with saving disabled. Compiled in an isolated Java 21 build against committed student sources while concurrent student edits were in progress.
- **2026-12-27:** Compiled the booking changes and inspected Reserve and My Reservations at 900 × 680 in the standalone JavaFX preview. Shortened the type filter and adjusted field widths to keep the selected option visible.
- **2026-12-27:** Connected instructor Report Fault to persisted room and equipment choices. Added required selection and 1 to 2000 character validation, saved report ID feedback, and Issue History with personal report details, dates and status filters. Added read-only sample history. Compiled with Java 21 and checked the JavaFX fault form screenshot at 1152 x 606.
- **2026-12-27:** Replaced the last instructor placeholders with scheduling and personal booking cards. Added strict 24-hour time validation, automatic invalidation of stale choices, availability lookup with location details, persisted reservations, status filters and lifecycle actions. Fixed search result punctuation and feedback visibility. Verified compilation and the JavaFX booking screen at 1152 x 606.
- **2026-12-27:** Added InstructorPagesTest for lab assignment isolation and equipment locations, plus an opt-in JavaFX test for availability, booking, rescheduling, check-in, check-out, confirmed cancellation, missing fault details, submission and history. Ran the complete Maven suite on Java 21 with JavaFX enabled. All 61 tests passed with zero skips. Full login-to-dashboard interaction and password changes were not exercised through the UI.
- **2026-12-27:** Finished profile and password changes, fault history, and sign-out. Added password-verified edits to the signed-in student account, background service calls and validation feedback. Inspected all six preview screens at 900 × 680 and corrected classroom illustration scaling.
- **2026-12-27:** Ran the student JavaFX integration test with the regular suite on Java 21. Of 62 tests, 61 passed, none failed and the opt-in instructor UI test was skipped. StudentDashboardIT verified search, room booking, rescheduling, check-in, check-out, cancellation, fault submission, email and password changes, and sign-out against isolated H2 data.
- **2026-12-27:** Added the original PNGs to `src/main/resources/images`. Reserve uses `Laboratory-rafiki.png`, My Reservations uses `Studying-rafiki.png` and Profile uses `Studying-bro.png`. JavaFX loads the header images at twice their display width and preserves their proportions. Confirmed all three layouts at 900 × 680 and reran `StudentDashboardIT` successfully on Java 21. Home keeps its classroom illustration.
- **2026-12-27:** Separated login window setup from launch parameters so tests can supply a test context. Enabled Enter to submit login and password confirmation. Settings now validates length, matching confirmation and a different new password before clearing the fields. Added explicit success guidance. InstructorLoginIT passed the full login, password change and re-login sequence on Java 21.
- **2026-12-27:** Restyled all six instructor sections with illustrated headers, Glacial Indifference, rounded controls, focus and hover states, status badges, empty-state guidance and updated form layouts. Added the supplied Lesson-rafiki artwork and reused the home font loader after a URL-based load failed on Windows. Inspected all six previews at 1152 x 606. Re-ran the 61-test Maven suite and separate InstructorLoginIT after styling. Both passed without skips.
