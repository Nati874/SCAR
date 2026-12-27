package com.scar.service;

import com.scar.model.Admin;
import com.scar.model.Computer;
import com.scar.model.Equipment;
import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.ResourceStatus;
import com.scar.model.Room;
import com.scar.model.Student;
import com.scar.model.TimeSlot;
import com.scar.repository.AccountCredentialRepository;
import com.scar.repository.EquipmentRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationRepository;
import com.scar.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FacilityServiceTest {
    private RoomRepository roomRepository;
    private EquipmentRepository equipmentRepository;
    private PersonRepository personRepository;
    private ReservationRepository reservationRepository;
    private FacilityService facilityService;

    @BeforeEach
    void setUp() {
        roomRepository = mock(RoomRepository.class);
        equipmentRepository = mock(EquipmentRepository.class);
        personRepository = mock(PersonRepository.class);
        reservationRepository = mock(ReservationRepository.class);
        AuthService authService = new AuthService(
                personRepository, mock(AccountCredentialRepository.class));
        facilityService = new FacilityService(
                roomRepository, equipmentRepository, personRepository, reservationRepository, authService);
    }

    @Test
    void addingRoomRequiresAdministratorPermission() {
        Admin admin = new Admin("Sample", null, "Admin", null, "admin@example.edu", "ADM-1");
        Room room = new Room("Lecture Room 1", "Block A");
        when(personRepository.findById("ADM-1")).thenReturn(Optional.of(admin));
        when(roomRepository.save(room)).thenReturn(room);

        assertEquals(room, facilityService.addRoom(admin, room));
        verify(roomRepository).save(room);
    }

    @Test
    void studentsCannotAddRooms() {
        Student student = new Student(
                "Sample", null, "Student", null, "student@example.edu", "STU-1", 1, "Computing");
        when(personRepository.findById("STU-1")).thenReturn(Optional.of(student));

        assertThrows(SecurityException.class,
                () -> facilityService.addRoom(student, new Room("Lecture Room 1", "Block A")));
    }

    @Test
    void computersCanOnlyBeAddedToLaboratories() {
        Admin admin = new Admin("Sample", null, "Admin", null, "admin@example.edu", "ADM-2");
        Laboratory lab = new Laboratory("Computing Lab", "Block B");
        Computer computer = new Computer("Desktop 1", "Model X", true, null);
        when(personRepository.findById("ADM-2")).thenReturn(Optional.of(admin));
        when(roomRepository.findById(12L)).thenReturn(Optional.of(lab));
        when(equipmentRepository.save(computer)).thenReturn(computer);

        assertEquals(computer, facilityService.addComputer(admin, 12L, computer));
        assertEquals(lab, computer.getRoom());

        when(roomRepository.findById(13L)).thenReturn(
                Optional.of(new Room("Lecture Room", "Block A")));
        assertThrows(IllegalArgumentException.class,
                () -> facilityService.addComputer(admin, 13L,
                        new Computer("Desktop 2", "Model Y", true, null)));
    }

    @Test
    void administratorsCanAssignAndUnassignOnlyInstructorAccountsOnLabs() {
        Admin admin = new Admin("Sample", null, "Admin", null, "admin@example.edu", "ADM-3");
        Instructor instructor = new Instructor(
                "Sample", null, "Instructor", null, "instructor@example.edu", "INS-3");
        Laboratory lab = new Laboratory("Computing Lab", "Block B");
        when(personRepository.findById("ADM-3")).thenReturn(Optional.of(admin));
        when(personRepository.lockInstructor("INS-3")).thenReturn(Optional.of(instructor));
        when(roomRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(lab));
        when(roomRepository.save(lab)).thenReturn(lab);

        assertEquals(lab, facilityService.assignInstructorToLab(admin, 12L, "INS-3"));
        assertEquals(instructor, lab.getAssignedInstructor());
        assertThrows(IllegalStateException.class, () -> facilityService.assignInstructorToLab(admin, 12L, "INS-3"));

        assertEquals(lab, facilityService.unassignInstructorFromLab(admin, 12L));
        assertNull(lab.getAssignedInstructor());
        when(roomRepository.countAssignedLabs("INS-3")).thenReturn(1L);
        assertThrows(IllegalStateException.class, () -> facilityService.assignInstructorToLab(admin, 12L, "INS-3"));

        Room lectureRoom = new Room("Lecture Room", "Block A");
        when(roomRepository.findByIdForUpdate(13L)).thenReturn(Optional.of(lectureRoom));
        assertThrows(IllegalArgumentException.class,
                () -> facilityService.assignInstructorToLab(admin, 13L, "INS-3"));
    }

    @Test
    void onlyPersistedInstructorAccountsCanBeAssignedToLabs() {
        Admin admin = new Admin("Sample", null, "Admin", null, "admin@example.edu", "ADM-4");
        Student student = new Student(
                "Sample", null, "Student", null, "student@example.edu", "STU-4", 1, "Computing");
        Laboratory lab = new Laboratory("Computing Lab", "Block B");
        when(personRepository.findById("ADM-4")).thenReturn(Optional.of(admin));
        when(personRepository.findById("STU-4")).thenReturn(Optional.of(student));
        when(roomRepository.findByIdForUpdate(14L)).thenReturn(Optional.of(lab));

        assertThrows(IllegalArgumentException.class,
                () -> facilityService.assignInstructorToLab(admin, 14L, "STU-4"));
    }

    @Test
    void availableRoomsAreFilteredByAvailabilityStatus() {
        TimeSlot slot = new TimeSlot(
                LocalDateTime.of(2026, 12, 1, 9, 0),
                LocalDateTime.of(2026, 12, 1, 10, 0));
        List<Room> availableRooms = List.of(new Room("Lecture Room 1", "Block A"));
        when(roomRepository.findAllByStatus(ResourceStatus.AVAILABLE)).thenReturn(availableRooms);

        assertEquals(availableRooms, facilityService.getAvailableRooms(slot));
        verify(reservationRepository).existsRoomOverlap(
                eq(null), anyCollection(), eq(slot.start()), eq(slot.end()));
    }

    @Test
    void studentsCanReadTheEquipmentCatalogForFaultReports() {
        Student student = new Student(
                "Sample", null, "Student", null, "student@example.edu", "STU-CATALOG",
                1, "Computing");
        List<Equipment> equipment = List.of(
                new Computer("Desktop", "Model X", true, null));
        when(personRepository.findById("STU-CATALOG")).thenReturn(Optional.of(student));
        when(equipmentRepository.findAll()).thenReturn(equipment);

        assertEquals(equipment, facilityService.getEquipment(student));
    }
}
