package com.scar.ui;

import com.scar.model.Admin;
import com.scar.model.Computer;
import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.LectureRoom;
import com.scar.model.ResourceStatus;
import com.scar.model.TimeSlot;
import com.scar.repository.PersonRepository;
import com.scar.service.AdminAccounts;
import com.scar.service.FacilityService;
import com.scar.service.FaultReportService;
import com.scar.service.ReservationService;
import org.springframework.context.ApplicationContext;

import java.time.LocalDate;

// Called only by the standalone launcher, never by Spring on normal application startup.
final class AdminPreviewData {
    private AdminPreviewData() {}

    static Admin populate(ApplicationContext context, String name) {
        var people = context.getBean(PersonRepository.class);
        var facilities = context.getBean(FacilityService.class);
        var faults = context.getBean(FaultReportService.class);
        var bookings = context.getBean(ReservationService.class);

        String[] parts = name.strip().split(" +", 2);
        var admin = people.save(new Admin(parts[0], null, parts.length == 2 ? parts[1] : "Admin",
                null, "admin@example.test", "ADMIN-1"));
        var teacher = people.save(new Instructor("Hana", null, "Tesfaye", null,
                "hana@example.test", "INS-1"));
        var colleague = people.save(new Instructor("Dawit", null, "Bekele", null,
                "dawit@example.test", "INS-2"));
        people.save(new Instructor("Sara", null, "Ali", null, "sara@example.test", "INS-3"));

        context.getBean(AdminAccounts.class).create(admin, "Student", "STU-1", "Eden", "Kebede",
                "eden@example.test", "2", "Computer Science", java.util.UUID.randomUUID().toString());

        var networks = facilities.addRoom(admin, new Laboratory("Networks lab", "Block A"));
        var systems = facilities.addRoom(admin, new Laboratory("Systems lab", "Block B"));
        var lecture = facilities.addRoom(admin, new LectureRoom("Lecture hall 101", "Block A"));
        facilities.addRoom(admin, new LectureRoom("Seminar room 204", "Block C"));
        facilities.assignInstructorToLab(admin, networks.getRoomId(), teacher.getUserID());
        var desktop = facilities.addComputer(admin, networks.getRoomId(),
                new Computer("Workstation 01", "OptiPlex", true, null));
        var broken = facilities.addComputer(admin, systems.getRoomId(),
                new Computer("Workstation 02", "ThinkCentre", false, null));
        facilities.addComputer(admin, systems.getRoomId(),
                new Computer("Workstation 03", "ThinkCentre", true, null));

        var fixed = faults.reportRoomFault(teacher, lecture.getRoomId(), "The projector cable is loose.");
        faults.resolve(admin, fixed.getReportId());
        var repair = faults.reportEquipmentFault(colleague, broken.getEquipmentId(), "The power supply failed.");
        faults.startWork(admin, repair.getReportId());
        faults.reportRoomFault(teacher, networks.getRoomId(), "Two network sockets need repair.");

        var now = java.time.LocalDateTime.now().withNano(0);
        for (int days = 1; days <= 3; days++) {
            var start = LocalDate.now().minusDays(days).atTime(10, 0);
            var past = bookings.reserveRoom(teacher, lecture.getRoomId(), new TimeSlot(start, start.plusHours(1)));
            bookings.checkIn(teacher, past.getReservationId());
            bookings.checkOut(teacher, past.getReservationId());
        }
        var slot = new TimeSlot(now, now.plusHours(1));
        var cancelled = bookings.reserveRoom(colleague, systems.getRoomId(), slot);
        bookings.cancel(colleague, cancelled.getReservationId());
        bookings.reserveRoom(colleague, lecture.getRoomId(), slot);
        var active = bookings.reserveEquipment(teacher, desktop.getEquipmentId(), slot);
        bookings.checkIn(teacher, active.getReservationId());
        facilities.updateEquipmentStatus(admin, desktop.getEquipmentId(), ResourceStatus.OCCUPIED);
        return admin;
    }
}
