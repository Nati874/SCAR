package com.scar.ui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.stage.Screen;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class StudentDashboardApp {
    private StudentDashboardApp() {
    }

    public static void main(String[] args) {
        Application.launch(Dashboard.class, args);
    }

    public static class Dashboard extends Application {
        private static final double SCREEN_WIDTH = 1100;
        private static final double SCREEN_HEIGHT = 810;
        private static final double AVAILABLE_SCREEN_RATIO = 0.9;

        @Override
        public void start(Stage primaryStage) {
            Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
            double width = Math.min(SCREEN_WIDTH, screenBounds.getWidth() * AVAILABLE_SCREEN_RATIO);
            double height = Math.min(SCREEN_HEIGHT, screenBounds.getHeight() * AVAILABLE_SCREEN_RATIO);
            String section = getParameters().getNamed().getOrDefault("section", "HOME");
            Scene scene = new Scene(new StudentDashboard(section), width, height);
            primaryStage.setTitle("SCAR | Student Dashboard");
            primaryStage.setMinWidth(Math.min(900, width));
            primaryStage.setMinHeight(Math.min(680, height));
            primaryStage.setScene(scene);
            primaryStage.setX(screenBounds.getMinX() + (screenBounds.getWidth() - width) / 2);
            primaryStage.setY(screenBounds.getMinY() + (screenBounds.getHeight() - height) / 2);
            primaryStage.show();

            Path screenshotPath = getScreenshotPath();
            if (screenshotPath != null) {
                Platform.runLater(() -> {
                    try {
                        saveScreenshot(scene, screenshotPath);
                    } catch (IOException exception) {
                        throw new IllegalStateException(
                                "Could not save student dashboard screenshot", exception);
                    } finally {
                        Platform.exit();
                    }
                });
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
            int width = (int) Math.ceil(scene.getWidth());
            int height = (int) Math.ceil(scene.getHeight());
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
            System.out.println("Saved student dashboard screenshot to " + path.toAbsolutePath());
        }
    }
}
