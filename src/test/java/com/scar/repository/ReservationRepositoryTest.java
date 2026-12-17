package com.scar.repository;

import com.scar.model.Equipment;
import com.scar.model.Laboratory;
import com.scar.model.Reservation;
import com.scar.model.ReservationStatus;
import com.scar.model.Student;
import com.scar.model.TimeSlot;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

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
