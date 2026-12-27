package com.scar.repository;

import com.scar.model.FaultReport;
import com.scar.model.FaultReportStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FaultReportRepository extends JpaRepository<FaultReport, Long> {
    long countByStatus(FaultReportStatus status);

    List<FaultReport> findAllByStatusOrderByReportedAtAsc(FaultReportStatus status);
    List<FaultReport> findAllByStatusOrderByReportedAtDesc(FaultReportStatus status);
    List<FaultReport> findAllByOrderByReportedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT report FROM FaultReport report WHERE report.reportId = :reportId")
    Optional<FaultReport> findByIdForUpdate(@Param("reportId") long reportId);

    @Query("""
            SELECT report
            FROM FaultReport report
            WHERE report.reportedBy.userID = :reporterId
            ORDER BY report.reportedAt DESC
            """)
    List<FaultReport> findAllByReporterIdOrderByReportedAtDesc(
            @Param("reporterId") String reporterId);

    @Query("""
            SELECT report
            FROM FaultReport report
            WHERE report.room.roomId = :roomId
            ORDER BY report.reportedAt DESC
            """)
    List<FaultReport> findAllByRoomIdOrderByReportedAtDesc(@Param("roomId") Long roomId);

    @Query("""
            SELECT report
            FROM FaultReport report
            WHERE report.equipment.equipmentId = :equipmentId
            ORDER BY report.reportedAt DESC
            """)
    List<FaultReport> findAllByEquipmentIdOrderByReportedAtDesc(
            @Param("equipmentId") Long equipmentId);
}
