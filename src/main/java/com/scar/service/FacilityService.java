package com.scar.service;

import com.scar.model.Action;
import com.scar.model.Computer;
import com.scar.model.Equipment;
import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.Person;
import com.scar.model.ReservationStatus;
import com.scar.model.ResourceStatus;
import com.scar.model.Room;
import com.scar.model.TimeSlot;
import com.scar.repository.EquipmentRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationRepository;
import com.scar.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;

@Service
public class FacilityService {
    private static final EnumSet<ReservationStatus> BLOCKING_STATUSES =
            EnumSet.of(ReservationStatus.RESERVED, ReservationStatus.CHECKED_IN);

    private final RoomRepository roomRepository;
    private final EquipmentRepository equipmentRepository;
    private final PersonRepository personRepository;
    private final ReservationRepository reservationRepository;
    private final AuthService authService;

    public FacilityService(RoomRepository roomRepository,
                           EquipmentRepository equipmentRepository,
                           PersonRepository personRepository,
                           ReservationRepository reservationRepository,
                           AuthService authService) {
        this.roomRepository = roomRepository;
        this.equipmentRepository = equipmentRepository;
        this.personRepository = personRepository;
        this.reservationRepository = reservationRepository;
        this.authService = authService;
    }

    @Transactional
    public Room addRoom(Person actor, Room room) {
        requirePermission(actor, Action.ADD_ROOM);
        validateRoom(room);
        room.setName(room.getName().trim());
        room.setBlock(room.getBlock().trim());
        return roomRepository.save(room);
    }

    @Transactional
    public Room updateRoom(Person actor, Room room) {
        requirePermission(actor, Action.UPDATE_ROOM);
        validateRoom(room);
        if (room.getRoomId() == null) {
            throw new IllegalArgumentException("Room ID is required to update a room");
        }

        Room existing = roomRepository.findById(room.getRoomId())
                .orElseThrow(() -> new IllegalArgumentException("Room does not exist"));
        existing.setName(room.getName().trim());
        existing.setBlock(room.getBlock().trim());
        existing.setStatus(room.getStatus());
        existing.setDetails(room.getCapacity(), room.getFeatures());
        return roomRepository.save(existing);
    }

    @Transactional(readOnly = true)
    public List<Room> getRooms(Person actor) {
        requirePermission(actor, Action.VIEW_AVAILABLE_ROOMS);
        return roomRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Equipment> getEquipment(Person actor) {
        requirePermission(actor, Action.VIEW_AVAILABLE_ROOMS);
        return equipmentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Room getRoom(Person actor, long roomId) {
        requirePermission(actor, Action.VIEW_AVAILABLE_ROOMS);
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Room does not exist"));
    }

    @Transactional(readOnly = true)
    public Assignments assignments(Person actor) {
        requirePermission(actor, Action.ASSIGN_LAB_INSTRUCTOR);
        var labs = roomRepository.findAll().stream()
                .filter(Laboratory.class::isInstance).map(Laboratory.class::cast)
                .map(lab -> new Lab(lab.getRoomId(), lab.getName(), lab.getBlock(),
                        lab.getAssignedInstructor() == null ? null : teacher(lab.getAssignedInstructor())))
                .toList();
        var assigned = labs.stream().map(Lab::teacher).filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        var available = personRepository.findInstructors().stream().map(this::teacher)
                .filter(t -> !assigned.contains(t)).toList();
        return new Assignments(labs, available);
    }

    private Teacher teacher(Instructor instructor) {
        return new Teacher(instructor.getUserID(), instructor.getFirstName() + " " + instructor.getLastName());
    }

    public record Assignments(List<Lab> labs, List<Teacher> available) {}
    public record Lab(long id, String name, String block, Teacher teacher) {}
    public record Teacher(String id, String name) {
        @Override public String toString() { return name + " (" + id + ")"; }
    }

    @Transactional
    public Laboratory assignInstructorToLab(Person actor, long labId, String instructorId) {
        requirePermission(actor, Action.ASSIGN_LAB_INSTRUCTOR);
        if (instructorId == null || instructorId.isBlank()) {
            throw new IllegalArgumentException("Instructor ID is required");
        }

        Laboratory laboratory = findLaboratory(labId);
        if (laboratory.getAssignedInstructor() != null) {
            throw new IllegalStateException("This laboratory already has an instructor. Refresh the list.");
        }
        Instructor instructor = personRepository.lockInstructor(instructorId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Select an existing instructor account."));
        if (roomRepository.countAssignedLabs(instructor.getUserID()) > 0) {
            throw new IllegalStateException("This instructor already has a laboratory. Refresh the list.");
        }

        laboratory.assignInstructor(instructor);
        return (Laboratory) roomRepository.save(laboratory);
    }

    @Transactional
    public Laboratory unassignInstructorFromLab(Person actor, long labId) {
        return unassignInstructorFromLab(actor, labId, null);
    }

    @Transactional
    public Laboratory unassignInstructorFromLab(Person actor, long labId, String expectedId) {
        requirePermission(actor, Action.ASSIGN_LAB_INSTRUCTOR);
        Laboratory laboratory = findLaboratory(labId);
        if (expectedId != null && (laboratory.getAssignedInstructor() == null
                || !expectedId.equals(laboratory.getAssignedInstructor().getUserID()))) {
            throw new IllegalStateException("The assignment has changed. Refresh the list.");
        }
        laboratory.clearInstructor();
        return (Laboratory) roomRepository.save(laboratory);
    }

    @Transactional
    public Computer addComputer(Person actor, long labId, Computer computer) {
        requirePermission(actor, Action.ADD_COMPUTER);
        if (computer == null) {
            throw new IllegalArgumentException("Computer details are required");
        }

        Room room = roomRepository.findById(labId)
                .orElseThrow(() -> new IllegalArgumentException("Laboratory does not exist"));
        if (!(room instanceof Laboratory)) {
            throw new IllegalArgumentException("Computers can only be assigned to a laboratory");
        }

        computer.setRoom(room);
        return (Computer) equipmentRepository.save(computer);
    }

    @Transactional(readOnly = true)
    public List<Room> getAvailableRooms(TimeSlot timeSlot) {
        if (timeSlot == null) {
            throw new IllegalArgumentException("A time slot is required");
        }
        return roomRepository.findAllByStatus(ResourceStatus.AVAILABLE).stream()
                .filter(room -> !reservationRepository.existsRoomOverlap(
                        room.getRoomId(), BLOCKING_STATUSES, timeSlot.start(), timeSlot.end()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Room> getAvailableRooms(Person actor, TimeSlot timeSlot) {
        requirePermission(actor, Action.VIEW_AVAILABLE_ROOMS);
        return getAvailableRooms(timeSlot);
    }

    @Transactional
    public Equipment updateEquipmentStatus(Person actor, long equipmentId, ResourceStatus status) {
        requirePermission(actor, Action.UPDATE_EQUIPMENT_STATUS);
        if (status == null) {
            throw new IllegalArgumentException("Equipment status is required");
        }
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist"));
        equipment.setStatus(status);
        return equipmentRepository.save(equipment);
    }

    @Transactional
    public void editEquipment(Person actor, long id, String name, String model) {
        requirePermission(actor, Action.UPDATE_EQUIPMENT_STATUS);
        equipmentRepository.findByIdForUpdate(id).orElseThrow(
                () -> new IllegalArgumentException("Equipment does not exist")).updateDetails(name, model);
    }

    @Transactional
    public void removeEquipment(Person actor, long id) {
        requirePermission(actor, Action.REMOVE_EQUIPMENT);
        var item = equipmentRepository.findByIdForUpdate(id).orElseThrow(
                () -> new IllegalArgumentException("Equipment does not exist"));
        try {
            equipmentRepository.delete(item);
            equipmentRepository.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException linked) {
            throw new IllegalArgumentException("Equipment with reservations or fault reports must be kept for history.");
        }
    }

    private void requirePermission(Person actor, Action action) {
        if (!authService.hasPermission(actor, action)) {
            throw new SecurityException("You do not have permission to " + action.name().toLowerCase());
        }
    }

    private Laboratory findLaboratory(long labId) {
        Room room = roomRepository.findByIdForUpdate(labId)
                .orElseThrow(() -> new IllegalArgumentException("Laboratory does not exist"));
        if (!(room instanceof Laboratory laboratory)) {
            throw new IllegalArgumentException("Instructors can only be assigned to laboratories");
        }
        return laboratory;
    }

    private void validateRoom(Room room) {
        if (room == null) {
            throw new IllegalArgumentException("Room details are required");
        }
        if (room.getName() == null || room.getName().isBlank()) {
            throw new IllegalArgumentException("Room name is required");
        }
        if (room.getBlock() == null || room.getBlock().isBlank()) {
            throw new IllegalArgumentException("Room block is required");
        }
        if (room.getStatus() == null) {
            throw new IllegalArgumentException("Room status is required");
        }
    }
}
