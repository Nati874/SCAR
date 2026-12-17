package com.scar.repository;

import com.scar.model.Reservation;
import com.scar.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    @Query("""
            SELECT CASE WHEN COUNT(reservation) > 0 THEN TRUE ELSE FALSE END
            FROM Reservation reservation
            WHERE reservation.room.roomId = :roomId
              AND reservation.status IN :blockingStatuses
              AND reservation.startTime < :requestedEnd
              AND reservation.endTime > :requestedStart
            """)
    boolean existsRoomOverlap(
            @Param("roomId") Long roomId,
            @Param("blockingStatuses") Collection<ReservationStatus> blockingStatuses,
            @Param("requestedStart") LocalDateTime requestedStart,
            @Param("requestedEnd") LocalDateTime requestedEnd);

    @Query("""
            SELECT CASE WHEN COUNT(reservation) > 0 THEN TRUE ELSE FALSE END
            FROM Reservation reservation
            WHERE reservation.equipment.equipmentId = :equipmentId
              AND reservation.status IN :blockingStatuses
              AND reservation.startTime < :requestedEnd
              AND reservation.endTime > :requestedStart
            """)
    boolean existsEquipmentOverlap(
            @Param("equipmentId") Long equipmentId,
            @Param("blockingStatuses") Collection<ReservationStatus> blockingStatuses,
            @Param("requestedStart") LocalDateTime requestedStart,
            @Param("requestedEnd") LocalDateTime requestedEnd);
}
