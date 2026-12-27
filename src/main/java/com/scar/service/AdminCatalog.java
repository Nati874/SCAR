package com.scar.service;

import com.scar.model.Admin;
import com.scar.model.FaultReportStatus;
import com.scar.model.Laboratory;
import com.scar.model.ResourceStatus;
import com.scar.repository.FaultReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AdminCatalog {
    private final FacilityService facilities;
    private final ReservationAnalyticsService analytics;
    private final FaultReportRepository reports;

    public AdminCatalog(FacilityService facilities, ReservationAnalyticsService analytics,
                        FaultReportRepository reports) {
        this.facilities = facilities;
        this.analytics = analytics;
        this.reports = reports;
    }

    @Transactional(readOnly = true)
    public Overview overview(Admin actor, LocalDate today) {
        return overview(actor, today.minusDays(6), today);
    }

    @Transactional(readOnly = true)
    public Overview overview(Admin actor, LocalDate from, LocalDate through) {
        if (from == null || through == null || through.isBefore(from)) {
            throw new IllegalArgumentException("Select a valid reservation date range.");
        }
        // Analytics verifies the persisted admin role before reading campus totals.
        var bookings = analytics.getSummary(actor, from.atStartOfDay(),
                through.plusDays(1).atStartOfDay());
        var rooms = facilities.getRooms(actor);
        var equipment = facilities.getEquipment(actor);
        long labs = rooms.stream().filter(Laboratory.class::isInstance).count();
        long assigned = rooms.stream().filter(r -> r instanceof Laboratory lab
                && lab.getAssignedInstructor() != null).count();
        return new Overview(rooms.size(),
                rooms.stream().filter(r -> r.getStatus() == ResourceStatus.AVAILABLE).count(),
                equipment.size(),
                equipment.stream().filter(e -> e.getStatus() == ResourceStatus.UNDER_MAINTENANCE).count(),
                labs, assigned, reports.countByStatus(FaultReportStatus.OPEN),
                reports.countByStatus(FaultReportStatus.IN_PROGRESS),
                reports.countByStatus(FaultReportStatus.RESOLVED), bookings);
    }

    @Transactional(readOnly = true)
    public Inventory inventory(Admin actor) {
        var labs = facilities.getRooms(actor).stream().filter(Laboratory.class::isInstance)
                .map(room -> new Location(room.getRoomId(), room.getName(), room.getBlock())).toList();
        var devices = facilities.getEquipment(actor).stream().map(e -> {
            var room = e.getRoom();
            return new Device(e.getEquipmentId(), e.getName(), e.getType(), e.getModel(),
                    room == null ? "Unassigned" : room.getName() + " / " + room.getBlock(), e.getStatus());
        }).toList();
        return new Inventory(labs, devices);
    }

    public record Inventory(List<Location> labs, List<Device> devices) {}
    public record Location(long id, String name, String block) {
        @Override public String toString() { return name + " / " + block + " (#" + id + ")"; }
    }
    public record Device(long id, String name, String type, String model, String location, ResourceStatus status) {}

    public record Overview(long rooms, long available, long equipment, long maintenance,
                           long labs, long assigned, long pending, long inProgress, long resolved,
                           ReservationAnalytics bookings) {}
}
