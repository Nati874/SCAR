package com.scar.service;

import com.scar.model.Admin;
import com.scar.model.FaultReportStatus;
import com.scar.model.Laboratory;
import com.scar.model.ResourceStatus;
import com.scar.repository.FaultReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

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
        // Analytics verifies the persisted admin role before reading campus totals.
        var bookings = analytics.getSummary(actor, today.minusDays(6).atStartOfDay(),
                today.plusDays(1).atStartOfDay());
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

    public record Overview(long rooms, long available, long equipment, long maintenance,
                           long labs, long assigned, long pending, long inProgress, long resolved,
                           ReservationAnalytics bookings) {}
}
