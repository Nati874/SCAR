package com.scar.repository;

import com.scar.model.Equipment;
import com.scar.model.FaultReport;
import com.scar.model.FaultReportStatus;
import com.scar.model.Laboratory;
import com.scar.model.Student;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:scar_fault_report_repository",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.sql.init.mode=never"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class FaultReportRepositoryTest {
    @Autowired
    private FaultReportRepository faultReportRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void persistsRoomReportAndFindsItByReporterStatusAndRoom() {
        Student reporter = persistReporter();
        Laboratory room = persistRoom();
        FaultReport report = faultReportRepository.saveAndFlush(
                new FaultReport(reporter, room, null, "  Projector power cable is damaged.  "));

        assertTrue(report.getReportId() > 0);
        assertEquals("Projector power cable is damaged.", report.getDetails());
        assertEquals(FaultReportStatus.OPEN, report.getStatus());
        assertEquals(reporter.getUserID(), report.getReportedBy().getUserID());
        assertEquals(room.getRoomId(), report.getRoom().getRoomId());
        assertNotNull(report.getReportedAt());
        assertNotNull(report.getUpdatedAt());
        assertEquals(FaultReportStatus.OPEN,
                faultReportRepository.findAllByStatusOrderByReportedAtAsc(FaultReportStatus.OPEN)
                        .get(0).getStatus());
        assertEquals(1, faultReportRepository
                .findAllByReporterIdOrderByReportedAtDesc(reporter.getUserID()).size());
        assertEquals(report.getReportId(), faultReportRepository
                .findAllByRoomIdOrderByReportedAtDesc(room.getRoomId()).get(0).getReportId());
        assertEquals(report.getReportId(),
                faultReportRepository.findByIdForUpdate(report.getReportId()).orElseThrow().getReportId());
    }

    @Test
    void persistsEquipmentReportAndLifecycleTimestamps() {
        Student reporter = persistReporter();
        Equipment equipment = new Equipment(
                "Workstation", "Model X", "COMPUTER", true, LocalDate.of(2025, 1, 1));
        entityManager.persist(equipment);
        FaultReport report = faultReportRepository.saveAndFlush(
                new FaultReport(reporter, null, equipment, "Monitor does not power on"));
        var reportedAt = report.getReportedAt();

        report.startWork();
        faultReportRepository.saveAndFlush(report);
        assertEquals(FaultReportStatus.IN_PROGRESS, report.getStatus());
        assertFalse(report.getUpdatedAt().isBefore(reportedAt));

        report.resolve();
        faultReportRepository.saveAndFlush(report);
        assertEquals(FaultReportStatus.RESOLVED, report.getStatus());
        assertNotNull(report.getResolvedAt());
        assertEquals(1, faultReportRepository
                .findAllByEquipmentIdOrderByReportedAtDesc(equipment.getEquipmentId()).size());
    }

    private Student persistReporter() {
        Student student = new Student(
                "Test", null, "Reporter", LocalDate.of(2000, 1, 1),
                "fault-reporter@example.edu", "STU-FAULT-REPORTER", 2, "Computing");
        entityManager.persist(student);
        return student;
    }

    private Laboratory persistRoom() {
        Laboratory room = new Laboratory("Fault test laboratory", "Block A");
        entityManager.persist(room);
        return room;
    }
}
