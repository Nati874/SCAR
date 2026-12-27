package com.scar.service;

import com.scar.model.Admin;
import com.scar.model.Instructor;
import com.scar.model.Person;
import com.scar.model.Student;
import com.scar.repository.PersonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Run separately from SampleCampusIT to verify campus data through real Spring services.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:file:./data/scar-sample-stage;IFEXISTS=TRUE")
@ActiveProfiles("test")
@EnabledIfSystemProperty(named = "scar.verifyCampus", matches = "true")
class SampleCampusVerifyIT {
    @Autowired PersonRepository people;
    @Autowired FacilityService facilities;
    @Autowired AdminCatalog adminCatalog;
    @Autowired InstructorCatalog instructorCatalog;
    @Autowired ReservationService reservations;
    @Autowired ReservationAuditService audit;
    @Autowired FaultReportService faults;

    @Test
    void verifyCampusRecordsAcrossAdminInstructorAndStudentServices() {
        List<Person> all = people.findAll();
        Admin admin = all.stream().filter(Admin.class::isInstance).map(Admin.class::cast)
                .min(Comparator.comparing(Person::getUserID)).orElseThrow();
        List<Instructor> instructors = all.stream().filter(Instructor.class::isInstance).map(Instructor.class::cast)
                .sorted(Comparator.comparing(Person::getUserID)).toList();
        List<Student> students = all.stream().filter(Student.class::isInstance).map(Student.class::cast)
                .sorted(Comparator.comparing(Person::getUserID)).toList();

        var rooms = facilities.getRooms(admin);
        assertEquals(64, rooms.size());
        assertEquals(24, rooms.stream().filter(r -> "Lecture Hall Building".equals(r.getBlock())).count());
        assertEquals(40, rooms.stream().filter(r -> r.getBlock().startsWith("Lab Building ")).count());
        assertEquals(5, rooms.stream().map(r -> r.getBlock()).filter(b -> b.startsWith("Lab Building ")).distinct().count());

        var assignments = facilities.assignments(admin);
        assertEquals(40, assignments.labs().size());
        assertEquals(16, assignments.labs().stream().filter(l -> l.teacher() != null).count());
        assertEquals(4, assignments.available().size());

        var inventory = adminCatalog.inventory(admin);
        assertEquals(40, inventory.labs().size());
        assertTrue(inventory.devices().size() >= 200);

        LocalDate today = LocalDate.now();
        var overview = adminCatalog.overview(admin, today.minusDays(22), today.plusDays(15));
        assertEquals(64, overview.rooms());
        assertTrue(overview.equipment() >= 200);
        assertEquals(110, overview.bookings().totalBookings());

        var adminReports = faults.getAdminReports(admin);
        assertEquals(32, adminReports.size());

        var auditPage = audit.entries(admin,
                new ReservationAuditService.Filter(null, null, null, null, null), 0);
        assertTrue(auditPage.getTotalElements() >= 180);

        // Verify the two featured instructors and two featured students have rich records
        for (int i = 0; i < 2; i++) {
            Instructor inst = instructors.get(i);
            var catalog = instructorCatalog.load(inst);
            assertEquals(1, catalog.stream().filter(item -> item.room() && item.assigned()).count());
            assertFalse(reservations.getMyReservationSummaries(inst).isEmpty());
            assertFalse(faults.getMyReportSummaries(inst).isEmpty());
        }
        for (int i = 0; i < 2; i++) {
            Student student = students.get(i);
            assertFalse(reservations.getMyReservationSummaries(student).isEmpty());
            assertFalse(faults.getMyReportSummaries(student).isEmpty());
        }

        System.out.printf(
                "Verified campus DB: rooms=%d labs=%d equipment=%d assigned=%d/%d reservations=%d events=%d faults=%d%n",
                overview.rooms(), assignments.labs().size(), overview.equipment(),
                16, assignments.labs().size(), overview.bookings().totalBookings(),
                auditPage.getTotalElements(), adminReports.size());
    }
}
