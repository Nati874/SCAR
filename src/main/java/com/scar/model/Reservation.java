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
@Table(name = "reservations")
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_id")
    private Long reservationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private Person bookedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReservationStatus status = ReservationStatus.RESERVED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Reservation() {
    }

    public Reservation(Person bookedBy, Room room, Equipment equipment, TimeSlot timeSlot) {
        this.bookedBy = Objects.requireNonNull(bookedBy, "A reserving person is required");
        if ((room == null) == (equipment == null)) {
            throw new IllegalArgumentException("A reservation must target exactly one room or equipment item");
        }
        this.room = room;
        this.equipment = equipment;
        applyTimeSlot(timeSlot);
    }

    public Long getReservationId() {
        return reservationId;
    }

    public Person getBookedBy() {
        return bookedBy;
    }

    public Room getRoom() {
        return room;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void reschedule(TimeSlot timeSlot) {
        requireStatus(ReservationStatus.RESERVED);
        applyTimeSlot(timeSlot);
    }

    public void checkIn() {
        transition(ReservationStatus.RESERVED, ReservationStatus.CHECKED_IN);
    }

    public void checkOut() {
        transition(ReservationStatus.CHECKED_IN, ReservationStatus.CHECKED_OUT);
    }

    public void cancel() {
        transition(ReservationStatus.RESERVED, ReservationStatus.CANCELLED);
    }

    @PrePersist
    private void setCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    private void applyTimeSlot(TimeSlot timeSlot) {
        TimeSlot validTimeSlot = Objects.requireNonNull(timeSlot, "A reservation time slot is required");
        startTime = validTimeSlot.start();
        endTime = validTimeSlot.end();
    }

    private void transition(ReservationStatus expected, ReservationStatus next) {
        requireStatus(expected);
        status = next;
    }

    private void requireStatus(ReservationStatus expected) {
        if (status != expected) {
            throw new IllegalStateException(
                    "Cannot change a " + status + " reservation; expected " + expected);
        }
    }
}
