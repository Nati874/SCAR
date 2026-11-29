package com.scar.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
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

import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

public class StudentDashboard extends BorderPane {
    private static final String NAVY = "#293748";
    private static final String CORAL = "#FF766B";
    private static final String BACKGROUND = "#D9D9D9";
    private static final String MUTED = "#65717E";
    private static final String CARD_STYLE =
            "-fx-background-color: white; -fx-background-radius: 20;"
                    + "-fx-effect: dropshadow(gaussian, rgba(41,55,72,0.08), 14, 0, 0, 5);";

    private final BorderPane content = new BorderPane();
    private final VBox pageContent = new VBox(18);
    private final Map<Section, Button> navigationButtons = new EnumMap<>(Section.class);
    private final Label searchFeedback = new Label();
    private Section activeSection = Section.HOME;

    public StudentDashboard() {
        setStyle("-fx-background-color: " + BACKGROUND + ";");
        setLeft(createSidebar());
        setCenter(content);
        content.setStyle("-fx-background-color: " + BACKGROUND + ";");
        content.setTop(createToolbar());
        content.setCenter(pageContent);
        BorderPane.setMargin(pageContent, new Insets(8, 34, 30, 34));
        showSection(Section.HOME);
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
        return button;
    }

    private String navigationStyle(boolean active) {
        return "-fx-background-color: " + (active ? "#111111" : "transparent") + ";"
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

        StackPane avatar = new StackPane(
                new Circle(21, Color.WHITE),
                styledLabel("N", 16, NAVY, true)
        );
        avatar.setAccessibleText("Sample student profile");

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
        activeSection = section;
        navigationButtons.forEach((item, button) ->
                button.setStyle(navigationStyle(item == activeSection)));
        pageContent.getChildren().setAll(section == Section.HOME
                ? createHomePage()
                : createSectionPage(section));
    }

    private VBox createHomePage() {
        Label greeting = styledLabel("Welcome, Nathnael", 25, Color.BLACK, true);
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

        VBox home = new VBox(14, welcome, featureRow, summaryRow);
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
        return card;
    }

    private VBox createUpcomingReservationCard() {
        Label heading = styledLabel("Upcoming reservation", 17, Color.WHITE, true);
        Label sampleBadge = styledLabel("SAMPLE", 10, "#E4F0FF", true);
        Label date = styledLabel("Dec 2, 2026", 20, NAVY, true);
        Label time = styledLabel("2:00 PM - 3:00 PM", 14, NAVY, false);
        Label location = styledLabel("Lecture Room 204", 13, NAVY, false);

        VBox card = new VBox(9, heading, sampleBadge, date, time, location);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(18, 12, 16, 12));
        card.setPrefWidth(270);
        card.setMinWidth(230);
        card.setMinHeight(180);
        card.setStyle(
                "-fx-background-color: #2865B1;"
                        + "-fx-background-radius: 20;"
        );
        return card;
    }

    private VBox createStatusCard() {
        Label heading = styledLabel("Current status", 17, NAVY, true);
        VBox statusLines = new VBox(13,
                createStatusLine("Reservations", "1 upcoming (sample)"),
                createStatusLine("Fault reports", "None recorded"),
                createStatusLine("Live data", "Waiting for backend integration")
        );

        VBox card = new VBox(16, heading, statusLines);
        card.setPadding(new Insets(22, 24, 20, 24));
        card.setMinHeight(180);
        card.setStyle(CARD_STYLE);
        HBox.setHgrow(card, Priority.ALWAYS);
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

    private VBox createSectionPage(Section section) {
        Label heading = styledLabel(section.pageTitle, 25, Color.BLACK, true);
        Label description = styledLabel(section.description, 14, NAVY, false);
        Label integration = styledLabel(
                "This section is a preview. Live information and actions are waiting for backend integration.",
                14, MUTED, false
        );
        integration.setWrapText(true);

        VBox preview = new VBox(14, heading, description, integration);
        preview.setPadding(new Insets(28));
        preview.setMaxWidth(660);
        preview.setStyle(CARD_STYLE);
        return new VBox(preview);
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
        button.setOnAction(event -> action.run());
        return button;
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
                "Browse classroom and equipment reservations."),
        RESERVATIONS("My Reservations", "M4 2H17V19H4Z M7 6H14 M7 10H14 M7 14H12", true,
                "My reservations", "Review your upcoming and previous reservations."),
        REPORT_FAULT("Report Fault", "M10 1A9 9 0 1 0 10 19A9 9 0 1 0 10 1 M10 5V11 M10 14V15",
                true,
                "Report a fault", "Tell the facilities team about an issue with a room or asset."),
        PROFILE("Profile", "M10 2A4 4 0 1 0 10 10A4 4 0 1 0 10 2 M2 19C2 14 5 12 10 12C15 12 18 14 18 19Z",
                false,
                "Student profile", "View the student profile used for campus reservations."),
        LOG_OUT("Log out", "M3 3H11 M3 3V19 M3 19H11 M11 7L17 11L11 15 M17 11H8", true,
                "Log out", "Signing out will be connected when authentication is integrated.");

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
