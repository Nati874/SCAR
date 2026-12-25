package com.scar.service;

import com.scar.model.Action;
import com.scar.model.Person;
import com.scar.model.ReservationStatus;
import com.scar.model.TimeSlot;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReservationAnalyticsService {
    private final ReservationRepository reservationRepository;
    private final PersonRepository personRepository;
    private final AuthService authService;

    public ReservationAnalyticsService(ReservationRepository reservationRepository,
                                       PersonRepository personRepository,
                                       AuthService authService) {
        this.reservationRepository = reservationRepository;
        this.personRepository = personRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public ReservationAnalytics getSummary(Person actor, LocalDateTime fromTime,
                                           LocalDateTime untilTime) {
        requireAdmin(actor);
        new TimeSlot(fromTime, untilTime);
        return new ReservationAnalytics(
                reservationRepository.countByStartTimeGreaterThanEqualAndStartTimeLessThan(
                        fromTime, untilTime),
                countByStatus(ReservationStatus.RESERVED, fromTime, untilTime),
                countByStatus(ReservationStatus.CHECKED_IN, fromTime, untilTime),
                countByStatus(ReservationStatus.CHECKED_OUT, fromTime, untilTime),
                countByStatus(ReservationStatus.CANCELLED, fromTime, untilTime),
                reservationRepository.countByRoomIsNotNullAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                        fromTime, untilTime),
                reservationRepository.countByEquipmentIsNotNullAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                        fromTime, untilTime));
    }

    private long countByStatus(ReservationStatus status, LocalDateTime fromTime,
                               LocalDateTime untilTime) {
        return reservationRepository.countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                status, fromTime, untilTime);
    }

    private void requireAdmin(Person actor) {
        if (actor == null) {
            throw new SecurityException("A signed-in account is required");
        }
        Person persistedActor = personRepository.findById(actor.getUserID())
                .orElseThrow(() -> new SecurityException("The signed-in account no longer exists"));
        if (!authService.hasPermission(persistedActor, Action.VIEW_RESERVATION_HISTORY)) {
            throw new SecurityException("Only administrators can view reservation analytics");
        }
    }
}
