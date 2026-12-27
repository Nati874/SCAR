package com.scar.ui;

import com.scar.model.Laboratory;
import com.scar.model.Person;
import com.scar.model.ReservationStatus;
import com.scar.model.Student;
import com.scar.model.TimeSlot;
import com.scar.service.AuthService;
import com.scar.service.AuthenticationException;
import com.scar.service.FacilityService;
import com.scar.service.FaultReportService;
import com.scar.service.ReservationService;
import com.scar.service.UserSession;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.util.converter.LocalTimeStringConverter;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StudentDashboard extends BorderPane {
    private static final Logger LOGGER = LoggerFactory.getLogger(StudentDashboard.class);
    private static final String NAVY = "#293748";
    private static final String CORAL = "#FF766B";
    private static final String BACKGROUND = "#F3F5F9";
    private static final String MUTED = "#65717E";
    private static final String CARD_STYLE =
            "-fx-background-color: white; -fx-background-radius: 20;"
                    + "-fx-effect: dropshadow(gaussian, rgba(41,55,72,0.08), 14, 0, 0, 5);";

    private final BorderPane content = new BorderPane();
    private final VBox pageContent = new VBox(18);
    private final ScrollPane pageScroll = new ScrollPane(pageContent);
    private final Map<Section, Button> navigationButtons = new EnumMap<>(Section.class);
    private final Map<Node, ParallelTransition> hoverTransitions = new IdentityHashMap<>();
    private final TextField search = new TextField();
    private final ProgressBar progress = new ProgressBar();
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy");
    private final boolean backendConnected;
    private final UserSession userSession;
    private final FacilityService facilityService;
    private final ReservationService reservationService;
    private final FaultReportService faultReportService;
    private final AuthService authService;
    private final Student authenticatedUser;
    private final Runnable onSignOut;
    private Label toolbarInitial;
    private final List<Booking> reservations = new ArrayList<>();
    private final List<ReportItem> faultReports = new ArrayList<>();

    private String bookingFilter = "All";
    private Long newBookingId;
    private Section activeSection = Section.HOME;
    private ParallelTransition sectionTransition;

    public StudentDashboard() {
        this("HOME");
    }

    StudentDashboard(String section) {
        this(null, null, null, null, null, null, Section.valueOf(section.toUpperCase(Locale.ROOT)));
    }

    public StudentDashboard(
            UserSession userSession,
            FacilityService facilityService,
            ReservationService reservationService,
            FaultReportService faultReportService,
            AuthService authService,
            Runnable onSignOut) {
        this(userSession, facilityService, reservationService, faultReportService, authService, onSignOut, Section.HOME);
    }

    private StudentDashboard(
            UserSession userSession, FacilityService facilityService,
            ReservationService reservationService, FaultReportService faultReportService,
            AuthService authService, Runnable onSignOut, Section initialSection) {
        boolean noBackendServices = userSession == null && facilityService == null
                && reservationService == null && faultReportService == null && authService == null && onSignOut == null;
        boolean allBackendServices = userSession != null && facilityService != null
                && reservationService != null && faultReportService != null && authService != null && onSignOut != null;
        if (!noBackendServices && !allBackendServices) {
            throw new IllegalArgumentException("All authenticated dashboard services are required");
        }
        backendConnected = allBackendServices;
        this.userSession = userSession;
        this.facilityService = facilityService;
        this.reservationService = reservationService;
        this.faultReportService = faultReportService;
        this.onSignOut = onSignOut;
        this.authService = authService;
        if (backendConnected) {
            Person person = userSession.currentUser().orElseThrow(
                    () -> new SecurityException("A signed-in account is required"));
            if (!(person instanceof Student student)) {
                throw new SecurityException("The student dashboard requires a student account");
            }
            authenticatedUser = student;
        } else {
            authenticatedUser = new Student("Nathnael", null, "A.", null,
                    "student@example.edu", "SAMPLE", 2, "Computer Science");
            reservations.addAll(sampleReservations());
        }
        setStyle("-fx-background-color: " + NAVY + ";");
        setLeft(createSidebar());
        setCenter(content);
        BorderPane.setMargin(content, new Insets(12));
        content.setStyle(
                "-fx-background-color: " + BACKGROUND + ";"
                        + "-fx-background-radius: 30;"
        );
        content.setTop(createToolbar());
        pageScroll.setFitToWidth(true);
        pageScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pageScroll.setPannable(true);
        pageScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        content.setCenter(pageScroll);
        BorderPane.setMargin(pageScroll, new Insets(8, 28, 30, 28));
        pageContent.setPadding(new Insets(0, 6, 12, 6));
        showSection(initialSection);
    }

    private VBox createSidebar() {
        Label logo = new Label("SCAR");
        logo.setFont(Font.font("Georgia", FontWeight.BOLD, 32));
        logo.setTextFill(Color.WHITE);
        VBox.setMargin(logo, new Insets(6, 0, 48, 22));

        VBox navigation = new VBox(10);
        for (Section section : Section.values()) {
            if (section == Section.LOG_OUT) {
                continue;
            }
            Button button = createNavigationButton(section);
            navigationButtons.put(section, button);
            navigation.getChildren().add(button);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button signOut = createNavigationButton(Section.LOG_OUT);
        navigationButtons.put(Section.LOG_OUT, signOut);

        VBox sidebar = new VBox(0, logo, navigation, spacer, signOut);
        sidebar.setAlignment(Pos.TOP_LEFT);
        sidebar.setPadding(new Insets(28, 12, 20, 12));
        sidebar.setPrefWidth(228);
        sidebar.setMinWidth(210);
        sidebar.setStyle(
                "-fx-background-color: " + NAVY + ";"
                        + "-fx-background-radius: 0 24 24 0;"
        );
        return sidebar;
    }

    private Button createNavigationButton(Section section) {
        Button button = new Button(
                section.label, createIcon(section.iconPath, Color.WHITE, section.strokedIcon));
        button.setAlignment(Pos.CENTER_LEFT);
        button.setContentDisplay(javafx.scene.control.ContentDisplay.LEFT);
        button.setGraphicTextGap(14);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMinHeight(42);
        button.setPadding(new Insets(0, 12, 0, 14));
        button.setAccessibleText(section.label);
        button.setStyle(navigationStyle(section == activeSection));
        button.setOnAction(event -> showSection(section));
        button.setOnMouseEntered(event -> {
            if (section != activeSection) {
                button.setStyle(navigationStyle(false, true));
            }
            animateHover(button, 1.015, 3, 0);
        });
        button.setOnMouseExited(event -> {
            button.setStyle(navigationStyle(section == activeSection));
            animateHover(button, 1, 0, 0);
        });
        return button;
    }

    private String navigationStyle(boolean active) {
        return navigationStyle(active, false);
    }

    private String navigationStyle(boolean active, boolean hovered) {
        String background = active ? "#111111" : hovered ? "#39485A" : "transparent";
        return "-fx-background-color: " + background + ";"
                + "-fx-background-radius: 22;"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 15px;"
                + "-fx-font-weight: " + (active ? "bold" : "normal") + ";"
                + "-fx-cursor: hand;";
    }

    private Node createToolbar() {
        search.setPromptText("Search rooms and equipment");
        search.setAccessibleText("Search rooms and equipment");
        search.setPrefWidth(242);
        search.setStyle(
                "-fx-background-color: transparent; -fx-border-color: transparent;"
                        + "-fx-prompt-text-fill: " + MUTED + "; -fx-font-size: 14px;"
        );
        search.setOnAction(event -> showSection(Section.RESERVE));

        HBox searchBox = new HBox(6, createIcon(
                "M11 3a8 8 0 1 0 0 16a8 8 0 0 0 0-16 M17 17l5 5",
                Color.web(NAVY), true
        ), search);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setMaxWidth(330);

        Button settings = new Button("", createIcon(
                "M10 1l2 0 1 2.2 2 .8 2.2-1 1.4 1.4-1 2.2.8 2L21 9v2l-2.2 1-.8 2 1 2.2-1.4 1.4-2.2-1-2 .8L12 20h-2l-1-2.2-2-.8-2.2 1-1.4-1.4 1-2.2-.8-2L1 11V9l2.2-1 .8-2-1-2.2L4.4 2.4l2.2 1 2-.8z M11 7a3 3 0 1 0 0 6a3 3 0 0 0 0-6",
                Color.web(NAVY)
        ));
        settings.setAccessibleText("Open profile and settings");
        settings.setStyle("-fx-background-color: transparent; -fx-cursor: hand;");
        settings.setOnAction(event -> showSection(Section.PROFILE));
        addHoverAnimation(settings, 1.12, 0, 0);

        toolbarInitial = styledLabel(
                authenticatedUser.getFirstName().substring(0, 1).toUpperCase(Locale.ROOT),
                16, NAVY, true);
        StackPane avatar = new StackPane(new Circle(21, Color.WHITE), toolbarInitial);
        avatar.setAccessibleText(backendConnected ? "Student profile" : "Sample student profile");
        avatar.setStyle("-fx-cursor: hand;");
        avatar.setOnMouseClicked(event -> showSection(Section.PROFILE));
        addHoverAnimation(avatar, 1.08, 0, -2);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox toolbar = new HBox(22, spacer, searchBox, settings, avatar);
        toolbar.setAlignment(Pos.CENTER_RIGHT);
        toolbar.setPadding(new Insets(18, 38, 12, 32));

        progress.setVisible(false);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.setPrefHeight(3);
        progress.setStyle("-fx-accent: " + CORAL + ";");
        return new VBox(toolbar, progress);
    }

    private <T> void load(Label feedback, String error, Supplier<T> operation, Consumer<T> success) {
        Task<T> task = new Task<>() {
            @Override protected T call() {
                return operation.get();
            }
        };
        feedback.setText("");
        setDisable(true);
        progress.setVisible(true);
        task.setOnSucceeded(event -> {
            setDisable(false);
            progress.setVisible(false);
            success.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            setDisable(false);
            progress.setVisible(false);
            showServiceError(feedback, error, task.getException());
        });
        Thread worker = new Thread(task, "student-dashboard");
        worker.setDaemon(true);
        worker.start();
    }

    private void showSection(Section section) {
        boolean firstSection = pageContent.getChildren().isEmpty();
        if (!firstSection && section == activeSection) {
            return;
        }

        if (section != Section.RESERVE) {
            search.clear();
        }
        activeSection = section;
        navigationButtons.forEach((item, button) ->
                button.setStyle(navigationStyle(item == activeSection)));
        if (firstSection) {
            pageContent.getChildren().setAll(createPage(section));
            pageScroll.setVvalue(0);
            return;
        }

        if (sectionTransition != null) {
            sectionTransition.stop();
        }
        pageContent.setDisable(true);

        FadeTransition fadeOut = new FadeTransition(Duration.millis(130), pageContent);
        fadeOut.setToValue(0);
        TranslateTransition slideOut = new TranslateTransition(Duration.millis(150), pageContent);
        slideOut.setToY(-8);
        sectionTransition = new ParallelTransition(fadeOut, slideOut);
        sectionTransition.setInterpolator(Interpolator.EASE_BOTH);
        sectionTransition.setOnFinished(event -> {
            pageContent.getChildren().setAll(createPage(section));
            pageScroll.setVvalue(0);
            pageContent.setOpacity(0);
            pageContent.setTranslateY(10);

            FadeTransition fadeIn = new FadeTransition(Duration.millis(220), pageContent);
            fadeIn.setToValue(1);
            TranslateTransition slideIn = new TranslateTransition(Duration.millis(220), pageContent);
            slideIn.setToY(0);
            sectionTransition = new ParallelTransition(fadeIn, slideIn);
            sectionTransition.setInterpolator(Interpolator.EASE_OUT);
            sectionTransition.setOnFinished(finishEvent -> {
                pageContent.setDisable(false);
                sectionTransition = null;
            });
            sectionTransition.play();
        });
        sectionTransition.play();
    }

    private Node createPage(Section section) {
        return switch (section) {
            case HOME -> createHomePage();
            case RESERVE -> createReservePage(section);
            case RESERVATIONS -> createReservationsPage(section);
            case REPORT_FAULT -> createFaultReportPage(section);
            case PROFILE -> createProfilePage(section);
            case LOG_OUT -> createSignOutPage();
        };
    }

    private VBox createSignOutPage() {
        Label heading = styledLabel("Sign out of SCAR?", 24, NAVY, true);
        Label notice = styledLabel(backendConnected
                ? "Your bookings and reports are saved. Sign in again to see them."
                : "Closing the preview discards all changes made in this session.", 14, MUTED, false);
        notice.setWrapText(true);
        notice.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        ImageView art = imageView("/images/sign-in-pana.png", "Student account");
        art.setFitHeight(180);
        art.setFitWidth(260);
        Button close = createActionButton(backendConnected ? "Sign out" : "Close dashboard", () -> {
            setDisable(true);
            FadeTransition fade = new FadeTransition(Duration.millis(260), this);
            fade.setToValue(0);
            fade.setInterpolator(Interpolator.EASE_BOTH);
            fade.setOnFinished(event -> {
                if (backendConnected) {
                    userSession.signOut();
                    onSignOut.run();
                } else {
                    Platform.exit();
                }
            });
            fade.play();
        });
        Button stay = secondaryButton("Stay signed in", () -> showSection(Section.HOME));
        if (!backendConnected) stay.setText("Go back");
        HBox actions = new HBox(12, stay, close);
        actions.setAlignment(Pos.CENTER);
        VBox confirmation = new VBox(18, art, heading, notice, actions);
        confirmation.setAlignment(Pos.CENTER);
        confirmation.setPadding(new Insets(30));
        confirmation.setMaxWidth(530);
        confirmation.setStyle(CARD_STYLE);
        VBox page = new VBox(confirmation);
        page.setAlignment(Pos.CENTER);
        page.setPadding(new Insets(24, 0, 0, 0));
        return page;
    }

    private VBox createHomePage() {
        Label dataFeedback = feedbackLabel();
        Label greeting = styledLabel("Welcome, " + displayName(), 25, Color.BLACK, true);
        Label subtitle = styledLabel(
                "Book campus spaces and keep track of your reservations.", 14, NAVY, false);
        VBox welcome = new VBox(3, greeting, subtitle);

        HBox featureRow = new HBox(20, createClassroomIllustration(), createExploreCard());
        featureRow.setAlignment(Pos.CENTER);
        featureRow.setPrefHeight(300);

        HBox summaryRow = new HBox(18);
        Runnable render = () -> summaryRow.getChildren().setAll(createUpcomingReservationCard(), createStatusCard());
        if (backendConnected) {
            load(dataFeedback, "Could not load your dashboard", () ->
                    new HomeData(fetchReservations(), fetchFaultReports()), data -> {
                reservations.clear();
                reservations.addAll(data.bookings());
                faultReports.clear();
                faultReports.addAll(data.reports());
                render.run();
            });
        } else {
            render.run();
        }
        summaryRow.setAlignment(Pos.CENTER);
        VBox.setVgrow(summaryRow, Priority.ALWAYS);

        VBox home = new VBox(14, welcome, featureRow, summaryRow, dataFeedback);
        home.setAlignment(Pos.TOP_LEFT);
        home.setFillWidth(true);
        return home;
    }

    private StackPane createClassroomIllustration() {
        ImageView classroom = imageView(
                "/images/college-class-bro.png",
                "Students in a classroom illustration"
        );
        classroom.setFitHeight(300);
        StackPane illustration = new StackPane(classroom);
        illustration.setMinWidth(300);
        illustration.setPrefWidth(465);
        classroom.fitWidthProperty().bind(javafx.beans.binding.Bindings.min(465, illustration.widthProperty()));
        HBox.setHgrow(illustration, Priority.ALWAYS);
        return illustration;
    }

    private VBox createExploreCard() {
        Label title = styledLabel("Find a space for your next class", 17, Color.WHITE, true);
        title.setWrapText(true);
        title.setAlignment(Pos.CENTER);
        title.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        ImageView computer = imageView(
                "/images/desktop-computer-pana.png",
                "Desktop computer illustration"
        );
        computer.setFitWidth(205);
        computer.setFitHeight(155);
        VBox card = new VBox(10,
                title,
                computer,
                createTextButton("Explore classrooms", () -> showSection(Section.RESERVE))
        );
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(16));
        card.setPrefWidth(250);
        card.setMinWidth(218);
        card.setStyle(
                "-fx-background-color: " + CORAL + ";"
                        + "-fx-background-radius: 22;"
        );
        addHoverAnimation(card, 1.025, 0, -4);
        return card;
    }

    private VBox createUpcomingReservationCard() {
        Label heading = styledLabel("Upcoming reservation", 17, Color.WHITE, true);
        VBox card = new VBox(9, heading);
        if (!backendConnected) card.getChildren().add(styledLabel("SAMPLE", 10, "#E4F0FF", true));
        Booking next = reservations.stream()
                .filter(Booking::upcoming)
                .min(java.util.Comparator.comparing(Booking::date).thenComparing(Booking::start))
                .orElse(null);
        if (next == null) {
            card.getChildren().add(styledLabel("No upcoming reservations", 15, Color.WHITE, true));
        } else {
            card.getChildren().addAll(
                    styledLabel(next.date().format(DAY), 20, Color.WHITE, true),
                    styledLabel(next.start().format(CLOCK) + " – " + next.end().format(CLOCK), 14, Color.WHITE, false),
                    styledLabel(next.location() + " · " + next.resource(), 13, Color.WHITE, false));
        }
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(18, 12, 16, 12));
        card.setPrefWidth(270);
        card.setMinWidth(230);
        card.setMinHeight(180);
        card.setStyle(
                "-fx-background-color: #2865B1;"
                        + "-fx-background-radius: 20;"
        );
        addHoverAnimation(card, 1.02, 0, -4);
        return card;
    }

    private VBox createStatusCard() {
        Label heading = styledLabel("Current status", 17, NAVY, true);
        long upcoming = reservations.stream().filter(Booking::upcoming).count();
        long openReports = faultReports.stream()
                .filter(report -> "OPEN".equals(report.status())).count();
        VBox statusLines = new VBox(13,
                createStatusLine("Reservations", upcoming + " upcoming"),
                createStatusLine("Fault reports", openReports + " open"),
                createStatusLine("Account", backendConnected ? "Student" : "Preview session")
        );

        VBox card = new VBox(16, heading, statusLines);
        card.setPadding(new Insets(22, 24, 20, 24));
        card.setMinHeight(180);
        card.setStyle(CARD_STYLE);
        HBox.setHgrow(card, Priority.ALWAYS);
        addHoverAnimation(card, 1.015, 0, -3);
        return card;
    }

    private HBox createStatusLine(String title, String value) {
        Circle marker = new Circle(4, Color.web(CORAL));
        Label titleLabel = styledLabel(title, 13, NAVY, true);
        Label valueLabel = styledLabel(value, 13, MUTED, false);
        VBox text = new VBox(2, titleLabel, valueLabel);
        HBox line = new HBox(12, marker, text);
        line.setAlignment(Pos.CENTER_LEFT);
        return line;
    }

    private HBox sectionHeader(Section section) {
        String illustration = switch (section) {
            case RESERVE -> "Laboratory-rafiki";
            case RESERVATIONS -> "Studying-rafiki";
            case REPORT_FAULT -> "instructor-maintenance";
            case PROFILE -> "Studying-bro";
            default -> throw new IllegalArgumentException("No banner for " + section);
        };
        ImageView art = imageView("/images/" + illustration + ".png", section.pageTitle, 288);
        art.setFitHeight(section == Section.REPORT_FAULT ? 112 : 144);
        art.setFitWidth(152);
        Label description = styledLabel(section.description, 14, NAVY, false);
        description.setWrapText(true);
        VBox copy = new VBox(7, styledLabel(section.pageTitle, 25, NAVY, true), description);
        if (!backendConnected) {
            copy.getChildren().add(styledLabel("Preview only  ·  Changes stay in this session", 12, MUTED, true));
        }
        copy.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(copy, Priority.ALWAYS);
        HBox header = new HBox(14, copy, art);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(4, 20, 4, 24));
        header.setStyle("-fx-background-radius: 22; -fx-background-color: "
                + (section == Section.RESERVE || section == Section.REPORT_FAULT
                        ? "#FFE6E1" : "#E0EDFF") + ";");
        return header;
    }

    private VBox createReservePage(Section section) {
        ScheduleFields schedule = new ScheduleFields(LocalDate.now().plusDays(1),
                LocalTime.of(10, 0), LocalTime.of(11, 0));
        ComboBox<String> type = new ComboBox<>();
        type.getItems().addAll("All", "Rooms", "Equipment");
        type.setPrefWidth(136);
        type.getSelectionModel().selectFirst();
        type.setStyle(inputStyle());
        type.setAccessibleText("Resource type");

        Label feedback = feedbackLabel();
        Label results = styledLabel("Available resources", 17, NAVY, true);
        VBox list = new VBox(12);
        List<ReservationResource> available = new ArrayList<>();
        Runnable filter = () -> {
            String query = search.getText().strip().toLowerCase(Locale.ROOT);
            List<ReservationResource> matches = available.stream()
                    .filter(item -> switch (type.getValue()) {
                        case "Rooms" -> !item.equipment();
                        case "Equipment" -> item.equipment();
                        default -> true;
                    })
                    .filter(item -> (item.name() + " " + item.location() + " " + item.category())
                            .toLowerCase(Locale.ROOT).contains(query))
                    .toList();
            results.setText("Available resources  ·  " + matches.size());
            list.getChildren().clear();
            if (matches.isEmpty()) {
                list.getChildren().add(emptyState("No matches. Try another time, type or search term."));
            }
            for (ReservationResource item : matches) {
                Label title = styledLabel(item.name(), 16, NAVY, true);
                Label metadata = styledLabel(item.category() + "  ·  " + item.location()
                        + (item.capacity() > 0 ? "  ·  Capacity " + item.capacity() : ""), 13, MUTED, false);
                metadata.setWrapText(true);
                VBox copy = new VBox(6, title, metadata);
                HBox.setHgrow(copy, Priority.ALWAYS);
                Button reserve = createActionButton("Reserve", () -> {
                    TimeSlot slot = schedule.read(feedback);
                    if (slot == null || !confirm("Confirm reservation", item.name(), slot, "Reserve")) return;
                    bookingFilter = "All";
                    pageScroll.setVvalue(0);
                    if (backendConnected) {
                        load(feedback, "Could not save reservation", () -> item.equipment()
                                ? reservationService.reserveEquipment(authenticatedUser, item.id(), slot)
                                : reservationService.reserveRoom(authenticatedUser, item.id(), slot),
                                saved -> {
                                    newBookingId = saved.getReservationId();
                                    showSection(Section.RESERVATIONS);
                                });
                    } else {
                        reservations.add(0, new Booking(null, item.name(), item.category(),
                                item.location(), slot.start().toLocalDate(), slot.start().toLocalTime(),
                                slot.end().toLocalTime(), ReservationStatus.RESERVED));
                        showSection(Section.RESERVATIONS);
                    }
                });
                reserve.setAccessibleText("Reserve " + item.name());
                HBox row = new HBox(14, resourceIcon(item.equipment()), copy, reserve);
                row.setPadding(new Insets(16, 20, 16, 18));
                row.setAlignment(Pos.CENTER_LEFT);
                row.setStyle(CARD_STYLE);
                list.getChildren().add(row);
            }
        };
        Runnable refresh = () -> {
            feedback.setText("");
            available.clear();
            list.getChildren().clear();
            results.setText("");
            TimeSlot slot = schedule.read(feedback);
            if (slot == null) return;
            if (backendConnected) {
                load(feedback, "Could not load availability", () -> availableResources(slot), items -> {
                    available.addAll(items);
                    filter.run();
                });
            } else {
                sampleResources().stream().filter(item -> reservations.stream().noneMatch(r ->
                        r.resource().equals(item.name()) && r.status() != ReservationStatus.CANCELLED
                                && r.status() != ReservationStatus.CHECKED_OUT
                                && r.slot().start().isBefore(slot.end()) && r.slot().end().isAfter(slot.start())))
                        .forEach(available::add);
                filter.run();
            }
        };
        schedule.onChange(refresh);
        type.setOnAction(event -> filter.run());
        // Removing the listener on navigation keeps previous catalogs out of memory.
        javafx.beans.value.ChangeListener<String> listener = (obs, before, after) -> filter.run();
        search.textProperty().addListener(listener);
        list.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene == null) search.textProperty().removeListener(listener);
        });
        schedule.row.getChildren().add(labeledControl("Type", type));
        VBox controls = card(styledLabel("Choose a time", 17, NAVY, true), schedule.row, feedback);
        refresh.run();
        return new VBox(16, sectionHeader(section), controls, results, list);
    }

    private List<ReservationResource> availableResources(TimeSlot slot) {
        List<ReservationResource> items = new ArrayList<>();
        reservationService.getAvailableRooms(authenticatedUser, slot).forEach(room ->
                items.add(new ReservationResource(room.getRoomId(), room.getName(),
                        room instanceof Laboratory ? "Computer lab" : "Classroom", room.getBlock(),
                        room.getCapacity() == null ? 0 : room.getCapacity(), false)));
        reservationService.getAvailableEquipment(authenticatedUser, slot).forEach(item ->
                items.add(new ReservationResource(item.getEquipmentId(), item.getName(),
                        item.getType(), "Equipment #" + item.getEquipmentId(), 0, true)));
        return items;
    }

    private StackPane resourceIcon(boolean equipment) {
        String path = equipment ? "M2 3H22V16H2Z M12 16V21 M7 21H17"
                : "M3 21V3H17V21 M12 12H14 M1 21H22 M17 6H21V21";
        return new StackPane(new Circle(23, Color.web(equipment ? "#FFE6E1" : "#E0EDFF")),
                createIcon(path, Color.web(NAVY), true));
    }

    private VBox card(Node... nodes) {
        VBox card = new VBox(12, nodes);
        card.setPadding(new Insets(18, 20, 18, 20));
        card.setStyle(CARD_STYLE);
        return card;
    }

    private Label emptyState(String message) {
        Label label = styledLabel(message, 14, MUTED, false);
        label.setWrapText(true);
        label.setPadding(new Insets(20));
        label.setMaxWidth(Double.MAX_VALUE);
        label.setStyle(CARD_STYLE);
        return label;
    }

    private Label feedbackLabel() {
        Label feedback = styledLabel("", 13, MUTED, false);
        feedback.setWrapText(true);
        feedback.managedProperty().bind(feedback.textProperty().isNotEmpty());
        feedback.visibleProperty().bind(feedback.managedProperty());
        return feedback;
    }

    private final class ScheduleFields {
        private final DatePicker date;
        private final ComboBox<LocalTime> start;
        private final ComboBox<LocalTime> end;
        private final HBox row;

        ScheduleFields(LocalDate day, LocalTime from, LocalTime until) {
            date = new DatePicker(day);
            date.setEditable(false);
            date.setAccessibleText("Reservation date");
            date.setStyle(inputStyle());
            date.setPrefWidth(134);
            start = timeField("Start time", from);
            end = timeField("End time", until);
            row = new HBox(10, labeledControl("Date", date), labeledControl("Start", start),
                    labeledControl("End", end));
        }

        private ComboBox<LocalTime> timeField(String name, LocalTime value) {
            ComboBox<LocalTime> field = new ComboBox<>();
            field.setConverter(new LocalTimeStringConverter(CLOCK, CLOCK));
            for (int i = 0; i < 48; i++) field.getItems().add(LocalTime.MIDNIGHT.plusMinutes(i * 30L));
            field.setValue(value);
            field.setAccessibleText(name);
            field.setStyle(inputStyle());
            field.setPrefWidth(112);
            return field;
        }

        void onChange(Runnable refresh) {
            date.setOnAction(event -> refresh.run());
            start.setOnAction(event -> refresh.run());
            end.setOnAction(event -> refresh.run());
        }

        TimeSlot read(Label feedback) {
            if (date.getValue() == null || start.getValue() == null || end.getValue() == null) {
                showFeedback(feedback, "Choose a date and both times.", "#A63E38");
            } else if (!date.getValue().atTime(start.getValue()).isAfter(LocalDateTime.now())) {
                showFeedback(feedback, "Choose a start time in the future.", "#A63E38");
            } else if (!end.getValue().isAfter(start.getValue())) {
                showFeedback(feedback, "End time must be after the start time.", "#A63E38");
            } else {
                return new TimeSlot(date.getValue().atTime(start.getValue()), date.getValue().atTime(end.getValue()));
            }
            return null;
        }
    }

    private boolean confirm(String title, String resource, TimeSlot slot, String action) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle(title);
        dialog.setHeaderText(resource);
        dialog.setContentText(slot.start().format(DAY) + "  ·  " + slot.start().format(CLOCK)
                + " – " + slot.end().format(CLOCK));
        ButtonType accept = new ButtonType(action, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(new ButtonType("Go back", ButtonBar.ButtonData.CANCEL_CLOSE), accept);
        return dialog.showAndWait().orElse(ButtonType.CANCEL) == accept;
    }

    private VBox labeledControl(String title, Node control) {
        Label label = styledLabel(title, 12, MUTED, true);
        if (control instanceof javafx.scene.control.Control input) {
            input.setMaxWidth(Double.MAX_VALUE);
        }
        label.setLabelFor(control);
        VBox field = new VBox(5, label, control);
        field.setMinWidth(0);
        HBox.setHgrow(field, Priority.ALWAYS);
        return field;
    }

    private void showFeedback(Label feedback, String message, String color) {
        feedback.setText(message);
        feedback.setTextFill(Color.web(color));
        FadeTransition fade = new FadeTransition(Duration.millis(180), feedback);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
    }

    private List<Booking> fetchReservations() {
        return reservationService.getMyReservationSummaries(authenticatedUser).stream()
                .map(summary -> new Booking(summary.reservationId(), summary.resourceName(),
                        summary.resourceType(), summary.location(), summary.startTime().toLocalDate(),
                        summary.startTime().toLocalTime(), summary.endTime().toLocalTime(), summary.status()))
                .toList();
    }

    private record HomeData(List<Booking> bookings, List<ReportItem> reports) {}

    private List<ReportItem> fetchFaultReports() {
        return faultReportService.getMyReportSummaries(authenticatedUser).stream()
                .map(summary -> new ReportItem("Report #" + summary.reportId() + "   /   " +
                        summary.resourceName() + " · " + summary.location(), summary.details(),
                        summary.reportedAt().toLocalDate(), summary.status().name().replace('_', ' ')))
                .toList();
    }

    private void showServiceError(Label feedback, String operation, Throwable failure) {
        if (failure instanceof AuthenticationException) {
            showFeedback(feedback, "Check your current password and try again.", "#A63E38");
        } else if (failure instanceof SecurityException
                || failure instanceof IllegalArgumentException
                || failure instanceof IllegalStateException) {
            showFeedback(feedback, failure.getMessage(), "#A63E38");
        } else {
            LOGGER.error(operation, failure);
            showFeedback(feedback, operation + ". Please try again.", "#A63E38");
        }
    }

    private List<ReservationResource> sampleResources() {
        return List.of(
                new ReservationResource(
                        null, "Lecture Room 204", "Classroom", "Main Building", 48, false),
                new ReservationResource(
                        null, "Computer Lab 3", "Computer lab", "Science Building", 30, false),
                new ReservationResource(
                        null, "Study Room 12", "Study room", "Library", 8, false),
                new ReservationResource(
                        null, "Projector 08", "Equipment", "Media Center", 1, true)
        );
    }

    private String inputStyle() {
        return "-fx-background-color: white; -fx-min-height: 36;"
                + "-fx-background-radius: 10;"
                + "-fx-border-color: #D7DEE7;"
                + "-fx-border-radius: 10;"
                + "-fx-font-size: 13px;";
    }

    private VBox createFaultReportPage(Section section) {
        ComboBox<String> type = new ComboBox<>();
        type.getItems().setAll("Room", "Equipment");
        type.getSelectionModel().selectFirst();
        type.setAccessibleText("Fault location type");
        type.setStyle(inputStyle());
        ComboBox<ReportResource> resource = new ComboBox<>();
        resource.setAccessibleText("Room or equipment with the fault");
        resource.setStyle(inputStyle());
        resource.setPromptText("Select a resource");
        resource.setPrefWidth(350);
        TextArea details = new TextArea();
        details.setPromptText("What went wrong? Include the exact location if possible.");
        details.setAccessibleText("Fault description");
        details.setWrapText(true);
        details.setPrefRowCount(4);
        details.setStyle(inputStyle());
        Label counter = styledLabel("", 12, MUTED, false);
        counter.textProperty().bind(details.lengthProperty().asString("%d / 1000"));
        Label feedback = feedbackLabel();
        VBox history = new VBox(12);
        history.setId("fault-report-history");
        Runnable reload = () -> {
            if (backendConnected) {
                load(feedback, "Could not refresh reports", this::fetchFaultReports, reports -> {
                    faultReports.clear();
                    faultReports.addAll(reports);
                    updateFaultReportHistory(history);
                });
            } else {
                updateFaultReportHistory(history);
            }
        };
        Button submit = createActionButton("Submit report", () -> {
            String text = details.getText().strip();
            ReportResource target = resource.getValue();
            if (target == null) {
                showFeedback(feedback, "Choose a room or equipment first.", "#A63E38");
            } else if (text.length() < 10 || text.length() > 1000) {
                showFeedback(feedback, "Describe the issue in 10 to 1000 characters.", "#A63E38");
            } else if (backendConnected) {
                load(feedback, "Could not submit report", () -> target.equipment()
                        ? faultReportService.reportEquipmentFault(authenticatedUser, target.id(), text)
                        : faultReportService.reportRoomFault(authenticatedUser, target.id(), text), report -> {
                    details.clear();
                    reload.run();
                    showFeedback(feedback, "Report submitted. Track its status below.", "#176750");
                });
            } else {
                faultReports.add(0, new ReportItem(target.label(), text, LocalDate.now(), "OPEN"));
                details.clear();
                showFeedback(feedback, "Preview report added for this session.", "#176750");
                reload.run();
            }
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(12, submit, spacer, counter);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox form = card(new HBox(12, labeledControl("Type", type), labeledControl("Resource", resource)),
                labeledControl("Issue details", details), actions, feedback);
        List<ReportResource> choices = new ArrayList<>();
        Runnable selectType = () -> {
            boolean equipment = "Equipment".equals(type.getValue());
            resource.setValue(null);
            resource.getItems().setAll(choices.stream().filter(r -> r.equipment() == equipment).toList());
            resource.setPromptText(resource.getItems().isEmpty() ? "No matching resources" : "Select a resource");
            submit.setDisable(resource.getItems().isEmpty());
            feedback.setText("");
        };
        type.setOnAction(event -> selectType.run());
        if (backendConnected) {
            load(feedback, "Could not load facilities", this::reportResources, items -> {
                choices.addAll(items);
                selectType.run();
                reload.run();
            });
        } else {
            sampleResources().forEach(r -> choices.add(new ReportResource(null, r.name(), r.equipment())));
            selectType.run();
            reload.run();
        }
        HBox heading = new HBox(12, styledLabel("My reports", 17, NAVY, true));
        heading.setAlignment(Pos.CENTER_LEFT);
        if (backendConnected) heading.getChildren().add(secondaryButton("Refresh reports", reload));
        return new VBox(16, sectionHeader(section), form, heading, history);
    }

    private List<ReportResource> reportResources() {
        List<ReportResource> choices = new ArrayList<>();
        facilityService.getRooms(authenticatedUser).forEach(room -> choices.add(new ReportResource(
                room.getRoomId(), room.getName() + " · " + room.getBlock(), false)));
        facilityService.getEquipment(authenticatedUser).forEach(item -> choices.add(new ReportResource(
                item.getEquipmentId(), item.getName() + " · #" + item.getEquipmentId(), true)));
        return choices;
    }

    private void updateFaultReportHistory(VBox history) {
        history.getChildren().clear();
        if (faultReports.isEmpty()) {
            history.getChildren().add(emptyState("No reports yet. Your submissions will appear here."));
        }
        for (ReportItem report : faultReports) {
            Label resource = styledLabel(report.resource(), 15, NAVY, true);
            resource.setWrapText(true);
            resource.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(resource, Priority.ALWAYS);
            Label status = switch (report.status()) {
                case "RESOLVED" -> badge("Resolved", "#176750", "#DCF5EA");
                case "IN PROGRESS" -> badge("In progress", "#24599A", "#E8F0FB");
                default -> badge("Open", "#93481A", "#FFEFDC");
            };
            HBox header = new HBox(12, resource, status);
            header.setAlignment(Pos.CENTER_LEFT);
            Label description = styledLabel(report.details(), 14, NAVY, false);
            description.setWrapText(true);
            history.getChildren().add(card(header, description,
                    styledLabel(report.reportedOn().format(DAY), 12, MUTED, false)));
        }
    }

    private String displayName() {
        return authenticatedUser.getFirstName() + " " + authenticatedUser.getLastName();
    }

    private VBox createProfilePage(Section section) {
        Label initial = styledLabel(toolbarInitial.getText(), 23, NAVY, true);
        Label name = styledLabel(displayName(), 18, NAVY, true);
        Label studentInfo = styledLabel(authenticatedUser.getUserID() + "  ·  "
                + authenticatedUser.getMajor() + "  ·  Year " + authenticatedUser.getYear(), 13, MUTED, false);
        studentInfo.setWrapText(true);
        HBox identity = new HBox(14, new StackPane(new Circle(29, Color.web("#FFE6E1")), initial),
                new VBox(5, name, studentInfo));
        identity.setAlignment(Pos.CENTER_LEFT);
        TextField first = new TextField(authenticatedUser.getFirstName());
        TextField last = new TextField(authenticatedUser.getLastName());
        TextField email = new TextField(authenticatedUser.getEmail());
        for (TextField field : List.of(first, last, email)) field.setStyle(inputStyle());
        Label feedback = feedbackLabel();
        PasswordField current = passwordField("Confirm changes with your password");
        Button save = createActionButton(backendConnected ? "Save changes" : "Update preview", () -> {
            String given = first.getText().strip();
            String family = last.getText().strip();
            String address = email.getText().strip().toLowerCase(Locale.ROOT);
            if (given.isEmpty() || family.isEmpty() || given.length() > 100 || family.length() > 100
                    || address.length() > 254 || !address.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                showFeedback(feedback, "Enter both names and a valid email address.", "#A63E38");
                return;
            }
            Runnable saved = () -> {
                authenticatedUser.setFirstName(given);
                authenticatedUser.setLastName(family);
                authenticatedUser.setEmail(address);
                first.setText(given);
                last.setText(family);
                email.setText(address);
                name.setText(displayName());
                initial.setText(given.substring(0, 1).toUpperCase(Locale.ROOT));
                toolbarInitial.setText(initial.getText());
                showFeedback(feedback, backendConnected ? "Profile saved. Use this email to sign in."
                        : "Preview updated.", "#176750");
            };
            if (backendConnected) {
                if (current.getLength() == 0) {
                    showFeedback(feedback, "Enter your current password to save changes.", "#A63E38");
                    return;
                }
                char[] password = current.getText().toCharArray();
                current.clear();
                load(feedback, "Could not save your profile", () -> authService.updateStudentProfile(
                        authenticatedUser, given, family, address, password), updated -> saved.run());
            } else {
                saved.run();
            }
        });
        VBox form = card(identity, new HBox(12, labeledControl("First name", first),
                labeledControl("Last name", last)), labeledControl("Sign-in email", email));
        if (backendConnected) form.getChildren().add(labeledControl("Current password", current));
        form.getChildren().addAll(save, feedback);
        VBox page = new VBox(16, sectionHeader(section), form);
        if (backendConnected) page.getChildren().add(passwordCard());
        return page;
    }

    private PasswordField passwordField(String hint) {
        PasswordField field = new PasswordField();
        field.setPromptText(hint);
        field.setAccessibleText(hint);
        field.setStyle(inputStyle());
        return field;
    }

    private VBox passwordCard() {
        PasswordField current = passwordField("Your current password");
        PasswordField next = passwordField("12 to 1024 characters");
        PasswordField confirm = passwordField("Repeat the new password");
        Label feedback = feedbackLabel();
        Button change = createActionButton("Change password", () -> {
            if (!next.getText().equals(confirm.getText())) {
                showFeedback(feedback, "The new passwords do not match.", "#A63E38");
                return;
            }
            if (next.getLength() < 12 || next.getLength() > 1024 || current.getLength() == 0) {
                showFeedback(feedback, "Enter your current password and a new one of 12 to 1024 characters.", "#A63E38");
                return;
            }
            char[] oldPassword = current.getText().toCharArray();
            char[] newPassword = next.getText().toCharArray();
            current.clear();
            next.clear();
            confirm.clear();
            load(feedback, "Could not change password", () -> {
                authService.changePassword(authenticatedUser.getEmail(), oldPassword, newPassword);
                return "Password changed.";
            }, message -> showFeedback(feedback, message, "#176750"));
        });
        return card(styledLabel("Account security", 17, NAVY, true),
                labeledControl("Current password", current),
                new HBox(12, labeledControl("New password", next), labeledControl("Confirm password", confirm)),
                change, feedback);
    }

    private VBox createReservationsPage(Section section) {
        Label feedback = feedbackLabel();
        VBox body = new VBox(14);
        HBox toolbar = new HBox(12, feedback);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(feedback, Priority.ALWAYS);
        VBox page = new VBox(16, sectionHeader(section), toolbar, body);
        if (backendConnected) {
            toolbar.getChildren().add(secondaryButton("Refresh bookings",
                    () -> reloadBookings(body, feedback, null, null)));
            Long created = newBookingId;
            newBookingId = null;
            reloadBookings(body, feedback, created, created == null ? null : "Reservation #" + created + " saved.");
        } else {
            renderBookings(body, feedback);
        }
        return page;
    }

    private void reloadBookings(VBox body, Label feedback, Long highlight, String message) {
        String error = message == null ? "Could not load reservations" : message + " Could not refresh bookings";
        load(feedback, error, this::fetchReservations, items -> {
            reservations.clear();
            reservations.addAll(items);
            if (highlight != null) {
                // A later booking can otherwise hide the just-saved card below the fold.
                reservations.sort(java.util.Comparator.comparing(item -> !highlight.equals(item.id())));
                bookingFilter = "All";
            }
            renderBookings(body, feedback);
            if (message != null) showFeedback(feedback, message, "#176750");
        });
    }

    private void renderBookings(VBox body, Label feedback) {
        long upcoming = reservations.stream().filter(Booking::upcoming).count();
        long completed = reservations.stream().filter(r -> r.status() == ReservationStatus.CHECKED_OUT).count();
        long cancelled = reservations.stream().filter(r -> r.status() == ReservationStatus.CANCELLED).count();
        HBox summary = new HBox(14,
                createReservationSummary("Upcoming", Long.toString(upcoming), "#2865B1"),
                createReservationSummary("Completed", Long.toString(completed), "#27866B"),
                createReservationSummary("Cancelled", Long.toString(cancelled), "#A45B61"));
        HBox filters = new HBox(8);
        VBox list = new VBox(12);
        for (String filter : List.of("All", "Upcoming", "Checked in", "Past", "Cancelled")) {
            Button button = new Button(filter);
            button.setPadding(new Insets(8, 13, 8, 13));
            button.setStyle(reservationFilterStyle(filter.equals(bookingFilter)));
            button.setAccessibleText("Show " + filter.toLowerCase() + " reservations");
            button.setOnAction(event -> {
                bookingFilter = filter;
                feedback.setText("");
                renderBookings(body, feedback);
            });
            filters.getChildren().add(button);
        }
        for (Booking item : reservations) {
            boolean visible = switch (bookingFilter) {
                case "Upcoming" -> item.upcoming();
                case "Checked in" -> item.status() == ReservationStatus.CHECKED_IN;
                case "Past" -> item.status() == ReservationStatus.CHECKED_OUT
                        || (item.status() == ReservationStatus.RESERVED && !item.upcoming());
                case "Cancelled" -> item.status() == ReservationStatus.CANCELLED;
                default -> true;
            };
            if (visible) list.getChildren().add(bookingCard(item, feedback, body));
        }
        if (list.getChildren().isEmpty()) {
            list.getChildren().add(emptyState(reservations.isEmpty()
                    ? "No bookings yet. Choose Reserve to find a room or equipment."
                    : "No reservations match this filter."));
        }
        body.getChildren().setAll(summary, filters, list);
    }

    private VBox createReservationSummary(String title, String count, String accent) {
        Label value = styledLabel(count, 24, accent, true);
        Label label = styledLabel(title, 12, MUTED, false);
        VBox card = new VBox(5, value, label);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(14, 16, 14, 16));
        card.setStyle(CARD_STYLE);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private String reservationFilterStyle(boolean selected) {
        return "-fx-background-color: " + (selected ? NAVY : "white") + ";"
                + "-fx-background-radius: 16;"
                + "-fx-text-fill: " + (selected ? "white" : NAVY) + ";"
                + "-fx-font-size: 12px;"
                + "-fx-cursor: hand;";
    }

    private VBox bookingCard(Booking item, Label feedback, VBox body) {
        Label day = styledLabel(item.date().format(DateTimeFormatter.ofPattern("dd")), 21, "#2865B1", true);
        Label month = styledLabel(item.date().format(DateTimeFormatter.ofPattern("MMM")).toUpperCase(Locale.ROOT),
                11, "#2865B1", true);
        VBox calendar = new VBox(1, month, day);
        calendar.setAlignment(Pos.CENTER);
        calendar.setMinWidth(58);
        calendar.setStyle("-fx-background-color: #E8F0FB; -fx-background-radius: 14;");
        String number = item.id() == null ? "" : "Booking #" + item.id() + "  ·  ";
        Label details = styledLabel(number + item.category() + "  ·  " + item.location(), 12, MUTED, false);
        details.setWrapText(true);
        VBox copy = new VBox(5, styledLabel(item.resource(), 16, NAVY, true), details,
                styledLabel(item.date().format(DAY) + "  ·  " + item.start().format(CLOCK)
                        + " – " + item.end().format(CLOCK), 13, NAVY, false));
        HBox.setHgrow(copy, Priority.ALWAYS);
        Label status = switch (item.status()) {
            case CHECKED_IN -> badge("Checked in", "#176750", "#DCF5EA");
            case CHECKED_OUT -> badge("Checked out", NAVY, BACKGROUND);
            case CANCELLED -> badge("Cancelled", "#A63E38", "#FFE6E1");
            case RESERVED -> item.upcoming() ? badge("Reserved", "#24599A", "#E8F0FB")
                    : badge("Ended", NAVY, BACKGROUND);
        };
        HBox top = new HBox(15, calendar, copy, status);
        top.setAlignment(Pos.CENTER_LEFT);
        VBox card = card(top);
        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        if (item.upcoming()) {
            actions.getChildren().addAll(
                    secondaryButton("Cancel booking", () -> changeBooking(item, BookingAction.CANCEL, feedback, body)),
                    secondaryButton("Reschedule", () -> changeBooking(item, BookingAction.MOVE, feedback, body)),
                    createActionButton("Check in", () -> changeBooking(item, BookingAction.IN, feedback, body)));
        } else if (item.status() == ReservationStatus.CHECKED_IN) {
            actions.getChildren().add(createActionButton("Check out",
                    () -> changeBooking(item, BookingAction.OUT, feedback, body)));
        }
        if (!actions.getChildren().isEmpty()) card.getChildren().add(actions);
        return card;
    }

    private Button secondaryButton(String title, Runnable action) {
        Button button = createActionButton(title, action);
        button.setStyle("-fx-background-color: #EDF2F8; -fx-text-fill: " + NAVY
                + "; -fx-font-weight: bold; -fx-background-radius: 12; -fx-cursor: hand;");
        return button;
    }

    private Label badge(String text, String color, String background) {
        Label badge = styledLabel(text, 12, color, true);
        badge.setPadding(new Insets(6, 12, 6, 12));
        badge.setMinWidth(Region.USE_PREF_SIZE);
        badge.setStyle("-fx-background-color: " + background + "; -fx-background-radius: 16;");
        return badge;
    }

    private enum BookingAction {
        CANCEL("Cancel booking", ReservationStatus.CANCELLED),
        MOVE("Reschedule", ReservationStatus.RESERVED),
        IN("Check in", ReservationStatus.CHECKED_IN),
        OUT("Check out", ReservationStatus.CHECKED_OUT);

        final String label;
        final ReservationStatus next;

        BookingAction(String label, ReservationStatus next) {
            this.label = label;
            this.next = next;
        }
    }

    private void changeBooking(Booking item, BookingAction action, Label feedback, VBox body) {
        TimeSlot slot = action == BookingAction.MOVE ? chooseSlot(item) : item.slot();
        if (slot == null || (action != BookingAction.MOVE
                && !confirm(action.label, item.resource(), slot, action.label))) return;
        pageScroll.setVvalue(0);
        String message = item.resource() + " reservation updated.";
        if (backendConnected) {
            load(feedback, "Could not update reservation", () -> switch (action) {
                case MOVE -> reservationService.reschedule(authenticatedUser, item.id(), slot);
                case CANCEL -> reservationService.cancel(authenticatedUser, item.id());
                case IN -> reservationService.checkIn(authenticatedUser, item.id());
                case OUT -> reservationService.checkOut(authenticatedUser, item.id());
            }, saved -> reloadBookings(body, feedback, saved.getReservationId(), message));
        } else {
            reservations.set(reservations.indexOf(item), new Booking(item.id(), item.resource(), item.category(),
                    item.location(), slot.start().toLocalDate(), slot.start().toLocalTime(),
                    slot.end().toLocalTime(), action.next));
            bookingFilter = "All";
            renderBookings(body, feedback);
            showFeedback(feedback, message, "#176750");
        }
    }

    private TimeSlot chooseSlot(Booking item) {
        ScheduleFields schedule = new ScheduleFields(item.date(), item.start(), item.end());
        Dialog<TimeSlot> dialog = new Dialog<>();
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle("Reschedule");
        dialog.setHeaderText(item.resource());
        Label error = feedbackLabel();
        dialog.getDialogPane().setContent(new VBox(10, schedule.row, error));
        ButtonType save = new ButtonType("Save changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, save);
        dialog.getDialogPane().lookupButton(save).addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (schedule.read(error) == null) event.consume();
        });
        dialog.setResultConverter(button -> button == save ? schedule.read(error) : null);
        return dialog.showAndWait().orElse(null);
    }

    private List<Booking> sampleReservations() {
        return List.of(
                new Booking(null, "Lecture Room 204", "CLASSROOM", "Main Building",
                        LocalDate.now().plusDays(7), LocalTime.of(14, 0), LocalTime.of(15, 0),
                        ReservationStatus.RESERVED),
                new Booking(null, "Computer Lab 3", "COMPUTER LAB", "Science Building",
                        LocalDate.now().plusDays(10), LocalTime.of(9, 0), LocalTime.of(11, 0),
                        ReservationStatus.RESERVED),
                new Booking(null, "Study Room 12", "STUDY ROOM", "Library",
                        LocalDate.now().minusDays(4), LocalTime.of(10, 0), LocalTime.of(11, 0),
                        ReservationStatus.CHECKED_OUT),
                new Booking(null, "Projector 08", "EQUIPMENT", "Media Center",
                        LocalDate.now().minusDays(12), LocalTime.of(13, 0), LocalTime.of(14, 0),
                        ReservationStatus.CHECKED_OUT),
                new Booking(null, "Lecture Room 105", "CLASSROOM", "Main Building",
                        LocalDate.now().minusDays(17), LocalTime.of(8, 0), LocalTime.of(9, 0),
                        ReservationStatus.CANCELLED)
        );
    }

    private record Booking(
            Long id,
            String resource,
            String category,
            String location,
            LocalDate date,
            LocalTime start,
            LocalTime end,
            ReservationStatus status) {
        private TimeSlot slot() {
            return new TimeSlot(date.atTime(start), date.atTime(end));
        }

        private boolean upcoming() {
            return status == ReservationStatus.RESERVED && date.atTime(end).isAfter(LocalDateTime.now());
        }
    }

    private record ReservationResource(
            Long id,
            String name,
            String category,
            String location,
            int capacity,
            boolean equipment) {
    }

    private record ReportResource(Long id, String label, boolean equipment) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record ReportItem(
            String resource, String details, LocalDate reportedOn, String status) {
    }

    private Button createActionButton(String title, Runnable action) {
        Button button = new Button(title);
        button.setPadding(new Insets(10, 18, 10, 18));
        button.setStyle(
                "-fx-background-color: " + NAVY + ";"
                        + "-fx-background-radius: 12;"
                        + "-fx-text-fill: white;"
                        + "-fx-font-size: 13px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-cursor: hand;"
        );
        addHoverAnimation(button, 1.04, 0, -2);
        button.setOnAction(event -> action.run());
        return button;
    }

    private Button createTextButton(String title, Runnable action) {
        Button button = new Button(title);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPadding(new Insets(10, 14, 10, 14));
        button.setStyle(
                "-fx-background-color: rgba(41,55,72,0.18);"
                        + "-fx-background-radius: 12;"
                        + "-fx-text-fill: white;"
                        + "-fx-font-size: 13px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-cursor: hand;"
        );
        addHoverAnimation(button, 1.035, 0, -2);
        button.setOnAction(event -> action.run());
        return button;
    }

    private void addHoverAnimation(Node node, double scale, double translateX, double translateY) {
        node.setOnMouseEntered(event -> animateHover(node, scale, translateX, translateY));
        node.setOnMouseExited(event -> animateHover(node, 1, 0, 0));
    }

    private void animateHover(Node node, double scale, double translateX, double translateY) {
        ParallelTransition current = hoverTransitions.get(node);
        if (current != null) {
            current.stop();
        }

        ScaleTransition scaleTransition = new ScaleTransition(Duration.millis(150), node);
        scaleTransition.setToX(scale);
        scaleTransition.setToY(scale);
        scaleTransition.setInterpolator(Interpolator.EASE_BOTH);

        TranslateTransition translateTransition =
                new TranslateTransition(Duration.millis(150), node);
        translateTransition.setToX(translateX);
        translateTransition.setToY(translateY);
        translateTransition.setInterpolator(Interpolator.EASE_BOTH);

        ParallelTransition transition = new ParallelTransition(scaleTransition, translateTransition);
        hoverTransitions.put(node, transition);
        transition.setOnFinished(event -> hoverTransitions.remove(node, transition));
        transition.play();
    }

    private ImageView imageView(String resourcePath, String description) {
        return imageView(resourcePath, description, 0);
    }

    private ImageView imageView(String resourcePath, String description, int decodeWidth) {
        try (InputStream stream = StudentDashboard.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalStateException("Missing dashboard illustration: " + resourcePath);
            }
            Image image = new Image(stream, decodeWidth, 0, true, true);
            if (image.isError()) {
                throw new IllegalStateException(
                        "Could not load dashboard illustration: " + resourcePath, image.getException());
            }
            ImageView imageView = new ImageView(image);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);
            imageView.setAccessibleText(description);
            return imageView;
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(
                    "Could not load dashboard illustration: " + resourcePath, exception);
        }
    }

    private SVGPath createIcon(String path, Color color) {
        return createIcon(path, color, false);
    }

    private SVGPath createIcon(String path, Color color, boolean stroked) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.setFillRule(FillRule.EVEN_ODD);
        if (stroked) {
            icon.setFill(Color.TRANSPARENT);
            icon.setStroke(color);
            icon.setStrokeWidth(1.8);
        } else {
            icon.setFill(color);
        }
        icon.setScaleX(0.9);
        icon.setScaleY(0.9);
        icon.setAccessibleText("Icon");
        return icon;
    }

    private Label styledLabel(String text, double size, String color, boolean bold) {
        return styledLabel(text, size, Color.web(color), bold);
    }

    private Label styledLabel(String text, double size, Color color, boolean bold) {
        Label label = new Label(text);
        label.setFont(Font.font(
                "Arial",
                bold ? FontWeight.BOLD : FontWeight.NORMAL,
                size
        ));
        label.setTextFill(color);
        return label;
    }

    private enum Section {
        HOME("Home", "M2 10L10 2L18 10V18H12V12H8V18H2Z", false, "Home", ""),
        RESERVE("Reserve",
                "M4 4H18V19H2V4H6 M7 2V6 M14 2V6 M3 8H17 M7 10V12 M12 10V12 M7 14V16 M12 14V16",
                true, "Reserve a space",
                "Choose a time to see available rooms and equipment."),
        RESERVATIONS("My Reservations", "M4 2H17V19H4Z M7 6H14 M7 10H14 M7 14H12", true,
                "My reservations", "Review your upcoming and previous reservations."),
        REPORT_FAULT("Report Fault", "M10 1A9 9 0 1 0 10 19A9 9 0 1 0 10 1 M10 5V11 M10 14V15",
                true,
                "Report a fault", "Tell the facilities team about an issue with a room or asset."),
        PROFILE("Profile", "M10 2A4 4 0 1 0 10 10A4 4 0 1 0 10 2 M2 19C2 14 5 12 10 12C15 12 18 14 18 19Z",
                false,
                "Student profile", "Manage your contact details and account security."),
        LOG_OUT("Log out", "M3 3H11 M3 3V19 M3 19H11 M11 7L17 11L11 15 M17 11H8", true,
                "Log out", "Are you ready to leave your dashboard?");

        private final String label;
        private final String iconPath;
        private final boolean strokedIcon;
        private final String pageTitle;
        private final String description;

        Section(String label, String iconPath, boolean strokedIcon,
                String pageTitle, String description) {
            this.label = label;
            this.iconPath = iconPath;
            this.strokedIcon = strokedIcon;
            this.pageTitle = pageTitle;
            this.description = description;
        }
    }
}
