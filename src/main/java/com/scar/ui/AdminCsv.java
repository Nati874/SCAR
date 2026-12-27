package com.scar.ui;

import javafx.stage.FileChooser;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.stream.Collectors;

final class AdminCsv {
    private AdminCsv() {}

    interface Report {
        int write(BufferedWriter out) throws IOException;
    }

    static void export(AdminDashboard dashboard, String filename, String description, Report report) {
        var chooser = new FileChooser();
        chooser.setTitle("Export matching " + description);
        chooser.setInitialFileName(filename);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        var file = chooser.showSaveDialog(dashboard.getScene().getWindow());
        if (file == null) return;
        dashboard.run(() -> {
            try (var out = Files.newBufferedWriter(file.toPath())) {
                return report.write(out);
            } catch (IOException error) {
                throw new IllegalArgumentException("Could not complete export. Check the destination and try again.");
            }
        }, count -> dashboard.message("Exported " + count + " " + description + "."));
    }

    static String csv(Object... values) {
        return Arrays.stream(values).map(value -> {
            String s = value == null ? "" : value.toString();
            String trimmed = s.stripLeading();
            if (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0) s = "'" + s;
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }).collect(Collectors.joining(","));
    }
}
