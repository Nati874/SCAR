package com.scar.repository;

import com.scar.model.Equipment;
import com.scar.model.Laboratory;
import com.scar.model.Reservation;
import com.scar.model.ReservationEvent;
import com.scar.model.ReservationEventType;
import com.scar.model.ReservationStatus;
import com.scar.model.Student;
import com.scar.model.TimeSlot;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:scar_reservation_repository",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.sql.init.mode=never"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ReservationRepositoryTest {
    private static final EnumSet<ReservationStatus> BLOCKING_STATUSES =
            EnumSet.of(ReservationStatus.RESERVED, ReservationStatus.CHECKED_IN);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ReservationEventRepository reservationEventRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void persistsReservationWithPersonRoomIntervalAndInitialStatus() {
        Student student = persistStudent();
        Laboratory room = persistRoom();
        LocalDateTime start = LocalDateTime.of(2026, 3, 10, 10, 0);
        Reservation reservation = reservationRepository.saveAndFlush(
                new Reservation(student, room, null, new TimeSlot(start, start.plusHours(1))));

        assertTrue(reservation.getReservationId() > 0);
        assertEquals(ReservationStatus.RESERVED, reservation.getStatus());
        assertEquals(student.getUserID(), reservation.getBookedBy().getUserID());
        assertEquals(room.getRoomId(), reservation.getRoom().getRoomId());
        assertEquals(start, reservation.getStartTime());
        assertEquals(start.plusHours(1), reservation.getEndTime());
        assertNotNull(reservation.getCreatedAt());
    }

    @Test
    void overlapQueriesUseHalfOpenIntervalsAndIgnoreNonBlockingStatuses() {
        Student student = persistStudent();
        Laboratory room = persistRoom();
        LocalDateTime start = LocalDateTime.of(2026, 3, 10, 10, 0);
        Reservation reservation = reservationRepository.saveAndFlush(
                new Reservation(student, room, null, new TimeSlot(start, start.plusHours(1))));

        assertTrue(reservationRepository.existsRoomOverlap(
                room.getRoomId(), BLOCKING_STATUSES, start.plusMinutes(30), start.plusHours(2)));
        assertFalse(reservationRepository.existsRoomOverlap(
                room.getRoomId(), BLOCKING_STATUSES, start.plusHours(1), start.plusHours(2)));

        reservation.cancel();
        reservationRepository.saveAndFlush(reservation);
        assertFalse(reservationRepository.existsRoomOverlap(
                room.getRoomId(), BLOCKING_STATUSES, start, start.plusHours(1)));
    }

    @Test
    void detectsOverlapsForEquipmentReservations() {
        Student student = persistStudent();
        Equipment equipment = new Equipment(
                "Workstation", "Model X", "COMPUTER", true, LocalDate.of(2025, 1, 1));
        entityManager.persist(equipment);
        LocalDateTime start = LocalDateTime.of(2026, 3, 10, 10, 0);
        reservationRepository.saveAndFlush(new Reservation(
                student, null, equipment, new TimeSlot(start, start.plusHours(1))));

        assertTrue(reservationRepository.existsEquipmentOverlap(
                equipment.getEquipmentId(), BLOCKING_STATUSES,
                start.plusMinutes(15), start.plusMinutes(45)));
        assertFalse(reservationRepository.existsEquipmentOverlap(
                equipment.getEquipmentId(), BLOCKING_STATUSES,
                start.plusHours(1), start.plusHours(2)));
    }

    @Test
    void checkedInReservationsBlockUntilCheckedOut() {
        Student student = persistStudent();
        Laboratory room = persistRoom();
        LocalDateTime start = LocalDateTime.of(2026, 3, 10, 10, 0);
        Reservation reservation = reservationRepository.saveAndFlush(
                new Reservation(student, room, null, new TimeSlot(start, start.plusHours(1))));

        reservation.checkIn();
        reservationRepository.saveAndFlush(reservation);
        assertTrue(reservationRepository.existsRoomOverlap(
                room.getRoomId(), BLOCKING_STATUSES, start, start.plusHours(1)));

        reservation.checkOut();
        reservationRepository.saveAndFlush(reservation);
        assertFalse(reservationRepository.existsRoomOverlap(
                room.getRoomId(), BLOCKING_STATUSES, start, start.plusHours(1)));
    }

    @Test
    void countsReservationStatusesAndResourceTypesWithinHalfOpenTimeRange() {
        Student student = persistStudent();
        Laboratory room = persistRoom();
        Equipment equipment = new Equipment(
                "Workstation", "Model X", "COMPUTER", true, LocalDate.of(2025, 1, 1));
        entityManager.persist(equipment);
        LocalDateTime from = LocalDateTime.of(2026, 3, 10, 10, 0);
        LocalDateTime until = from.plusDays(1);
        Reservation roomReservation = reservationRepository.saveAndFlush(
                new Reservation(student, room, null, new TimeSlot(from.plusHours(1), from.plusHours(2))));
        reservationRepository.saveAndFlush(
                new Reservation(student, null, equipment, new TimeSlot(from.plusHours(3), from.plusHours(4))));
        roomReservation.cancel();
        reservationRepository.saveAndFlush(roomReservation);

        assertEquals(2, reservationRepository.countByStartTimeGreaterThanEqualAndStartTimeLessThan(
                from, until));
        assertEquals(1, reservationRepository
                .countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                        ReservationStatus.CANCELLED, from, until));
        assertEquals(1, reservationRepository
                .countByRoomIsNotNullAndStartTimeGreaterThanEqualAndStartTimeLessThan(from, until));
        assertEquals(1, reservationRepository
                .countByEquipmentIsNotNullAndStartTimeGreaterThanEqualAndStartTimeLessThan(from, until));
    }

    @Test
    void persistsAndSearchesReservationAuditEventsWithPagination() {
        Student student = persistStudent();
        Laboratory room = persistRoom();
        LocalDateTime start = LocalDateTime.of(2026, 3, 10, 10, 0);
        Reservation reservation = reservationRepository.saveAndFlush(new Reservation(
                student, room, null, new TimeSlot(start, start.plusHours(1))));
        ReservationEvent event = reservationEventRepository.saveAndFlush(new ReservationEvent(
                reservation, student, ReservationEventType.CREATED, null, null, null));
        LocalDateTime from = event.getOccurredAt().minusMinutes(1);
        LocalDateTime until = event.getOccurredAt().plusMinutes(1);

        var page = reservationEventRepository.searchHistory(
                from, until, student.getUserID(), reservation.getReservationId(),
                ReservationEventType.CREATED, PageRequest.of(0, 1));

        assertEquals(1, page.getTotalElements());
        assertEquals(1, page.getContent().size());
        assertEquals(event.getEventId(), page.getContent().get(0).getEventId());
        assertEquals(ReservationStatus.RESERVED, page.getContent().get(0).getNewStatus());

        var unfiltered = reservationEventRepository.searchHistory(
                null, null, null, null, null, PageRequest.of(0, 10));
        assertEquals(1, unfiltered.getTotalElements());
    }

    private Student persistStudent() {
        Student student = new Student(
                "Test", null, "Student", LocalDate.of(2000, 1, 1),
                "reservation-test@example.edu", "STU-RESERVATION-TEST", 2, "Computing");
        entityManager.persist(student);
        return student;
    }

    private Laboratory persistRoom() {
        Laboratory room = new Laboratory("Test laboratory", "Block A");
        entityManager.persist(room);
        return room;
    }
}
