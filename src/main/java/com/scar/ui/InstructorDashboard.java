package com.scar.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import com.scar.model.Instructor;
import com.scar.service.AuthService;
import com.scar.service.FaultReportService;
import com.scar.service.InstructorCatalog;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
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
import javafx.scene.shape.FillRule;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.util.Duration;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class InstructorDashboard extends BorderPane {
    private static final String NAVY = "#2A3748";
    private static final String NAVY_HOVER = "#36475C";
    private static final String CORAL = "#FF7A7A";
    private static final String SURFACE = "#F3F5F9";
    private static final String INK = "#10161E";
    private static final String MUTED = "#5A6573";
    private static final String ACTIVE_PILL = "#000000";
    private static final String FONT_FAMILY = "Glacial Indifference";
    private static final double SIDEBAR_EXPANDED_WIDTH = 224;
    private static final double SIDEBAR_COLLAPSED_WIDTH = 78;
    private static final Duration SIDEBAR_ANIMATION_DURATION = Duration.millis(280);
    private static final String CARD_STYLE =
            "-fx-background-color: white; -fx-background-radius: 20;"
                    + "-fx-effect: dropshadow(gaussian, rgba(42,55,72,0.08), 16, 0, 0, 5);";

    private final String instructorName;
    private final Runnable signOutAction;
    private final BorderPane mainPanel = new BorderPane();
    private final StackPane contentHost = new StackPane();
    private final VBox sidebar = new VBox(0);
    private final DoubleProperty sidebarWidth = new SimpleDoubleProperty(SIDEBAR_EXPANDED_WIDTH);
    private final Map<Section, Button> navigationButtons = new EnumMap<>(Section.class);
    private final Map<Section, Label> navigationLabels = new EnumMap<>(Section.class);
    private final Map<Node, ParallelTransition> hoverTransitions = new IdentityHashMap<>();
    private final List<Node> collapsibleNodes = new ArrayList<>();
    private final Button sidebarToggle = new Button();
    private final SVGPath toggleChevron = icon("M9 6l6 6-6 6", Color.web(NAVY), true, 16);
    private final InstructorPages pages;
    private final TextField search = new TextField();
    private Font uiRegularFont;
    private Font uiBoldFont;
    private Font wordmarkFont;
    private Label brandWordmark;
    private Label signOutLabel;
    private Section activeSection = Section.HOME;
    private boolean expanded = true;
    private Timeline sidebarAnimation;
    private ParallelTransition sidebarFadeAnimation;
    private RotateTransition chevronAnimation;
    private ParallelTransition sectionTransition;

    public InstructorDashboard(String instructorName, Runnable signOutAction) {
        this(instructorName, signOutAction, new InstructorPages(null, null, null, null));
    }

    public InstructorDashboard(Instructor actor, InstructorCatalog catalog, AuthService auth,
                               FaultReportService faults, Runnable signOutAction) {
        this(actor.getFirstName() + " " + actor.getLastName(), signOutAction,
                new InstructorPages(actor, catalog, auth, faults));
    }

    private InstructorDashboard(String instructorName, Runnable signOutAction, InstructorPages pages) {
        this.pages = pages;
        this.instructorName = requireName(instructorName);
        this.signOutAction = signOutAction == null ? Platform::exit : signOutAction;
        loadFonts();

        setStyle("-fx-background-color: " + NAVY + ";");
        setLeft(createSidebar());
        setCenter(mainPanel);
        BorderPane.setMargin(mainPanel, new Insets(14, 14, 14, 0));
        mainPanel.setStyle("-fx-background-color: " + SURFACE + "; -fx-background-radius: 28;");
        mainPanel.setTop(createToolbar());
        mainPanel.setCenter(contentHost);
        BorderPane.setMargin(contentHost, new Insets(0, 28, 12, 36));

        showSection(Section.HOME, false);
    }

    public void setSidebarExpanded(boolean shouldExpand, boolean animate) {
        if (this.expanded == shouldExpand) {
            return;
        }
        applySidebarState(shouldExpand, animate);
    }

    public void navigateTo(String sectionName) {
        if (sectionName == null || sectionName.isBlank()) {
            return;
        }
        String normalized = sectionName.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (Section section : Section.values()) {
            if (section != Section.SIGN_OUT && section.name().equals(normalized)) {
                showSection(section, false);
                return;
            }
        }
        throw new IllegalArgumentException("Unknown instructor section: " + sectionName);
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Instructor name must not be blank");
        }
        return name.trim();
    }

    private void loadFonts() {
        uiRegularFont = loadFont("/fonts/GlacialIndifference-Regular.otf", 16);
        uiBoldFont = loadFont("/fonts/GlacialIndifference-Bold.otf", 16);
        wordmarkFont = loadFont("/fonts/BodoniModa-Regular.ttf", 31);
    }

    private Font uiFont(double size, boolean bold) {
        Font base = bold ? uiBoldFont : uiRegularFont;
        return Font.font(base.getName(), size);
    }

    private Font loadFont(String resourcePath, double size) {
        try (InputStream stream = InstructorDashboard.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalStateException("Missing dashboard font: " + resourcePath);
            }
            Font loaded = Font.loadFont(stream, size);
            if (loaded == null) {
                throw new IllegalStateException("Could not load dashboard font: " + resourcePath);
            }
            return loaded;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load dashboard font: " + resourcePath, exception);
        }
    }

    private Node createSidebar() {
        brandWordmark = new Label("SCAR");
        brandWordmark.setFont(Font.font(wordmarkFont.getName(), 32));
        brandWordmark.setTextFill(Color.WHITE);
        brandWordmark.setPadding(new Insets(0, 0, 0, 10));
        brandWordmark.setMinWidth(Region.USE_PREF_SIZE);
        collapsibleNodes.add(brandWordmark);

        HBox brandRow = new HBox(brandWordmark);
        brandRow.setAlignment(Pos.CENTER_LEFT);
        brandRow.setMinHeight(38);
        brandRow.setPadding(new Insets(4, 0, 12, 0));

        toggleChevron.setStrokeWidth(2.3);
        toggleChevron.setRotate(180);
        sidebarToggle.setGraphic(toggleChevron);
        sidebarToggle.setAccessibleText("Collapse sidebar");
        sidebarToggle.setTooltip(new Tooltip("Collapse sidebar"));
        sidebarToggle.setAlignment(Pos.CENTER);
        sidebarToggle.setPrefSize(32, 32);
        sidebarToggle.setMinSize(32, 32);
        sidebarToggle.setMaxSize(32, 32);
        sidebarToggle.setStyle(
                "-fx-background-color: white; -fx-background-radius: 999; -fx-padding: 0; -fx-cursor: hand;");
        sidebarToggle.setOnAction(event -> applySidebarState(!expanded, true));

        HBox toggleRow = new HBox(sidebarToggle);
        toggleRow.setAlignment(Pos.CENTER_LEFT);
        toggleRow.setPadding(new Insets(0, 0, 24, 9));

        VBox navigation = new VBox(8);
        for (Section section : Section.values()) {
            if (!section.showInSidebar) {
                continue;
            }
            Button button = createNavigationButton(section);
            navigationButtons.put(section, button);
            navigation.getChildren().add(button);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button signOut = createSignOutButton();

        sidebar.getChildren().setAll(brandRow, toggleRow, navigation, spacer, signOut);
        sidebar.setPadding(new Insets(20, 14, 22, 14));
        sidebar.setMinWidth(SIDEBAR_COLLAPSED_WIDTH);
        sidebar.setMaxWidth(SIDEBAR_EXPANDED_WIDTH);
        sidebar.prefWidthProperty().bind(sidebarWidth);

        Rectangle sidebarClip = new Rectangle();
        sidebarClip.widthProperty().bind(sidebar.widthProperty());
        sidebarClip.heightProperty().bind(sidebar.heightProperty());
        sidebar.setClip(sidebarClip);
        return sidebar;
    }

    private Button createNavigationButton(Section section) {
        Node navIcon = sectionIcon(section, Color.WHITE, 20);
        StackPane iconSlot = new StackPane(navIcon);
        iconSlot.setMinSize(26, 26);
        iconSlot.setPrefSize(26, 26);
        iconSlot.setMaxSize(26, 26);

        Label text = label(section.label, 14, Color.WHITE, false);
        text.setMinWidth(Region.USE_PREF_SIZE);
        navigationLabels.put(section, text);
        collapsibleNodes.add(text);

        HBox row = new HBox(14, iconSlot, text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 8, 0, 12));

        Button button = new Button();
        button.setGraphic(row);
        button.setAccessibleText(section.label);
        button.setTooltip(new Tooltip(section.label));
        button.setAlignment(Pos.CENTER_LEFT);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMinHeight(46);
        button.setPrefHeight(46);
        button.setPadding(new Insets(0));
        applyNavButtonStyle(button, section == activeSection, false);

        button.setOnMouseEntered(event -> applyNavButtonStyle(button, section == activeSection, true));
        button.setOnMouseExited(event -> applyNavButtonStyle(button, section == activeSection, false));
        button.setOnAction(event -> showSection(section, true));
        return button;
    }

    private Button createSignOutButton() {
        SVGPath exitIcon = icon(
                "M10 4H5a1 1 0 0 0-1 1v14a1 1 0 0 0 1 1h5M15 8l4 4-4 4M19 12H9",
                Color.WHITE, true, 21);
        exitIcon.setStrokeWidth(2.0);
        StackPane iconSlot = new StackPane(exitIcon);
        iconSlot.setMinSize(26, 26);
        iconSlot.setPrefSize(26, 26);
        iconSlot.setMaxSize(26, 26);

        signOutLabel = label(Section.SIGN_OUT.label, 14, Color.WHITE, false);
        signOutLabel.setMinWidth(Region.USE_PREF_SIZE);
        collapsibleNodes.add(signOutLabel);

        HBox row = new HBox(14, iconSlot, signOutLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 8, 0, 12));

        Button signOut = new Button();
        signOut.setGraphic(row);
        signOut.setAccessibleText(Section.SIGN_OUT.label);
        signOut.setTooltip(new Tooltip(Section.SIGN_OUT.label));
        signOut.setAlignment(Pos.CENTER_LEFT);
        signOut.setMaxWidth(Double.MAX_VALUE);
        signOut.setMinHeight(46);
        signOut.setPrefHeight(46);
        signOut.setPadding(new Insets(0));
        applyNavButtonStyle(signOut, false, false);
        signOut.setOnMouseEntered(event -> applyNavButtonStyle(signOut, false, true));
        signOut.setOnMouseExited(event -> applyNavButtonStyle(signOut, false, false));
        signOut.setOnAction(event -> signOutAction.run());
        return signOut;
    }

    private void applyNavButtonStyle(Button button, boolean selected, boolean hovered) {
        String bg = selected
                ? ACTIVE_PILL
                : (hovered ? "rgba(255,255,255,0.11)" : "transparent");
        button.setStyle(
                "-fx-background-color: " + bg + ";"
                        + "-fx-background-radius: 999;"
                        + "-fx-cursor: hand;");
    }

    private void applySidebarState(boolean shouldExpand, boolean animate) {
        this.expanded = shouldExpand;
        double targetWidth = expanded ? SIDEBAR_EXPANDED_WIDTH : SIDEBAR_COLLAPSED_WIDTH;
        double targetOpacity = expanded ? 1.0 : 0.0;
        double targetAngle = expanded ? 180.0 : 0.0;

        sidebarToggle.setAccessibleText(expanded ? "Collapse sidebar" : "Expand sidebar");
        sidebarToggle.setTooltip(new Tooltip(expanded ? "Collapse sidebar" : "Expand sidebar"));

        if (sidebarAnimation != null) {
            sidebarAnimation.stop();
        }
        if (sidebarFadeAnimation != null) {
            sidebarFadeAnimation.stop();
        }
        if (chevronAnimation != null) {
            chevronAnimation.stop();
        }

        if (!animate) {
            sidebarWidth.set(targetWidth);
            toggleChevron.setRotate(targetAngle);
            for (Node node : collapsibleNodes) {
                node.setOpacity(targetOpacity);
                node.setVisible(expanded);
                node.setManaged(expanded);
            }
            return;
        }

        if (expanded) {
            for (Node node : collapsibleNodes) {
                node.setVisible(true);
                node.setManaged(true);
            }
        }

        sidebarAnimation = new Timeline(
                new KeyFrame(
                        SIDEBAR_ANIMATION_DURATION,
                        new KeyValue(sidebarWidth, targetWidth, Interpolator.EASE_BOTH)));

        sidebarFadeAnimation = new ParallelTransition();
        for (Node node : collapsibleNodes) {
            FadeTransition fade = new FadeTransition(
                    Duration.millis(expanded ? 220 : 120), node);
            fade.setToValue(targetOpacity);
            if (expanded) {
                fade.setDelay(Duration.millis(70));
            }
            sidebarFadeAnimation.getChildren().add(fade);
        }
        sidebarFadeAnimation.setOnFinished(event -> {
            if (!expanded) {
                for (Node node : collapsibleNodes) {
                    node.setVisible(false);
                    node.setManaged(false);
                }
            }
        });

        chevronAnimation = new RotateTransition(SIDEBAR_ANIMATION_DURATION, toggleChevron);
        chevronAnimation.setToAngle(targetAngle);
        chevronAnimation.setInterpolator(Interpolator.EASE_BOTH);

        sidebarAnimation.play();
        sidebarFadeAnimation.play();
        chevronAnimation.play();
    }

    private Node createToolbar() {
        SVGPath searchIcon = icon(
                "M10 3a7 7 0 1 0 0 14a7 7 0 0 0 0-14M15.2 15.2L21 21",
                Color.web(INK), true, 18);
        searchIcon.setStrokeWidth(2.0);

        search.setPromptText("Rooms and equipment");
        search.setAccessibleText("Search dashboard");
        search.setFont(uiFont(14, false));
        search.setPrefWidth(210);
        search.setStyle(
                "-fx-background-color: transparent;"
                        + "-fx-text-fill: " + INK + ";"
                        + "-fx-border-color: transparent transparent #2A3748 transparent;"
                        + "-fx-border-width: 0 0 1.3 0;"
                        + "-fx-padding: 3 4 4 2;");
        search.setOnAction(event -> showSection(Section.MY_ROOM, true));

        HBox searchBox = new HBox(6, searchIcon, search);
        searchBox.setAlignment(Pos.CENTER_LEFT);

        SVGPath gearIcon = icon(
                "M19.4 13a7.9 7.9 0 0 0 .1-1 7.9 7.9 0 0 0-.1-1l2.1-1.6a.5.5 0 0 0 .1-.6l-2-3.5a.5.5 0 0 0-.6-.2l-2.5 1a7.4 7.4 0 0 0-1.7-1l-.4-2.6a.5.5 0 0 0-.5-.4h-4a.5.5 0 0 0-.5.4l-.4 2.6a7.4 7.4 0 0 0-1.7 1l-2.5-1a.5.5 0 0 0-.6.2l-2 3.5a.5.5 0 0 0 .1.6L4.6 11a7.9 7.9 0 0 0-.1 1c0 .3 0 .7.1 1l-2.1 1.6a.5.5 0 0 0-.1.6l2 3.5c.1.2.4.3.6.2l2.5-1c.5.4 1.1.7 1.7 1l.4 2.6c0 .2.2.4.5.4h4c.3 0 .5-.2.5-.4l.4-2.6c.6-.3 1.2-.6 1.7-1l2.5 1c.2.1.5 0 .6-.2l2-3.5a.5.5 0 0 0-.1-.6zM12 15.5a3.5 3.5 0 1 1 0-7 3.5 3.5 0 0 1 0 7z",
                Color.web("#0A0D12"), false, 24);
        gearIcon.setFillRule(FillRule.EVEN_ODD);

        Button settings = new Button("", gearIcon);
        settings.setAccessibleText("Settings");
        settings.setTooltip(new Tooltip("Settings"));
        settings.setPrefSize(40, 40);
        settings.setStyle("-fx-background-color: transparent; -fx-background-radius: 999; -fx-cursor: hand;");
        settings.setOnMouseEntered(event -> settings.setStyle(
                "-fx-background-color: rgba(42,55,72,0.08); -fx-background-radius: 999; -fx-cursor: hand;"));
        settings.setOnMouseExited(event -> settings.setStyle(
                "-fx-background-color: transparent; -fx-background-radius: 999; -fx-cursor: hand;"));
        settings.setOnAction(event -> showSection(Section.SETTINGS, true));

        Circle avatarCircle = new Circle(23, Color.WHITE);
        avatarCircle.setStyle("-fx-effect: dropshadow(gaussian, rgba(42,55,72,0.08), 8, 0, 0, 2);");
        Label avatarInitials = label(initials(instructorName), 13, Color.web(NAVY), true);
        StackPane avatar = new StackPane(avatarCircle, avatarInitials);
        avatar.setAccessibleText("Instructor profile: " + instructorName);
        Tooltip.install(avatar, new Tooltip(instructorName));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(18, spacer, searchBox, settings, avatar);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14, 32, 2, 36));
        return row;
    }

    private void showSection(Section section, boolean animate) {
        activeSection = section;
        navigationButtons.forEach((item, button) -> applyNavButtonStyle(button, item == section, false));
        navigationLabels.forEach((item, text) -> text.setFont(uiFont(14, item == section)));

        if (section != Section.MY_ROOM) {
            search.clear();
        }
        Node page = switch (section) {
            case HOME -> createHomePage();
            case MY_ROOM -> pages.rooms(search.getText().strip());
            case REPORT_FAULT -> pages.reportFault(() -> showSection(Section.ISSUE_HISTORY, true));
            case ISSUE_HISTORY -> pages.history();
            case SETTINGS -> pages.settings(instructorName);
            default -> createSectionPlaceholder(section);
        };
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        contentHost.getChildren().setAll(scroll);

        if (sectionTransition != null) {
            sectionTransition.stop();
        }
        if (animate) {
            scroll.setOpacity(0);
            scroll.setTranslateY(10);
            FadeTransition fade = new FadeTransition(Duration.millis(210), scroll);
            fade.setToValue(1);
            TranslateTransition slide = new TranslateTransition(Duration.millis(210), scroll);
            slide.setToY(0);
            slide.setInterpolator(Interpolator.EASE_OUT);
            sectionTransition = new ParallelTransition(fade, slide);
            sectionTransition.play();
        }
    }

    private VBox createHomePage() {
        HBox hero = createHeroSection();
        HBox actionCards = createActionCardsRow();

        VBox page = new VBox(12, hero, actionCards);
        page.setPadding(new Insets(0, 4, 8, 0));
        page.setFillWidth(true);
        page.setAlignment(Pos.CENTER_LEFT);
        return page;
    }

    private HBox createHeroSection() {
        Label welcome = label("Welcome " + firstName(instructorName) + "!", 38, Color.web(INK), true);
        Label subtitle = label("Manage your classes, rooms, and equipment", 15.5, Color.web(NAVY), false);

        Label body = label(
                "View your assigned room and equipment status, check upcoming schedules, "
                        + "submit new reservations, and report campus maintenance issues all in one place.",
                14, Color.web(MUTED), false);
        body.setWrapText(true);
        body.setLineSpacing(3.5);
        body.setMaxWidth(450);
        VBox.setMargin(body, new Insets(12, 0, 4, 0));

        Button goToRoom = createNavyButton("Go to Room", 300, 46);
        goToRoom.setOnAction(event -> showSection(Section.MY_ROOM, true));
        VBox.setMargin(goToRoom, new Insets(10, 0, 0, 0));

        VBox textColumn = new VBox(5, welcome, subtitle, body, goToRoom);
        textColumn.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(textColumn, Priority.ALWAYS);

        ImageView illustration = image(
                "/images/instructor-secure-data.png",
                "Instructor working on a laptop illustration");
        illustration.setFitWidth(320);
        illustration.setFitHeight(228);
        illustration.setPreserveRatio(true);

        StackPane illustrationBox = new StackPane(illustration);
        illustrationBox.setAlignment(Pos.CENTER);
        illustrationBox.setPadding(new Insets(0, 12, 0, 0));

        HBox hero = new HBox(20, textColumn, illustrationBox);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setPadding(new Insets(2, 4, 0, 0));
        return hero;
    }

    private HBox createActionCardsRow() {
        VBox checkEquipments = createFeatureCard(
                "/images/instructor-chemistry-lab.png",
                "Chemistry lab equipment illustration",
                "Check Equipments",
                Section.MY_ROOM);
        VBox schedule = createFeatureCard(
                "/images/instructor-time-management.png",
                "Schedule clock and calendar illustration",
                "Schedule",
                Section.RESERVATION);
        VBox report = createFeatureCard(
                "/images/instructor-maintenance.png",
                "Maintenance and fault report illustration",
                "Report",
                Section.REPORT_FAULT);

        HBox row = new HBox(26, checkEquipments, schedule, report);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(2, 0, 2, 0));
        return row;
    }

    private VBox createFeatureCard(
            String imagePath, String imageDescription, String buttonText, Section destination) {
        ImageView illustration = image(imagePath, imageDescription);
        illustration.setFitWidth(155);
        illustration.setFitHeight(124);
        illustration.setPreserveRatio(true);

        StackPane imageFrame = new StackPane(illustration);
        imageFrame.setMinHeight(128);
        imageFrame.setPrefHeight(128);
        imageFrame.setAlignment(Pos.CENTER);

        Button action = createNavyButton(buttonText, Double.MAX_VALUE, 40);
        action.setMaxWidth(Double.MAX_VALUE);
        action.setOnAction(event -> showSection(destination, true));

        VBox card = new VBox(10, imageFrame, action);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(10, 18, 14, 18));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
                "-fx-background-color: " + CORAL + ";"
                        + "-fx-background-radius: 20;"
                        + "-fx-effect: dropshadow(gaussian, rgba(42,55,72,0.10), 14, 0, 0, 5);");
        HBox.setHgrow(card, Priority.ALWAYS);
        installCardHover(card);
        return card;
    }

    private Button createNavyButton(String text, double width, double height) {
        Button button = new Button(text);
        button.setFont(uiFont(14.5, true));
        button.setTextFill(Color.WHITE);
        button.setPrefHeight(height);
        button.setMinHeight(height);
        if (width != Double.MAX_VALUE) {
            button.setPrefWidth(width);
        }
        String baseStyle =
                "-fx-background-color: " + NAVY + ";"
                        + "-fx-background-radius: 12;"
                        + "-fx-cursor: hand;";
        String hoverStyle =
                "-fx-background-color: " + NAVY_HOVER + ";"
                        + "-fx-background-radius: 12;"
                        + "-fx-cursor: hand;";
        button.setStyle(baseStyle);
        button.setOnMouseEntered(event -> button.setStyle(hoverStyle));
        button.setOnMouseExited(event -> button.setStyle(baseStyle));
        return button;
    }

    private void installCardHover(Node card) {
        card.setOnMouseEntered(event -> animateHover(card, -4, 1.015));
        card.setOnMouseExited(event -> animateHover(card, 0, 1.0));
    }

    private void animateHover(Node node, double translateY, double scale) {
        ParallelTransition previous = hoverTransitions.remove(node);
        if (previous != null) {
            previous.stop();
        }
        TranslateTransition lift = new TranslateTransition(Duration.millis(170), node);
        lift.setToY(translateY);
        lift.setInterpolator(Interpolator.EASE_OUT);

        ScaleTransition zoom = new ScaleTransition(Duration.millis(170), node);
        zoom.setToX(scale);
        zoom.setToY(scale);
        zoom.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition transition = new ParallelTransition(lift, zoom);
        hoverTransitions.put(node, transition);
        transition.play();
    }

    private VBox createSectionPlaceholder(Section section) {
        Label heading = label(section.label, 30, Color.web(INK), true);
        Label badge = label("SECTION COMING NEXT", 10, Color.web(CORAL), true);
        badge.setPadding(new Insets(4, 10, 4, 10));
        badge.setStyle("-fx-background-color: #FFF0F0; -fx-background-radius: 999;");

        Label copy = label(section.placeholderText, 14.5, Color.web(MUTED), false);
        copy.setWrapText(true);
        copy.setMaxWidth(480);
        copy.setLineSpacing(4);

        Button back = createNavyButton("Back to Home", 200, 44);
        back.setOnAction(event -> showSection(Section.HOME, true));

        VBox text = new VBox(12, badge, heading, copy, back);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(text, Priority.ALWAYS);

        ImageView illustration = image(section.previewImage, section.label + " preview illustration");
        illustration.setFitWidth(230);
        illustration.setFitHeight(210);
        illustration.setPreserveRatio(true);

        HBox card = new HBox(28, text, illustration);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(32));
        card.setStyle(CARD_STYLE);

        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(24, 0, 12, 0));
        return wrapper;
    }

    private ImageView image(String resourcePath, String description) {
        try (InputStream stream = InstructorDashboard.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalStateException("Missing instructor illustration: " + resourcePath);
            }
            Image loaded = new Image(stream);
            if (loaded.isError()) {
                throw new IllegalStateException(
                        "Could not load instructor illustration: " + resourcePath,
                        loaded.getException());
            }
            ImageView view = new ImageView(loaded);
            view.setSmooth(true);
            view.setAccessibleText(description);
            return view;
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not load instructor illustration: " + resourcePath, exception);
        }
    }

    private Label label(String text, double size, Color color, boolean bold) {
        Label label = new Label(text);
        label.setFont(uiFont(size, bold));
        label.setTextFill(color);
        return label;
    }

    private Node sectionIcon(Section section, Color color, double size) {
        boolean filled = section.filledIcon;
        SVGPath path = icon(section.iconPath, color, !filled, size);
        if (!filled) {
            path.setStrokeWidth(1.9);
        } else {
            path.setFillRule(FillRule.EVEN_ODD);
        }
        return path;
    }

    private SVGPath icon(String path, Color color, boolean stroked, double size) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.setFill(stroked ? Color.TRANSPARENT : color);
        if (stroked) {
            icon.setStroke(color);
            icon.setStrokeWidth(1.8);
            icon.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
            icon.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        }
        icon.setScaleX(size / 24.0);
        icon.setScaleY(size / 24.0);
        return icon;
    }

    private String firstName(String name) {
        String[] parts = name.trim().split("\\s+");
        return parts[0];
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
        HOME(
                "Home",
                true,
                true,
                "M12 3L3 10.5V21h6v-6h6v6h6V10.5z",
                "/images/instructor-secure-data.png",
                "Dashboard home overview."),
        REPORT_FAULT(
                "Report Fault",
                true,
                false,
                "M4 4h16v12H4zM8 12V9M12 12V7M16 12v-2M8 20l4-4 4 4",
                "/images/instructor-maintenance.png",
                "Report broken classroom or lab equipment directly to maintenance. This section will be built next."),
        ISSUE_HISTORY(
                "Issue History",
                true,
                false,
                "M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5M12 7v5l3 2",
                "/images/instructor-maintenance.png",
                "Track submitted fault reports and their resolution status over time. This section will be built next."),
        RESERVATION(
                "Reservation",
                true,
                false,
                "M4 5h16v15H4zM8 3v4M16 3v4M4 10h16M9 14h2M13 14h2",
                "/images/instructor-time-management.png",
                "Browse available rooms and lab sessions to schedule new reservations. This section will be built next."),
        MY_RESERVE(
                "My reserve",
                true,
                true,
                "M12 4a4 4 0 1 1 0 8 4 4 0 0 1 0-8zm0 10c4.4 0 8 2.2 8 5v1H4v-1c0-2.8 3.6-5 8-5z",
                "/images/instructor-time-management.png",
                "View and manage your upcoming and past reservations. This section will be built next."),
        MY_ROOM(
                "My room",
                true,
                false,
                "M12 3l8 4.5v9L12 21l-8-4.5v-9zM12 12l8-4.5M12 12L4 7.5M12 12v9",
                "/images/instructor-chemistry-lab.png",
                "Inspect your assigned rooms and check the condition of available lab equipment. This section will be built next."),
        SETTINGS(
                "Settings",
                false,
                false,
                "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z",
                "/images/instructor-secure-data.png",
                "Manage your instructor account preferences and notifications. This section will be built next."),
        SIGN_OUT(
                "Sign out",
                false,
                false,
                "M10 4H5a1 1 0 0 0-1 1v14a1 1 0 0 0 1 1h5M15 8l4 4-4 4M19 12H9",
                "/images/instructor-secure-data.png",
                "Sign out of the instructor portal.");

        private final String label;
        private final boolean showInSidebar;
        private final boolean filledIcon;
        private final String iconPath;
        private final String previewImage;
        private final String placeholderText;

        Section(
                String label,
                boolean showInSidebar,
                boolean filledIcon,
                String iconPath,
                String previewImage,
                String placeholderText) {
            this.label = label;
            this.showInSidebar = showInSidebar;
            this.filledIcon = filledIcon;
            this.iconPath = iconPath;
            this.previewImage = previewImage;
            this.placeholderText = placeholderText;
        }
    }
}
