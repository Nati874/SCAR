package com.scar.ui;

import com.scar.service.AdminCatalog.Overview;
import javafx.animation.ScaleTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.time.LocalDate;
import java.util.function.BiConsumer;

import static com.scar.ui.AdminViews.*;

final class AdminOverview {
    private static final String CORAL = "#FF7A7A";
    private static final String BLUE = "#347BC1";
    private static final String GREEN = "#279678";

    static VBox page(String name, Overview data, LocalDate from, LocalDate through,
                     BiConsumer<LocalDate, LocalDate> apply) {
        var bookings = data.bookings();
        HBox stats = row(
                metric("Rooms", data.rooms(), data.available() + " available"),
                metric("Equipment", data.equipment(), data.maintenance() + " in maintenance"),
                metric("Labs assigned", data.assigned(), (data.labs() - data.assigned()) + " unassigned"),
                metric("Active faults", data.pending() + data.inProgress(), data.pending() + " pending"));
        long total = bookings.totalBookings();
        VBox activity = panel(row(text("Reservations", "heading"), space(), action("Dates", () -> {
            chooseDates(stats, from, through, apply);
        }, "secondary")),
                text(from + " to " + through, "muted"),
                text(total + (total == 1 ? " booking" : " bookings") + "   /   " + bookings.roomBookings() + " room   /   "
                        + bookings.equipmentBookings() + " equipment", "muted"),
                bar("Reserved", bookings.reserved(), total, BLUE),
                bar("Checked in", bookings.checkedIn(), total, "#01657D"),
                bar("Checked out", bookings.checkedOut(), total, GREEN),
                bar("Cancelled", bookings.cancelled(), total, CORAL));
        VBox legend = new VBox(12, key("Pending", data.pending(), CORAL),
                key("In progress", data.inProgress(), BLUE), key("Resolved", data.resolved(), GREEN));
        HBox.setHgrow(legend, Priority.ALWAYS);
        legend.setAlignment(Pos.CENTER_LEFT);
        VBox faults = panel(text("Fault reports", "heading"), text("All reports by status", "muted"),
                row(ring(data), legend));
        for (VBox chart : new VBox[]{activity, faults}) {
            chart.setPrefWidth(410);
            HBox.setHgrow(chart, Priority.ALWAYS);
        }
        var hero = banner("Welcome, " + name + "!", "Campus facilities at a glance",
                "instructor-secure-data", 166);
        activity.setSpacing(16);
        faults.setSpacing(16);
        return new VBox(22, hero, stats, row(activity, faults));
    }

    private static void chooseDates(Node owner, LocalDate from, LocalDate through,
                                    BiConsumer<LocalDate, LocalDate> apply) {
        var start = new DatePicker(from);
        var end = new DatePicker(through);
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(owner.getScene().getWindow());
        dialog.setTitle("Reservation dates");
        dialog.setHeaderText("Count reservations starting in this date range");
        start.setEditable(false);
        end.setEditable(false);
        dialog.getDialogPane().setContent(row(text("From"), start, text("Through"), end));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(
                javafx.beans.binding.Bindings.createBooleanBinding(() -> start.getValue() == null
                        || end.getValue() == null || start.getValue().isAfter(end.getValue()),
                        start.valueProperty(), end.valueProperty()));
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            apply.accept(start.getValue(), end.getValue());
        }
    }

    private static VBox metric(String title, long count, String note) {
        VBox box = panel(text(title, "metric-label"), text(String.valueOf(count), "number"), text(note, "muted"));
        box.setPrefWidth(185);
        box.setSpacing(8);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private static HBox bar(String name, long count, long total, String color) {
        var label = text(name);
        label.setMinWidth(90);
        Region fill = new Region();
        fill.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 6;");
        StackPane track = new StackPane(fill);
        track.setAlignment(Pos.CENTER_LEFT);
        track.getStyleClass().add("track");
        fill.maxWidthProperty().bind(track.widthProperty().multiply(count / (double) Math.max(1, total)));
        HBox.setHgrow(track, Priority.ALWAYS);
        return row(label, track, text(String.valueOf(count), "metric-label"));
    }

    private static Node ring(Overview data) {
        long total = data.pending() + data.inProgress() + data.resolved();
        StackPane chart = new StackPane();
        double angle = 90;
        long[] values = {data.pending(), data.inProgress(), data.resolved()};
        String[] colors = {CORAL, BLUE, GREEN};
        for (int i = 0; i < values.length; i++) {
            double extent = -360.0 * values[i] / Math.max(1, total);
            Arc arc = new Arc(0, 0, 51, 51, angle, extent);
            arc.setFill(null);
            arc.setStrokeWidth(14);
            arc.setStroke(Color.web(colors[i]));
            // Keep all arcs centered on the same origin, regardless of their bounds.
            chart.getChildren().add(new javafx.scene.Group(new Circle(60, Color.TRANSPARENT), arc));
            angle += extent;
        }
        if (total == 0) {
            Circle empty = new Circle(51, Color.TRANSPARENT);
            empty.setStroke(Color.web("#EDF2F8"));
            empty.setStrokeWidth(14);
            chart.getChildren().add(empty);
        }
        chart.getChildren().add(text(String.valueOf(total), "heading"));
        ScaleTransition grow = new ScaleTransition(Duration.millis(360), chart);
        grow.setFromX(0.8);
        grow.setFromY(0.8);
        grow.setToX(1);
        grow.setToY(1);
        grow.play();
        return chart;
    }

    private static HBox key(String label, long count, String color) {
        return row(new Circle(5, Color.web(color)), text(label), space(), text(String.valueOf(count), "metric-label"));
    }
}
