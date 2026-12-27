package com.scar.ui;

import com.scar.model.Admin;
import com.scar.service.FacilityService;
import com.scar.service.FacilityService.Assignments;
import com.scar.service.FacilityService.Teacher;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.VBox;

import static com.scar.ui.AdminViews.*;

final class AdminAssignments {
    static VBox page(Assignments data, Admin actor, FacilityService facilities, AdminDashboard dashboard) {
        var list = new AdminList<>(data.labs(), "Search labs, blocks or instructors",
                lab -> lab.name() + " " + lab.block() + " " + (lab.teacher() == null ? "" : lab.teacher()),
                lab -> lab.teacher() == null ? "Unassigned" : "Assigned", lab -> {
            var card = panel(row(text(lab.name(), "heading"), text(lab.block(), "muted"), space(),
                    text(lab.teacher() == null ? "Unassigned" : "Assigned", "status",
                            lab.teacher() == null ? "quiet" : "good")));
            if (lab.teacher() != null) {
                card.getChildren().add(row(text(lab.teacher().toString()), space(), action("Unassign", () -> {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.initOwner(dashboard.getScene().getWindow());
                    confirm.setHeaderText("Remove " + lab.teacher() + " from " + lab.name() + "?");
                    if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                        dashboard.save(() -> facilities.unassignInstructorFromLab(actor, lab.id(), lab.teacher().id()),
                                lab.name() + " is now unassigned.");
                    }
                }, "danger")));
            } else if (data.available().isEmpty()) {
                card.getChildren().add(text("No unassigned instructors available.", "muted"));
            } else {
                ComboBox<Teacher> teachers = new ComboBox<>();
                teachers.setAccessibleText("Instructor for " + lab.name());
                teachers.setPromptText("Choose an instructor");
                teachers.getItems().setAll(data.available());
                teachers.setPrefWidth(320);
                var assign = action("Assign lab", () -> {
                    Teacher selected = teachers.getValue();
                    dashboard.save(() -> facilities.assignInstructorToLab(actor, lab.id(), selected.id()),
                            lab.name() + " assigned to " + selected.name() + ".");
                });
                assign.disableProperty().bind(teachers.valueProperty().isNull());
                card.getChildren().add(row(teachers, space(), assign));
            }
            return card;
        }, "All labs", "Unassigned", "Assigned");
        return new VBox(16, banner("Lab assignments", data.available().size()
                + (data.available().size() == 1 ? " instructor" : " instructors") + " without a laboratory", "Laboratory-rafiki"), list);
    }
}
