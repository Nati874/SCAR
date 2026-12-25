package com.scar.service;

import com.scar.model.AccountCredential;
import com.scar.model.Admin;
import com.scar.model.ReservationStatus;
import com.scar.model.Student;
import com.scar.repository.AccountCredentialRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReservationAnalyticsServiceTest {
    private ReservationRepository reservationRepository;
    private PersonRepository personRepository;
    private ReservationAnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        reservationRepository = mock(ReservationRepository.class);
        personRepository = mock(PersonRepository.class);
        analyticsService = new ReservationAnalyticsService(
                reservationRepository, personRepository,
                new AuthService(personRepository, mock(AccountCredentialRepository.class)));
    }

    @Test
    void returnsReservationCountsByStatusAndResourceType() {
        Admin admin = new Admin("Sample", null, "Admin", LocalDate.of(1980, 1, 1),
                "admin@example.edu", "ADMIN-2");
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime until = from.plusDays(1);
        when(personRepository.findById("ADMIN-2")).thenReturn(Optional.of(admin));
        when(reservationRepository.countByStartTimeGreaterThanEqualAndStartTimeLessThan(from, until))
                .thenReturn(7L);
        when(reservationRepository.countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                ReservationStatus.RESERVED, from, until)).thenReturn(2L);
        when(reservationRepository.countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                ReservationStatus.CHECKED_IN, from, until)).thenReturn(1L);
        when(reservationRepository.countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                ReservationStatus.CHECKED_OUT, from, until)).thenReturn(3L);
        when(reservationRepository.countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                ReservationStatus.CANCELLED, from, until)).thenReturn(1L);
        when(reservationRepository.countByRoomIsNotNullAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                from, until)).thenReturn(5L);
        when(reservationRepository.countByEquipmentIsNotNullAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                from, until)).thenReturn(2L);

        assertEquals(new ReservationAnalytics(7, 2, 1, 3, 1, 5, 2),
                analyticsService.getSummary(admin, from, until));
    }

    @Test
    void studentsCannotReadAnalytics() {
        String studentId = "STU-ANALYTICS";
        Student student = new Student("Sample", null, "Student",
                LocalDate.of(2000, 1, 1), "student@example.edu", studentId, 2, "Computing");
        when(personRepository.findById(studentId)).thenReturn(Optional.of(student));
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 0, 0);

        assertThrows(SecurityException.class,
                () -> analyticsService.getSummary(student, from, from.plusDays(1)));
    }
}
