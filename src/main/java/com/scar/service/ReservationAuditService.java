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
