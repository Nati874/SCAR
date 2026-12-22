package com.scar.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "fault_reports")
public class FaultReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "report_id")
    private Long reportId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reported_by", nullable = false)
    private Person reportedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;

    @Column(name = "details", nullable = false, length = 2000)
    private String details;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private FaultReportStatus status = FaultReportStatus.OPEN;

    @Column(name = "reported_at", nullable = false, updatable = false)
    private LocalDateTime reportedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    protected FaultReport() {
    }

    public FaultReport(Person reportedBy, Room room, Equipment equipment, String details) {
        this.reportedBy = Objects.requireNonNull(reportedBy, "A reporting person is required");
        if ((room == null) == (equipment == null)) {
            throw new IllegalArgumentException("A fault report must target exactly one room or equipment item");
        }
        String normalizedDetails = Objects.requireNonNull(details, "Fault details are required").trim();
        if (normalizedDetails.isEmpty()) {
            throw new IllegalArgumentException("Fault details must not be blank");
        }
        this.room = room;
        this.equipment = equipment;
        this.details = normalizedDetails;
    }

    public Long getReportId() {
        return reportId;
    }

    public Person getReportedBy() {
        return reportedBy;
    }

    public Room getRoom() {
        return room;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public String getDetails() {
        return details;
    }

    public FaultReportStatus getStatus() {
        return status;
    }

    public LocalDateTime getReportedAt() {
        return reportedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void startWork() {
        requireStatus(FaultReportStatus.OPEN);
        status = FaultReportStatus.IN_PROGRESS;
    }

    public void resolve() {
        if (status != FaultReportStatus.OPEN && status != FaultReportStatus.IN_PROGRESS) {
            throw new IllegalStateException("Only open or in-progress reports can be resolved");
        }
        status = FaultReportStatus.RESOLVED;
        resolvedAt = LocalDateTime.now();
    }

    @PrePersist
    private void initializeTimestamps() {
        if (reportedAt == null) {
            reportedAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = reportedAt;
        }
    }

    @PreUpdate
    private void updateTimestamp() {
        updatedAt = LocalDateTime.now();
    }

    private void requireStatus(FaultReportStatus expected) {
        if (status != expected) {
            throw new IllegalStateException(
                    "Cannot change a " + status + " fault report; expected " + expected);
        }
    }
}
