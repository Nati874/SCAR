package com.scar.service;

import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.ResourceStatus;
import com.scar.model.Room;
import com.scar.model.TimeSlot;
import com.scar.model.Equipment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

@Service
public class InstructorCatalog {
    private final FacilityService facilities;

    private final ReservationService reservations;

    public InstructorCatalog(FacilityService facilities, ReservationService reservations) {
        this.reservations = reservations;
        this.facilities = facilities;
    }

    // Resolve lazy room and instructor relationships before returning to JavaFX.
    @Transactional(readOnly = true)
    public List<Item> load(Instructor actor) {
        return items(actor, facilities.getRooms(actor), facilities.getEquipment(actor));
    }

    @Transactional(readOnly = true)
    public List<Item> available(Instructor actor, TimeSlot slot, boolean rooms) {
        return rooms ? items(actor, reservations.getAvailableRooms(actor, slot), List.of())
                : items(actor, List.of(), reservations.getAvailableEquipment(actor, slot));
    }

    private List<Item> items(Instructor actor, List<Room> rooms, List<Equipment> devices) {
        var assigned = new HashSet<Long>();
        var items = new ArrayList<Item>();
        for (Room room : rooms) {
            if (room instanceof Laboratory lab && lab.getAssignedInstructor() != null
                    && actor.getUserID().equals(lab.getAssignedInstructor().getUserID())) {
                assigned.add(room.getRoomId());
            }
            items.add(new Item(room.getRoomId(), true, room.getName(),
                    room instanceof Laboratory ? "Laboratory" : "Classroom",
                    room.getBlock(), room.getStatus(), assigned.contains(room.getRoomId())));
        }
        for (var equipment : devices) {
            Room room = equipment.getRoom();
            items.add(new Item(equipment.getEquipmentId(), false, equipment.getName(),
                    equipment.getType(), room == null ? "Unassigned" : room.getName() + " / " + room.getBlock(),
                    equipment.getStatus(), room != null && assigned.contains(room.getRoomId())));
        }
        return List.copyOf(items);
    }

    public record Item(long id, boolean room, String name, String type, String location,
                       ResourceStatus status, boolean assigned) {
        @Override
        public String toString() {
            return name + "  /  " + location + "  /  " + type + " #" + id;
        }
    }
}
