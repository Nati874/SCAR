package com.scar.ui;

import com.scar.model.Admin;
import com.scar.service.AdminAccounts;
import com.scar.service.AdminAccounts.Account;
import com.scar.service.AuthService;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static com.scar.ui.AdminViews.*;

record AdminUsers(Admin admin, AdminAccounts accounts, AuthService auth, AdminDashboard dashboard, boolean preview) {
    VBox page(List<Account> users) {
        var list = new AdminList<>(users, "Search by name, email, ID or major",
                u -> u.name() + " " + u.email() + " " + u.id() + " " + u.details(),
                Account::role, this::card, "All roles", "Student", "Instructor", "Administrator");
        var manual = new TitledPane("Create an account", form());
        manual.setExpanded(false);
        var csv = new TitledPane("Import accounts from CSV", new VBox(12,
                text("One account per line in UTF-8. Use Student or Instructor. Leave year and major empty for instructors."),
                text(AdminAccounts.HEADER, "muted"),
                text("Use a unique temporary password per person. Share it privately and remove the CSV after import."),
                row(action("Save template", this::template, "secondary"), action("Choose CSV", this::upload))));
        csv.setExpanded(false);
        return new VBox(14, banner("User management", users.size() + " campus accounts", "Studying-rafiki"),
                manual, csv, list);
    }

    private VBox card(Account user) {
        var top = row(text(user.name(), "heading"), space(), text(user.role(), "status"));
        var bottom = row(text(user.state(), "status", user.state().equals("Active") ? "good" : "quiet"), space());
        if (!preview && !user.role().equals("Administrator") && !user.state().equals("No credentials")) {
            bottom.getChildren().add(action("Reset password", () -> reset(user), "secondary"));
        }
        return panel(top, text(user.id() + "   /   " + user.email()
                + (user.details().isEmpty() ? "" : "   /   " + user.details()), "muted"), bottom);
    }

    private PasswordField password(String prompt) {
        var field = new PasswordField();
        field.setPromptText(prompt);
        field.setAccessibleText(prompt);
        HBox.setHgrow(field, Priority.ALWAYS);
        return field;
    }

    private VBox form() {
        var role = new ComboBox<String>();
        role.setAccessibleText("Account role");
        role.getItems().addAll("Student", "Instructor");
        role.setValue("Student");
        var id = field("User ID", "");
        var email = field("Email address", "");
        var first = field("First name", "");
        var last = field("Last name", "");
        var year = field("Academic year", "");
        var major = field("Major", "");
        var details = row(year, major);
        details.visibleProperty().bind(role.valueProperty().isEqualTo("Student"));
        details.managedProperty().bind(details.visibleProperty());
        var password = password("Temporary password");
        var confirm = password("Confirm temporary password");
        var error = text("", "muted");
        var create = action("Create account", () -> {
            if (!password.getText().equals(confirm.getText())) {
                error.setText("Temporary passwords do not match.");
                return;
            }
            String kind = role.getValue(), key = id.getText(), address = email.getText();
            String given = first.getText(), family = last.getText(), level = year.getText(), subject = major.getText();
            String secret = password.getText();
            password.clear();
            confirm.clear();
            error.setText("");
            dashboard.save(() -> accounts.create(admin, kind, key, given, family, address, level, subject, secret),
                    "Account created for " + address + ". A password change is required at sign-in.");
        });
        return new VBox(12, row(role, id, email), row(first, last), details,
                text("Use 12 to 1024 characters. The user must change this password on first sign-in.", "muted"),
                row(password, confirm), row(error, space(), create));
    }

    private void reset(Account user) {
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(dashboard.getScene().getWindow());
        dialog.setTitle("Reset password");
        dialog.setHeaderText("Set a temporary password for " + user.email());
        var current = password("Your administrator password");
        var next = password("Temporary password");
        var confirm = password("Confirm temporary password");
        dialog.getDialogPane().setContent(new VBox(12, current, next, confirm,
                text("Use 12 to 1024 characters. The user must change this at sign-in.")));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(
                current.textProperty().isEmpty().or(next.textProperty().length().lessThan(12))
                        .or(next.textProperty().isNotEqualTo(confirm.textProperty())));
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            char[] verify = current.getText().toCharArray(), replacement = next.getText().toCharArray();
            dashboard.save(() -> auth.adminResetPassword(admin.getEmail(), verify, user.email(), replacement),
                    "Temporary password set for " + user.email() + ".");
        }
        current.clear();
        next.clear();
        confirm.clear();
    }

    private FileChooser chooser(String title) {
        var chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        return chooser;
    }

    private void template() {
        var chooser = chooser("Save account template");
        chooser.setInitialFileName("campus-accounts.csv");
        var file = chooser.showSaveDialog(dashboard.getScene().getWindow());
        if (file == null) return;
        try {
            Files.writeString(file.toPath(), AdminAccounts.HEADER + System.lineSeparator());
        } catch (IOException error) {
            new Alert(Alert.AlertType.ERROR, "Unable to save the template. Choose a writable folder.").showAndWait();
        }
    }

    private void upload() {
        var file = chooser("Import campus accounts").showOpenDialog(dashboard.getScene().getWindow());
        if (file == null) return;
        var confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "All rows must be valid. Existing accounts will never be overwritten.", ButtonType.OK, ButtonType.CANCEL);
        confirm.initOwner(dashboard.getScene().getWindow());
        confirm.setHeaderText("Create accounts from " + file.getName() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            dashboard.message("Importing accounts. Keep this window open until the import finishes.");
            dashboard.run(() -> accounts.importCsv(admin, file.toPath()),
                    count -> dashboard.saved("Imported " + count + " accounts. Password change required on first sign-in."));
        }
    }
}
