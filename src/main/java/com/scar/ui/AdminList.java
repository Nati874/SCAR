package com.scar.ui;

import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import static com.scar.ui.AdminViews.*;

// Limit the number of JavaFX controls built for large inventories and report histories.
final class AdminList<T> extends VBox {
    private static final int PAGE_SIZE = 8;
    private List<T> matches = List.of();

    List<T> matches() {
        return matches;
    }

    private final VBox rows = new VBox(12);
    private final Function<T, Node> render;

    AdminList(List<T> items, String prompt, Function<T, String> description,
              Function<T, String> category, Function<T, Node> render, String... filters) {
        super(14);
        this.render = render;
        TextField search = new TextField();
        search.setPromptText(prompt);
        search.setAccessibleText(prompt);
        HBox.setHgrow(search, Priority.ALWAYS);
        ComboBox<String> filter = new ComboBox<>();
        filter.getItems().addAll(filters);
        filter.getSelectionModel().selectFirst();
        filter.setAccessibleText("Filter list");
        getChildren().addAll(row(search, filter), rows);
        Runnable update = () -> {
            String query = search.getText().strip().toLowerCase(Locale.ROOT);
            matches = items.stream()
                    .filter(item -> filter.getSelectionModel().getSelectedIndex() == 0
                            || category.apply(item).equals(filter.getValue()))
                    .filter(item -> description.apply(item).toLowerCase(Locale.ROOT).contains(query))
                    .toList();
            show(matches, 0);
        };
        search.textProperty().addListener(observable -> update.run());
        filter.setOnAction(event -> update.run());
        update.run();
    }

    private void show(List<T> matches, int start) {
        rows.getChildren().clear();
        if (matches.isEmpty()) {
            rows.getChildren().add(panel(text("No matching records.", "muted")));
            return;
        }
        int end = Math.min(start + PAGE_SIZE, matches.size());
        if (matches.size() > PAGE_SIZE) {
            var previous = action("Previous", () -> show(matches, start - PAGE_SIZE), "secondary");
            var next = action("Next", () -> show(matches, end), "secondary");
            previous.setDisable(start == 0);
            next.setDisable(end == matches.size());
            rows.getChildren().add(row(text((start + 1) + " to " + end + " of " + matches.size()),
                    space(), previous, next));
        }
        matches.subList(start, end).forEach(item -> rows.getChildren().add(render.apply(item)));
    }
}
