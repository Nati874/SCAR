package com.scar.repository;

import com.scar.model.ReservationEvent;
import com.scar.model.ReservationEventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ReservationEventRepository extends JpaRepository<ReservationEvent, Long> {
    @Query("""
            SELECT event
            FROM ReservationEvent event
            WHERE (:fromTime IS NULL OR event.occurredAt >= :fromTime)
              AND (:untilTime IS NULL OR event.occurredAt < :untilTime)
              AND (:actorId IS NULL OR event.actor.userID = :actorId)
              AND (:reservationId IS NULL OR event.reservation.reservationId = :reservationId)
              AND (:eventType IS NULL OR event.eventType = :eventType)
            """)
    Page<ReservationEvent> searchHistory(
            @Param("fromTime") LocalDateTime fromTime,
            @Param("untilTime") LocalDateTime untilTime,
            @Param("actorId") String actorId,
            @Param("reservationId") Long reservationId,
            @Param("eventType") ReservationEventType eventType,
            Pageable pageable);
}
