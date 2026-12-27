package com.scar.ui;

import javafx.animation.Interpolator;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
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
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class InstructorDashboard extends BorderPane {
    private static final String NAVY = "#2A3748";
    private static final String CORAL = "#FF7A7A";
    private static final String SURFACE = "#F3F5F9";
    private static final String MUTED = "#7C8795";
    private static final String FONT_FAMILY = "Glacial Indifference";
    private static final double SIDEBAR_EXPANDED_WIDTH = 250;
    private static final double SIDEBAR_COLLAPSED_WIDTH = 76;
    private static final String CARD_STYLE =
            "-fx-background-color: white; -fx-background-radius: 18;"
                    + "-fx-effect: dropshadow(gaussian, rgba(42,55,72,0.07), 16, 0, 0, 5);";

    private final String instructorName;
    private final Runnable signOutAction;
    private final BorderPane mainPanel = new BorderPane();
    private final VBox sidebar = new VBox(0);
    private final javafx.beans.property.DoubleProperty sidebarWidth =
            new javafx.beans.property.SimpleDoubleProperty(SIDEBAR_EXPANDED_WIDTH);
    private final Map<Section, Button> navigationButtons = new EnumMap<>(Section.class);
    private final List<Label> collapsibleLabels = new ArrayList<>();
    private final Button sidebarToggle = new Button();
    private Section activeSection = Section.HOME;
    private boolean expanded = true;
    private Timeline sidebarAnimation;

    public InstructorDashboard(String instructorName, Runnable signOutAction) {
        this.instructorName = requireName(instructorName);
        this.signOutAction = signOutAction == null ? Platform::exit : signOutAction;
        loadFonts();

        setStyle("-fx-background-color: " + NAVY + ";");
        setLeft(createSidebar());
        setCenter(mainPanel);
        BorderPane.setMargin(mainPanel, new Insets(12));
        mainPanel.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 26;");
        mainPanel.setTop(createToolbar());
        showSection(Section.HOME);
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Instructor name must not be blank");
        }
        return name.trim();
    }

    private void loadFonts() {
        loadFont("/fonts/GlacialIndifference-Regular.otf");
        loadFont("/fonts/GlacialIndifference-Bold.otf");
    }

    private void loadFont(String resourcePath) {
        try (InputStream stream = InstructorDashboard.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalStateException("Missing dashboard font: " + resourcePath);
            }
            if (Font.loadFont(stream, 16) == null) {
                throw new IllegalStateException("Could not load dashboard font: " + resourcePath);
            }
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Could not load dashboard font: " + resourcePath, exception);
        }
    }

    private Node createSidebar() {
        Label wordmark = label("SCAR", 27, Color.WHITE, true);
        Label portal = label("INSTRUCTOR PORTAL", 9, Color.web("#B8C2CE"), true);
        VBox brand = new VBox(3, wordmark, portal);
        brand.setPadding(new Insets(8, 0, 34, 15));
        collapsibleLabels.add(portal);

        sidebarToggle.setGraphic(icon(
                "M4 5h16M4 12h16M4 19h16", Color.WHITE, true, 19));
        sidebarToggle.setAccessibleText("Collapse sidebar");
        sidebarToggle.setTooltip(new Tooltip("Collapse sidebar"));
        sidebarToggle.setAlignment(Pos.CENTER);
        sidebarToggle.setPrefSize(42, 42);
        sidebarToggle.setStyle(buttonStyle("transparent", false));
        sidebarToggle.setOnAction(event -> toggleSidebar());

        HBox toggleRow = new HBox(sidebarToggle);
        toggleRow.setAlignment(Pos.CENTER_LEFT);
        toggleRow.setPadding(new Insets(0, 0, 18, 5));

        VBox navigation = new VBox(7);
        for (Section section : Section.values()) {
            if (section == Section.SIGN_OUT) {
                continue;
            }
            Button button = createNavigationButton(section);
            navigationButtons.put(section, button);
            navigation.getChildren().add(button);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button signOut = createNavigationButton(Section.SIGN_OUT);
        navigationButtons.put(Section.SIGN_OUT, signOut);
        signOut.setOnAction(event -> signOutAction.run());

        sidebar.getChildren().setAll(brand, toggleRow, navigation, spacer, signOut);
        sidebar.setPadding(new Insets(26, 12, 20, 12));
        sidebar.setMinWidth(SIDEBAR_COLLAPSED_WIDTH);
        sidebar.setMaxWidth(SIDEBAR_EXPANDED_WIDTH);
        sidebar.prefWidthProperty().bind(sidebarWidth);
        return sidebar;
    }

    private Button createNavigationButton(Section section) {
        Button button = new Button("", icon(section.iconPath, Color.WHITE, true, 19));
        button.setGraphicTextGap(15);
        button.setText(section.label);
        button.setAccessibleText(section.label);
        button.setTooltip(new Tooltip(section.label));
        button.setAlignment(Pos.CENTER_LEFT);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMinHeight(46);
        button.setPadding(new Insets(0, 12, 0, 13));
        button.setStyle(buttonStyle(
                section == activeSection ? CORAL : "transparent",
                section == activeSection));
        button.setOnAction(event -> {
            if (section == Section.SIGN_OUT) {
                signOutAction.run();
            } else {
                showSection(section);
            }
        });
        return button;
    }

    private void toggleSidebar() {
        expanded = !expanded;
        boolean showLabels = expanded;
        collapsibleLabels.forEach(node -> {
            node.setManaged(showLabels);
            node.setVisible(showLabels);
        });
        navigationButtons.values().forEach(button -> {
            button.setAlignment(expanded ? Pos.CENTER_LEFT : Pos.CENTER);
            button.setPadding(expanded ? new Insets(0, 12, 0, 13) : new Insets(0));
            button.setText(expanded ? button.getAccessibleText() : "");
        });
        sidebarToggle.setAccessibleText(expanded ? "Collapse sidebar" : "Expand sidebar");
        sidebarToggle.setTooltip(new Tooltip(expanded ? "Collapse sidebar" : "Expand sidebar"));
        sidebarToggle.setGraphic(icon(
                expanded ? "M4 5h16M4 12h16M4 19h16" : "M8 4l8 8-8 8",
                Color.WHITE, true, 19));

        if (sidebarAnimation != null) {
            sidebarAnimation.stop();
        }
        sidebarAnimation = new Timeline(
                new javafx.animation.KeyFrame(
                        Duration.millis(260),
                        new javafx.animation.KeyValue(
                                sidebarWidth,
                                expanded ? SIDEBAR_EXPANDED_WIDTH : SIDEBAR_COLLAPSED_WIDTH,
                                Interpolator.EASE_BOTH)));
        sidebarAnimation.play();
    }

    private Node createToolbar() {
        Label heading = label(activeSection.title(), 22, Color.web(NAVY), true);
        Label crumb = label("SCAR  /  Instructor", 12, Color.web(MUTED), false);
        VBox title = new VBox(4, heading, crumb);

        TextField search = new TextField();
        search.setPromptText("Search");
        search.setAccessibleText("Search dashboard");
        search.setPrefWidth(190);
        search.setStyle("-fx-background-color: transparent; -fx-prompt-text-fill: "
                + MUTED + "; -fx-font-size: 13px;");
        HBox searchBox = new HBox(8, icon(
                "M10 3a7 7 0 1 0 0 14a7 7 0 0 0 0-14M15 15l6 6",
                Color.web(NAVY), true, 16), search);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPadding(new Insets(3, 10, 3, 12));
        searchBox.setStyle("-fx-background-color: white; -fx-background-radius: 14;");

        Button notifications = new Button("", icon(
                "M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M10 21h4",
                Color.web(NAVY), true, 18));
        notifications.setAccessibleText("Notifications");
        notifications.setStyle(buttonStyle("white", false));
        notifications.setPrefSize(42, 42);
        StackPane avatar = new StackPane(
                new Circle(20, Color.web("#E7EAF0")),
                label(initials(instructorName), 13, Color.web(NAVY), true));
        avatar.setAccessibleText("Instructor profile: " + instructorName);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(16, title, spacer, searchBox, notifications, avatar);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(24, 30, 20, 32));
        return row;
    }

    private void showSection(Section section) {
        activeSection = section;
        navigationButtons.forEach((item, button) -> {
            boolean selected = item == section;
            button.setStyle(buttonStyle(selected ? CORAL : "transparent", selected));
        });

        VBox content = section == Section.HOME ? createHomePage() : createComingSoonPage(section);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        BorderPane.setMargin(scroll, new Insets(4, 28, 26, 32));
        mainPanel.setCenter(scroll);

        Node toolbar = mainPanel.getTop();
        if (toolbar instanceof HBox row && !row.getChildren().isEmpty()
                && row.getChildren().get(0) instanceof VBox title
                && !title.getChildren().isEmpty()
                && title.getChildren().get(0) instanceof Label heading) {
            heading.setText(section.title());
        }
    }

    private VBox createHomePage() {
        Label welcome = label("Welcome back, " + instructorName, 25, Color.web(NAVY), true);
        Label subtitle = label(
                "Here’s what’s happening with your teaching today.",
                14, Color.web(MUTED), false);
        Label previewNotice = label(
                "PREVIEW DATA · Counts and schedule are illustrative, not live.",
                10, Color.web(MUTED), true);
        VBox intro = new VBox(5, welcome, subtitle, previewNotice);

        HBox hero = createHeroCard();
        HBox stats = new HBox(14,
                createStatCard("My courses", "04", "Across 2 departments", "M4 3h16v18H4z M8 7h8M8 11h8M8 15h5"),
                createStatCard("Students", "128", "In your active classes", "M16 20v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 10a4 4 0 1 0 0-8 M16 11a4 4 0 0 0 0-8 M20 20v-2a4 4 0 0 0-3-3.87"),
                createStatCard("Lab sessions", "06", "Scheduled this week", "M9 3h6M10 3v6l-5 9a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3l-5-9V3M8 15h8"),
                createStatCard("To review", "03", "Requests need attention", "M4 4h16v16H4z M8 9h8M8 13h8M8 17h4"));

        HBox lowerRow = new HBox(16, createScheduleCard(), createQuickAccessCard());
        lowerRow.setAlignment(Pos.TOP_LEFT);

        VBox page = new VBox(18, intro, hero, stats, lowerRow);
        page.setPadding(new Insets(0, 0, 12, 0));
        page.setFillWidth(true);
        return page;
    }

    private HBox createHeroCard() {
        Label eyebrow = label("YOUR INSTRUCTOR DASHBOARD", 10, Color.web("#FFE1E1"), true);
        Label title = label("A great day to teach.", 24, Color.WHITE, true);
        Label copy = label(
                "Keep your classes, lab sessions, and campus resources in sync.",
                13, Color.WHITE, false);
        copy.setWrapText(true);
        VBox text = new VBox(10, eyebrow, title, copy);
        text.setMaxWidth(380);
        ImageView illustration = image(
                "/images/instructor-time-management.png",
                "Time management illustration");
        illustration.setFitWidth(190);
        illustration.setFitHeight(142);
        illustration.setPreserveRatio(true);
        HBox card = new HBox(16, text, illustration);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(20, 24, 20, 24));
        card.setMinHeight(170);
        card.setStyle("-fx-background-color: " + CORAL + "; -fx-background-radius: 20;");
        HBox.setHgrow(text, Priority.ALWAYS);
        return card;
    }

    private VBox createStatCard(String title, String value, String detail, String iconPath) {
        StackPane iconBadge = new StackPane(
                new Circle(20, Color.web("#FFF0F0")),
                icon(iconPath, Color.web(CORAL), true, 18));
        Label number = label(value, 24, Color.web(NAVY), true);
        Label heading = label(title, 13, Color.web(NAVY), true);
        Label note = label(detail, 10, Color.web(MUTED), false);
        VBox details = new VBox(4, number, heading, note);
        VBox card = new VBox(12, iconBadge, details);
        card.setPadding(new Insets(15));
        card.setMinWidth(145);
        card.setStyle(CARD_STYLE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private VBox createScheduleCard() {
        Label title = label("Today’s schedule", 17, Color.web(NAVY), true);
        String today = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("EEEE", Locale.ROOT))
                .toUpperCase(Locale.ROOT);
        Label date = label(today + "  ·  SAMPLE SCHEDULE", 10, Color.web(MUTED), true);
        VBox header = new VBox(4, title, date);

        VBox entries = new VBox(0,
                scheduleEntry("09:00", "Introduction to Biology", "Lecture room 204", "Room 204"),
                scheduleEntry("11:30", "Chemistry Lab", "Science building · Lab 2", "Lab 2"),
                scheduleEntry("14:00", "Office hours", "Student consultation", "Office"));
        VBox card = new VBox(18, header, entries);
        card.setPadding(new Insets(20));
        card.setStyle(CARD_STYLE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private HBox scheduleEntry(String time, String className, String location, String place) {
        Label clock = label(time, 12, Color.web(NAVY), true);
        Label title = label(className, 12, Color.web(NAVY), true);
        Label detail = label(location, 10, Color.web(MUTED), false);
        VBox content = new VBox(4, title, detail);
        HBox.setHgrow(content, Priority.ALWAYS);
        Label room = label(place, 10, Color.web(CORAL), true);
        HBox row = new HBox(12, clock, content, room);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(11, 0, 11, 0));
        row.setStyle("-fx-border-color: transparent transparent #EDF0F4 transparent;");
        return row;
    }

    private VBox createQuickAccessCard() {
        Label title = label("Quick access", 17, Color.web(NAVY), true);
        Label description = label("Your teaching tools", 11, Color.web(MUTED), false);
        VBox header = new VBox(4, title, description);
        HBox firstRow = new HBox(10,
                quickLink("Lab resources", "/images/instructor-chemistry-lab.png",
                        Section.LAB_RESOURCES),
                quickLink("Maintenance", "/images/instructor-maintenance.png",
                        Section.MAINTENANCE));
        HBox secondRow = new HBox(10,
                quickLink("Class schedule", "/images/instructor-time-management.png",
                        Section.SCHEDULE),
                quickLink("Reports", "/images/instructor-secure-data.png",
                        Section.REPORTS));
        VBox card = new VBox(15, header, firstRow, secondRow);
        card.setPadding(new Insets(20));
        card.setStyle(CARD_STYLE);
        card.setMinWidth(300);
        return card;
    }

    private Button quickLink(String title, String imagePath, Section destination) {
        ImageView illustration = image(imagePath, title + " illustration");
        illustration.setFitWidth(64);
        illustration.setFitHeight(56);
        illustration.setPreserveRatio(true);
        Label label = label(title, 11, Color.web(NAVY), true);
        VBox content = new VBox(5, illustration, label);
        content.setAlignment(Pos.CENTER);
        Button link = new Button("", content);
        link.setAlignment(Pos.CENTER);
        link.setPadding(new Insets(10, 6, 8, 6));
        link.setMaxWidth(Double.MAX_VALUE);
        link.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 13;");
        link.setAccessibleText(title);
        link.setOnAction(event -> showSection(destination));
        HBox.setHgrow(link, Priority.ALWAYS);
        return link;
    }

    private VBox createComingSoonPage(Section section) {
        Label title = label(section.title(), 24, Color.web(NAVY), true);
        Label copy = label(
                "This instructor section is coming next. The dashboard home is ready to preview.",
                14, Color.web(MUTED), false);
        copy.setWrapText(true);
        Button back = new Button("Back to dashboard");
        back.setStyle(buttonStyle(NAVY, true));
        back.setOnAction(event -> showSection(Section.HOME));
        VBox card = new VBox(16, title, copy, back);
        card.setPadding(new Insets(24));
        card.setMaxWidth(600);
        card.setStyle(CARD_STYLE);
        return new VBox(card);
    }

    private ImageView image(String resourcePath, String description) {
        try (InputStream stream = InstructorDashboard.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalStateException("Missing instructor illustration: " + resourcePath);
            }
            Image image = new Image(stream);
            if (image.isError()) {
                throw new IllegalStateException(
                        "Could not load instructor illustration: " + resourcePath,
                        image.getException());
            }
            ImageView view = new ImageView(image);
            view.setSmooth(true);
            view.setAccessibleText(description);
            return view;
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(
                    "Could not load instructor illustration: " + resourcePath, exception);
        }
    }

    private Label label(String text, double size, Color color, boolean bold) {
        Label label = new Label(text);
        label.setFont(Font.font(
                FONT_FAMILY, bold ? FontWeight.BOLD : FontWeight.NORMAL, size));
        label.setTextFill(color);
        return label;
    }

    private SVGPath icon(String path, Color color, boolean stroked, double size) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.setFill(stroked ? Color.TRANSPARENT : color);
        if (stroked) {
            icon.setStroke(color);
            icon.setStrokeWidth(1.7);
        }
        icon.setScaleX(size / 24);
        icon.setScaleY(size / 24);
        return icon;
    }

    private String buttonStyle(String background, boolean selected) {
        return "-fx-background-color: " + background + ";"
                + "-fx-background-radius: 13;"
                + "-fx-text-fill: white;"
                + "-fx-font-family: '" + FONT_FAMILY + "';"
                + "-fx-font-size: 14px;"
                + "-fx-font-weight: " + (selected ? "bold" : "normal") + ";"
                + "-fx-cursor: hand;";
    }

    private String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase(Locale.ROOT);
    }

    private enum Section {
        HOME("Dashboard", "M3 10.5 12 3l9 7.5V21h-6v-6H9v6H3z"),
        SCHEDULE("Class schedule", "M4 4h16v17H4z M8 2v4M16 2v4M4 9h16"),
        COURSES("My courses", "M4 4h16v16H4z M8 8h8M8 12h8M8 16h5"),
        STUDENTS("Students", "M16 20v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 10a4 4 0 1 0 0-8M16 11a4 4 0 0 0 0-8M20 20v-2a4 4 0 0 0-3-3.9"),
        LAB_RESOURCES("Lab resources", "M9 3h6M10 3v6l-5 9a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3l-5-9V3"),
        MAINTENANCE("Maintenance", "M14 6a5 5 0 0 0-6 6L3 17l4 4 5-5a5 5 0 0 0 6-6l-3 3-4-4z"),
        REPORTS("Reports", "M4 4h16v16H4zM8 16v-4M12 16V8M16 16v-6"),
        SETTINGS("Settings", "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8M19 13a7 7 0 0 0 0-2l2-1.5-2-3.5-2.4 1a7 7 0 0 0-1.7-1L14.5 3h-5L9 6a7 7 0 0 0-1.7 1l-2.4-1-2 3.5L5 11a7 7 0 0 0 0 2l-2 1.5 2 3.5 2.4-1a7 7 0 0 0 1.7 1l.5 3h5l.5-3a7 7 0 0 0 1.7-1l2.4 1 2-3.5z"),
        SIGN_OUT("Sign out", "M10 4H4v16h6M14 8l4 4-4 4M18 12H9");

        private final String label;
        private final String iconPath;

        Section(String label, String iconPath) {
            this.label = label;
            this.iconPath = iconPath;
        }

        private String title() {
            return this == HOME ? "Instructor dashboard" : label;
        }
    }
}
