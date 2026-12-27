package com.scar.ui;

import com.scar.model.Admin;
import com.scar.model.Laboratory;
import com.scar.model.LectureRoom;
import com.scar.model.ResourceStatus;
import com.scar.model.Room;
import com.scar.service.FacilityService;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;

import java.util.List;

import static com.scar.ui.AdminViews.*;

record AdminRooms(Admin actor, FacilityService facilities, AdminDashboard dashboard) {
    VBox page(List<Room> rooms) {
        var list = new AdminList<>(rooms, "Search by room, type or block",
                room -> room.getName() + " " + type(room) + " " + room.getBlock() + " " + details(room),
                room -> status(room.getStatus()), this::card, "All rooms", "Available", "Occupied", "Under maintenance");
        return new VBox(16, banner("Rooms", rooms.size() + (rooms.size() == 1 ? " room" : " rooms") + " on campus", "college-class-bro"),
                editor(null), list);
    }

    private String type(Room room) {
        if (room instanceof Laboratory) return "Laboratory";
        return room instanceof LectureRoom ? "Lecture room" : "Room";
    }

    private String details(Room room) {
        String capacity = room.getCapacity() == null ? "Capacity unspecified" : room.getCapacity() + " seats";
        return room.getFeatures() == null || room.getFeatures().isBlank()
                ? capacity : capacity + "   /   " + room.getFeatures();
    }

    private VBox card(Room room) {
        return panel(row(text(room.getName(), "heading"), space(), text(status(room.getStatus()), "status")),
                text(type(room) + "   /   " + room.getBlock() + "   /   #" + room.getRoomId(), "muted"),
                text(details(room)), editor(room));
    }

    private TitledPane editor(Room room) {
        boolean create = room == null;
        var name = field(create ? "New room name" : "Room name", create ? "" : room.getName());
        var block = field(create ? "New block" : "Block", create ? "" : room.getBlock());
        var capacity = field(create ? "New capacity" : "Capacity",
                create || room.getCapacity() == null ? "" : room.getCapacity().toString());
        var features = field(create ? "New features" : "Features",
                create || room.getFeatures() == null ? "" : room.getFeatures());
        var state = statuses(create ? ResourceStatus.AVAILABLE : room.getStatus());
        var kind = new ComboBox<String>();
        kind.setAccessibleText("Room type");
        kind.getItems().setAll("Laboratory", "Lecture room", "Room");
        kind.getSelectionModel().selectFirst();
        var save = action(create ? "Create room" : "Save changes", () -> {
            String title = name.getText().strip();
            String location = block.getText().strip();
            ResourceStatus selected = state.getValue();
            String type = kind.getValue();
            String seats = capacity.getText().strip();
            String amenities = features.getText().strip();
            dashboard.save(() -> {
                if (title.length() > 120 || location.length() > 80) {
                    throw new IllegalArgumentException("Use up to 120 characters for the room name and 80 for the block.");
                }
                Integer count;
                try {
                    count = seats.isEmpty() ? null : Integer.valueOf(seats);
                } catch (NumberFormatException invalid) {
                    throw new IllegalArgumentException("Use a positive whole number for capacity.");
                }
                if (create) {
                    Room added = switch (type) {
                        case "Laboratory" -> new Laboratory(title, location);
                        case "Lecture room" -> new LectureRoom(title, location);
                        default -> new Room(title, location);
                    };
                    added.setStatus(selected);
                    added.setDetails(count, amenities);
                    facilities.addRoom(actor, added);
                } else {
                    Room updated = facilities.getRoom(actor, room.getRoomId());
                    updated.setName(title);
                    updated.setBlock(location);
                    updated.setStatus(selected);
                    updated.setDetails(count, amenities);
                    facilities.updateRoom(actor, updated);
                }
            }, title + (create ? " created." : " updated."));
        });
        var options = row(text("Status"), state, space(), save);
        if (create) options.getChildren().add(0, kind);
        var form = new VBox(12, row(text("Name"), name, text("Block"), block),
                row(text("Seats"), capacity, text("Features"), features), options);
        var pane = new TitledPane(create ? "Add room" : "Edit room", form);
        pane.setExpanded(false);
        return pane;
    }
}
