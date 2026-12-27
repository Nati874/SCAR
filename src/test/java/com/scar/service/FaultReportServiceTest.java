package com.scar.service;

import com.scar.model.AccountCredential;
import com.scar.model.Admin;
import com.scar.model.Equipment;
import com.scar.model.FaultReport;
import com.scar.model.FaultReportStatus;
import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.Student;
import com.scar.repository.AccountCredentialRepository;
import com.scar.repository.EquipmentRepository;
import com.scar.repository.FaultReportRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FaultReportServiceTest {
    private FaultReportRepository faultReportRepository;
    private RoomRepository roomRepository;
    private EquipmentRepository equipmentRepository;
    private PersonRepository personRepository;
    private FaultReportService faultReportService;

    @BeforeEach
    void setUp() {
        faultReportRepository = mock(FaultReportRepository.class);
        roomRepository = mock(RoomRepository.class);
        equipmentRepository = mock(EquipmentRepository.class);
        personRepository = mock(PersonRepository.class);
        faultReportService = new FaultReportService(
                faultReportRepository, roomRepository, equipmentRepository, personRepository,
                new AuthService(personRepository, mock(AccountCredentialRepository.class)));
        when(faultReportRepository.saveAndFlush(any(FaultReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void studentsCanReportRoomFaultsAndReadOnlyTheirReports() {
        Student student = student("STU-FAULT-1");
        Laboratory room = new Laboratory("Computing lab", "Block A");
        when(personRepository.findById(student.getUserID())).thenReturn(Optional.of(student));
        when(roomRepository.findById(12L)).thenReturn(Optional.of(room));
        when(faultReportRepository.findAllByReporterIdOrderByReportedAtDesc(student.getUserID()))
                .thenAnswer(invocation -> List.of());

        FaultReport report = faultReportService.reportRoomFault(student, 12L, "Broken monitor cable");
        when(faultReportRepository.findAllByReporterIdOrderByReportedAtDesc(student.getUserID()))
                .thenReturn(List.of(report));

        assertEquals(student, report.getReportedBy());
        assertEquals(room, report.getRoom());
        assertEquals(FaultReportStatus.OPEN, report.getStatus());
        assertEquals(List.of(report), faultReportService.getMyReports(student));
    }

    @Test
    void instructorsCanReportEquipmentFaults() {
        Instructor instructor = new Instructor(
                "Sample", null, "Instructor", LocalDate.of(1980, 1, 1),
                "instructor@example.edu", "INS-FAULT-1");
        Equipment equipment = new Equipment("Workstation", "Model X", "COMPUTER",
                true, LocalDate.of(2025, 1, 1));
        when(personRepository.findById(instructor.getUserID())).thenReturn(Optional.of(instructor));
        when(equipmentRepository.findById(13L)).thenReturn(Optional.of(equipment));

        FaultReport report = faultReportService.reportEquipmentFault(
                instructor, 13L, "Workstation fails to start");

        assertEquals(instructor, report.getReportedBy());
        assertEquals(equipment, report.getEquipment());
    }

    @Test
    void reportSummariesContainResourceDetailsForTheDashboard() {
        Student student = student("STU-FAULT-SUMMARY");
        Laboratory room = new Laboratory("Computing lab", "Block A");
        FaultReport report = new FaultReport(student, room, null, "Broken monitor cable");
        when(personRepository.findById(student.getUserID())).thenReturn(Optional.of(student));
        when(faultReportRepository.findAllByReporterIdOrderByReportedAtDesc(student.getUserID()))
                .thenReturn(List.of(report));

        List<FaultReportService.FaultReportSummary> summaries =
                faultReportService.getMyReportSummaries(student);

        assertEquals(1, summaries.size());
        assertEquals("Computing lab", summaries.get(0).resourceName());
        assertEquals("Block A", summaries.get(0).location());
        assertEquals("Broken monitor cable", summaries.get(0).details());
        assertEquals(FaultReportStatus.OPEN, summaries.get(0).status());
    }

    @Test
    void studentsCannotReadAllReportsOrManageReportStatus() {
        Student student = student("STU-FAULT-2");
        when(personRepository.findById(student.getUserID())).thenReturn(Optional.of(student));

        assertThrows(SecurityException.class,
                () -> faultReportService.getReports(student, null));
        assertThrows(SecurityException.class,
                () -> faultReportService.startWork(student, 45L));
    }

    @Test
    void administratorsCanFilterAndTransitionReports() {
        Admin admin = new Admin("Sample", null, "Admin", LocalDate.of(1980, 1, 1),
                "admin@example.edu", "ADMIN-FAULT");
        Student reporter = student("STU-FAULT-3");
        Laboratory room = new Laboratory("Computing lab", "Block A");
        FaultReport report = new FaultReport(reporter, room, null, "Broken monitor cable");
        when(personRepository.findById(admin.getUserID())).thenReturn(Optional.of(admin));
        when(faultReportRepository.findByIdForUpdate(45L)).thenReturn(Optional.of(report));
        when(faultReportRepository.findAllByStatusOrderByReportedAtDesc(FaultReportStatus.OPEN))
                .thenReturn(List.of(report));

        assertEquals(List.of(report), faultReportService.getReports(admin, FaultReportStatus.OPEN));
        assertEquals(FaultReportStatus.IN_PROGRESS,
                faultReportService.startWork(admin, 45L).getStatus());
        assertEquals(FaultReportStatus.RESOLVED,
                faultReportService.resolve(admin, 45L).getStatus());
    }

    @Test
    void authorizationUsesThePersistedRole() {
        String userId = "STU-FAKE-ADMIN";
        Admin forgedAdmin = new Admin("Sample", null, "Admin", LocalDate.of(1980, 1, 1),
                "student@example.edu", userId);
        when(personRepository.findById(userId)).thenReturn(Optional.of(student(userId)));

        assertThrows(SecurityException.class,
                () -> faultReportService.getReports(forgedAdmin, null));
    }

    private Student student(String userId) {
        return new Student("Sample", null, "Student", LocalDate.of(2000, 1, 1),
                userId.toLowerCase() + "@example.edu", userId, 2, "Computing");
    }
}
