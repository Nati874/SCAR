package com.scar;

import com.scar.model.Admin;
import com.scar.model.Computer;
import com.scar.model.FaultReportStatus;
import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.ResourceStatus;
import com.scar.model.TimeSlot;
import com.scar.repository.PersonRepository;
import com.scar.service.AdminAccounts;
import com.scar.service.AuthService;
import com.scar.service.AuthenticationException;
import com.scar.service.FacilityService;
import com.scar.service.FaultReportService;
import com.scar.service.ReservationService;
import com.scar.service.UserSession;
import com.scar.ui.AdminDashboard;
import com.scar.ui.InstructorDashboard;
import com.scar.ui.StudentDashboard;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

// Run separately on a graphical desktop with mvn -Dtest=AdminLoginIT test.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:admin_login;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class AdminLoginIT {
    @Autowired ConfigurableApplicationContext context;
    @Autowired UserSession session;
    @Autowired PersonRepository people;
    @Autowired AuthService auth;
    @Autowired FacilityService facilities;
    @Autowired FaultReportService faults;
    private Stage stage;

    @Test
    void manageCampusAndVerifyFirstLoginForBothRoles(@TempDir Path folder) throws Exception {
        Admin owner = people.save(new Admin("Test", null, "Owner", null, "owner@example.edu", "OWNER"));
        Admin admin = (Admin) auth.registerUser(new Admin("Sara", null, "Ahmed", null,
                "admin@example.edu", "ADMIN"), "admin test password", owner);
        Instructor teacher = people.save(new Instructor("Test", null, "Teacher", null, "test@example.edu", "INS"));
        var lab = facilities.addRoom(admin, new Laboratory("Networks", "West"));
        var device = facilities.addComputer(admin, lab.getRoomId(), new Computer("Desktop", "X", true, null));
        faults.reportEquipmentFault(teacher, device.getEquipmentId(), "Power button stuck");

        var tomorrow = LocalDateTime.now().plusDays(1);
        context.getBean(ReservationService.class).reserveRoom(teacher, lab.getRoomId(),
                new TimeSlot(tomorrow, tomorrow.plusHours(1)));
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            fx(() -> {
                stage = new Stage();
                stage.setOpacity(0);
                Main.LoginScreen login = new Main.LoginScreen();
                login.configure(context);
                login.show(stage);
                field("Email address").setText(admin.getEmail());
                field("Password").setText("admin test password");
                click("Sign In");
                return null;
            });
            ready("Welcome, Sara!");
            assertInstanceOf(AdminDashboard.class, fx(() -> stage.getScene().getRoot()));
            fx(() -> {
                click("Collapse sidebar");
                click("Expand sidebar");
                return null;
            });
            open("History", "Booked by Test Teacher");
            fx(() -> {
                field("Actor ID").setText("OTHER");
                click("Search");
                return null;
            });
            ready("No matching events.");
            open("Users", "User management");
            fx(() -> {
                stage.getScene().getRoot().lookupAll(".titled-pane").stream().map(TitledPane.class::cast)
                        .filter(pane -> pane.getText().equals("Create an account")).findFirst().orElseThrow().setExpanded(true);
                field("User ID").setText("NEW");
                field("First name").setText("New");
                field("Last name").setText("Student");
                field("Academic year").setText("2");
                field("Major").setText("Computing");
                field("Email address").setText("new@example.test");
                field("Temporary password").setText("temporary test password");
                field("Confirm temporary password").setText("temporary test password");
                click("Create account");
                return null;
            });
            ready("Temporary password");
            open("Assignments", "Lab assignments");
            fx(() -> {
                combo("Instructor for Networks").getSelectionModel().selectFirst();
                click("Assign lab");
                return null;
            });
            ready("Networks assigned");
            assertEquals("INS", facilities.assignments(admin).labs().get(0).teacher().id());
            open("Rooms", "Networks");
            fx(() -> {
                stage.getScene().getRoot().lookupAll(".titled-pane").stream().map(TitledPane.class::cast)
                        .filter(pane -> pane.getText().equals("Edit room")).findFirst().orElseThrow().setExpanded(true);
                return null;
            });
            fx(() -> {
                field("Block").setText("East");
                field("Capacity").setText("45");
                field("Features").setText("Projector and whiteboard");
                click("Save changes");
                return null;
            });
            ready("Networks updated");
            assertEquals("East", facilities.getRoom(admin, lab.getRoomId()).getBlock());
            assertEquals(45, facilities.getRoom(admin, lab.getRoomId()).getCapacity());
            assertEquals("Projector and whiteboard", facilities.getRoom(admin, lab.getRoomId()).getFeatures());
            open("Equipment", "Desktop");
            fx(() -> {
                combo("Resource status").getSelectionModel().selectLast();
                click("Save status");
                return null;
            });
            ready("Desktop updated");
            assertEquals(ResourceStatus.UNDER_MAINTENANCE, facilities.getEquipment(admin).get(0).getStatus());
            open("Fault reports", "Power button stuck");
            fx(() -> { click("Start work"); return null; });
            ready("In progress");
            fx(() -> { click("Mark resolved"); return null; });
            ready("Resolved on");
            assertEquals(FaultReportStatus.RESOLVED, faults.getMyReports(teacher).get(0).getStatus());
            open("Overview", "Welcome, Sara!");
            ready("0 unassigned");
            ready("1 in maintenance");
            ready("0 pending");
            Path csv = folder.resolve("instructors.csv");
            Files.writeString(csv, AdminAccounts.HEADER + "\nInstructor,T2,Hana,Test,hana@example.test,,,initial teacher password");
            context.getBean(AdminAccounts.class).importCsv(admin, csv);
            fx(() -> { click("Sign out"); return null; });
            assertFalse(session.isSignedIn());
            fx(() -> {
                field("Email address").setText("hana@example.test");
                field("Password").setText("initial teacher password");
                click("Sign In");
                return null;
            });
            ready("Choose your own password");
            assertFalse(session.isSignedIn());
            fx(() -> {
                field("New password").setText("teacher replacement password");
                field("Confirm new password").setText("teacher replacement password");
                click("Save and sign in");
                return null;
            });
            await().atMost(15, TimeUnit.SECONDS).until(() -> fx(() ->
                    stage.getScene().getRoot() instanceof InstructorDashboard));
            assertEquals("T2", session.currentUser().orElseThrow().getUserID());
            fx(() -> { click("Sign out"); return null; });
            assertFalse(session.isSignedIn());
            fx(() -> {
                field("Email address").setText("new@example.test");
                field("Password").setText("temporary test password");
                click("Sign In");
                return null;
            });
            ready("Choose your own password");
            assertFalse(session.isSignedIn());
            fx(() -> {
                field("New password").setText("temporary test password");
                field("Confirm new password").setText("temporary test password");
                click("Save and sign in");
                return null;
            });
            ready("Choose a password different");
            assertFalse(session.isSignedIn());
            fx(() -> {
                field("New password").setText("new personal password");
                field("Confirm new password").setText("new personal password");
                click("Save and sign in");
                return null;
            });
            await().atMost(15, TimeUnit.SECONDS).until(() -> fx(() ->
                    stage.getScene().getRoot() instanceof StudentDashboard));
            assertEquals("NEW", session.currentUser().orElseThrow().getUserID());
            assertThrows(AuthenticationException.class, () -> auth.login("new@example.test", "temporary test password"));
        } finally {
            fx(() -> { stage.close(); return null; });
        }
    }

    private ComboBox<?> combo(String name) {
        return stage.getScene().getRoot().lookupAll(".combo-box").stream()
                .filter(node -> name.equals(node.getAccessibleText()))
                .map(ComboBox.class::cast).findFirst().orElseThrow();
    }

    private void open(String section, String expected) throws Exception {
        fx(() -> { click(section); return null; });
        ready(expected);
    }

    private void ready(String prefix) {
        await().atMost(15, TimeUnit.SECONDS).until(() -> fx(() ->
                !stage.getScene().getRoot().isDisabled() && stage.getScene().getRoot().lookupAll(".label").stream()
                        .anyMatch(node -> node instanceof Label label && label.isVisible()
                                && label.getText().startsWith(prefix))));
    }

    private TextField field(String name) {
        return stage.getScene().getRoot().lookupAll(".text-field").stream()
                .filter(node -> name.equals(node.getAccessibleText()))
                .map(TextField.class::cast).findFirst().orElseThrow(() -> new AssertionError(name));
    }

    private void click(String name) {
        Button button = stage.getScene().getRoot().lookupAll(".button").stream()
                .filter(node -> node instanceof Button b && (name.equals(b.getText())
                        || name.equals(b.getAccessibleText())))
                .map(Button.class::cast).findFirst().orElseThrow(() -> new AssertionError(name));
        assertFalse(button.isDisabled());
        button.fire();
    }

    private static <T> T fx(Callable<T> work) throws Exception {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }
}
