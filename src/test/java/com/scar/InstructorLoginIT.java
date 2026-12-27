package com.scar;

import com.scar.model.Admin;
import com.scar.model.Instructor;
import com.scar.repository.PersonRepository;
import com.scar.service.AuthService;
import com.scar.service.UserSession;
import com.scar.ui.InstructorDashboard;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

// Run separately on a graphical desktop with mvn -Dtest=InstructorLoginIT test.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:instructor_login;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class InstructorLoginIT {
    private static final String EMAIL = "instructor-login@example.edu";
    private static final String ORIGINAL = "original test password";
    private static final String UPDATED = "updated test password";

    @Autowired ConfigurableApplicationContext context;
    @Autowired UserSession session;
    @Autowired PersonRepository people;
    @Autowired AuthService auth;
    private Stage stage;

    @Test
    void signInChangePasswordSignOutAndSignInAgain() throws Exception {
        Admin admin = people.save(new Admin("Test", null, "Admin", null, "admin-login@example.edu", "ADMIN-IT"));
        auth.registerUser(new Instructor("Test", null, "Teacher", null, EMAIL, "INSTRUCTOR-IT"), ORIGINAL, admin);
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            fx(() -> {
                stage = new Stage();
                stage.setOpacity(0);
                Main.LoginScreen login = new Main.LoginScreen();
                login.configure(context);
                login.show(stage);
                return null;
            });
            login("incorrect password");
            feedback("Invalid email or password.");
            assertFalse(session.isSignedIn());
            login(ORIGINAL);
            dashboard();
            fx(() -> {
                click("Settings");
                return null;
            });
            change(ORIGINAL, "short", "short");
            feedback("Use 12 to 1024 characters");
            assertTrue(fx(() -> field("Current password").getLength() > 0));
            change(ORIGINAL, UPDATED, "does not match");
            feedback("The new passwords do not match.");
            change(ORIGINAL, ORIGINAL, ORIGINAL);
            feedback("Choose a password different");
            change("incorrect password", UPDATED, UPDATED);
            feedback("The current password is incorrect.");
            change(ORIGINAL, UPDATED, UPDATED);
            feedback("Password changed.");
            assertTrue(fx(() -> field("Current password").getLength() == 0
                    && field("New password").getLength() == 0 && field("Confirm new password").getLength() == 0));
            signOut();
            login(ORIGINAL);
            feedback("Invalid email or password.");
            assertFalse(session.isSignedIn());
            login(UPDATED);
            dashboard();
            signOut();
        } finally {
            fx(() -> {
                stage.close();
                return null;
            });
        }
    }

    private void dashboard() {
        await().atMost(15, TimeUnit.SECONDS).until(() ->
                fx(() -> stage.getScene().getRoot() instanceof InstructorDashboard));
        assertEquals("INSTRUCTOR-IT", session.currentUser().orElseThrow().getUserID());
    }

    private void signOut() throws Exception {
        fx(() -> {
            click("Sign out");
            assertEquals("", field("Password").getText());
            assertEquals("", field("Email address").getText());
            return null;
        });
        assertFalse(session.isSignedIn());
    }

    private void login(String password) throws Exception {
        fx(() -> {
            field("Email address").setText(EMAIL);
            field("Password").setText(password);
            click("Sign In");
            return null;
        });
    }

    private void change(String current, String next, String confirmation) throws Exception {
        fx(() -> {
            field("Current password").setText(current);
            field("New password").setText(next);
            field("Confirm new password").setText(confirmation);
            click("Change password");
            return null;
        });
    }

    private void feedback(String prefix) {
        await().atMost(15, TimeUnit.SECONDS).until(() -> fx(() ->
                stage.getScene().getRoot().lookupAll(".label").stream()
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
