package com.scar.ui;

import com.scar.model.Admin;
import com.scar.model.Computer;
import com.scar.service.AdminCatalog.Device;
import com.scar.service.AdminCatalog.Inventory;
import com.scar.service.AdminCatalog.Location;
import com.scar.service.FacilityService;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;

import static com.scar.ui.AdminViews.*;

record AdminEquipment(Admin actor, FacilityService facilities, AdminDashboard dashboard) {
    VBox page(Inventory data) {
        var list = new AdminList<>(data.devices(), "Search equipment, models or locations",
                item -> item.name() + " " + description(item), item -> status(item.status()),
                this::card, "All equipment", "Available", "Occupied", "Under maintenance");
        return new VBox(16, banner("Equipment", data.devices().size() + (data.devices().size() == 1 ? " registered device" : " registered devices"),
                "desktop-computer-pana"), data.labs().isEmpty()
                ? text("Create a laboratory in Rooms to add computers.", "muted") : addComputer(data), list);
    }

    private String description(Device item) {
        return item.type() + (item.model() == null || item.model().isBlank() ? "" : " / " + item.model())
                + "   |   " + item.location() + "   |   #" + item.id();
    }

    private VBox card(Device item) {
        var state = statuses(item.status());
        var save = action("Save status", () -> {
            var selected = state.getValue();
            dashboard.save(() -> facilities.updateEquipmentStatus(actor, item.id(), selected),
                    item.name() + " updated.");
        });
        save.disableProperty().bind(state.valueProperty().isEqualTo(item.status()));
        var name = field("Equipment name", item.name());
        var model = field("Model", item.model() == null ? "" : item.model());
        var edit = action("Save details", () -> {
            String title = name.getText(), product = model.getText();
            dashboard.save(() -> facilities.editEquipment(actor, item.id(), title, product), "Equipment updated.");
        });
        var remove = action("Remove", () -> {
            var confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Only equipment without reservations or reports can be removed. This cannot be undone.",
                    ButtonType.OK, ButtonType.CANCEL);
            confirm.initOwner(dashboard.getScene().getWindow());
            confirm.setHeaderText("Remove " + item.name() + " (#" + item.id() + ")?");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                dashboard.save(() -> facilities.removeEquipment(actor, item.id()), item.name() + " removed.");
            }
        }, "danger");
        var editor = new TitledPane("Edit equipment", new VBox(12, row(text("Name"), name, text("Model"), model),
                row(remove, space(), edit)));
        editor.setExpanded(false);
        return panel(row(text(item.name(), "heading"), space(), state, save), text(description(item), "muted"), editor);
    }

    private TitledPane addComputer(Inventory data) {
        var name = field("Computer name", "");
        var model = field("Model (optional)", "");
        var lab = new ComboBox<Location>();
        lab.setPromptText("Choose a laboratory");
        lab.setAccessibleText("Laboratory");
        lab.setPrefWidth(320);
        lab.getItems().setAll(data.labs());
        var add = action("Add computer", () -> {
            String title = name.getText().strip();
            String product = model.getText().strip();
            long id = lab.getValue().id();
            dashboard.save(() -> {
                if (title.isBlank() || title.length() > 120 || product.length() > 120) {
                    throw new IllegalArgumentException("Enter a name and use up to 120 characters per field.");
                }
                facilities.addComputer(actor, id, new Computer(title, product, true, null));
            }, title + " added.");
        });
        add.disableProperty().bind(lab.valueProperty().isNull());
        var form = new TitledPane("Register a lab computer", new VBox(12,
                row(name, model), row(lab, space(), add)));
        form.setExpanded(false);
        return form;
    }
}
