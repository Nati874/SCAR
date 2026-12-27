package com.scar.ui;

import com.scar.model.Admin;
import com.scar.model.Computer;
import com.scar.model.Laboratory;
import com.scar.model.LectureRoom;
import com.scar.repository.PersonRepository;
import com.scar.model.ReservationStatus;
import com.scar.model.Student;
import com.scar.repository.RoomRepository;
import com.scar.service.AuthService;
import com.scar.service.FacilityService;
import com.scar.service.FaultReportService;
import com.scar.service.ReservationService;
import com.scar.service.UserSession;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

// Run separately with mvn -Dtest=StudentDashboardIT test on a graphical desktop.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:student_ui;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class StudentDashboardIT {
    @Autowired private AuthService auth;
    @Autowired private FacilityService facilities;
    @Autowired private FaultReportService faults;
    @Autowired private ReservationService bookings;
    @Autowired private UserSession session;
    @Autowired private RoomRepository rooms;
    @Autowired private PersonRepository people;
    private StudentDashboard dashboard;
    private Stage stage;

    @Test
    void studentCanManageBookingsReportFaultsAndEditTheirAccount() throws Exception {
        String password = "student test password";
        Student student = new Student("Test", null, "Student", null, "ui@example.edu", "UI-1", 1, "IT");
        auth.registerUser(student, password);
        session.signIn(auth.login(student.getEmail(), password));
        Admin admin = people.save(new Admin("Test", null, "Admin", null, "admin@example.edu", "UI-A"));
        rooms.save(new LectureRoom("Studio 204", "North"));
        AtomicBoolean returned = new AtomicBoolean();
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            fx(() -> {
                stage = new Stage();
                stage.setOpacity(0);
                dashboard = new StudentDashboard(session, facilities, bookings, faults, auth, () -> returned.set(true));
                stage.setScene(new Scene(dashboard, 900, 680));
                stage.show();
                return null;
            });
            click("Reserve");
            waitForLabel("Studio 204");
            fx(() -> {
                TextField search = (TextField) dashboard.lookup(".text-field");
                search.setText("missing resource");
                assertFalse(hasLabel("Studio 204"));
                search.setText("north");
                return null;
            });
            waitForLabel("Studio 204");
            confirm("Reserve", "Reserve");
            waitForLabel("Reserved");
            long id = bookings.getMyReservationSummaries(student).get(0).reservationId();
            waitForLabel("Reservation #" + id + " saved.");
            click("Home");
            waitForLabel("1 upcoming");
            click("My Reservations");
            waitForLabel("Reserved");
            confirm("Reschedule", "Save changes");
            waitForLabel("Studio 204 reservation updated.");
            assertEquals(LocalDate.now().plusDays(3), bookings.getMyReservationSummaries(student)
                    .get(0).startTime().toLocalDate());
            confirm("Check in", "Check in");
            waitForLabel("Checked in");
            confirm("Check out", "Check out");
            waitForLabel("Checked out");
            assertEquals(ReservationStatus.CHECKED_OUT, bookings.getMyReservationSummaries(student).get(0).status());

            click("Reserve");
            waitForLabel("Available resources  \u00b7  1");
            confirm("Reserve", "Reserve");
            waitForLabel("Reserved");
            confirm("Cancel booking", "Cancel booking");
            waitUntil(() -> button("Cancel booking") == null);
            assertTrue(bookings.getMyReservationSummaries(student).stream()
                    .anyMatch(item -> item.status() == ReservationStatus.CANCELLED));

            click("Report Fault");
            waitForLabel("My reports");
            fx(() -> {
                dashboard.lookupAll(".combo-box").stream().map(ComboBox.class::cast)
                        .filter(box -> "Room or equipment with the fault".equals(box.getAccessibleText()))
                        .findFirst().orElseThrow().getSelectionModel().selectFirst();
                ((TextArea) dashboard.lookup(".text-area")).setText("Broken light in the studio");
                return null;
            });
            click("Submit report");
            waitForLabel("Broken light in the studio");
            assertEquals(1, faults.getMyReportSummaries(student).size());
            var report = faults.getAdminReports(admin).get(0).summary();
            assertEquals("Broken light in the studio", report.details());
            faults.startWork(admin, report.reportId());
            click("Refresh reports");
            waitForLabel("In progress");
            faults.resolve(admin, report.reportId());
            click("Refresh reports");
            waitForLabel("Resolved");

            var lab = rooms.save(new Laboratory("Networks lab", "North"));
            facilities.addComputer(admin, lab.getRoomId(), new Computer("Desktop 12", "Test", true, null));
            click("Reserve");
            waitForLabel("Desktop 12");
            fx(() -> {
                ((TextField) dashboard.lookup(".text-field")).setText("Desktop 12");
                return null;
            });
            waitUntil(() -> !hasLabel("Studio 204"));
            confirm("Reserve", "Reserve");
            waitForLabel("Reserved");
            waitForLabel("Desktop 12");
            assertEquals(3, bookings.getMyReservationSummaries(student).size());
            click("Profile");
            waitForLabel("Account security");
            fx(() -> {
                dashboard.lookupAll(".text-field").stream().map(TextField.class::cast)
                        .filter(field -> student.getEmail().equals(field.getText())).findFirst().orElseThrow()
                        .setText("new-ui@example.edu");
                dashboard.lookupAll(".password-field").stream().map(PasswordField.class::cast)
                        .filter(field -> field.getPromptText().startsWith("Confirm changes")).findFirst()
                        .orElseThrow().setText(password);
                return null;
            });
            click("Save changes");
            waitForLabel("Profile saved. Use this email to sign in.");
            assertEquals(student.getUserID(), auth.login("new-ui@example.edu", password).getUserID());
            String newPassword = "updated test password";
            fx(() -> {
                for (Node node : dashboard.lookupAll(".password-field")) {
                    PasswordField field = (PasswordField) node;
                    if (field.getPromptText().equals("Your current password")) field.setText(password);
                    if (field.getPromptText().equals("12 to 1024 characters")
                            || field.getPromptText().equals("Repeat the new password")) field.setText(newPassword);
                }
                return null;
            });
            click("Change password");
            waitForLabel("Password changed.");
            assertEquals(student.getUserID(), auth.login("new-ui@example.edu", newPassword).getUserID());
            click("Log out");
            click("Sign out");
            waitUntil(returned::get);
            assertFalse(session.isSignedIn());

            // Start a fresh dashboard. None of the first dashboard's cached lists are reused.
            session.signIn(auth.login("new-ui@example.edu", newPassword));
            fx(() -> {
                dashboard = new StudentDashboard(session, facilities, bookings, faults, auth, session::signOut);
                stage.setScene(new Scene(dashboard, 900, 680));
                return null;
            });
            waitForLabel("1 upcoming");
            waitForLabel("0 open");
            click("My Reservations");
            waitForLabel("Desktop 12");
            waitForLabel("Checked out");
            waitForLabel("Reserved");
            click("Cancelled");
            waitForLabel("Studio 204");
            click("Report Fault");
            waitForLabel("Broken light in the studio");
            waitForLabel("Resolved");
        } finally {
            fx(() -> {
                if (stage != null) stage.close();
                return null;
            });
            Platform.exit();
        }
    }

    private Button button(String title) {
        return dashboard.lookupAll(".button").stream().filter(Button.class::isInstance)
                .map(Button.class::cast).filter(b -> title.equals(b.getText()) && !b.isDisabled())
                .reduce((first, last) -> last).orElse(null);
    }

    private void click(String title) throws Exception {
        waitUntil(() -> button(title) != null);
        fx(() -> {
            button(title).fire();
            return null;
        });
    }

    private void confirm(String title, String accept) throws Exception {
        waitUntil(() -> button(title) != null);
        Platform.runLater(() -> button(title).fire());
        waitUntil(() -> {
            for (Window window : Window.getWindows()) {
                if (window == stage || !window.isShowing()) continue;
                Node root = window.getScene().getRoot();
                for (Node node : root.lookupAll(".button")) {
                    if (node instanceof Button control && accept.equals(control.getText())) {
                        if (root.lookup(".date-picker") instanceof DatePicker date) {
                            date.setValue(LocalDate.now().plusDays(3));
                        }
                        control.fire();
                        return true;
                    }
                }
            }
            return false;
        });
    }

    private boolean hasLabel(String text) {
        return dashboard.lookupAll(".label").stream()
                .anyMatch(node -> node instanceof Label label && text.equals(label.getText()) && !label.isDisabled());
    }

    private void waitForLabel(String text) {
        await().alias(text).atMost(12, TimeUnit.SECONDS).until(() -> fx(() -> hasLabel(text)));
    }

    private void waitUntil(BooleanSupplier check) {
        await().atMost(12, TimeUnit.SECONDS).until(() -> fx(check::getAsBoolean));
    }

    private <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(5, TimeUnit.SECONDS);
    }
}
