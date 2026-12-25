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
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "reservation_events")
public class ReservationEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_id")
    private Long eventId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false)
    private Person actor;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 20)
    private ReservationEventType eventType;

    @Column(name = "previous_start_time")
    private LocalDateTime previousStartTime;

    @Column(name = "previous_end_time")
    private LocalDateTime previousEndTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20)
    private ReservationStatus previousStatus;

    @Column(name = "new_start_time", nullable = false)
    private LocalDateTime newStartTime;

    @Column(name = "new_end_time", nullable = false)
    private LocalDateTime newEndTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private ReservationStatus newStatus;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private LocalDateTime occurredAt;

    protected ReservationEvent() {
    }

    public ReservationEvent(Reservation reservation, Person actor, ReservationEventType eventType,
                            LocalDateTime previousStartTime, LocalDateTime previousEndTime,
                            ReservationStatus previousStatus) {
        this.reservation = Objects.requireNonNull(reservation, "A reservation is required");
        this.actor = Objects.requireNonNull(actor, "An event actor is required");
        this.eventType = Objects.requireNonNull(eventType, "An event type is required");
        this.previousStartTime = previousStartTime;
        this.previousEndTime = previousEndTime;
        this.previousStatus = previousStatus;
        this.newStartTime = reservation.getStartTime();
        this.newEndTime = reservation.getEndTime();
        this.newStatus = reservation.getStatus();
    }

    public Long getEventId() {
        return eventId;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public Person getActor() {
        return actor;
    }

    public ReservationEventType getEventType() {
        return eventType;
    }

    public LocalDateTime getPreviousStartTime() {
        return previousStartTime;
    }

    public LocalDateTime getPreviousEndTime() {
        return previousEndTime;
    }

    public ReservationStatus getPreviousStatus() {
        return previousStatus;
    }

    public LocalDateTime getNewStartTime() {
        return newStartTime;
    }

    public LocalDateTime getNewEndTime() {
        return newEndTime;
    }

    public ReservationStatus getNewStatus() {
        return newStatus;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    @PrePersist
    private void setOccurredAt() {
        if (occurredAt == null) {
            occurredAt = LocalDateTime.now();
        }
    }
}
