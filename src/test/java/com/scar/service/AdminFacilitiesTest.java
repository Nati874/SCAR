package com.scar.service;

import com.scar.model.Admin;
import com.scar.model.Computer;
import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.ReservationEventType;
import com.scar.model.TimeSlot;
import com.scar.repository.PersonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:admin_facilities;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class AdminFacilitiesTest {
    @Autowired PersonRepository people;
    @Autowired FacilityService facilities;
    @Autowired AdminCatalog catalog;
    @Autowired ReservationService bookings;
    @Autowired ReservationAuditService audit;

    @Test
    void protectHistoryAndFilterReservationEventsAcrossPages() {
        var admin = people.save(new Admin("Test", null, "Owner", null, "admin@example.test", "A"));
        var teacher = people.save(new Instructor("Test", null, "Tutor", null, "tutor@example.test", "T"));
        var lab = facilities.addRoom(admin, new Laboratory("Science", "West"));
        var item = facilities.addComputer(admin, lab.getRoomId(), new Computer("Desktop", "One", true, null));
        var unused = facilities.addComputer(admin, lab.getRoomId(), new Computer("Spare", "Two", true, null));
        facilities.editEquipment(admin, item.getEquipmentId(), "Lab workstation", "New model");
        assertThrows(SecurityException.class, () -> facilities.removeEquipment(teacher, unused.getEquipmentId()));
        facilities.removeEquipment(admin, unused.getEquipmentId());
        assertEquals(1, facilities.getEquipment(admin).size());
        var date = LocalDate.now().plusDays(1);
        for (int i = 0; i < 11; i++) {
            var time = date.atTime(8 + i, 0);
            bookings.reserveEquipment(teacher, item.getEquipmentId(), new TimeSlot(time, time.plusHours(1)));
        }
        assertThrows(IllegalArgumentException.class, () -> facilities.removeEquipment(admin, item.getEquipmentId()));
        var created = new ReservationAuditService.Filter(null, null, "T", null, ReservationEventType.CREATED);
        assertThrows(SecurityException.class, () -> audit.entries(teacher, created, 0));
        var page = audit.entries(admin, created, 0);
        assertEquals(11, page.getTotalElements());
        assertEquals(10, page.getNumberOfElements());
        assertEquals(1, audit.entries(admin, created, 1).getNumberOfElements());
        assertEquals("Lab workstation", page.getContent().get(0).resource());
        assertEquals(11, catalog.overview(admin, date, date).bookings().totalBookings());
        assertEquals(0, catalog.overview(admin, date.minusDays(1), date.minusDays(1)).bookings().totalBookings());
    }
}
