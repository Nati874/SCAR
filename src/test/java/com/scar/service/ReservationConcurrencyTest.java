package com.scar.service;

import com.scar.model.Equipment;
import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.Person;
import com.scar.model.Student;
import com.scar.model.TimeSlot;
import com.scar.repository.EquipmentRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationEventRepository;
import com.scar.repository.RoomRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:booking_race;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class ReservationConcurrencyTest {
    @Autowired ReservationService bookings;
    @Autowired PersonRepository people;
    @Autowired RoomRepository rooms;
    @Autowired EquipmentRepository equipment;
    @Autowired ReservationEventRepository events;
    @Autowired TransactionTemplate transactions;

    @ParameterizedTest
    @ValueSource(strings = {"room", "equipment"})
    void onlyOneAccountCanBookTheSameSlot(String type) throws Exception {
        var student = people.save(new Student("Test", null, "Student", null,
                "student-" + type + "@example.edu", "student-" + type, 2, "IT"));
        var instructor = people.save(new Instructor("Test", null, "Instructor", null,
                "teacher-" + type + "@example.edu", "teacher-" + type));
        var lab = rooms.save(new Laboratory("Lab " + type, "West"));
        var device = new Equipment("Workstation", "X", "Computer", true, null);
        device.setRoom(lab);
        long id = type.equals("room") ? lab.getRoomId() : equipment.save(device).getEquipmentId();
        var start = LocalDate.now().plusDays(2).atTime(10, 0);
        var slot = new TimeSlot(start, start.plusHours(1));
        long before = events.count();
        var gate = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> compete(student, type, id, slot, gate));
            var second = pool.submit(() -> compete(instructor, type, id, slot, gate));
            boolean studentWon = first.get(20, TimeUnit.SECONDS);
            assertNotEquals(studentWon, second.get(20, TimeUnit.SECONDS));
            Person winner = studentWon ? student : instructor;
            Person other = studentWon ? instructor : student;
            var saved = bookings.getMyReservationSummaries(winner);
            assertEquals(1, saved.size());
            assertEquals(type.equals("room") ? "LABORATORY" : "Computer", saved.get(0).resourceType());
            assertTrue(bookings.getMyReservations(other).isEmpty());
            assertEquals(before + 1, events.count());

            var adjacent = new TimeSlot(slot.end(), slot.end().plusHours(1));
            long next = book(other, type, id, adjacent);
            assertThrows(IllegalStateException.class, () -> bookings.reschedule(other, next, slot));
            assertEquals(adjacent.start(), bookings.getMyReservationSummaries(other).get(0).startTime());
            assertEquals(before + 2, events.count());
            bookings.cancel(winner, saved.get(0).reservationId());
            bookings.reschedule(other, next, slot);
            assertEquals(slot.start(), bookings.getMyReservationSummaries(other).get(0).startTime());
            assertEquals(before + 4, events.count());
        } finally {
            pool.shutdownNow();
        }
    }

    private boolean compete(Person actor, String type, long id, TimeSlot slot, CyclicBarrier gate) {
        try {
            transactions.executeWithoutResult(tx -> {
                try {
                    gate.await(10, TimeUnit.SECONDS);
                } catch (Exception failure) {
                    throw new AssertionError("Both transactions must be active before booking", failure);
                }
                book(actor, type, id, slot);
            });
            return true;
        } catch (IllegalStateException conflict) {
            assertEquals("The " + type + " is already reserved for that time", conflict.getMessage());
            return false;
        }
    }

    private long book(Person actor, String type, long id, TimeSlot slot) {
        return (type.equals("room") ? bookings.reserveRoom(actor, id, slot)
                : bookings.reserveEquipment(actor, id, slot)).getReservationId();
    }
}
