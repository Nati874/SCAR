package com.scar.repository;

import com.scar.model.FaultReport;
import com.scar.model.FaultReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FaultReportRepository extends JpaRepository<FaultReport, Long> {
    List<FaultReport> findAllByStatusOrderByReportedAtAsc(FaultReportStatus status);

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
