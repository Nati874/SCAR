package com.scar;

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
import javafx.scene.control.Label;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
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
        private Font uiBoldFont;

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
            loadFont("/fonts/GlacialIndifference-Regular.otf");
            uiBoldFont = loadFont("/fonts/GlacialIndifference-Bold.otf");
            loadFont("/fonts/BodoniModa-Regular.ttf");
            Image illustration = loadImage(
                    "/images/login-sidebar-illustration.png",
                    "Login sidebar illustration"
            );
            Image sidebarBackground = loadImage(
                    "/images/login-sidebar-gradient.png",
                    "Login sidebar background"
            );
            BorderPane page = createLoginPage(illustration, sidebarBackground);
            Scene scene = new Scene(page, SCREEN_WIDTH, SCREEN_HEIGHT);

            primaryStage.setTitle("SCAR | Sign In");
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
            resetPassword.setOnAction(event -> setFeedback(
                    feedback,
                    "Password reset is not available yet. Contact support.",
                    "#555555"
            ));
            HBox resetRow = new HBox(resetPassword);
            resetRow.setAlignment(Pos.CENTER);
            feedback.setTextAlignment(TextAlignment.CENTER);

            Button loginButton = new Button("Sign In");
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
                userSession.signIn(person);
                setFeedback(feedback, "Signed in as " + person.getFirstName() + ".", "#28643b");
                passwordField.clear();
                loginButton.setDisable(false);
            });
            authenticationTask.setOnFailed(event -> {
                Throwable failure = authenticationTask.getException();
                if (failure instanceof AuthenticationException) {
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
