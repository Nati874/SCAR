package com.scar.service;

import com.scar.model.Action;
import com.scar.model.Equipment;
import com.scar.model.FaultReport;
import com.scar.model.FaultReportStatus;
import com.scar.model.Person;
import com.scar.model.Room;
import com.scar.repository.EquipmentRepository;
import com.scar.repository.FaultReportRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FaultReportService {
    private final FaultReportRepository faultReportRepository;
    private final RoomRepository roomRepository;
    private final EquipmentRepository equipmentRepository;
    private final PersonRepository personRepository;
    private final AuthService authService;

    public FaultReportService(FaultReportRepository faultReportRepository,
                              RoomRepository roomRepository,
                              EquipmentRepository equipmentRepository,
                              PersonRepository personRepository,
                              AuthService authService) {
        this.faultReportRepository = faultReportRepository;
        this.roomRepository = roomRepository;
        this.equipmentRepository = equipmentRepository;
        this.personRepository = personRepository;
        this.authService = authService;
    }

    @Transactional
    public FaultReport reportRoomFault(Person actor, long roomId, String details) {
        Person reporter = requireActor(actor, Action.SUBMIT_FAULT_REPORT);
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Room does not exist"));
        return faultReportRepository.saveAndFlush(new FaultReport(reporter, room, null, details));
    }

    @Transactional
    public FaultReport reportEquipmentFault(Person actor, long equipmentId, String details) {
        Person reporter = requireActor(actor, Action.SUBMIT_FAULT_REPORT);
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist"));
        return faultReportRepository.saveAndFlush(
                new FaultReport(reporter, null, equipment, details));
    }

    @Transactional(readOnly = true)
    public List<FaultReport> getMyReports(Person actor) {
        Person reporter = requireActor(actor, Action.VIEW_OWN_FAULT_REPORTS);
        return faultReportRepository.findAllByReporterIdOrderByReportedAtDesc(reporter.getUserID());
    }

    @Transactional(readOnly = true)
    public List<FaultReportSummary> getMyReportSummaries(Person actor) {
        Person reporter = requireActor(actor, Action.VIEW_OWN_FAULT_REPORTS);
        return faultReportRepository.findAllByReporterIdOrderByReportedAtDesc(reporter.getUserID())
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FaultReport> getReports(Person actor, FaultReportStatus status) {
        requireActor(actor, Action.VIEW_FAULT_REPORTS);
        return status == null
                ? faultReportRepository.findAllByOrderByReportedAtDesc()
                : faultReportRepository.findAllByStatusOrderByReportedAtDesc(status);
    }

    @Transactional(readOnly = true)
    public List<AdminReport> getAdminReports(Person actor) {
        return getReports(actor, null).stream().map(report -> {
            Person reporter = report.getReportedBy();
            Equipment equipment = report.getEquipment();
            Room room = equipment == null ? report.getRoom() : equipment.getRoom();
            String location = room == null ? "No room assigned" : room.getName() + " / " + room.getBlock();
            return new AdminReport(toSummary(report), location,
                    reporter.getFirstName() + " " + reporter.getLastName() + " (" + reporter.getUserID() + ")",
                    report.getResolvedAt());
        }).toList();
    }

    public record AdminReport(FaultReportSummary summary, String location, String reporter,
                              java.time.LocalDateTime resolvedAt) {}

    @Transactional
    public FaultReport startWork(Person actor, long reportId) {
        requireActor(actor, Action.MANAGE_FAULT_REPORTS);
        FaultReport report = findReportForUpdate(reportId);
        report.startWork();
        return faultReportRepository.saveAndFlush(report);
    }

    @Transactional
    public FaultReport resolve(Person actor, long reportId) {
        requireActor(actor, Action.MANAGE_FAULT_REPORTS);
        FaultReport report = findReportForUpdate(reportId);
        report.resolve();
        return faultReportRepository.saveAndFlush(report);
    }

    private FaultReport findReportForUpdate(long reportId) {
        return faultReportRepository.findByIdForUpdate(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Fault report does not exist"));
    }

    private Person requireActor(Person actor, Action action) {
        if (actor == null) {
            throw new SecurityException("A signed-in account is required");
        }
        Person persistedActor = personRepository.findById(actor.getUserID())
                .orElseThrow(() -> new SecurityException("The signed-in account no longer exists"));
        if (!authService.hasPermission(persistedActor, action)) {
            throw new SecurityException("You do not have permission to " + action.name().toLowerCase());
        }
        return persistedActor;
    }

    private FaultReportSummary toSummary(FaultReport report) {
        if (report.getRoom() != null) {
            Room room = report.getRoom();
            return new FaultReportSummary(
                    report.getReportId(),
                    room.getName(),
                    room.getBlock(),
                    report.getDetails(),
                    report.getReportedAt(),
                    report.getStatus()
            );
        }

        Equipment equipment = report.getEquipment();
        String location = equipment.getRoom() == null
                ? "Equipment"
                : equipment.getRoom().getBlock();
        return new FaultReportSummary(
                report.getReportId(),
                equipment.getName(),
                location,
                report.getDetails(),
                report.getReportedAt(),
                report.getStatus()
        );
    }

    public record FaultReportSummary(
            Long reportId,
            String resourceName,
            String location,
            String details,
            java.time.LocalDateTime reportedAt,
            FaultReportStatus status) {
    }
}
