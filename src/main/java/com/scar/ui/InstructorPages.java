package com.scar.ui;

import com.scar.model.FaultReportStatus;
import com.scar.model.Instructor;
import com.scar.model.ReservationStatus;
import com.scar.model.ResourceStatus;
import com.scar.model.TimeSlot;
import com.scar.service.AuthService;
import com.scar.service.AuthenticationException;
import com.scar.service.FaultReportService.FaultReportSummary;
import com.scar.service.FaultReportService;
import com.scar.service.InstructorCatalog.Item;
import com.scar.service.InstructorCatalog;
import com.scar.service.ReservationService.ReservationSummary;
import com.scar.service.ReservationService;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

final class InstructorPages {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private final FaultReportService faults;
    private final ReservationService reservations;
    private final Instructor actor;
    private final InstructorCatalog catalog;
    private final AuthService auth;

    InstructorPages(Instructor actor, InstructorCatalog catalog, AuthService auth,
                    FaultReportService faults, ReservationService reservations) {
        this.reservations = reservations;
        this.faults = faults;
        this.actor = actor;
        this.catalog = catalog;
        this.auth = auth;
    }

    VBox rooms(String query) {
        Page page = new Page("My room", query.isEmpty()
                ? "Check your assigned laboratories or browse all facilities."
                : "Search results for " + query);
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

    VBox reportFault(Runnable history) {
        Page page = new Page("Report Fault", "Select the affected room or device and describe what went wrong.");
        ComboBox<Item> target = new ComboBox<>();
        target.setAccessibleText("Affected facility");
        target.setPromptText("Select a room or equipment");
        target.setMaxWidth(Double.MAX_VALUE);
        TextArea details = new TextArea();
        details.setPromptText("What happened? Include any error messages or steps to reproduce it.");
        details.setAccessibleText("Fault details");
        details.setWrapText(true);
        details.setPrefRowCount(5);
        Button send = action("Submit report", () -> {
            Item item = target.getValue();
            String description = details.getText().strip();
            if (item == null || description.isEmpty() || description.length() > 2000) {
                page.message("Select a facility and enter between 1 and 2000 characters.");
                return;
            }
            page.run("Submitting report...", () -> item.room()
                    ? faults.reportRoomFault(actor, item.id(), description)
                    : faults.reportEquipmentFault(actor, item.id(), description), saved -> {
                target.setValue(null);
                details.clear();
                page.message("Report #" + saved.getReportId() + " submitted. Track it in Issue History.");
            });
        });
        send.setDisable(true);
        page.add(card(text("Room or equipment", 18, true), target, text("Fault details", 18, true),
                details, new FlowPane(10, 8, send, action("Issue History", history))));
        loadCatalog(page, items -> {
            target.getItems().setAll(items);
            if (items.isEmpty()) {
                page.message("There are no facilities to report yet.");
            }
            send.setDisable(actor == null || items.isEmpty());
        });
        return page;
    }

    VBox history() {
        Page page = new Page("Issue History", "Follow the maintenance status of your reports.");
        ComboBox<String> status = choices("Report status", "All reports", "Open", "In progress", "Resolved");
        VBox results = new VBox(12);
        page.add(status, results);
        Consumer<List<FaultReportSummary>> loaded = reports -> {
            Runnable refresh = () -> {
                results.getChildren().clear();
                for (var report : reports) {
                    if (status.getSelectionModel().getSelectedIndex() == 0
                            || status.getValue().equalsIgnoreCase(display(report.status()))) {
                        results.getChildren().add(card(text(report.resourceName() + "   /   "
                                        + display(report.status()), 19, true),
                                text("#" + report.reportId() + "   /   " + report.location()
                                        + "   /   " + DATE.format(report.reportedAt()), 15, false),
                                text(report.details(), 16, false)));
                    }
                }
                if (results.getChildren().isEmpty()) {
                    results.getChildren().add(text("No reports for this filter.", 16, false));
                }
            };
            status.setOnAction(e -> refresh.run());
            refresh.run();
        };
        if (actor == null) {
            loaded.accept(List.of(new FaultReportSummary(1L, "Workstation 02", "Block A",
                    "The monitor will not turn on.", LocalDateTime.now(), FaultReportStatus.OPEN)));
        } else {
            page.run("Loading reports...", () -> faults.getMyReportSummaries(actor), loaded);
        }
        return page;
    }

    VBox booking(Runnable myReservations) {
        Page page = new Page("Reservation", "Choose a date and a time range to check availability.");
        LocalDateTime start = LocalDateTime.now().plusHours(1).withMinute(0);
        if (start.getHour() == 23) {
            start = start.plusHours(1);
        }
        SlotFields fields = new SlotFields(start, start.plusHours(1));
        ComboBox<String> kind = choices("Resource type", "Rooms and labs", "Equipment");
        VBox results = new VBox(12);
        Runnable reset = () -> {
            results.getChildren().clear();
            page.message("");
        };
        kind.setOnAction(e -> reset.run());
        fields.onChange(reset);
        Button find = action("Check availability", () -> {
            reset.run();
            fields.submit(page, slot -> {
                boolean rooms = kind.getSelectionModel().getSelectedIndex() == 0;
                Consumer<List<Item>> show = options -> {
                    if (options.isEmpty()) {
                        page.message("Nothing is available. Try another time or resource type.");
                        return;
                    }
                    ComboBox<Item> selection = new ComboBox<>();
                    selection.setAccessibleText("Available resources");
                    selection.setMaxWidth(Double.MAX_VALUE);
                    selection.getItems().setAll(options);
                    selection.getSelectionModel().selectFirst();
                    Button book = action("Reserve", () -> {
                        Item target = selection.getValue();
                        if (slot.start().isBefore(LocalDateTime.now())) {
                            page.message("Choose a future start time.");
                            return;
                        }
                        page.run("Saving reservation...", () -> target.room()
                                ? reservations.reserveRoom(actor, target.id(), slot)
                                : reservations.reserveEquipment(actor, target.id(), slot), saved -> {
                            reset.run();
                            page.message("Reserved " + target.name() + " (#" + saved.getReservationId() + ").");
                        });
                    });
                    book.setDisable(actor == null);
                    results.getChildren().add(card(text("Available for " + range(slot.start(), slot.end()), 18, true),
                            selection, book));
                };
                if (actor == null) {
                    loadCatalog(page, items -> show.accept(items.stream().filter(item -> item.room() == rooms
                            && item.status() == ResourceStatus.AVAILABLE).toList()));
                } else {
                    page.run("Checking availability...", () -> catalog.available(actor, slot, rooms), show);
                }
            });
        });
        page.add(card(kind, fields, new FlowPane(10, 8, find, action("My reserve", myReservations))), results);
        return page;
    }

    private static String range(LocalDateTime start, LocalDateTime end) {
        return DATE.format(start) + " to " + (start.toLocalDate().equals(end.toLocalDate())
                ? TIME.format(end) : DATE.format(end));
    }

    VBox myReservations() {
        Page page = new Page("My reserve", "Manage bookings and review completed or cancelled sessions.");
        ComboBox<String> filter = choices("Reservation status", "All bookings", "Reserved", "Checked in",
                "Checked out", "Cancelled");
        VBox results = new VBox(12);
        page.add(filter, results);
        if (actor == null) {
            LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0);
            showBookings(page, filter, results, List.of(new ReservationSummary(1L, "Computing Lab",
                    "Laboratory", "Block A", start, start.plusHours(1), ReservationStatus.RESERVED)));
        } else {
            page.run("Loading bookings...", () -> reservations.getMyReservationSummaries(actor),
                    saved -> showBookings(page, filter, results, saved));
        }
        return page;
    }

    private void showBookings(Page page, ComboBox<String> filter, VBox results, List<ReservationSummary> saved) {
        Runnable refresh = () -> {
            results.getChildren().clear();
            for (var booking : saved) {
                if (filter.getSelectionModel().getSelectedIndex() != 0
                        && !filter.getValue().equalsIgnoreCase(display(booking.status()))) {
                    continue;
                }
                long id = booking.reservationId();
                VBox row = card(text(booking.resourceName() + "   /   " + display(booking.status()), 19, true),
                        text("#" + id + "   /   " + booking.resourceType() + "   /   " + booking.location(), 15, false),
                        text(range(booking.startTime(), booking.endTime()), 17, true));
                FlowPane actions = new FlowPane(10, 8);
                actions.setDisable(actor == null);
                Consumer<Runnable> change = operation -> page.run("Updating reservation...", () -> {
                    operation.run();
                    return null;
                }, ignored -> {
                    results.getChildren().clear();
                    filter.setOnAction(null);
                    filter.getSelectionModel().selectFirst();
                    page.run("Reservation updated. Refreshing...", () -> reservations.getMyReservationSummaries(actor),
                            updated -> {
                                showBookings(page, filter, results, updated);
                                page.message("Reservation #" + id + " updated.");
                            });
                });
                if (booking.status() == ReservationStatus.RESERVED) {
                    VBox editor = new VBox(8);
                    row.getChildren().addAll(actions, editor);
                    actions.getChildren().addAll(
                            action("Check in", () -> change.accept(() -> reservations.checkIn(actor, id))),
                            action("Reschedule", () -> {
                                SlotFields fields = new SlotFields(booking.startTime(), booking.endTime());
                                editor.getChildren().setAll(fields, action("Save new time", () ->
                                        fields.submit(page, slot -> change.accept(() -> reservations.reschedule(actor, id, slot)))));
                            }),
                            action("Cancel booking", () -> editor.getChildren().setAll(
                                    text("Cancel this reservation?", 16, true),
                                    new FlowPane(10, 8, action("Keep booking", () -> editor.getChildren().clear()),
                                            action("Confirm cancellation", () -> change.accept(() -> reservations.cancel(actor, id)))))));
                } else if (booking.status() == ReservationStatus.CHECKED_IN) {
                    actions.getChildren().add(action("Check out", () -> change.accept(() -> reservations.checkOut(actor, id))));
                    row.getChildren().add(actions);
                }
                results.getChildren().add(row);
            }
            if (results.getChildren().isEmpty()) {
                results.getChildren().add(text("No bookings for this filter.", 16, false));
            }
        };
        filter.setOnAction(e -> refresh.run());
        refresh.run();
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    private static final class SlotFields extends FlowPane {
        private final DatePicker day;
        private final TextField from = new TextField();
        private final TextField to = new TextField();

        SlotFields(LocalDateTime start, LocalDateTime end) {
            super(16, 10);
            day = new DatePicker(start.toLocalDate());
            day.setEditable(false);
            day.setAccessibleText("Reservation date");
            day.setPrefWidth(185);
            from.setText(TIME.format(start));
            to.setText(TIME.format(end));
            from.setAccessibleText("Start time");
            to.setAccessibleText("End time");
            from.setPrefColumnCount(6);
            to.setPrefColumnCount(6);
            getChildren().addAll(new VBox(6, text("Date", 15, true), day),
                    new VBox(6, text("Start (HH:mm)", 15, true), from),
                    new VBox(6, text("End (HH:mm)", 15, true), to));
        }

        void onChange(Runnable reset) {
            day.valueProperty().addListener(o -> reset.run());
            from.textProperty().addListener(o -> reset.run());
            to.textProperty().addListener(o -> reset.run());
        }

        void submit(Page page, Consumer<TimeSlot> accept) {
            if (day.getValue() == null) {
                page.message("Select a date.");
                return;
            }
            try {
                TimeSlot slot = new TimeSlot(day.getValue().atTime(LocalTime.parse(from.getText().strip(), TIME)),
                        day.getValue().atTime(LocalTime.parse(to.getText().strip(), TIME)));
                if (slot.start().isBefore(LocalDateTime.now())) {
                    page.message("Choose a future start time.");
                } else {
                    accept.accept(slot);
                }
            } catch (DateTimeParseException invalid) {
                page.message("Use 24-hour times, for example 09:00 and 10:30.");
            } catch (IllegalArgumentException invalid) {
                page.message("End time must be later than start time on the same day.");
            }
        }
    }

    VBox settings(String name) {
        Page page = new Page("Settings", name + "   /   Instructor" + (actor == null ? "" : "   /   " + actor.getEmail()));
        PasswordField current = password("Current password");
        PasswordField next = password("New password");
        PasswordField confirm = password("Confirm new password");
        Button save = action("Change password", () -> {
            if (current.getText().isEmpty()) {
                page.message("Enter your current password.");
                current.requestFocus();
                return;
            }
            if (next.getLength() < 12 || next.getLength() > 1024) {
                page.message("Use 12 to 1024 characters for the new password.");
                next.requestFocus();
                return;
            }
            if (!next.getText().equals(confirm.getText())) {
                page.message("The new passwords do not match.");
                confirm.requestFocus();
                return;
            }
            if (current.getText().equals(next.getText())) {
                page.message("Choose a password different from your current one.");
                next.requestFocus();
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
            }, ignored -> page.message("Password changed. Use your new password next time you sign in."));
        });
        save.setDisable(actor == null);
        confirm.setOnAction(event -> save.fire());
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
            if (!value.isEmpty() && getParent() != null) {
                for (Node parent = getParent(); parent != null; parent = parent.getParent()) {
                    if (parent instanceof javafx.scene.control.ScrollPane pane) {
                        pane.setVvalue(0);
                        break;
                    }
                }
            }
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
