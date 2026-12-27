package com.scar.ui;

import com.scar.model.Instructor;
import com.scar.model.ResourceStatus;
import com.scar.service.AuthService;
import com.scar.service.AuthenticationException;
import com.scar.service.InstructorCatalog;
import com.scar.service.InstructorCatalog.Item;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

final class InstructorPages {
    private final Instructor actor;
    private final InstructorCatalog catalog;
    private final AuthService auth;

    InstructorPages(Instructor actor, InstructorCatalog catalog, AuthService auth) {
        this.actor = actor;
        this.catalog = catalog;
        this.auth = auth;
    }

    VBox rooms(String query) {
        Page page = new Page("My room", query.isEmpty()
                ? "Check your assigned laboratories or browse all facilities."
                : "Search results for ?" + query + "?");
        ComboBox<String> scope = choices("Show facilities", "Assigned to me", "All facilities", "Rooms", "Equipment");
        if (!query.isEmpty()) {
            scope.setValue("All facilities");
        }
        VBox results = new VBox(12);
        page.add(scope, results);
        loadCatalog(page, items -> {
            Runnable refresh = () -> {
                results.getChildren().clear();
                for (Item item : items) {
                    boolean include = switch (scope.getValue()) {
                        case "Assigned to me" -> item.assigned();
                        case "Rooms" -> item.room();
                        case "Equipment" -> !item.room();
                        default -> true;
                    };
                    if (include && item.toString().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) {
                        results.getChildren().add(card(text(item.name(), 19, true),
                                text(item.type() + " #" + item.id() + "   /   " + item.location()
                                        + "   /   " + display(item.status()), 15, false)));
                    }
                }
                if (results.getChildren().isEmpty()) {
                    results.getChildren().add(text("No matching facilities. Try another filter or search.", 16, false));
                }
            };
            scope.setOnAction(e -> refresh.run());
            refresh.run();
        });
        return page;
    }

    private void loadCatalog(Page page, Consumer<List<Item>> loaded) {
        if (actor == null) {
            loaded.accept(List.of(
                    new Item(1, true, "Computing Lab", "Laboratory", "Block A", ResourceStatus.AVAILABLE, true),
                    new Item(2, false, "Workstation 02", "Computer", "Computing Lab / Block A",
                            ResourceStatus.UNDER_MAINTENANCE, true)));
        } else {
            page.run("Loading facilities...", () -> catalog.load(actor), loaded);
        }
    }

    VBox settings(String name) {
        Page page = new Page("Settings", name + "   /   Instructor" + (actor == null ? "" : "   /   " + actor.getEmail()));
        PasswordField current = password("Current password");
        PasswordField next = password("New password");
        PasswordField confirm = password("Confirm new password");
        Button save = action("Change password", () -> {
            if (current.getText().isEmpty() || !next.getText().equals(confirm.getText())) {
                page.message("Enter your current password and make sure the new passwords match.");
                return;
            }
            char[] oldValue = current.getText().toCharArray();
            char[] newValue = next.getText().toCharArray();
            current.clear();
            next.clear();
            confirm.clear();
            page.run("Changing password...", () -> {
                auth.changePassword(actor.getEmail(), oldValue, newValue);
                return null;
            }, ignored -> page.message("Password changed."));
        });
        save.setDisable(actor == null);
        page.add(card(text("Change password", 21, true), text("Use 12 to 1024 characters.", 15, false),
                current, next, confirm, save));
        return page;
    }

    private static PasswordField password(String prompt) {
        PasswordField field = new PasswordField();
        field.setPromptText(prompt);
        field.setAccessibleText(prompt);
        field.setMaxWidth(400);
        return field;
    }

    private static String display(Enum<?> value) {
        return value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
    }

    private static ComboBox<String> choices(String name, String... values) {
        ComboBox<String> box = new ComboBox<>();
        box.setAccessibleText(name);
        box.getItems().addAll(values);
        box.getSelectionModel().selectFirst();
        return box;
    }

    private static Label text(String value, int size, boolean bold) {
        Label label = new Label(value);
        label.setWrapText(true);
        label.setStyle("-fx-text-fill: #2A3748; -fx-font-size: " + size + "px;"
                + (bold ? "-fx-font-weight: bold;" : ""));
        return label;
    }

    private static VBox card(Node... children) {
        VBox box = new VBox(12, children);
        box.setPadding(new Insets(20));
        box.setStyle("-fx-background-color: white; -fx-background-radius: 18;");
        return box;
    }

    private static Button action(String label, Runnable handler) {
        Button button = new Button(label);
        button.setStyle("-fx-background-color: #2A3748; -fx-text-fill: white; -fx-padding: 9 18;"
                + "-fx-background-radius: 24; -fx-cursor: hand;");
        button.setOnAction(e -> handler.run());
        return button;
    }

    private final class Page extends VBox {
        private final Label feedback = text("", 16, true);

        Page(String title, String subtitle) {
            super(14);
            setPadding(new Insets(20, 10, 24, 0));
            setStyle("-fx-font-family: 'Glacial Indifference'; -fx-font-size: 16px; -fx-accent: #2A3748;");
            Label badge = text(actor == null ? "READ-ONLY PREVIEW" : "INSTRUCTOR", 13, true);
            badge.setStyle(badge.getStyle() + "-fx-background-color: #FF7A7A; -fx-padding: 5 12;"
                    + "-fx-background-radius: 18;");
            feedback.managedProperty().bind(feedback.visibleProperty());
            message("");
            add(badge, text(title, 32, true), text(subtitle, 17, false), feedback);
        }

        void add(Node... nodes) {
            getChildren().addAll(nodes);
        }

        void message(String value) {
            feedback.setText(value);
            feedback.setVisible(!value.isEmpty());
        }

        <T> void run(String pending, Callable<T> work, Consumer<T> success) {
            Task<T> task = new Task<>() {
                @Override
                protected T call() throws Exception {
                    return work.call();
                }
            };
            message(pending);
            setDisable(true);
            task.setOnSucceeded(e -> {
                setDisable(false);
                message("");
                success.accept(task.getValue());
            });
            task.setOnFailed(e -> {
                setDisable(false);
                Throwable cause = task.getException();
                if (cause instanceof AuthenticationException) {
                    message("The current password is incorrect.");
                } else if (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException) {
                    message(cause.getMessage());
                } else {
                    message("Could not complete the request. Reopen this section and try again.");
                }
            });
            Thread worker = new Thread(task, "instructor-dashboard");
            worker.setDaemon(true);
            worker.start();
        }
    }
}
