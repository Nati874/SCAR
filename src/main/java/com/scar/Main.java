package com.scar;

import com.scar.ui.AdminDashboard;
import com.scar.service.AdminCatalog;
import com.scar.service.AdminAccounts;
import com.scar.service.ReservationAuditService;
import com.scar.service.PasswordChangeRequired;
import com.scar.model.Admin;
import com.scar.model.Instructor;
import com.scar.model.Person;
import com.scar.model.Student;
import com.scar.service.AuthenticationException;
import com.scar.service.AuthService;
import com.scar.service.FacilityService;
import com.scar.service.InstructorCatalog;
import com.scar.service.FaultReportService;
import com.scar.service.ReservationService;
import com.scar.service.UserSession;
import com.scar.ui.InstructorDashboard;
import com.scar.ui.StudentDashboard;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        Application.launch(LoginScreen.class, args);
    }

    public static class LoginScreen extends Application {
        private static final double SCREEN_WIDTH = 925;
        private static final double SCREEN_HEIGHT = 542;
        private static final String NAVY = "#293748";
        private static final String CORAL = "#FF766B";
        private static final String UI_FONT = "Glacial Indifference";
        private static final String WORDMARK_FONT = "Bodoni Moda";
        private static final Logger LOGGER = LoggerFactory.getLogger(LoginScreen.class);

        private ConfigurableApplicationContext applicationContext;
        private AuthService authService;
        private UserSession userSession;
        private FacilityService facilityService;
        private ReservationService reservationService;
        private FaultReportService faultReportService;
        private Font uiBoldFont;
        private Stage primaryStage;
        private Image loginIllustration;
        private Image loginSidebarBackground;

        @Override
        public void init() {
            configure(new SpringApplicationBuilder(ScarApplication.class)
                    .web(WebApplicationType.NONE)
                    .headless(false)
                    .run());
        }

        void configure(ConfigurableApplicationContext context) {
            applicationContext = context;
            authService = applicationContext.getBean(AuthService.class);
            userSession = applicationContext.getBean(UserSession.class);
            facilityService = applicationContext.getBean(FacilityService.class);
            reservationService = applicationContext.getBean(ReservationService.class);
            faultReportService = applicationContext.getBean(FaultReportService.class);
        }

        @Override
        public void start(Stage primaryStage) {
            show(primaryStage);
            Path screenshotPath = getScreenshotPath();
            if (screenshotPath != null) {
                Platform.runLater(() -> {
                    try {
                        saveScreenshot(primaryStage.getScene(), screenshotPath);
                    } catch (IOException exception) {
                        throw new IllegalStateException(
                                "Could not save login screen screenshot", exception);
                    } finally {
                        Platform.exit();
                    }
                });
            }
        }

        void show(Stage primaryStage) {
            this.primaryStage = primaryStage;
            loadFont("/fonts/GlacialIndifference-Regular.otf");
            uiBoldFont = loadFont("/fonts/GlacialIndifference-Bold.otf");
            loadFont("/fonts/BodoniModa-Regular.ttf");
            loginIllustration = loadImage(
                    "/images/login-sidebar-illustration.png",
                    "Login sidebar illustration"
            );
            loginSidebarBackground = loadImage(
                    "/images/login-sidebar-gradient.png",
                    "Login sidebar background"
            );
            primaryStage.setMinWidth(800);
            primaryStage.setMinHeight(500);
            showLoginScreen();
            primaryStage.show();
        }

        @Override
        public void stop() {
            if (userSession != null) {
                userSession.signOut();
            }
            if (applicationContext != null) {
                applicationContext.close();
            }
        }

        private BorderPane createLoginPage(Image illustration, Image sidebarBackground) {
            StackPane sidebar = createLoginSidebar(illustration, sidebarBackground);
            VBox form = createLoginForm();
            form.setPrefWidth(440);
            form.setMaxWidth(440);
            StackPane formColumn = new StackPane(form);
            formColumn.setAlignment(Pos.CENTER);
            formColumn.setMinWidth(0);
            HBox.setHgrow(formColumn, Priority.ALWAYS);
            sidebar.setMinWidth(0);
            sidebar.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(sidebar, Priority.ALWAYS);

            HBox content = new HBox(sidebar, formColumn);
            content.setAlignment(Pos.CENTER_LEFT);
            content.setPadding(new Insets(8));
            sidebar.prefWidthProperty().bind(content.widthProperty().divide(2));
            formColumn.prefWidthProperty().bind(content.widthProperty().divide(2));

            BorderPane page = new BorderPane();
            page.setCenter(content);
            page.setStyle("-fx-background-color: #F3F5F9;");
            return page;
        }

        private void showLoginScreen() {
            primaryStage.setTitle("SCAR | Sign In");
            primaryStage.setMinWidth(800);
            primaryStage.setMinHeight(500);
            primaryStage.setWidth(SCREEN_WIDTH);
            primaryStage.setHeight(SCREEN_HEIGHT);
            primaryStage.setScene(new Scene(
                    createLoginPage(loginIllustration, loginSidebarBackground),
                    SCREEN_WIDTH,
                    SCREEN_HEIGHT
            ));
        }

        private StackPane createLoginSidebar(Image illustration, Image background) {
            StackPane sidebar = new StackPane();
            sidebar.setPrefSize(350, 520);
            sidebar.setMinSize(300, 450);
            sidebar.setMaxWidth(390);

            ImageView backgroundView = new ImageView(background);
            backgroundView.fitWidthProperty().bind(sidebar.widthProperty());
            backgroundView.fitHeightProperty().bind(sidebar.heightProperty());
            backgroundView.setPreserveRatio(false);
            backgroundView.setAccessibleText("Green and blue gradient background");

            ImageView illustrationView = new ImageView(illustration);
            illustrationView.setFitWidth(330);
            illustrationView.setFitHeight(330);
            illustrationView.setPreserveRatio(true);
            illustrationView.setSmooth(true);
            illustrationView.setAccessibleText("Student signing in illustration");

            TextFlow logo = new TextFlow(
                    brandLetter("S", "#C3E35A"),
                    brandLetter("C", "#80BF61"),
                    brandLetter("A", "#28876D"),
                    brandLetter("R", "#146577")
            );
            logo.setTextAlignment(TextAlignment.CENTER);
            logo.setAccessibleText("SCAR");
            logo.setAccessibleHelp("SCAR wordmark");

            VBox sidebarContent = new VBox(14, illustrationView, logo);
            sidebarContent.setAlignment(Pos.CENTER);
            sidebarContent.setPadding(new Insets(28, 8, 24, 8));
            sidebar.getChildren().setAll(backgroundView, sidebarContent);
            Rectangle clip = new Rectangle();
            clip.widthProperty().bind(sidebar.widthProperty());
            clip.heightProperty().bind(sidebar.heightProperty());
            clip.setArcWidth(16);
            clip.setArcHeight(16);
            sidebar.setClip(clip);
            return sidebar;
        }

        private Text brandLetter(String letter, String color) {
            Text text = new Text(letter);
            text.setFont(Font.font(WORDMARK_FONT, 40));
            text.setFill(Color.web(color));
            return text;
        }

        private VBox createLoginForm() {
            Label heading = new Label("Hello Again");
            heading.setFont(Font.font(uiBoldFont.getName(), 36));
            heading.setTextFill(Color.web(CORAL));
            heading.setMaxWidth(Double.MAX_VALUE);
            heading.setAlignment(Pos.CENTER);

            Label subheading = new Label("Let's Get Started");
            subheading.setFont(Font.font(uiBoldFont.getName(), 18));
            subheading.setTextFill(Color.web("#555555"));
            subheading.setMaxWidth(Double.MAX_VALUE);
            subheading.setAlignment(Pos.CENTER);

            TextField emailField = new TextField();
            emailField.setPromptText("Email");
            emailField.setAccessibleText("Email address");
            styleInput(emailField);

            PasswordField passwordField = new PasswordField();
            passwordField.setPromptText("Password");
            passwordField.setAccessibleText("Password");
            styleInput(passwordField);

            Label feedback = new Label();
            feedback.setWrapText(true);
            feedback.setFont(Font.font(UI_FONT, 12));
            feedback.setTextFill(Color.web("#a63e38"));

            Hyperlink resetPassword = new Hyperlink("Reset Password");
            resetPassword.setFont(Font.font(UI_FONT, 15));
            resetPassword.setTextFill(Color.web("#555555"));
            resetPassword.setAccessibleText("Reset password");
            HBox resetRow = new HBox(resetPassword);
            resetRow.setAlignment(Pos.CENTER);
            feedback.setTextAlignment(TextAlignment.CENTER);

            Button loginButton = new Button("Sign In");
            loginButton.setDefaultButton(true);
            loginButton.setPrefHeight(66);
            loginButton.setMaxWidth(Double.MAX_VALUE);
            loginButton.setFont(Font.font(uiBoldFont.getName(), 22));
            loginButton.setStyle(
                    "-fx-background-color: " + NAVY + ";"
                            + "-fx-text-fill: white;"
                            + "-fx-font-weight: bold;"
                            + "-fx-background-radius: 12px;"
                            + "-fx-cursor: hand;"
            );
            resetPassword.setOnAction(event ->
                    showAdministratorPasswordReset(feedback, loginButton));
            loginButton.setOnAction(event -> {
                setFeedback(feedback, "", "#a63e38");
                String email = emailField.getText().trim();
                String password = passwordField.getText();
                if (email.isEmpty() || password.isEmpty()) {
                    setFeedback(feedback, "Enter your email and password to continue.", "#a63e38");
                } else if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                    setFeedback(feedback, "Enter a valid email address.", "#a63e38");
                } else {
                    authenticate(email, password, feedback, passwordField, loginButton);
                }
            });

            VBox form = new VBox(10,
                    heading, subheading, emailField, passwordField,
                    resetRow, feedback, loginButton
            );
            form.setAlignment(Pos.CENTER);
            form.setFillWidth(true);
            VBox.setMargin(subheading, new Insets(20, 0, 16, 0));
            emailField.setMaxWidth(Double.MAX_VALUE);
            passwordField.setMaxWidth(Double.MAX_VALUE);
            VBox.setMargin(loginButton, new Insets(8, 0, 0, 0));
            return form;
        }

        private void authenticate(String email, String password,
                                  Label feedback, PasswordField passwordField, Button loginButton) {
            Task<Person> authenticationTask = new Task<>() {
                @Override
                protected Person call() {
                    return authService.login(email, password);
                }
            };

            loginButton.setDisable(true);
            setFeedback(feedback, "Signing in...", NAVY);
            authenticationTask.setOnSucceeded(event -> {
                Person person = authenticationTask.getValue();
                try {
                    userSession.signIn(person);
                    passwordField.clear();
                    showAuthenticatedHome(person);
                } catch (RuntimeException failure) {
                    userSession.signOut();
                    LOGGER.error("Could not load authenticated user permissions", failure);
                    setFeedback(
                            feedback,
                            "Sign in succeeded, but account permissions could not be loaded.",
                            "#a63e38"
                    );
                    loginButton.setDisable(false);
                }
            });
            authenticationTask.setOnFailed(event -> {
                Throwable failure = authenticationTask.getException();
                if (failure instanceof PasswordChangeRequired) {
                    passwordField.clear();
                    firstLogin(email, password.toCharArray());
                } else if (failure instanceof AuthenticationException) {
                    setFeedback(feedback, "Invalid email or password.", "#a63e38");
                } else {
                    LOGGER.error("Login authentication failed", failure);
                    setFeedback(
                            feedback,
                            "Login is temporarily unavailable. Please try again.",
                            "#a63e38"
                    );
                }
                loginButton.setDisable(false);
            });

            Thread authenticationThread = new Thread(authenticationTask, "scar-login-authentication");
            authenticationThread.setDaemon(true);
            authenticationThread.start();
        }

        private void firstLogin(String email, char[] temporary) {
            Label heading = new Label("Choose your own password");
            heading.setFont(Font.font(uiBoldFont.getName(), 28));
            Label hint = new Label("Replace your temporary password to continue. Use 12 to 1024 characters.");
            hint.setWrapText(true);
            var next = passwordField("New password");
            var confirm = passwordField("Confirm new password");
            Label feedback = new Label();
            feedback.setWrapText(true);
            Button save = new Button("Save and sign in");
            save.setDefaultButton(true);
            save.getStyleClass().add("action");
            Button cancel = new Button("Back to sign in");
            cancel.getStyleClass().addAll("action", "secondary");
            VBox card = new VBox(16, heading, hint, next, confirm, feedback, new HBox(12, save, cancel));
            card.setMaxSize(490, VBox.USE_PREF_SIZE);
            card.getStyleClass().addAll("instructor-page", "panel");
            StackPane root = new StackPane(card);
            root.setStyle("-fx-background-color: #F3F5F9;");
            root.getStylesheets().add(getClass().getResource("/instructor-pages.css").toExternalForm());
            cancel.setOnAction(event -> {
                clearPasswords(temporary);
                next.clear();
                confirm.clear();
                showLoginScreen();
            });
            save.setOnAction(event -> {
                String replacement = next.getText();
                if (replacement.isBlank() || replacement.length() < 12 || replacement.length() > 1024) {
                    setFeedback(feedback, "Use 12 to 1024 characters.", "#a63e38");
                    return;
                }
                if (!replacement.equals(confirm.getText())) {
                    setFeedback(feedback, "The new passwords do not match.", "#a63e38");
                    return;
                }
                if (replacement.contentEquals(java.nio.CharBuffer.wrap(temporary))) {
                    setFeedback(feedback, "Choose a password different from the temporary one.", "#a63e38");
                    return;
                }
                next.clear();
                confirm.clear();
                card.setDisable(true);
                Task<Person> update = new Task<>() {
                    @Override protected Person call() {
                        authService.changePassword(email, temporary, replacement.toCharArray());
                        return authService.login(email, replacement);
                    }
                };
                update.setOnSucceeded(done -> {
                    Person person = update.getValue();
                    try {
                        userSession.signIn(person);
                        showAuthenticatedHome(person);
                    } catch (RuntimeException error) {
                        userSession.signOut();
                        LOGGER.error("Could not open dashboard after password change", error);
                        showLoginScreen();
                    }
                });
                update.setOnFailed(failed -> {
                    clearPasswords(temporary);
                    card.setDisable(false);
                    save.setDisable(true);
                    setFeedback(feedback, "Could not complete sign-in. Return to sign in and try again.", "#a63e38");
                });
                Thread worker = new Thread(update, "scar-first-login");
                worker.setDaemon(true);
                worker.start();
            });
            primaryStage.setScene(new Scene(root, primaryStage.getScene().getWidth(), primaryStage.getScene().getHeight()));
        }

        private void showAuthenticatedHome(Person person) {
            if (person instanceof Instructor instructor) {
                InstructorDashboard dashboard = new InstructorDashboard(
                        instructor, applicationContext.getBean(InstructorCatalog.class),
                        authService, faultReportService, reservationService,
                        () -> {
                            userSession.signOut();
                            showLoginScreen();
                        });
                primaryStage.setTitle("SCAR | Instructor Dashboard");
                primaryStage.setMinWidth(980);
                primaryStage.setMinHeight(680);
                primaryStage.setScene(new Scene(dashboard, 1220, 840));
                primaryStage.setWidth(1220);
                primaryStage.setHeight(840);
                return;
            }

            if (person instanceof Student) {
                StudentDashboard dashboard = new StudentDashboard(
                        userSession,
                        facilityService,
                        reservationService,
                        faultReportService,
                        authService,
                        this::showLoginScreen);
                primaryStage.setTitle("SCAR | Student Dashboard");
                primaryStage.setMinWidth(900);
                primaryStage.setMinHeight(680);
                primaryStage.setScene(new Scene(dashboard, 1100, 810));
                primaryStage.setWidth(1100);
                primaryStage.setHeight(810);
                return;
            }

            if (person instanceof Admin admin) {
                AdminDashboard dashboard = new AdminDashboard(admin,
                        applicationContext.getBean(AdminCatalog.class), facilityService, faultReportService,
                        applicationContext.getBean(AdminAccounts.class), authService,
                        applicationContext.getBean(ReservationAuditService.class),
                        (feedback, button) -> showChangePasswordDialog(admin, feedback, button),
                        () -> {
                            userSession.signOut();
                            showLoginScreen();
                        });
                primaryStage.setTitle("SCAR | Admin Dashboard");
                primaryStage.setMinWidth(980);
                primaryStage.setMinHeight(680);
                primaryStage.setScene(new Scene(dashboard, 1220, 840));
                primaryStage.setWidth(1220);
                primaryStage.setHeight(840);
                return;
            }
            throw new IllegalStateException("The authenticated account has an unsupported role");
        }

        private void showChangePasswordDialog(Person person, Label feedback, Button submitButton) {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.initOwner(primaryStage);
            dialog.setTitle("Change Password");
            dialog.setHeaderText("Verify your current password to choose a new one.");
            ButtonType saveButton = new ButtonType("Save Password", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

            PasswordField currentPassword = passwordField("Current password");
            PasswordField newPassword = passwordField("New password (at least 12 characters)");
            PasswordField confirmPassword = passwordField("Confirm new password");
            dialog.getDialogPane().setContent(passwordForm(
                    currentPassword, newPassword, confirmPassword));

            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isEmpty() || result.get() != saveButton) {
                currentPassword.clear();
                newPassword.clear();
                confirmPassword.clear();
                return;
            }

            char[] currentValue = currentPassword.getText().toCharArray();
            char[] newValue = newPassword.getText().toCharArray();
            char[] confirmation = confirmPassword.getText().toCharArray();
            currentPassword.clear();
            newPassword.clear();
            confirmPassword.clear();
            if (newValue.length < 12 || newValue.length > 1024) {
                clearPasswords(currentValue, newValue, confirmation);
                setFeedback(feedback, "New passwords must contain 12 to 1024 characters.", "#a63e38");
                return;
            }
            if (!Arrays.equals(newValue, confirmation)) {
                clearPasswords(currentValue, newValue, confirmation);
                setFeedback(feedback, "The new passwords do not match.", "#a63e38");
                return;
            }
            Arrays.fill(confirmation, '\0');

            Task<Void> task = new Task<>() {
                @Override
                protected Void call() {
                    authService.changePassword(person.getEmail(), currentValue, newValue);
                    return null;
                }
            };
            submitButton.setDisable(true);
            setFeedback(feedback, "Updating password...", NAVY);
            task.setOnSucceeded(event -> {
                submitButton.setDisable(false);
                setFeedback(feedback, "Password updated. Use the new password next time you sign in.",
                        "#28643b");
            });
            task.setOnFailed(event -> {
                submitButton.setDisable(false);
                Throwable failure = task.getException();
                if (failure instanceof AuthenticationException) {
                    setFeedback(feedback, "Current password could not be verified.", "#a63e38");
                } else if (failure instanceof IllegalArgumentException) {
                    setFeedback(feedback, failure.getMessage(), "#a63e38");
                } else {
                    LOGGER.error("Password update failed", failure);
                    setFeedback(feedback, "Password update is temporarily unavailable.", "#a63e38");
                }
            });
            Thread passwordThread = new Thread(task, "scar-password-change");
            passwordThread.setDaemon(true);
            passwordThread.start();
        }

        private void showAdministratorPasswordReset(Label feedback, Button loginButton) {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.initOwner(primaryStage);
            dialog.setTitle("Reset Password");
            dialog.setHeaderText(
                    "For local account recovery, an administrator must verify their account.");
            ButtonType resetButton = new ButtonType("Reset Password", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(resetButton, ButtonType.CANCEL);

            TextField administratorEmail = new TextField();
            administratorEmail.setPromptText("Administrator email");
            PasswordField administratorPassword = passwordField("Administrator password");
            TextField accountEmail = new TextField();
            accountEmail.setPromptText("Account email to reset");
            PasswordField newPassword = passwordField("Temporary password (at least 12 characters)");
            PasswordField confirmPassword = passwordField("Confirm temporary password");
            GridPane form = new GridPane();
            form.setHgap(10);
            form.setVgap(10);
            form.addRow(0, new Label("Administrator email"), administratorEmail);
            form.addRow(1, new Label("Administrator password"), administratorPassword);
            form.addRow(2, new Label("Account email"), accountEmail);
            form.addRow(3, new Label("Temporary password"), newPassword);
            form.addRow(4, new Label("Confirm password"), confirmPassword);
            dialog.getDialogPane().setContent(form);

            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isEmpty() || result.get() != resetButton) {
                administratorPassword.clear();
                newPassword.clear();
                confirmPassword.clear();
                return;
            }

            String adminEmailValue = administratorEmail.getText().trim();
            String targetEmailValue = accountEmail.getText().trim();
            char[] adminPasswordValue = administratorPassword.getText().toCharArray();
            char[] newPasswordValue = newPassword.getText().toCharArray();
            char[] confirmation = confirmPassword.getText().toCharArray();
            administratorPassword.clear();
            newPassword.clear();
            confirmPassword.clear();
            if (!isValidEmail(adminEmailValue) || !isValidEmail(targetEmailValue)) {
                clearPasswords(adminPasswordValue, newPasswordValue, confirmation);
                setFeedback(feedback, "Enter valid administrator and account emails.", "#a63e38");
                return;
            }
            if (newPasswordValue.length < 12 || newPasswordValue.length > 1024) {
                clearPasswords(adminPasswordValue, newPasswordValue, confirmation);
                setFeedback(feedback, "Temporary passwords must contain 12 to 1024 characters.",
                        "#a63e38");
                return;
            }
            if (!Arrays.equals(newPasswordValue, confirmation)) {
                clearPasswords(adminPasswordValue, newPasswordValue, confirmation);
                setFeedback(feedback, "The temporary passwords do not match.", "#a63e38");
                return;
            }
            Arrays.fill(confirmation, '\0');

            Task<Void> task = new Task<>() {
                @Override
                protected Void call() {
                    authService.adminResetPassword(
                            adminEmailValue, adminPasswordValue, targetEmailValue, newPasswordValue);
                    return null;
                }
            };
            loginButton.setDisable(true);
            setFeedback(feedback, "Verifying administrator and updating password...", NAVY);
            task.setOnSucceeded(event -> {
                loginButton.setDisable(false);
                setFeedback(feedback, "Password reset. Sign in with the temporary password.",
                        "#28643b");
            });
            task.setOnFailed(event -> {
                loginButton.setDisable(false);
                Throwable failure = task.getException();
                if (failure instanceof AuthenticationException) {
                    setFeedback(feedback, "Administrator credentials could not be verified.",
                            "#a63e38");
                } else if (failure instanceof SecurityException) {
                    setFeedback(feedback, "Password recovery requires an administrator account.",
                            "#a63e38");
                } else if (failure instanceof IllegalArgumentException) {
                    setFeedback(feedback, failure.getMessage(), "#a63e38");
                } else {
                    LOGGER.error("Administrator password reset failed", failure);
                    setFeedback(feedback, "Password reset is temporarily unavailable.", "#a63e38");
                }
            });
            Thread resetThread = new Thread(task, "scar-admin-password-reset");
            resetThread.setDaemon(true);
            resetThread.start();
        }

        private PasswordField passwordField(String prompt) {
            PasswordField field = new PasswordField();
            field.setPromptText(prompt);
            field.setAccessibleText(prompt);
            return field;
        }

        private VBox passwordForm(PasswordField current, PasswordField next, PasswordField confirm) {
            VBox form = new VBox(10,
                    current,
                    next,
                    confirm,
                    new Label("Passwords must contain 12 to 1024 characters."));
            form.setPadding(new Insets(8));
            form.setPrefWidth(420);
            return form;
        }

        private void clearPasswords(char[]... passwords) {
            for (char[] password : passwords) {
                Arrays.fill(password, '\0');
            }
        }

        private boolean isValidEmail(String email) {
            return email != null && email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
        }

        private void styleInput(TextField field) {
            field.setPrefHeight(64);
            field.setFont(Font.font(UI_FONT, 17));
            field.setStyle(
                    "-fx-background-color: white;"
                            + "-fx-background-radius: 12px;"
                            + "-fx-border-color: transparent;"
                            + "-fx-prompt-text-fill: #a7abb2;"
                            + "-fx-font-size: 17px;"
                            + "-fx-padding: 0 16px;"
            );
        }

        private void setFeedback(Label feedback, String message, String color) {
            feedback.setText(message);
            feedback.setTextFill(Color.web(color));
        }

        private Font loadFont(String resourcePath) {
            try (InputStream stream = Main.class.getResourceAsStream(resourcePath)) {
                if (stream == null) {
                    throw new IllegalStateException("Missing login font: " + resourcePath);
                }
                Font font = Font.loadFont(stream, 16);
                if (font == null) {
                    throw new IllegalStateException("Could not load login font: " + resourcePath);
                }
                return font;
            } catch (IOException exception) {
                throw new IllegalStateException("Could not load login font: " + resourcePath, exception);
            }
        }

        private Image loadImage(String resourcePath, String description) {
            try (InputStream stream = Main.class.getResourceAsStream(resourcePath)) {
                if (stream == null) {
                    throw new IllegalStateException(
                            "Missing " + description.toLowerCase() + ": " + resourcePath);
                }
                Image image = new Image(stream);
                if (image.isError()) {
                    throw new IllegalStateException(
                            "Could not load " + description.toLowerCase(), image.getException());
                }
                return image;
            } catch (IOException exception) {
                throw new IllegalStateException("Could not load " + description.toLowerCase(), exception);
            }
        }

        private Path getScreenshotPath() {
            String[] arguments = getParameters().getRaw().toArray(new String[0]);
            for (int index = 0; index < arguments.length; index++) {
                if ("--screenshot".equals(arguments[index])) {
                    if (index + 1 >= arguments.length) {
                        throw new IllegalArgumentException("--screenshot requires an output path");
                    }
                    return Path.of(arguments[index + 1]);
                }
            }
            return null;
        }

        private void saveScreenshot(Scene scene, Path path) throws IOException {
            int width = (int) SCREEN_WIDTH;
            int height = (int) SCREEN_HEIGHT;
            WritableImage snapshot = scene.snapshot(new WritableImage(width, height));
            PixelReader reader = snapshot.getPixelReader();
            BufferedImage screenshot = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            int[] row = new int[width];
            for (int y = 0; y < height; y++) {
                reader.getPixels(0, y, width, 1,
                        javafx.scene.image.PixelFormat.getIntArgbInstance(), row, 0, width);
                screenshot.setRGB(0, y, width, 1, row, 0, width);
            }

            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (!ImageIO.write(screenshot, "png", path.toFile())) {
                throw new IOException("No PNG writer is available");
            }
            System.out.println("Saved login screen screenshot to " + path.toAbsolutePath());
        }
    }
}
