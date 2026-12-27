package com.scar.ui;

import com.scar.model.Admin;
import com.scar.service.AdminCatalog;
import com.scar.service.AdminAccounts;
import com.scar.service.ReservationAuditService;
import com.scar.service.AuthService;
import com.scar.service.FacilityService;
import com.scar.service.FaultReportService;
import javafx.animation.*;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.scar.ui.AdminViews.*;

public final class AdminDashboard extends BorderPane {
    private LocalDate from = LocalDate.now().minusDays(6);
    private LocalDate through = LocalDate.now();
    private final Admin admin;
    private final AdminCatalog catalog;
    private final FacilityService facilities;
    private final FaultReportService faults;
    private final VBox sidebar = new VBox(5);
    private final List<Button> links = new ArrayList<>();
    private final Label title = text("", "heading");
    private final Label notice = text("", "notice");
    private final ScrollPane scroll = new ScrollPane();
    private final Timeline resize = new Timeline();
    private Runnable reload;
    private Runnable onPageShown;
    private boolean expanded = true;

    public AdminDashboard(Admin admin, AdminCatalog catalog, FacilityService facilities,
                          FaultReportService faults, AdminAccounts accounts, AuthService auth,
                          ReservationAuditService audit, BiConsumer<Label, Button> changePassword,
                          Runnable signOut) {
        this(admin, catalog, facilities, faults, accounts, auth, audit, changePassword, signOut, "Overview", false);
    }

    AdminDashboard(Admin admin, AdminCatalog catalog, FacilityService facilities,
                   FaultReportService faults, AdminAccounts accounts, AuthService auth,
                   ReservationAuditService audit, BiConsumer<Label, Button> changePassword,
                   Runnable signOut, String section, boolean collapsed) {
        this.admin = admin;
        this.catalog = catalog;
        this.facilities = facilities;
        this.faults = faults;
        InstructorDashboard.loadFont("/fonts/BodoniModa-Regular.ttf", 32);
        getStyleClass().addAll("admin", "instructor-page");
        getStylesheets().addAll(getClass().getResource("/instructor-pages.css").toExternalForm(),
                getClass().getResource("/admin.css").toExternalForm());

        Label brand = text("SCAR", "brand");
        Label role = text("ADMINISTRATOR", "role");
        VBox wordmark = new VBox(1, brand, role);
        wordmark.setPadding(new Insets(0, 12, 16, 12));
        Button toggle = InstructorDashboard.createSidebarToggle();
        HBox toggleRow = new HBox(toggle);
        toggleRow.setPadding(new Insets(0, 0, 14, 9));
        link("Overview", "M2 2H9V9H2ZM13 2H20V9H13ZM2 13H9V20H2ZM13 13H20V20H13Z",
                () -> load(() -> catalog.overview(admin, from, through),
                        data -> display(AdminOverview.page(admin.getFirstName(), data, from, through,
                                (start, end) -> {
                                    from = start;
                                    through = end;
                                    reload.run();
                                }))));
        link("Users", "M8 2A4 4 0 1 0 8 10A4 4 0 1 0 8 2M1 20Q1 13 8 13T15 20M15 3Q22 6 15 10M16 13Q22 14 22 20",
                () -> load(() -> accounts.directory(admin),
                        users -> display(new AdminUsers(admin, accounts, auth, this, changePassword == null).page(users))));
        link("History", "M2 10A9 9 0 1 1 5 18M2 4V10H8M12 6V12L16 14",
                () -> {
                    var history = new AdminHistory(admin, audit, this);
                    display(history.page());
                    history.search();
                });
        link("Rooms", "M2 20H21M5 20V3H17V20M13 12H14",
                () -> load(() -> facilities.getRooms(admin),
                        rooms -> display(new AdminRooms(admin, facilities, this).page(rooms))));
        link("Assignments", "M8 2A4 4 0 1 0 8 10A4 4 0 1 0 8 2M1 20Q1 13 8 13T15 20M18 7V15M14 11H22",
                () -> load(() -> facilities.assignments(admin),
                        data -> display(AdminAssignments.page(data, admin, facilities, this))));
        link("Equipment", "M1 3H21V16H1ZM11 16V20M6 20H16",
                () -> load(() -> catalog.inventory(admin),
                        data -> display(new AdminEquipment(admin, facilities, this).page(data))));
        link("Fault reports", "M11 2L21 20H1ZM11 8V13M11 15V17",
                () -> load(() -> faults.getAdminReports(admin),
                        reports -> display(AdminReports.page(reports, admin, faults, this))));
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button exit = nav("Sign out", "M10 2H2V20H10M14 6L20 11L14 16M20 11H7");
        exit.setOnAction(event -> signOut.run());
        sidebar.getChildren().addAll(wordmark, toggleRow);
        sidebar.getChildren().addAll(links);
        sidebar.getChildren().addAll(spacer, exit);
        sidebar.setPadding(new Insets(24, 14, 20, 14));
        sidebar.setPrefWidth(212);
        sidebar.setMinWidth(78);
        toggle.setOnAction(event -> {
            expanded = !expanded;
            brand.setText(expanded ? "SCAR" : "S");
            role.setVisible(expanded);
            role.setManaged(expanded);
            toggle.setAccessibleText(expanded ? "Collapse sidebar" : "Expand sidebar");
            toggle.getTooltip().setText(toggle.getAccessibleText());
            for (Node item : sidebar.getChildren()) {
                if (item instanceof Button button) {
                    button.setContentDisplay(expanded ? ContentDisplay.LEFT : ContentDisplay.GRAPHIC_ONLY);
                }
            }
            resize.stop();
            resize.getKeyFrames().setAll(new KeyFrame(Duration.millis(280),
                    new KeyValue(toggle.getGraphic().rotateProperty(), expanded ? 180 : 0, Interpolator.EASE_BOTH),
                    new KeyValue(sidebar.prefWidthProperty(), expanded ? 212 : 78, Interpolator.EASE_BOTH)));
            resize.play();
        });
        setLeft(sidebar);

        Label feedback = text("");
        feedback.managedProperty().bind(feedback.textProperty().isNotEmpty());
        Node accountControl;
        if (changePassword == null) {
            accountControl = text("Preview - temporary data", "status");
        } else {
            Button password = new Button("Change password");
            password.getStyleClass().addAll("action", "secondary");
            password.setOnAction(event -> changePassword.accept(feedback, password));
            accountControl = password;
        }
        Label account = text(admin.getFirstName() + " " + admin.getLastName(), "metric-label");
        account.setTooltip(new Tooltip(admin.getEmail()));
        HBox toolbar = row(title, space(), action("Refresh", () -> navigate(title.getText(), reload), "secondary"),
                accountControl, account);
        notice.visibleProperty().bind(notice.textProperty().isNotEmpty());
        notice.managedProperty().bind(notice.visibleProperty());
        scroll.setFitToWidth(true);
        scroll.setMinWidth(0);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox surface = new VBox(12, toolbar, feedback, notice, scroll);
        surface.getStyleClass().add("surface");
        setCenter(surface);
        BorderPane.setMargin(surface, new Insets(14, 14, 14, 0));
        if (collapsed) {
            toggle.fire();
            resize.jumpTo(resize.getTotalDuration());
        }
        String initial = section.replace('_', ' ').replace('-', ' ').trim();
        links.stream().filter(button -> button.getText().equalsIgnoreCase(initial))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown admin section: " + section))
                .fire();
    }

    private Button nav(String label, String path) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.setStroke(Color.WHITE);
        icon.setStrokeWidth(1.8);
        icon.setFill(Color.TRANSPARENT);
        Button button = new Button(label, icon);
        button.getStyleClass().add("nav");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAccessibleText(label);
        button.setTooltip(new Tooltip(label));
        return button;
    }

    private void link(String label, String path, Runnable open) {
        Button button = nav(label, path);
        button.setOnAction(event -> navigate(label, open));
        links.add(button);
    }

    private void navigate(String label, Runnable open) {
        reload = open;
        title.setText(label);
        notice.setText("");
        links.forEach(link -> link.pseudoClassStateChanged(PseudoClass.getPseudoClass("selected"),
                label.equals(link.getText())));
        open.run();
    }

    void onPageShown(Runnable handler) {
        onPageShown = handler;
    }

    private void display(Node page) {
        VBox wrapper = new VBox(page);
        wrapper.setPadding(new Insets(6, 9, 16, 6));
        scroll.setContent(wrapper);
        scroll.setVvalue(0);
        FadeTransition fade = new FadeTransition(Duration.millis(220), wrapper);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(220), wrapper);
        slide.setFromY(10);
        slide.setToY(0);
        var entrance = new ParallelTransition(fade, slide);
        entrance.setOnFinished(event -> {
            if (onPageShown != null) onPageShown.run();
        });
        entrance.play();
    }

    private <T> void load(Supplier<T> fetch, Consumer<T> render) {
        scroll.setContent(text("Loading...", "muted"));
        run(fetch, render);
    }

    void saved(String message) {
        notice.setText(message);
        reload.run();
    }

    void save(Runnable operation, String message) {
        notice.setText("");
        run(() -> {
            operation.run();
            return message;
        }, this::saved);
    }

    void message(String value) {
        notice.setText(value);
    }

    <T> void run(Supplier<T> operation, Consumer<T> success) {
        Task<T> task = new Task<>() {
            @Override protected T call() { return operation.get(); }
        };
        setDisable(true);
        task.setOnSucceeded(event -> {
            setDisable(false);
            success.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            setDisable(false);
            Throwable error = task.getException();
            if (!(error instanceof IllegalArgumentException || error instanceof SecurityException
                    || error instanceof com.scar.service.AuthenticationException)) {
                LoggerFactory.getLogger(AdminDashboard.class).warn("Admin operation failed", error);
            }
            notice.setText(error instanceof com.scar.service.AuthenticationException ? "Administrator password is incorrect."
                    : error instanceof IllegalArgumentException || error instanceof IllegalStateException
                    || error instanceof SecurityException ? error.getMessage() : "Could not complete the request. Try again.");
            if (scroll.getContent() instanceof Label) {
                scroll.setContent(action("Try again", () -> navigate(title.getText(), reload)));
                if (onPageShown != null) onPageShown.run();
            }
        });
        Thread worker = new Thread(task, "scar-admin");
        worker.setDaemon(true);
        worker.start();
    }
}
