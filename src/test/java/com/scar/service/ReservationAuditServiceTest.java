package com.scar.service;

import com.scar.model.AccountCredential;
import com.scar.model.Admin;
import com.scar.model.Laboratory;
import com.scar.model.Reservation;
import com.scar.model.ReservationEventType;
import com.scar.model.Student;
import com.scar.model.TimeSlot;
import com.scar.repository.AccountCredentialRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationAuditServiceTest {
    private ReservationEventRepository eventRepository;
    private PersonRepository personRepository;
    private ReservationAuditService auditService;

    @BeforeEach
    void setUp() {
        eventRepository = mock(ReservationEventRepository.class);
        personRepository = mock(PersonRepository.class);
        auditService = new ReservationAuditService(
                eventRepository, personRepository,
                new AuthService(personRepository, mock(AccountCredentialRepository.class)));
    }

    @Test
    void onlyPersistedAdministratorsCanSearchPagedHistory() {
        Admin admin = new Admin("Sample", null, "Admin", LocalDate.of(1980, 1, 1),
                "admin@example.edu", "ADMIN-1");
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime until = from.plusDays(1);
        var pageable = PageRequest.of(0, 20);
        when(personRepository.findById("ADMIN-1")).thenReturn(Optional.of(admin));
        when(eventRepository.searchHistory(from, until, null, null, null, pageable))
                .thenReturn(Page.empty(pageable));

        auditService.getHistory(admin, from, until, null, null, null, pageable);

        verify(eventRepository).searchHistory(from, until, null, null, null, pageable);
    }

    @Test
    void rejectsForgedAdminRoleAndInvalidHistoryRange() {
        String studentId = "STU-HISTORY";
        Admin forgedAdmin = new Admin("Sample", null, "Admin", LocalDate.of(1980, 1, 1),
                "student@example.edu", studentId);
        Admin persistedAdmin = new Admin("Sample", null, "Admin", LocalDate.of(1980, 1, 1),
                "admin@example.edu", "ADMIN-3");
        Student persistedStudent = new Student("Sample", null, "Student",
                LocalDate.of(2000, 1, 1), "student@example.edu", studentId, 2, "Computing");
        when(personRepository.findById(studentId)).thenReturn(Optional.of(persistedStudent));
        LocalDateTime from = LocalDateTime.of(2026, 1, 2, 0, 0);
        var pageable = PageRequest.of(0, 20);

        assertThrows(SecurityException.class,
                () -> auditService.getHistory(forgedAdmin, null, null, null, null, null, pageable));
        when(personRepository.findById("ADMIN-3")).thenReturn(Optional.of(persistedAdmin));
        assertThrows(IllegalArgumentException.class,
                () -> auditService.getHistory(persistedAdmin, from, from, null, null, null, pageable));
    }

    @Test
    void recordsImmutableBeforeAndAfterReservationState() {
        Student student = new Student("Sample", null, "Student",
                LocalDate.of(2000, 1, 1), "student@example.edu", "STU-EVENT", 2, "Computing");
        TimeSlot slot = new TimeSlot(
                LocalDateTime.of(2026, 1, 2, 10, 0),
                LocalDateTime.of(2026, 1, 2, 11, 0));
        Reservation reservation = new Reservation(
                student, new Laboratory("Lab", "A"), null, slot);

        auditService.record(student, reservation, ReservationEventType.CREATED, null, null, null);

        verify(eventRepository).save(org.mockito.ArgumentMatchers.argThat(event ->
                event.getEventType() == ReservationEventType.CREATED
                        && event.getPreviousStatus() == null
                        && event.getNewStatus() == reservation.getStatus()
                        && event.getNewStartTime().equals(slot.start())));
    }
}
