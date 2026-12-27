package com.scar.ui;

import javafx.scene.Scene;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class DashboardScreenshot {
    private DashboardScreenshot() {}

    static void save(Scene scene, Path path) throws IOException {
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
        System.out.println("Saved dashboard screenshot to " + path.toAbsolutePath());
    }
}
