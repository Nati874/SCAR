package com.scar.ui;

import com.scar.model.Equipment;
import com.scar.model.FaultReportStatus;
import com.scar.model.Laboratory;
import com.scar.model.Person;
import com.scar.model.ReservationStatus;
import com.scar.model.Room;
import com.scar.model.Student;
import com.scar.model.TimeSlot;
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
import javafx.geometry.Insets;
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
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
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
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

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
    private final Label searchFeedback = new Label();
    private final boolean backendConnected;
    private final UserSession userSession;
    private final FacilityService facilityService;
    private final ReservationService reservationService;
    private final FaultReportService faultReportService;
    private final Person authenticatedUser;
    private final Runnable onSignOut;
    private Label toolbarInitial;
    private final List<ReservationPreview> reservations = new ArrayList<>();
    private final List<FaultReportPreview> faultReports = new ArrayList<>();
    private String previewDisplayName = "Nathnael";
    private String previewEmail = "";
    private Section activeSection = Section.HOME;
    private ParallelTransition sectionTransition;

    public StudentDashboard() {
        this("HOME");
    }

    StudentDashboard(String section) {
        this(null, null, null, null, null, Section.valueOf(section.toUpperCase(Locale.ROOT)));
    }

    public StudentDashboard(
            UserSession userSession,
            FacilityService facilityService,
            ReservationService reservationService,
            FaultReportService faultReportService,
            Runnable onSignOut) {
        this(userSession, facilityService, reservationService, faultReportService, onSignOut, Section.HOME);
    }

    private StudentDashboard(
            UserSession userSession, FacilityService facilityService,
            ReservationService reservationService, FaultReportService faultReportService,
            Runnable onSignOut, Section initialSection) {
        boolean noBackendServices = userSession == null && facilityService == null
                && reservationService == null && faultReportService == null && onSignOut == null;
        boolean allBackendServices = userSession != null && facilityService != null
                && reservationService != null && faultReportService != null && onSignOut != null;
        if (!noBackendServices && !allBackendServices) {
            throw new IllegalArgumentException("All authenticated dashboard services are required");
        }
        backendConnected = allBackendServices;
        this.userSession = userSession;
        this.facilityService = facilityService;
        this.reservationService = reservationService;
        this.faultReportService = faultReportService;
        this.onSignOut = onSignOut;
        authenticatedUser = backendConnected
                ? userSession.currentUser().orElseThrow(
                        () -> new SecurityException("A signed-in account is required"))
                : null;
        if (backendConnected) {
            if (!(authenticatedUser instanceof Student)) {
                throw new SecurityException("The student dashboard requires a student account");
            }
            previewDisplayName = authenticatedUser.getFirstName() + " "
                    + authenticatedUser.getLastName();
            previewEmail = authenticatedUser.getEmail();
        } else {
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
        signOut.setOnAction(event -> showSection(Section.LOG_OUT));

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
        TextField search = new TextField();
        search.setPromptText("Search rooms and equipment");
        search.setAccessibleText("Search rooms and equipment");
        search.setPrefWidth(242);
        search.setStyle(
                "-fx-background-color: transparent; -fx-border-color: transparent;"
                        + "-fx-prompt-text-fill: " + MUTED + "; -fx-font-size: 14px;"
        );
        search.setOnAction(event -> {
            String query = search.getText().trim();
            searchFeedback.setText(query.isEmpty()
                    ? ""
                    : "Room and equipment search will be available when the catalog is connected.");
            searchFeedback.setVisible(!query.isEmpty());
            searchFeedback.setManaged(!query.isEmpty());
        });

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
                previewDisplayName.substring(0, 1).toUpperCase(Locale.ROOT),
                16, NAVY, true);
        StackPane avatar = new StackPane(new Circle(21, Color.WHITE), toolbarInitial);
        avatar.setAccessibleText(backendConnected ? "Student profile" : "Sample student profile");
        addHoverAnimation(avatar, 1.08, 0, -2);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox toolbar = new HBox(22, spacer, searchBox, settings, avatar);
        toolbar.setAlignment(Pos.CENTER_RIGHT);
        toolbar.setPadding(new Insets(18, 38, 12, 32));

        searchFeedback.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;");
        searchFeedback.setVisible(false);
        searchFeedback.setManaged(false);
        VBox header = new VBox(0, toolbar, searchFeedback);
        VBox.setMargin(searchFeedback, new Insets(0, 38, 0, 32));
        return header;
    }

    private void showSection(Section section) {
        boolean firstSection = pageContent.getChildren().isEmpty();
        if (!firstSection && section == activeSection) {
            return;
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
            case LOG_OUT -> createSignOutPage(section);
        };
    }

    private VBox createSignOutPage(Section section) {
        Label heading = styledLabel(section.pageTitle, 25, Color.BLACK, true);
        Label description = styledLabel(section.description, 14, NAVY, false);
        Label notice = styledLabel(
                backendConnected
                        ? "Signing out clears your local account session and returns to login."
                        : "Closing this preview exits the dashboard. No account session is connected.",
                13, MUTED, false);
        notice.setWrapText(true);
        StackPane icon = new StackPane(
                new Circle(32, Color.web("#E8F0FB")),
                createIcon(section.iconPath, Color.web(NAVY), section.strokedIcon));
        icon.setAccessibleText("Sign out");
        addHoverAnimation(icon, 1.08, 0, -2);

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
        Button stay = createActionButton("Stay on dashboard", () -> showSection(Section.HOME));
        HBox actions = new HBox(12, close, stay);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox confirmation = new VBox(14, icon, heading, description, notice, actions);
        confirmation.setAlignment(Pos.CENTER_LEFT);
        confirmation.setPadding(new Insets(24));
        confirmation.setMaxWidth(620);
        confirmation.setStyle(CARD_STYLE);
        addHoverAnimation(confirmation, 1.004, 0, -1);
        VBox page = new VBox(confirmation);
        page.setAlignment(Pos.TOP_LEFT);
        return page;
    }

    private VBox createHomePage() {
        Label dataFeedback = styledLabel("", 13, MUTED, false);
        dataFeedback.setWrapText(true);
        if (backendConnected) {
            refreshReservations(dataFeedback);
            refreshFaultReports(dataFeedback);
        }
        Label greeting = styledLabel("Welcome, " + previewDisplayName, 25, Color.BLACK, true);
        Label subtitle = styledLabel(
                "Book campus spaces and keep track of your reservations.", 14, NAVY, false);
        VBox welcome = new VBox(3, greeting, subtitle);

        HBox featureRow = new HBox(20, createClassroomIllustration(), createExploreCard());
        featureRow.setAlignment(Pos.CENTER);
        featureRow.setPrefHeight(300);

        VBox upcomingReservation = createUpcomingReservationCard();
        VBox status = createStatusCard();
        HBox summaryRow = new HBox(18, upcomingReservation, status);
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
        classroom.setFitWidth(465);
        classroom.setFitHeight(300);
        StackPane illustration = new StackPane(classroom);
        illustration.setMinWidth(300);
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
        VBox card;
        if (backendConnected) {
            ReservationPreview next = reservations.stream()
                    .filter(ReservationPreview::upcoming)
                    .min(java.util.Comparator.comparing(ReservationPreview::date)
                            .thenComparing(ReservationPreview::start))
                    .orElse(null);
            if (next == null) {
                card = new VBox(9, heading,
                        styledLabel("No upcoming reservations", 15, NAVY, true));
            } else {
                DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy");
                DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("h:mm a");
                card = new VBox(9, heading,
                        styledLabel(next.date().format(dateFormat), 20, NAVY, true),
                        styledLabel(next.start().format(timeFormat) + " - "
                                + next.end().format(timeFormat), 14, NAVY, false),
                        styledLabel(next.location() + " · " + next.resource(), 13, NAVY, false));
            }
        } else {
            Label sampleBadge = styledLabel("SAMPLE", 10, "#E4F0FF", true);
            Label date = styledLabel("Dec 2, 2026", 20, NAVY, true);
            Label time = styledLabel("2:00 PM - 3:00 PM", 14, NAVY, false);
            Label location = styledLabel("Lecture Room 204", 13, NAVY, false);
            card = new VBox(9, heading, sampleBadge, date, time, location);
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
        long upcoming = reservations.stream().filter(ReservationPreview::upcoming).count();
        long openReports = faultReports.stream()
                .filter(report -> "OPEN".equals(report.status())).count();
        VBox statusLines = new VBox(13,
                createStatusLine("Reservations", backendConnected
                        ? upcoming + " upcoming" : "1 upcoming (sample)"),
                createStatusLine("Fault reports", backendConnected
                        ? openReports + " open" : "None recorded"),
                createStatusLine("Live data", backendConnected
                        ? "Connected to local services" : "Waiting for backend integration")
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
            case RESERVE -> "desktop-computer-pana";
            case RESERVATIONS -> "instructor-time-management";
            case REPORT_FAULT -> "instructor-maintenance";
            case PROFILE -> "instructor-secure-data";
            default -> throw new IllegalArgumentException("No banner for " + section);
        };
        ImageView art = imageView("/images/" + illustration + ".png", section.pageTitle);
        art.setFitHeight(112);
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
        DatePicker datePicker = new DatePicker(LocalDate.now().plusDays(1));
        datePicker.setAccessibleText("Reservation date");
        datePicker.setStyle(inputStyle());
        ComboBox<String> startTime = new ComboBox<>();
        startTime.getItems().setAll("9:00 AM", "10:00 AM", "11:00 AM", "1:00 PM", "2:00 PM");
        startTime.getSelectionModel().select("10:00 AM");
        startTime.setAccessibleText("Reservation start time");
        startTime.setStyle(inputStyle());
        ComboBox<String> endTime = new ComboBox<>();
        endTime.getItems().setAll("10:00 AM", "11:00 AM", "12:00 PM", "2:00 PM", "3:00 PM", "4:00 PM");
        endTime.getSelectionModel().select("11:00 AM");
        endTime.setAccessibleText("Reservation end time");
        endTime.setStyle(inputStyle());
        ComboBox<String> categoryFilter = new ComboBox<>();
        categoryFilter.getItems().setAll("All resources", "Rooms", "Equipment");
        categoryFilter.getSelectionModel().selectFirst();
        categoryFilter.setAccessibleText("Filter catalog by resource type");
        categoryFilter.setStyle(inputStyle());

        HBox bookingControls = new HBox(12,
                labeledControl("Date", datePicker),
                labeledControl("Start", startTime),
                labeledControl("End", endTime),
                labeledControl("Type", categoryFilter));
        bookingControls.setAlignment(Pos.CENTER_LEFT);
        for (Node control : bookingControls.getChildren()) {
            HBox.setHgrow(control, Priority.ALWAYS);
        }

        Label feedback = styledLabel("", 13, MUTED, false);
        feedback.setWrapText(true);
        VBox scheduleCard = new VBox(12,
                styledLabel("Choose a time", 17, NAVY, true),
                bookingControls,
                feedback);
        scheduleCard.setPadding(new Insets(18));
        scheduleCard.setStyle(CARD_STYLE);
        addHoverAnimation(scheduleCard, 1.005, 0, -1);

        VBox resourceList = new VBox(12);
        Runnable refresh = () -> showReserveResources(
                categoryFilter.getValue(), datePicker, startTime, endTime, feedback, resourceList);
        categoryFilter.setOnAction(event -> refresh.run());
        datePicker.setOnAction(event -> refresh.run());
        startTime.setOnAction(event -> refresh.run());
        endTime.setOnAction(event -> refresh.run());
        refresh.run();

        VBox page = new VBox(16, sectionHeader(section), scheduleCard, resourceList);
        page.setAlignment(Pos.TOP_LEFT);
        page.setFillWidth(true);
        return page;
    }

    private VBox labeledControl(String title, Node control) {
        Label label = styledLabel(title, 12, MUTED, true);
        if (control instanceof javafx.scene.control.Control input) {
            input.setMaxWidth(Double.MAX_VALUE);
        }
        VBox field = new VBox(5, label, control);
        HBox.setHgrow(field, Priority.ALWAYS);
        return field;
    }

    private void showReserveResources(
            String category,
            DatePicker datePicker,
            ComboBox<String> startTime,
            ComboBox<String> endTime,
            Label feedback,
            VBox resourceList) {
        resourceList.getChildren().clear();
        List<ReservationResource> resources;
        if (backendConnected) {
            try {
                if (datePicker.getValue() == null
                        || startTime.getValue() == null || endTime.getValue() == null) {
                    showFeedback(feedback, "Choose a date and both reservation times.", "#A63E38");
                    return;
                }
                DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
                LocalTime start = LocalTime.parse(startTime.getValue(), timeFormat);
                LocalTime end = LocalTime.parse(endTime.getValue(), timeFormat);
                if (!end.isAfter(start)) {
                    showFeedback(feedback,
                            "The end time must be later than the start time.", "#A63E38");
                    return;
                }
                TimeSlot timeSlot = new TimeSlot(
                        LocalDateTime.of(datePicker.getValue(), start),
                        LocalDateTime.of(datePicker.getValue(), end));
                resources = new ArrayList<>();
                if (!"Equipment".equals(category)) {
                    reservationService.getAvailableRooms(authenticatedUser, timeSlot).stream()
                            .map(room -> new ReservationResource(
                                    room.getRoomId(), room.getName(),
                                    room instanceof Laboratory ? "Computer lab" : "Classroom",
                                    room.getBlock(), 0, false))
                            .forEach(resources::add);
                }
                if (!"Rooms".equals(category)) {
                    reservationService.getAvailableEquipment(authenticatedUser, timeSlot).stream()
                            .map(equipment -> new ReservationResource(
                                    equipment.getEquipmentId(), equipment.getName(),
                                    equipment.getType(), "Equipment",
                                    0, true))
                            .forEach(resources::add);
                }
            } catch (RuntimeException failure) {
                showServiceError(feedback, "Could not load available resources", failure);
                return;
            }
        } else {
            resources = sampleResources().stream()
                    .filter(resource -> "All resources".equals(category)
                            || ("Rooms".equals(category) && !resource.equipment())
                            || ("Equipment".equals(category) && resource.equipment()))
                    .toList();
        }

        if (resources.isEmpty()) {
            Label emptyState = styledLabel(
                    backendConnected
                            ? "No resources are available for this time."
                            : "No resources match this category.",
                    13, MUTED, false);
            emptyState.setWrapText(true);
            resourceList.getChildren().add(emptyState);
            return;
        }

        for (ReservationResource resource : resources) {
            Label title = styledLabel(resource.name(), 16, NAVY, true);
            Label metadata = styledLabel(
                    resource.category() + "  ·  " + resource.location()
                            + (resource.capacity() > 0 ? "  ·  Capacity " + resource.capacity() : ""),
                    12, MUTED, false);
            Label availability = styledLabel("Available", 12, "#27866B", true);
            VBox details = new VBox(6, title, metadata, availability);
            HBox.setHgrow(details, Priority.ALWAYS);

            Button reserve = createActionButton("Reserve", () -> reserveResource(
                    resource, datePicker, startTime, endTime, feedback));
            HBox row = new HBox(16, details, reserve);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(16));
            row.setStyle(CARD_STYLE);
            addHoverAnimation(row, 1.008, 0, -2);
            resourceList.getChildren().add(row);
        }
    }

    private void reserveResource(
            ReservationResource resource,
            DatePicker datePicker,
            ComboBox<String> startTime,
            ComboBox<String> endTime,
            Label feedback) {
        LocalDate date = datePicker.getValue();
        if (date == null || !date.isAfter(LocalDate.now())) {
            showFeedback(feedback, "Choose a future date for this reservation.", "#A63E38");
            return;
        }
        if (startTime.getValue() == null || endTime.getValue() == null) {
            showFeedback(feedback, "Choose both a start and end time.", "#A63E38");
            return;
        }

        DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
        LocalTime start = LocalTime.parse(startTime.getValue(), timeFormat);
        LocalTime end = LocalTime.parse(endTime.getValue(), timeFormat);
        if (!end.isAfter(start)) {
            showFeedback(feedback, "The end time must be later than the start time.", "#A63E38");
            return;
        }

        if (backendConnected) {
            try {
                TimeSlot timeSlot = new TimeSlot(
                        LocalDateTime.of(date, start), LocalDateTime.of(date, end));
                if (resource.equipment()) {
                    reservationService.reserveEquipment(
                            authenticatedUser, resource.id(), timeSlot);
                } else {
                    reservationService.reserveRoom(authenticatedUser, resource.id(), timeSlot);
                }
                refreshReservations(feedback);
                showFeedback(feedback, "Reservation saved to your account.", "#27866B");
            } catch (RuntimeException failure) {
                showServiceError(feedback, "Could not save reservation", failure);
            }
            return;
        }

        String category = "Equipment".equals(resource.category())
                ? "EQUIPMENT"
                : resource.category().toUpperCase(Locale.ROOT);
        reservations.add(new ReservationPreview(
                resource.name(), category, resource.location(), date, start, end,
                "RESERVED", "#2865B1", "#E8F0FB"));
        showFeedback(feedback,
                "Preview reservation added. It now appears in My Reservations.", "#27866B");
    }

    private void showFeedback(Label feedback, String message, String color) {
        feedback.setText(message);
        feedback.setTextFill(Color.web(color));
        FadeTransition fade = new FadeTransition(Duration.millis(180), feedback);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
    }

    private void refreshReservations(Label feedback) {
        try {
            List<ReservationService.ReservationSummary> summaries =
                    reservationService.getMyReservationSummaries(authenticatedUser);
            reservations.clear();
            summaries.stream().map(this::toReservationPreview).forEach(reservations::add);
        } catch (RuntimeException failure) {
            showServiceError(feedback, "Could not load reservations", failure);
        }
    }

    private ReservationPreview toReservationPreview(
            ReservationService.ReservationSummary summary) {
        String status = summary.status().name().replace('_', ' ');
        String statusColor = switch (summary.status()) {
            case RESERVED -> "#2865B1";
            case CHECKED_IN, CHECKED_OUT -> "#27866B";
            case CANCELLED -> "#A45B61";
        };
        String statusBackground = switch (summary.status()) {
            case RESERVED -> "#E8F0FB";
            case CHECKED_IN, CHECKED_OUT -> "#E8F5F0";
            case CANCELLED -> "#F8EDEE";
        };
        return new ReservationPreview(
                summary.resourceName(),
                summary.resourceType(),
                summary.location(),
                summary.startTime().toLocalDate(),
                summary.startTime().toLocalTime(),
                summary.endTime().toLocalTime(),
                status,
                statusColor,
                statusBackground
        );
    }

    private void refreshFaultReports(Label feedback) {
        try {
            List<FaultReportService.FaultReportSummary> summaries =
                    faultReportService.getMyReportSummaries(authenticatedUser);
            faultReports.clear();
            summaries.stream().map(summary -> new FaultReportPreview(
                    summary.resourceName() + " · " + summary.location(),
                    summary.details(),
                    summary.reportedAt().toLocalDate(),
                    summary.status().name().replace('_', ' ')
            )).forEach(faultReports::add);
        } catch (RuntimeException failure) {
            showServiceError(feedback, "Could not load fault reports", failure);
        }
    }

    private void showServiceError(Label feedback, String operation, RuntimeException failure) {
        if (failure instanceof SecurityException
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
        return "-fx-background-color: white;"
                + "-fx-background-radius: 10;"
                + "-fx-border-color: #D7DEE7;"
                + "-fx-border-radius: 10;"
                + "-fx-font-size: 13px;";
    }

    private VBox createFaultReportPage(Section section) {
        ComboBox<String> resourceType = new ComboBox<>();
        resourceType.getItems().setAll("Room", "Equipment");
        resourceType.getSelectionModel().selectFirst();
        resourceType.setAccessibleText("Fault location type");
        resourceType.setStyle(inputStyle());
        ComboBox<ReportResource> resource = new ComboBox<>();
        resource.setAccessibleText("Room or equipment with the fault");
        resource.setStyle(inputStyle());
        Label feedback = styledLabel("", 13, MUTED, false);
        feedback.setWrapText(true);
        Runnable updateResources = () -> {
            resource.getItems().clear();
            try {
                if (backendConnected && "Equipment".equals(resourceType.getValue())) {
                    facilityService.getEquipment(authenticatedUser).stream()
                            .map(equipment -> new ReportResource(
                                    equipment.getEquipmentId(), equipment.getName(), true))
                            .forEach(resource.getItems()::add);
                } else if (backendConnected) {
                    facilityService.getRooms(authenticatedUser).stream()
                            .map(room -> new ReportResource(
                                    room.getRoomId(), room.getName(), false))
                            .forEach(resource.getItems()::add);
                } else if ("Equipment".equals(resourceType.getValue())) {
                    resource.getItems().add(new ReportResource(null, "Projector 08", true));
                } else {
                    resource.getItems().setAll(
                            new ReportResource(null, "Lecture Room 204", false),
                            new ReportResource(null, "Computer Lab 3", false),
                            new ReportResource(null, "Study Room 12", false));
                }
                resource.getSelectionModel().selectFirst();
                if (backendConnected && resource.getItems().isEmpty()) {
                    showFeedback(feedback, "No matching facilities are available.", MUTED);
                }
            } catch (RuntimeException failure) {
                showServiceError(feedback, "Could not load facilities", failure);
            }
        };
        resourceType.setOnAction(event -> updateResources.run());

        TextArea details = new TextArea();
        details.setPromptText("Describe the issue and where it is happening.");
        details.setAccessibleText("Fault description");
        details.setWrapText(true);
        details.setPrefRowCount(5);
        details.setStyle(inputStyle());

        updateResources.run();
        VBox reportHistory = new VBox(10);
        updateFaultReportHistory(reportHistory);
        VBox form = new VBox(12,
                new HBox(12,
                        labeledControl("Location type", resourceType),
                        labeledControl("Room or equipment", resource)),
                labeledControl("Issue details", details),
                createActionButton("Submit report", () ->
                        submitFaultReport(resourceType, resource, details, feedback, reportHistory)),
                feedback);
        form.setPadding(new Insets(18));
        form.setStyle(CARD_STYLE);
        addHoverAnimation(form, 1.004, 0, -1);

        VBox page = new VBox(16,
                sectionHeader(section),
                styledLabel("Report details", 17, NAVY, true),
                form,
                styledLabel(backendConnected ? "My Reports" : "Reports in this session",
                        17, NAVY, true),
                reportHistory);
        page.setAlignment(Pos.TOP_LEFT);
        page.setFillWidth(true);
        return page;
    }

    private void submitFaultReport(
            ComboBox<String> resourceType,
            ComboBox<ReportResource> resource,
            TextArea details,
            Label feedback,
            VBox reportHistory) {
        String reportDetails = details.getText().trim();
        ReportResource selectedResource = resource.getValue();
        if (selectedResource == null) {
            showFeedback(feedback, "Choose the room or equipment with the issue.", "#A63E38");
            return;
        }
        if (reportDetails.length() < 10 || reportDetails.length() > 1000) {
            showFeedback(feedback,
                    "Describe the issue in 10 to 1000 characters.", "#A63E38");
            return;
        }

        if (backendConnected) {
            try {
                if (selectedResource.equipment()) {
                    faultReportService.reportEquipmentFault(
                            authenticatedUser, selectedResource.id(), reportDetails);
                } else {
                    faultReportService.reportRoomFault(
                            authenticatedUser, selectedResource.id(), reportDetails);
                }
                refreshFaultReports(feedback);
                details.clear();
                updateFaultReportHistory(reportHistory);
                showFeedback(feedback, "Fault report submitted.", "#27866B");
            } catch (RuntimeException failure) {
                showServiceError(feedback, "Could not submit fault report", failure);
            }
            return;
        }

        faultReports.add(new FaultReportPreview(
                resourceType.getValue() + ": " + selectedResource.label(),
                reportDetails, LocalDate.now(), "SUBMITTED"));
        details.clear();
        updateFaultReportHistory(reportHistory);
        showFeedback(feedback,
                "Preview report added. It has not been sent to facilities staff.", "#27866B");
    }

    private void updateFaultReportHistory(VBox reportHistory) {
        reportHistory.setId("fault-report-history");
        reportHistory.getChildren().clear();
        if (faultReports.isEmpty()) {
            Label emptyState = styledLabel(
                    backendConnected
                            ? "No fault reports yet."
                            : "No fault reports have been added in this session.",
                    13, MUTED, false);
            emptyState.setPadding(new Insets(18));
            emptyState.setStyle(CARD_STYLE);
            reportHistory.getChildren().add(emptyState);
            return;
        }

        for (int index = faultReports.size() - 1; index >= 0; index--) {
            FaultReportPreview report = faultReports.get(index);
            Label location = styledLabel(report.resource(), 14, NAVY, true);
            Label description = styledLabel(report.details(), 13, MUTED, false);
            description.setWrapText(true);
            Label status = styledLabel(
                    report.reportedOn().format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
                            + "  -  " + report.status(),
                    11, "#27866B", true);
            VBox card = new VBox(8, location, description, status);
            card.setPadding(new Insets(16));
            card.setStyle(CARD_STYLE);
            addHoverAnimation(card, 1.006, 0, -1);
            reportHistory.getChildren().add(card);
        }
    }

    private VBox createProfilePage(Section section) {
        Label initial = styledLabel(
                previewDisplayName.substring(0, 1).toUpperCase(Locale.ROOT),
                22, NAVY, true);
        StackPane avatar = new StackPane(new Circle(34, Color.web("#E8F0FB")), initial);
        avatar.setAccessibleText("Profile initials");
        addHoverAnimation(avatar, 1.06, 0, -2);
        Label displayName = styledLabel(previewDisplayName, 17, NAVY, true);
        Label accountType = styledLabel("Student account preview", 12, MUTED, false);
        VBox identity = new VBox(4, displayName, accountType);
        HBox identityHeader = new HBox(14, avatar, identity);
        identityHeader.setAlignment(Pos.CENTER_LEFT);

        TextField nameField = new TextField(previewDisplayName);
        nameField.setAccessibleText("Student display name");
        nameField.setStyle(inputStyle());
        TextField emailField = new TextField(previewEmail);
        emailField.setPromptText("Not connected");
        emailField.setAccessibleText("Student email");
        emailField.setStyle(inputStyle());
        Label feedback = styledLabel("", 13, MUTED, false);
        feedback.setWrapText(true);

        VBox profileCard = new VBox(14,
                identityHeader,
                labeledControl("Display name", nameField),
                labeledControl("Email address (optional)", emailField),
                createActionButton("Save profile preview", () -> saveProfilePreview(
                        nameField, emailField, displayName, initial, feedback)),
                feedback);
        profileCard.setPadding(new Insets(20));
        profileCard.setMaxWidth(620);
        profileCard.setStyle(CARD_STYLE);
        addHoverAnimation(profileCard, 1.004, 0, -1);

        VBox page = new VBox(16, sectionHeader(section), profileCard);
        page.setAlignment(Pos.TOP_LEFT);
        page.setFillWidth(true);
        return page;
    }

    private void saveProfilePreview(
            TextField nameField,
            TextField emailField,
            Label displayName,
            Label initial,
            Label feedback) {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        if (name.isBlank()) {
            showFeedback(feedback, "Enter a display name.", "#A63E38");
            return;
        }
        if (!email.isEmpty() && !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            showFeedback(feedback, "Enter a valid email address or leave it blank.", "#A63E38");
            return;
        }

        previewDisplayName = name;
        previewEmail = email;
        displayName.setText(previewDisplayName);
        initial.setText(previewDisplayName.substring(0, 1).toUpperCase(Locale.ROOT));
        toolbarInitial.setText(initial.getText());
        showFeedback(feedback,
                "Preview updated for this dashboard session only.", "#27866B");
    }

    private VBox createReservationsPage(Section section) {
        long upcomingCount = reservations.stream().filter(ReservationPreview::upcoming).count();
        long completedCount = reservations.stream()
                .filter(reservation -> "CHECKED OUT".equals(reservation.status())).count();
        long cancelledCount = reservations.stream()
                .filter(reservation -> "CANCELLED".equals(reservation.status())).count();
        HBox summary = new HBox(14,
                createReservationSummary("Upcoming", Long.toString(upcomingCount), "#2865B1"),
                createReservationSummary("Completed", Long.toString(completedCount), "#27866B"),
                createReservationSummary("Cancelled", Long.toString(cancelledCount), "#A45B61")
        );
        summary.setAlignment(Pos.CENTER);

        ToggleGroup filters = new ToggleGroup();
        HBox filterBar = new HBox(8);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        VBox reservationList = new VBox(12);

        for (String filter : List.of("All", "Upcoming", "Past")) {
            ToggleButton button = new ToggleButton(filter);
            button.setToggleGroup(filters);
            button.setAccessibleText("Show " + filter.toLowerCase() + " reservations");
            button.setPadding(new Insets(8, 16, 8, 16));
            button.setStyle(reservationFilterStyle(false));
            button.selectedProperty().addListener((observable, wasSelected, isSelected) ->
                    button.setStyle(reservationFilterStyle(isSelected)));
            filterBar.getChildren().add(button);
            button.setOnAction(event -> showReservations(reservations, filter, reservationList));
            if ("All".equals(filter)) {
                button.setSelected(true);
            }
        }
        showReservations(reservations, "All", reservationList);

        VBox page = new VBox(16, sectionHeader(section), summary, filterBar, reservationList);
        page.setAlignment(Pos.TOP_LEFT);
        page.setFillWidth(true);
        return page;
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

    private void showReservations(
            List<ReservationPreview> reservations, String filter, VBox reservationList) {
        List<ReservationPreview> visibleReservations = reservations.stream()
                .filter(reservation -> switch (filter) {
                    case "Upcoming" -> reservation.upcoming();
                    case "Past" -> !reservation.upcoming();
                    default -> true;
                })
                .toList();

        if (visibleReservations.isEmpty()) {
            Label emptyState = styledLabel("No " + filter.toLowerCase() + " reservations.", 14, MUTED, false);
            emptyState.setPadding(new Insets(24));
            emptyState.setMaxWidth(Double.MAX_VALUE);
            emptyState.setStyle(CARD_STYLE);
            reservationList.getChildren().setAll(emptyState);
            return;
        }
        reservationList.getChildren().setAll(
                visibleReservations.stream().map(this::createReservationCard).toList());
    }

    private HBox createReservationCard(ReservationPreview reservation) {
        Label resource = styledLabel(reservation.resource(), 15, NAVY, true);
        Label category = styledLabel(reservation.category(), 11, MUTED, true);
        Label location = styledLabel(reservation.location(), 12, MUTED, false);
        VBox details = new VBox(5, category, resource, location);

        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy");
        DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("h:mm a");
        Label date = styledLabel(reservation.date().format(dateFormat), 13, NAVY, true);
        Label time = styledLabel(
                reservation.start().format(timeFormat) + " - " + reservation.end().format(timeFormat),
                12, MUTED, false);
        VBox schedule = new VBox(6, date, time);
        schedule.setAlignment(Pos.CENTER_LEFT);

        Label status = styledLabel(reservation.status(), 10, reservation.statusColor(), true);
        status.setPadding(new Insets(6, 10, 6, 10));
        status.setStyle("-fx-background-color: " + reservation.statusBackground()
                + "; -fx-background-radius: 12;");
        status.setAccessibleText("Reservation status: " + reservation.status());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox card = new HBox(18, details, spacer, schedule, status);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(16, 18, 16, 18));
        card.setStyle(CARD_STYLE);
        return card;
    }

    private List<ReservationPreview> sampleReservations() {
        return List.of(
                new ReservationPreview("Lecture Room 204", "CLASSROOM", "Main Building",
                        LocalDate.now().plusDays(7), LocalTime.of(14, 0), LocalTime.of(15, 0),
                        "RESERVED", "#2865B1", "#E8F0FB"),
                new ReservationPreview("Computer Lab 3", "COMPUTER LAB", "Science Building",
                        LocalDate.now().plusDays(10), LocalTime.of(9, 0), LocalTime.of(11, 0),
                        "RESERVED", "#2865B1", "#E8F0FB"),
                new ReservationPreview("Study Room 12", "STUDY ROOM", "Library",
                        LocalDate.now().minusDays(4), LocalTime.of(10, 0), LocalTime.of(11, 0),
                        "CHECKED OUT", "#27866B", "#E8F5F0"),
                new ReservationPreview("Projector 08", "EQUIPMENT", "Media Center",
                        LocalDate.now().minusDays(12), LocalTime.of(13, 0), LocalTime.of(14, 0),
                        "CHECKED OUT", "#27866B", "#E8F5F0"),
                new ReservationPreview("Lecture Room 105", "CLASSROOM", "Main Building",
                        LocalDate.now().minusDays(17), LocalTime.of(8, 0), LocalTime.of(9, 0),
                        "CANCELLED", "#A45B61", "#F8EDEE")
        );
    }

    private record ReservationPreview(
            String resource,
            String category,
            String location,
            LocalDate date,
            LocalTime start,
            LocalTime end,
            String status,
            String statusColor,
            String statusBackground) {
        private boolean upcoming() {
            return !date.isBefore(LocalDate.now()) && "RESERVED".equals(status);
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

    private record FaultReportPreview(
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
        try (InputStream stream = StudentDashboard.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalStateException("Missing dashboard illustration: " + resourcePath);
            }
            Image image = new Image(stream);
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
