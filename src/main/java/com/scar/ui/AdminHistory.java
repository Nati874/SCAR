package com.scar.ui;

import com.scar.model.Admin;
import com.scar.model.ReservationEventType;
import com.scar.service.ReservationAuditService;
import com.scar.service.ReservationAuditService.Entry;
import com.scar.service.ReservationAuditService.Filter;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.springframework.data.domain.Page;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

import static com.scar.ui.AdminViews.*;

final class AdminHistory {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private final Admin actor;
    private final ReservationAuditService audit;
    private final AdminDashboard dashboard;
    private final TextField user = field("Actor ID", "");
    private final TextField booking = field("Reservation number", "");
    private final ComboBox<String> type = new ComboBox<>();
    private final DatePicker start = new DatePicker();
    private final DatePicker end = new DatePicker();
    private final VBox results = new VBox(12);

    AdminHistory(Admin actor, ReservationAuditService audit, AdminDashboard dashboard) {
        this.actor = actor;
        this.audit = audit;
        this.dashboard = dashboard;
    }

    VBox page() {
        type.setAccessibleText("Event type");
        type.getItems().add("All events");
        for (var event : ReservationEventType.values()) type.getItems().add(label(event));
        type.getSelectionModel().selectFirst();
        for (var date : new DatePicker[]{start, end}) {
            date.setEditable(false);
            date.setPrefWidth(144);
            date.setAccessibleText(date == start ? "From date" : "Through date");
        }
        user.setOnAction(event -> search());
        booking.setOnAction(event -> search());
        var reset = action("Clear", () -> {
            user.clear();
            booking.clear();
            start.setValue(null);
            end.setValue(null);
            type.getSelectionModel().selectFirst();
            search();
        }, "secondary");
        return new VBox(14, banner("Reservation history", "Campus-wide activity by event date",
                "instructor-time-management"), panel(row(user, booking, type),
                row(text("From"), start, text("Through"), end, space(), reset, action("Search", this::search))),
                results);
    }

    void search() {
        Long id = null;
        if (!booking.getText().isBlank()) {
            try {
                id = Long.valueOf(booking.getText().strip());
                if (id < 1) throw new NumberFormatException();
            } catch (NumberFormatException error) {
                dashboard.message("Enter a positive reservation number.");
                return;
            }
        }
        int selected = type.getSelectionModel().getSelectedIndex();
        Filter filter = new Filter(start.getValue() == null ? null : start.getValue().atStartOfDay(),
                end.getValue() == null ? null : end.getValue().plusDays(1).atStartOfDay(),
                user.getText().isBlank() ? null : user.getText().strip(), id,
                selected <= 0 ? null : ReservationEventType.values()[selected - 1]);
        load(filter, 0);
    }

    private void load(Filter filter, int index) {
        dashboard.message("");
        dashboard.run(() -> audit.entries(actor, filter, index), page -> {
            var previous = action("Previous", () -> load(filter, index - 1), "secondary");
            previous.setDisable(!page.hasPrevious());
            var next = action("Next", () -> load(filter, index + 1), "secondary");
            next.setDisable(!page.hasNext());
            var export = action("Export CSV", () -> export(filter));
            export.setDisable(page.isEmpty());
            results.getChildren().setAll(row(text(page.getTotalElements() + " events", "metric-label"),
                    space(), export, previous, text((index + 1) + " / " + Math.max(1, page.getTotalPages())), next));
            if (page.isEmpty()) results.getChildren().add(panel(text("No matching events.", "muted")));
            page.forEach(entry -> results.getChildren().add(card(entry)));
        });
    }

    private VBox card(Entry entry) {
        var card = panel(row(text("#" + entry.reservationId() + "   " + entry.resource(), "heading"),
                        space(), text(label(entry.event()), "status")),
                text("Booked by " + entry.bookedBy()),
                text("Time slot   " + slot(entry.start(), entry.end()) + "   /   " + label(entry.status())),
                text(DATE.format(entry.occurredAt()) + "   /   Action by " + entry.actor(), "muted"));
        if (entry.event() == ReservationEventType.RESCHEDULED && entry.previousStart() != null) {
            card.getChildren().add(text("Previous slot   " + slot(entry.previousStart(), entry.previousEnd()), "muted"));
        }
        return card;
    }

    private static String slot(LocalDateTime start, LocalDateTime end) {
        return DATE.format(start) + " to " + DATE.format(end);
    }

    private static String label(Enum<?> value) {
        String word = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }

    private void export(Filter filter) {
        var chooser = new FileChooser();
        chooser.setTitle("Export all matching reservation events");
        chooser.setInitialFileName("reservation-history.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        var target = chooser.showSaveDialog(dashboard.getScene().getWindow());
        if (target != null) dashboard.run(() -> write(filter, target.toPath()),
                count -> dashboard.message("Exported " + count + " reservation events."));
    }

    private int write(Filter filter, Path file) {
        int count = 0;
        try (var out = Files.newBufferedWriter(file)) {
            out.write("reservation_id,resource,booked_by,actor,event,occurred_at,start,end,status,previous_start,previous_end\n");
            Page<Entry> page;
            int index = 0;
            do {
                page = audit.entries(actor, filter, index++);
                for (var e : page) {
                    out.write(csv(e.reservationId(), e.resource(), e.bookedBy(), e.actor(), e.event(), e.occurredAt(),
                            e.start(), e.end(), e.status(), e.previousStart(), e.previousEnd()));
                    out.newLine();
                    count++;
                }
            } while (page.hasNext());
        } catch (IOException error) {
            throw new IllegalArgumentException("Could not complete export. Check the destination and try again.");
        }
        return count;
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
