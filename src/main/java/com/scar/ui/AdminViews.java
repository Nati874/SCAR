package com.scar.ui;

import com.scar.model.ResourceStatus;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

final class AdminViews {
    private AdminViews() {}

    static Label text(String value, String... styles) {
        Label label = new Label(value);
        label.getStyleClass().addAll(styles);
        label.setWrapText(true);
        return label;
    }

    static Button action(String caption, Runnable handler, String... styles) {
        Button button = new Button(caption);
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.getStyleClass().add("action");
        button.getStyleClass().addAll(styles);
        button.setOnAction(event -> handler.run());
        return button;
    }

    static HBox row(Node... children) {
        HBox box = new HBox(14, children);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    static Region space() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }

    static VBox panel(Node... children) {
        VBox box = new VBox(10, children);
        box.getStyleClass().add("panel");
        return box;
    }

    static String status(ResourceStatus value) {
        return switch (value) {
            case AVAILABLE -> "Available";
            case OCCUPIED -> "Occupied";
            case UNDER_MAINTENANCE -> "Under maintenance";
        };
    }

    static ComboBox<ResourceStatus> statuses(ResourceStatus current) {
        var options = new ComboBox<ResourceStatus>();
        options.setAccessibleText("Resource status");
        options.getItems().setAll(ResourceStatus.values());
        options.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(ResourceStatus value) { return value == null ? "" : status(value); }
            @Override public ResourceStatus fromString(String value) { throw new UnsupportedOperationException(); }
        });
        options.setValue(current);
        return options;
    }

    static TextField field(String name, String initial) {
        var input = new TextField(initial);
        input.setPromptText(name);
        input.setAccessibleText(name);
        input.setPrefColumnCount(12);
        HBox.setHgrow(input, Priority.ALWAYS);
        return input;
    }

    static HBox banner(String title, String subtitle, String asset) {
        ImageView art = new ImageView(new Image(AdminViews.class.getResource(
                "/images/" + asset + ".png").toExternalForm(), 360, 248, true, true));
        art.setPreserveRatio(true);
        art.setFitWidth(180);
        art.setFitHeight(124);
        HBox banner = row(new VBox(7, text(title, "headline"), text(subtitle, "subtitle")), space(), art);
        banner.getStyleClass().add("hero");
        var clip = new javafx.scene.shape.Rectangle();
        clip.widthProperty().bind(banner.widthProperty());
        clip.heightProperty().bind(banner.heightProperty());
        clip.setArcWidth(40);
        clip.setArcHeight(40);
        banner.setClip(clip);
        return banner;
    }
}
