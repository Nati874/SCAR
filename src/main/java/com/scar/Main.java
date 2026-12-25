package com.scar;

import com.scar.model.Instructor;
import com.scar.model.Person;
import com.scar.service.AuthenticationException;
import com.scar.service.AuthService;
import com.scar.service.UserSession;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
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
        private static final Logger LOGGER = LoggerFactory.getLogger(LoginScreen.class);

        private ConfigurableApplicationContext applicationContext;
        private AuthService authService;
        private UserSession userSession;

        @Override
        public void init() {
            applicationContext = new SpringApplicationBuilder(ScarApplication.class)
                    .web(WebApplicationType.NONE)
                    .headless(false)
                    .run();
            authService = applicationContext.getBean(AuthService.class);
            userSession = applicationContext.getBean(UserSession.class);
        }

        @Override
        public void start(Stage primaryStage) {
            Image illustration = loadIllustration();
            BorderPane page = createLoginPage(illustration);
            Scene scene = new Scene(page, SCREEN_WIDTH, SCREEN_HEIGHT);

            primaryStage.setTitle("SCAR | Log In");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(800);
            primaryStage.setMinHeight(500);
            primaryStage.show();

            Path screenshotPath = getScreenshotPath();
            if (screenshotPath != null) {
                Platform.runLater(() -> {
                    try {
                        saveScreenshot(scene, screenshotPath);
                    } catch (IOException exception) {
                        throw new IllegalStateException(
                                "Could not save login screen screenshot", exception);
                    } finally {
                        Platform.exit();
                    }
                });
            }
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

        private BorderPane createLoginPage(Image illustration) {
            Label logo = new Label("SCAR");
            logo.setFont(Font.font("Georgia", FontWeight.BOLD, 34));
            logo.setTextFill(Color.web(NAVY));

            Label heading = new Label("Log In");
            heading.setFont(Font.font("Georgia", FontWeight.BOLD, 32));
            heading.setTextFill(Color.web(CORAL));

            Region spacer = new Region();
            HBox header = new HBox(logo, spacer, heading);
            header.setAlignment(Pos.CENTER_LEFT);
            header.setSpacing(0);
            HBox.setHgrow(spacer, Priority.ALWAYS);
            header.setPadding(new Insets(0, 0, 12, 0));

            ImageView imageView = new ImageView(illustration);
            imageView.setFitWidth(350);
            imageView.setFitHeight(350);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);
            imageView.setAccessibleText("Illustration of a person signing in");

            StackPane illustrationPane = new StackPane(imageView);
            illustrationPane.setMinWidth(300);
            HBox.setHgrow(illustrationPane, Priority.ALWAYS);

            VBox form = createLoginForm();
            form.setPrefWidth(470);
            form.setMaxWidth(470);
            HBox.setHgrow(form, Priority.ALWAYS);

            HBox content = new HBox(28, illustrationPane, form);
            content.setAlignment(Pos.CENTER);

            BorderPane page = new BorderPane();
            page.setTop(header);
            page.setCenter(content);
            page.setPadding(new Insets(28, 48, 30, 62));
            page.setStyle("-fx-background-color: #d9d9d9;");
            return page;
        }

        private VBox createLoginForm() {
            Label emailLabel = new Label("Email");
            TextField emailField = new TextField();
            emailField.setPromptText("name@email.com");
            emailField.setAccessibleText("Email address");
            styleInput(emailField);

            Label passwordLabel = new Label("Password");
            PasswordField passwordField = new PasswordField();
            passwordField.setPromptText("Enter your password");
            passwordField.setAccessibleText("Password");
            styleInput(passwordField);

            Label feedback = new Label();
            feedback.setWrapText(true);
            feedback.setStyle("-fx-text-fill: #a63e38; -fx-font-size: 12px;");

            CheckBox instructorCheckBox = new CheckBox("Instructor");
            instructorCheckBox.setStyle("-fx-text-fill: " + NAVY + "; -fx-font-size: 14px;");

            Button loginButton = new Button("Log In");
            loginButton.setPrefHeight(64);
            loginButton.setMaxWidth(Double.MAX_VALUE);
            loginButton.setStyle(
                    "-fx-background-color: " + NAVY + ";"
                            + "-fx-text-fill: white;"
                            + "-fx-font-size: 24px;"
                            + "-fx-font-weight: bold;"
                            + "-fx-background-radius: 12px;"
                            + "-fx-cursor: hand;"
            );
            loginButton.setOnAction(event -> {
                feedback.setStyle("-fx-text-fill: #a63e38; -fx-font-size: 12px;");
                String email = emailField.getText().trim();
                String password = passwordField.getText();
                if (email.isEmpty() || password.isEmpty()) {
                    feedback.setText("Enter your email and password to continue.");
                } else if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                    feedback.setText("Enter a valid email address.");
                } else {
                    authenticate(email, password, instructorCheckBox.isSelected(),
                            feedback, passwordField, loginButton);
                }
            });

            VBox form = new VBox(10,
                    emailLabel, emailField,
                    passwordLabel, passwordField,
                    instructorCheckBox, feedback, loginButton
            );
            form.setAlignment(Pos.CENTER_LEFT);
            form.setFillWidth(true);
            form.setPadding(new Insets(28));
            form.setStyle(
                    "-fx-background-color: white;"
                            + "-fx-background-radius: 22px;"
                            + "-fx-effect: dropshadow(gaussian, rgba(41,55,72,0.12), 18, 0, 0, 5);"
            );
            emailLabel.setStyle("-fx-text-fill: " + NAVY + "; -fx-font-size: 16px;");
            passwordLabel.setStyle("-fx-text-fill: " + NAVY + "; -fx-font-size: 16px;");
            emailField.setMaxWidth(Double.MAX_VALUE);
            passwordField.setMaxWidth(Double.MAX_VALUE);
            VBox.setMargin(passwordLabel, new Insets(5, 0, 0, 0));
            VBox.setMargin(instructorCheckBox, new Insets(8, 0, 0, 0));
            VBox.setMargin(loginButton, new Insets(8, 0, 0, 0));
            return form;
        }

        private void authenticate(String email, String password, boolean instructorLogin,
                                  Label feedback, PasswordField passwordField, Button loginButton) {
            Task<Person> authenticationTask = new Task<>() {
                @Override
                protected Person call() {
                    return authService.login(email, password);
                }
            };

            loginButton.setDisable(true);
            feedback.setStyle("-fx-text-fill: " + NAVY + "; -fx-font-size: 12px;");
            feedback.setText("Signing in...");
            authenticationTask.setOnSucceeded(event -> {
                Person person = authenticationTask.getValue();
                if (instructorLogin && !(person instanceof Instructor)) {
                    feedback.setText("This account is not registered as an instructor.");
                } else {
                    userSession.signIn(person);
                    feedback.setStyle("-fx-text-fill: #28643b; -fx-font-size: 13px;");
                    feedback.setText("Signed in as " + person.getFirstName() + ".");
                }
                passwordField.clear();
                loginButton.setDisable(false);
            });
            authenticationTask.setOnFailed(event -> {
                Throwable failure = authenticationTask.getException();
                if (failure instanceof AuthenticationException) {
                    feedback.setText("Invalid email or password.");
                } else {
                    LOGGER.error("Login authentication failed", failure);
                    feedback.setText("Login is temporarily unavailable. Please try again.");
                }
                loginButton.setDisable(false);
            });

            Thread authenticationThread = new Thread(authenticationTask, "scar-login-authentication");
            authenticationThread.setDaemon(true);
            authenticationThread.start();
        }

        private void styleInput(TextField field) {
            field.setPrefHeight(58);
            field.setStyle(
                    "-fx-background-color: #F5F7F9;"
                            + "-fx-background-radius: 12px;"
                            + "-fx-border-color: #E3E8ED;"
                            + "-fx-border-radius: 12px;"
                            + "-fx-prompt-text-fill: #9aa2aa;"
                            + "-fx-font-size: 16px;"
                            + "-fx-padding: 0 16px;"
            );
        }

        private Image loadIllustration() {
            try (InputStream stream = Main.class.getResourceAsStream("/images/sign-in-pana.png")) {
                if (stream == null) {
                    throw new IllegalStateException(
                            "Missing login illustration: images/sign-in-pana.png");
                }
                return new Image(stream);
            } catch (IOException exception) {
                throw new IllegalStateException("Could not load login illustration", exception);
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
