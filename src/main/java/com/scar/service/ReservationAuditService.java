package com.scar.service;

import com.scar.model.Action;
import com.scar.model.Person;
import com.scar.model.Reservation;
import com.scar.model.ReservationEvent;
import com.scar.model.ReservationEventType;
import com.scar.model.ReservationStatus;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class ReservationAuditService {
    private final ReservationEventRepository reservationEventRepository;
    private final PersonRepository personRepository;
    private final AuthService authService;

    public ReservationAuditService(ReservationEventRepository reservationEventRepository,
                                   PersonRepository personRepository,
                                   AuthService authService) {
        this.reservationEventRepository = reservationEventRepository;
        this.personRepository = personRepository;
        this.authService = authService;
    }

    @Transactional
    void record(Person actor, Reservation reservation, ReservationEventType eventType,
                LocalDateTime previousStartTime, LocalDateTime previousEndTime,
                ReservationStatus previousStatus) {
        reservationEventRepository.save(new ReservationEvent(
                reservation, actor, eventType, previousStartTime, previousEndTime, previousStatus));
    }

    @Transactional(readOnly = true)
    public Page<ReservationEvent> getHistory(Person actor, LocalDateTime fromTime,
                                             LocalDateTime untilTime, String actorId,
                                             Long reservationId, ReservationEventType eventType,
                                             Pageable pageable) {
        requireAdmin(actor);
        Objects.requireNonNull(pageable, "A page request is required");
        if (fromTime != null && untilTime != null && !fromTime.isBefore(untilTime)) {
            throw new IllegalArgumentException("The history end time must be after its start time");
        }
        return reservationEventRepository.searchHistory(
                fromTime, untilTime, actorId, reservationId, eventType, pageable);
    }

    public record Entry(long reservationId, String resource, String bookedBy, String actor,
                        ReservationEventType event, LocalDateTime occurredAt, LocalDateTime start,
                        LocalDateTime end, LocalDateTime previousStart, LocalDateTime previousEnd,
                        ReservationStatus status) {}

    public record Filter(LocalDateTime from, LocalDateTime until, String actorId,
                         Long reservationId, ReservationEventType type) {}

    @Transactional(readOnly = true)
    public Page<Entry> entries(Person admin, Filter filter, int page) {
        var order = Sort.by(Sort.Direction.DESC, "occurredAt", "eventId");
        return getHistory(admin, filter.from(), filter.until(), filter.actorId(), filter.reservationId(),
                filter.type(), PageRequest.of(page, 10, order)).map(event -> {
            var booking = event.getReservation();
            var resource = booking.getRoom() == null ? booking.getEquipment().getName()
                    : booking.getRoom().getName() + " / " + booking.getRoom().getBlock();
            return new Entry(booking.getReservationId(), resource, identity(booking.getBookedBy()),
                    identity(event.getActor()), event.getEventType(), event.getOccurredAt(),
                    event.getNewStartTime(), event.getNewEndTime(), event.getPreviousStartTime(),
                    event.getPreviousEndTime(), event.getNewStatus());
        });
    }

    private String identity(Person person) {
        return person.getFirstName() + " " + person.getLastName() + " (" + person.getUserID() + ")";
    }

    private void requireAdmin(Person actor) {
        if (actor == null) {
            throw new SecurityException("A signed-in account is required");
        }
        Person persistedActor = personRepository.findById(actor.getUserID())
                .orElseThrow(() -> new SecurityException("The signed-in account no longer exists"));
        if (!authService.hasPermission(persistedActor, Action.VIEW_RESERVATION_HISTORY)) {
            throw new SecurityException("Only administrators can view reservation history");
        }
    }
}
