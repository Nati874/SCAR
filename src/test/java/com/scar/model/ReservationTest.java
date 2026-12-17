package com.scar.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReservationTest {
    private final Student student = new Student(
            "Test", null, "Student", LocalDate.of(2000, 1, 1),
            "reservation@example.edu", "STU-RESERVATION", 2, "Computing");
    private final Laboratory room = new Laboratory("Test laboratory", "Block A");
    private final Equipment equipment =
            new Equipment("Workstation", "Model X", "COMPUTER", true, LocalDate.of(2025, 1, 1));
    private final TimeSlot slot = new TimeSlot(
            LocalDateTime.of(2026, 3, 10, 10, 0),
            LocalDateTime.of(2026, 3, 10, 11, 0));

    @Test
    void requiresExactlyOneResourceTarget() {
        assertThrows(IllegalArgumentException.class,
                () -> new Reservation(student, null, null, slot));
        assertThrows(IllegalArgumentException.class,
                () -> new Reservation(student, room, equipment, slot));
    }

    @Test
    void enforcesReservationLifecycleTransitions() {
        Reservation reservation = new Reservation(student, room, null, slot);
        assertEquals(ReservationStatus.RESERVED, reservation.getStatus());

        reservation.checkIn();
        assertEquals(ReservationStatus.CHECKED_IN, reservation.getStatus());
        assertThrows(IllegalStateException.class, reservation::cancel);
        assertThrows(IllegalStateException.class, () -> reservation.reschedule(slot));

        reservation.checkOut();
        assertEquals(ReservationStatus.CHECKED_OUT, reservation.getStatus());
        assertThrows(IllegalStateException.class, reservation::checkIn);
    }
}
