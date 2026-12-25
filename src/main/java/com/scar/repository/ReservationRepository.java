package com.scar.repository;

import com.scar.model.Reservation;
import com.scar.model.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    long countByStartTimeGreaterThanEqualAndStartTimeLessThan(
            LocalDateTime fromTime, LocalDateTime untilTime);

    long countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            ReservationStatus status, LocalDateTime fromTime, LocalDateTime untilTime);

    long countByRoomIsNotNullAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            LocalDateTime fromTime, LocalDateTime untilTime);

    long countByEquipmentIsNotNullAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            LocalDateTime fromTime, LocalDateTime untilTime);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT reservation FROM Reservation reservation "
            + "WHERE reservation.reservationId = :reservationId")
    Optional<Reservation> findByIdForUpdate(@Param("reservationId") long reservationId);

    @Query("""
            SELECT reservation
            FROM Reservation reservation
            WHERE reservation.bookedBy.userID = :userId
            ORDER BY reservation.startTime DESC
            """)
    List<Reservation> findAllByUserIdOrderByStartTimeDesc(@Param("userId") String userId);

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
            WHERE reservation.room.roomId = :roomId
              AND reservation.reservationId <> :excludedReservationId
              AND reservation.status IN :blockingStatuses
              AND reservation.startTime < :requestedEnd
              AND reservation.endTime > :requestedStart
            """)
    boolean existsRoomOverlapExcluding(
            @Param("roomId") Long roomId,
            @Param("excludedReservationId") Long excludedReservationId,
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

    @Query("""
            SELECT CASE WHEN COUNT(reservation) > 0 THEN TRUE ELSE FALSE END
            FROM Reservation reservation
            WHERE reservation.equipment.equipmentId = :equipmentId
              AND reservation.reservationId <> :excludedReservationId
              AND reservation.status IN :blockingStatuses
              AND reservation.startTime < :requestedEnd
              AND reservation.endTime > :requestedStart
            """)
    boolean existsEquipmentOverlapExcluding(
            @Param("equipmentId") Long equipmentId,
            @Param("excludedReservationId") Long excludedReservationId,
            @Param("blockingStatuses") Collection<ReservationStatus> blockingStatuses,
            @Param("requestedStart") LocalDateTime requestedStart,
            @Param("requestedEnd") LocalDateTime requestedEnd);
}
