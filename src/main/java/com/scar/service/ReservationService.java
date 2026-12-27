package com.scar.service;

import com.scar.model.Action;
import com.scar.model.Admin;
import com.scar.model.Equipment;
import com.scar.model.Laboratory;
import com.scar.model.Person;
import com.scar.model.Reservation;
import com.scar.model.ReservationEventType;
import com.scar.model.ReservationStatus;
import com.scar.model.ResourceStatus;
import com.scar.model.Room;
import com.scar.model.TimeSlot;
import com.scar.repository.EquipmentRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationRepository;
import com.scar.repository.RoomRepository;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

@Service
public class ReservationService {
    private static final EnumSet<ReservationStatus> BLOCKING_STATUSES =
            EnumSet.of(ReservationStatus.RESERVED, ReservationStatus.CHECKED_IN);

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final EquipmentRepository equipmentRepository;
    private final PersonRepository personRepository;
    private final AuthService authService;
    private final ReservationAuditService reservationAuditService;

    public ReservationService(ReservationRepository reservationRepository,
                              RoomRepository roomRepository,
                              EquipmentRepository equipmentRepository,
                              PersonRepository personRepository,
                              AuthService authService,
                              ReservationAuditService reservationAuditService) {
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
        this.equipmentRepository = equipmentRepository;
        this.personRepository = personRepository;
        this.authService = authService;
        this.reservationAuditService = reservationAuditService;
    }

    @Transactional
    public Reservation reserveRoom(Person actor, long roomId, TimeSlot timeSlot) {
        Person reservingPerson = requireActor(actor, Action.RESERVE_RESOURCE);
        TimeSlot slot = requireTimeSlot(timeSlot);
        Room room = roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Room does not exist"));
        requireAvailable(room.getStatus());
        if (hasRoomOverlap(roomId, slot)) {
            throw new IllegalStateException("The room is already reserved for that time");
        }
        Reservation reservation = reservationRepository.saveAndFlush(
                new Reservation(reservingPerson, room, null, slot));
        reservationAuditService.record(
                reservingPerson, reservation, ReservationEventType.CREATED, null, null, null);
        return reservation;
    }

    @Transactional
    public Reservation reserveEquipment(Person actor, long equipmentId, TimeSlot timeSlot) {
        Person reservingPerson = requireActor(actor, Action.RESERVE_RESOURCE);
        TimeSlot slot = requireTimeSlot(timeSlot);
        Equipment equipment = equipmentRepository.findByIdForUpdate(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist"));
        requireAvailable(equipment.getStatus());
        if (hasEquipmentOverlap(equipmentId, slot)) {
            throw new IllegalStateException("The equipment is already reserved for that time");
        }
        Reservation reservation = reservationRepository.saveAndFlush(
                new Reservation(reservingPerson, null, equipment, slot));
        reservationAuditService.record(
                reservingPerson, reservation, ReservationEventType.CREATED, null, null, null);
        return reservation;
    }

    @Transactional
    public Reservation reschedule(Person actor, long reservationId, TimeSlot timeSlot) {
        Person requestingPerson = requireActor(actor, Action.RESERVE_RESOURCE);
        TimeSlot slot = requireTimeSlot(timeSlot);
        Reservation reservation = findReservationForUpdate(reservationId);
        requireOwnerOrAdmin(requestingPerson, reservation);

        if (reservation.getRoom() != null) {
            Room room = roomRepository.findByIdForUpdate(reservation.getRoom().getRoomId())
                    .orElseThrow(() -> new IllegalArgumentException("Room does not exist"));
            requireAvailable(room.getStatus());
            if (hasRoomOverlapExcluding(reservation, slot)) {
                throw new IllegalStateException("The room is already reserved for that time");
            }
        } else {
            Equipment equipment = equipmentRepository.findByIdForUpdate(
                            reservation.getEquipment().getEquipmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist"));
            requireAvailable(equipment.getStatus());
            if (hasEquipmentOverlapExcluding(reservation, slot)) {
                throw new IllegalStateException("The equipment is already reserved for that time");
            }
        }
        return transition(requestingPerson, reservation, ReservationEventType.RESCHEDULED,
                () -> reservation.reschedule(slot));
    }

    @Transactional
    public Reservation cancel(Person actor, long reservationId) {
        Person requestingPerson = requireActor(actor, Action.RESERVE_RESOURCE);
        Reservation reservation = findReservationForUpdate(reservationId);
        requireOwnerOrAdmin(requestingPerson, reservation);
        return transition(requestingPerson, reservation, ReservationEventType.CANCELLED,
                reservation::cancel);
    }

    @Transactional
    public Reservation checkIn(Person actor, long reservationId) {
        Person requestingPerson = requireActor(actor, Action.RESERVE_RESOURCE);
        Reservation reservation = findReservationForUpdate(reservationId);
        requireOwnerOrAdmin(requestingPerson, reservation);
        return transition(requestingPerson, reservation, ReservationEventType.CHECKED_IN,
                reservation::checkIn);
    }

    @Transactional
    public Reservation checkOut(Person actor, long reservationId) {
        Person requestingPerson = requireActor(actor, Action.RESERVE_RESOURCE);
        Reservation reservation = findReservationForUpdate(reservationId);
        requireOwnerOrAdmin(requestingPerson, reservation);
        return transition(requestingPerson, reservation, ReservationEventType.CHECKED_OUT,
                reservation::checkOut);
    }

    @Transactional(readOnly = true)
    public List<Reservation> getMyReservations(Person actor) {
        Person requestingPerson = requireActor(actor, Action.VIEW_OWN_RESERVATIONS);
        return reservationRepository.findAllByUserIdOrderByStartTimeDesc(
                requestingPerson.getUserID());
    }

    @Transactional(readOnly = true)
    public List<ReservationSummary> getMyReservationSummaries(Person actor) {
        Person requestingPerson = requireActor(actor, Action.VIEW_OWN_RESERVATIONS);
        return reservationRepository.findAllByUserIdOrderByStartTimeDesc(
                        requestingPerson.getUserID()).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Room> getAvailableRooms(Person actor, TimeSlot timeSlot) {
        requireActor(actor, Action.VIEW_AVAILABLE_ROOMS);
        TimeSlot slot = requireTimeSlot(timeSlot);
        return roomRepository.findAllByStatus(ResourceStatus.AVAILABLE).stream()
                .filter(room -> !hasRoomOverlap(room.getRoomId(), slot))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Equipment> getAvailableEquipment(Person actor, TimeSlot timeSlot) {
        requireActor(actor, Action.VIEW_AVAILABLE_ROOMS);
        TimeSlot slot = requireTimeSlot(timeSlot);
        return equipmentRepository.findAllByStatus(ResourceStatus.AVAILABLE).stream()
                .filter(equipment -> !hasEquipmentOverlap(equipment.getEquipmentId(), slot))
                .toList();
    }

    private Person requireActor(Person actor, Action action) {
        if (actor == null) {
            throw new SecurityException("A signed-in account is required");
        }
        Person persistedActor = personRepository.findById(actor.getUserID())
                .orElseThrow(() -> new SecurityException("The signed-in account no longer exists"));
        if (!authService.hasPermission(persistedActor, action)) {
            throw new SecurityException("You do not have permission to " + action.name().toLowerCase());
        }
        return persistedActor;
    }

    private Reservation findReservationForUpdate(long reservationId) {
        return reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("Reservation does not exist"));
    }

    private Reservation transition(Person actor, Reservation reservation,
                                   ReservationEventType eventType, Runnable stateChange) {
        LocalDateTime previousStartTime = reservation.getStartTime();
        LocalDateTime previousEndTime = reservation.getEndTime();
        ReservationStatus previousStatus = reservation.getStatus();
        stateChange.run();
        Reservation saved = reservationRepository.saveAndFlush(reservation);
        reservationAuditService.record(
                actor, saved, eventType, previousStartTime, previousEndTime, previousStatus);
        return saved;
    }

    private void requireOwnerOrAdmin(Person actor, Reservation reservation) {
        if (!(actor instanceof Admin)
                && !Objects.equals(actor.getUserID(), reservation.getBookedBy().getUserID())) {
            throw new SecurityException("You can only manage your own reservations");
        }
    }

    private TimeSlot requireTimeSlot(TimeSlot timeSlot) {
        return Objects.requireNonNull(timeSlot, "A reservation time slot is required");
    }

    private void requireAvailable(ResourceStatus status) {
        if (status != ResourceStatus.AVAILABLE) {
            throw new IllegalStateException("The resource is not available");
        }
    }

    private boolean hasRoomOverlap(long roomId, TimeSlot timeSlot) {
        return reservationRepository.existsRoomOverlap(
                roomId, BLOCKING_STATUSES, timeSlot.start(), timeSlot.end());
    }

    private boolean hasEquipmentOverlap(long equipmentId, TimeSlot timeSlot) {
        return reservationRepository.existsEquipmentOverlap(
                equipmentId, BLOCKING_STATUSES, timeSlot.start(), timeSlot.end());
    }

    private boolean hasRoomOverlapExcluding(Reservation reservation, TimeSlot timeSlot) {
        return reservationRepository.existsRoomOverlapExcluding(
                reservation.getRoom().getRoomId(), reservation.getReservationId(),
                BLOCKING_STATUSES, timeSlot.start(), timeSlot.end());
    }

    private boolean hasEquipmentOverlapExcluding(Reservation reservation, TimeSlot timeSlot) {
        return reservationRepository.existsEquipmentOverlapExcluding(
                reservation.getEquipment().getEquipmentId(), reservation.getReservationId(),
                BLOCKING_STATUSES, timeSlot.start(), timeSlot.end());
    }

    private ReservationSummary toSummary(Reservation reservation) {
        if (reservation.getRoom() != null) {
            Room room = reservation.getRoom();
            return new ReservationSummary(
                    reservation.getReservationId(),
                    room.getName(),
                    // A lazy Room proxy does not implement its concrete laboratory subtype.
                    Hibernate.getClass(room) == Laboratory.class ? "LABORATORY" : "ROOM",
                    room.getBlock(),
                    reservation.getStartTime(),
                    reservation.getEndTime(),
                    reservation.getStatus()
            );
        }

        Equipment equipment = reservation.getEquipment();
        String location = equipment.getRoom() == null
                ? "Equipment"
                : equipment.getRoom().getBlock();
        return new ReservationSummary(
                reservation.getReservationId(),
                equipment.getName(),
                equipment.getType(),
                location,
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getStatus()
        );
    }

    public record ReservationSummary(
            Long reservationId,
            String resourceName,
            String resourceType,
            String location,
            LocalDateTime startTime,
            LocalDateTime endTime,
            ReservationStatus status) {
    }
}
