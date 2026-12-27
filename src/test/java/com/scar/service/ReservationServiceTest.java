package com.scar.service;

import com.scar.model.AccountCredential;
import com.scar.model.Laboratory;
import com.scar.model.Reservation;
import com.scar.model.ReservationEventType;
import com.scar.model.ReservationStatus;
import com.scar.model.ResourceStatus;
import com.scar.model.Student;
import com.scar.model.TimeSlot;
import com.scar.repository.AccountCredentialRepository;
import com.scar.repository.EquipmentRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationRepository;
import com.scar.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationServiceTest {
    private ReservationRepository reservationRepository;
    private RoomRepository roomRepository;
    private EquipmentRepository equipmentRepository;
    private PersonRepository personRepository;
    private ReservationAuditService reservationAuditService;
    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        reservationRepository = mock(ReservationRepository.class);
        roomRepository = mock(RoomRepository.class);
        equipmentRepository = mock(EquipmentRepository.class);
        personRepository = mock(PersonRepository.class);
        reservationAuditService = mock(ReservationAuditService.class);
        AuthService authService = new AuthService(
                personRepository, mock(AccountCredentialRepository.class));
        reservationService = new ReservationService(
                reservationRepository, roomRepository, equipmentRepository, personRepository,
                authService, reservationAuditService);
    }

    @Test
    void studentCanReserveAnAvailableRoomWhenNoBlockingBookingOverlaps() {
        Student student = student("STU-1");
        Laboratory room = new Laboratory("Computing Lab", "Block A");
        TimeSlot slot = slot();
        when(personRepository.findById("STU-1")).thenReturn(Optional.of(student));
        when(roomRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(room));
        when(reservationRepository.existsRoomOverlap(
                eq(12L), anyCollection(), eq(slot.start()), eq(slot.end()))).thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reservation reservation = reservationService.reserveRoom(student, 12L, slot);

        assertEquals(student, reservation.getBookedBy());
        assertEquals(room, reservation.getRoom());
        assertEquals(ReservationStatus.RESERVED, reservation.getStatus());
        verify(reservationAuditService).record(
                student, reservation, ReservationEventType.CREATED, null, null, null);
    }

    @Test
    void overlappingBookingIsRejectedBeforeItIsPersisted() {
        Student student = student("STU-2");
        when(personRepository.findById("STU-2")).thenReturn(Optional.of(student));
        when(roomRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(new Laboratory("Computing Lab", "Block A")));
        when(reservationRepository.existsRoomOverlap(
                eq(12L), anyCollection(), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> reservationService.reserveRoom(student, 12L, slot()));
    }

    @Test
    void studentsCanOnlyCancelTheirOwnReservation() {
        Student owner = student("STU-3");
        Student otherStudent = student("STU-4");
        Reservation reservation = new Reservation(
                owner, new Laboratory("Computing Lab", "Block A"), null, slot());
        when(personRepository.findById("STU-3")).thenReturn(Optional.of(owner));
        when(personRepository.findById("STU-4")).thenReturn(Optional.of(otherStudent));
        when(reservationRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(reservation));
        when(reservationRepository.saveAndFlush(reservation)).thenReturn(reservation);

        assertThrows(SecurityException.class,
                () -> reservationService.cancel(otherStudent, 50L));
        assertEquals(ReservationStatus.RESERVED, reservation.getStatus());

        assertEquals(ReservationStatus.CANCELLED,
                reservationService.cancel(owner, 50L).getStatus());
        verify(reservationAuditService).record(
                owner, reservation, ReservationEventType.CANCELLED,
                slot().start(), slot().end(), ReservationStatus.RESERVED);
    }

    @Test
    void cannotRescheduleAReservationForAResourceThatIsNoLongerAvailable() {
        Student student = student("STU-7");
        Laboratory room = new Laboratory("Computing Lab", "Block A");
        ReflectionTestUtils.setField(room, "roomId", 12L);
        room.setStatus(ResourceStatus.UNDER_MAINTENANCE);
        Reservation reservation = new Reservation(student, room, null, slot());
        when(personRepository.findById("STU-7")).thenReturn(Optional.of(student));
        when(reservationRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(reservation));
        when(roomRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(room));
        TimeSlot replacement = new TimeSlot(slot().start().plusDays(1), slot().end().plusDays(1));

        assertThrows(IllegalStateException.class,
                () -> reservationService.reschedule(student, 50L, replacement));
        assertEquals(slot().start(), reservation.getStartTime());
    }

    @Test
    void usersCanReadOnlyTheirOwnReservations() {
        Student student = student("STU-6");
        List<Reservation> reservations = List.of();
        when(personRepository.findById("STU-6")).thenReturn(Optional.of(student));
        when(reservationRepository.findAllByUserIdOrderByStartTimeDesc("STU-6"))
                .thenReturn(reservations);

        assertEquals(reservations, reservationService.getMyReservations(student));
    }

    @Test
    void reservationSummariesContainResourceDetailsForTheDashboard() {
        Student student = student("STU-SUMMARY");
        Laboratory room = new Laboratory("Computing Lab", "Block A");
        Reservation reservation = new Reservation(student, room, null, slot());
        ReflectionTestUtils.setField(reservation, "reservationId", 51L);
        when(personRepository.findById("STU-SUMMARY")).thenReturn(Optional.of(student));
        when(reservationRepository.findAllByUserIdOrderByStartTimeDesc("STU-SUMMARY"))
                .thenReturn(List.of(reservation));

        List<ReservationService.ReservationSummary> summaries =
                reservationService.getMyReservationSummaries(student);

        assertEquals(1, summaries.size());
        assertEquals(51L, summaries.get(0).reservationId());
        assertEquals("Computing Lab", summaries.get(0).resourceName());
        assertEquals("LABORATORY", summaries.get(0).resourceType());
        assertEquals("Block A", summaries.get(0).location());
        assertEquals(slot().start(), summaries.get(0).startTime());
    }

    private Student student(String userId) {
        return new Student("Sample", null, "Student", LocalDate.of(2000, 1, 1),
                userId.toLowerCase() + "@example.edu", userId, 2, "Computing");
    }

    private TimeSlot slot() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 27, 10, 0);
        return new TimeSlot(start, start.plusHours(1));
    }
}
