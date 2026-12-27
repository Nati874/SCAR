package com.scar.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scar.model.Admin;
import com.scar.model.Computer;
import com.scar.model.Equipment;
import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.LectureRoom;
import com.scar.model.Person;
import com.scar.model.ResourceStatus;
import com.scar.model.Room;
import com.scar.model.Student;
import com.scar.repository.EquipmentRepository;
import com.scar.repository.FaultReportRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.ReservationEventRepository;
import com.scar.repository.ReservationRepository;
import com.scar.repository.RoomRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Opt-in fixture builder. Writes only to a closed staging copy containing the 106 sample accounts.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:file:./data/scar-sample-stage;IFEXISTS=TRUE")
@ActiveProfiles("test")
@EnabledIfSystemProperty(named = "scar.buildCampus", matches = "true")
class SampleCampusIT {
    @Autowired PersonRepository people;
    @Autowired RoomRepository rooms;
    @Autowired EquipmentRepository equipment;
    @Autowired ReservationRepository reservations;
    @Autowired ReservationEventRepository events;
    @Autowired FaultReportRepository faults;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;
    @Autowired DataSource source;

    @Test
    void populateCampusDataOnStagingCopy() throws Exception {
        try (var connection = source.getConnection()) {
            assertEquals("jdbc:h2:file:./data/scar-sample-stage", connection.getMetaData().getURL());
        }

        JsonNode root = new ObjectMapper().readTree(Files.readString(Path.of("data/sample-campus.json")));
        LocalDate baseDate = LocalDate.parse(root.get("generated_for_date").asText());

        transactions.executeWithoutResult(status -> {
            assertEquals(106, people.count(), "Stage the 106 sample accounts before loading campus records");
            assertEquals(0, rooms.count(), "Refusing to populate rooms into an already populated database");
            assertEquals(0, equipment.count());
            assertEquals(0, reservations.count());
            assertEquals(0, faults.count());

            List<Person> allPeople = people.findAll();
            List<Admin> admins = allPeople.stream()
                    .filter(Admin.class::isInstance)
                    .map(Admin.class::cast)
                    .sorted(Comparator.comparing(Person::getUserID))
                    .toList();
            List<Student> students = allPeople.stream()
                    .filter(Student.class::isInstance)
                    .map(Student.class::cast)
                    .sorted(Comparator.comparing(Person::getUserID))
                    .toList();
            List<Instructor> instructors = allPeople.stream()
                    .filter(Instructor.class::isInstance)
                    .map(Instructor.class::cast)
                    .sorted(Comparator.comparing(Person::getUserID))
                    .toList();
            assertEquals(6, admins.size());
            assertEquals(80, students.size());
            assertEquals(20, instructors.size());

            Map<String, Room> roomByName = new HashMap<>();
            for (JsonNode node : root.get("rooms")) {
                String kind = node.get("kind").asText();
                String name = node.get("name").asText();
                String block = node.get("block").asText();
                Room room = "LABORATORY".equals(kind) ? new Laboratory(name, block) : new LectureRoom(name, block);
                room.setStatus(ResourceStatus.valueOf(node.get("status").asText()));
                room.setDetails(node.get("capacity").asInt(), node.get("features").asText());
                Room saved = rooms.save(room);
                roomByName.put(name, saved);
            }

            Map<String, Equipment> equipmentByName = new HashMap<>();
            for (JsonNode node : root.get("equipment")) {
                Room room = roomByName.get(node.get("room_name").asText());
                assertNotNull(room, "Unknown room for equipment: " + node.get("room_name").asText());
                LocalDate imported = baseDate.minusDays(node.get("import_days_ago").asInt());
                ResourceStatus itemStatus = ResourceStatus.valueOf(node.get("status").asText());
                boolean functional = itemStatus != ResourceStatus.UNDER_MAINTENANCE;
                String name = node.get("name").asText();
                String model = node.get("model").asText();
                Equipment item = "COMPUTER".equals(node.get("kind").asText())
                        ? new Computer(name, model, functional, imported)
                        : new Equipment(name, model, node.get("type").asText(), functional, imported);
                item.setStatus(itemStatus);
                item.setRoom(room);
                Equipment saved = equipment.save(item);
                equipmentByName.put(name, saved);
            }

            for (JsonNode node : root.get("lab_assignments")) {
                Instructor instructor = instructors.get(node.get("instructor_index").asInt());
                Room room = roomByName.get(node.get("lab_name").asText());
                assertTrue(room instanceof Laboratory, "Expected laboratory for assignment: " + node.get("lab_name").asText());
                ((Laboratory) room).assignInstructor(instructor);
                rooms.save(room);
            }

            rooms.flush();
            equipment.flush();

            int reservationCount = 0;
            int eventCount = 0;
            for (JsonNode node : root.get("reservations")) {
                String role = node.get("role").asText();
                int userIdx = node.get("user_index").asInt();
                Person owner = "INSTRUCTOR".equals(role) ? instructors.get(userIdx) : students.get(userIdx);
                String targetType = node.get("target_type").asText();
                String targetName = node.get("target_name").asText();
                Long roomId = "ROOM".equals(targetType) ? roomByName.get(targetName).getRoomId() : null;
                Long equipmentId = "EQUIPMENT".equals(targetType) ? equipmentByName.get(targetName).getEquipmentId() : null;
                assertTrue((roomId != null) != (equipmentId != null), "Missing target: " + targetName);

                LocalDateTime start = LocalDateTime.parse(node.get("start_time").asText());
                LocalDateTime end = LocalDateTime.parse(node.get("end_time").asText());
                LocalDateTime createdAt = LocalDateTime.parse(node.get("created_at").asText());
                String finalStatus = node.get("status").asText();
                boolean rescheduled = node.get("rescheduled").asBoolean();
                boolean cancelledByAdmin = node.get("cancelled_by_admin").asBoolean();

                GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
                jdbc.update(con -> {
                    PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO reservations (user_id, room_id, equipment_id, start_time, end_time, status, created_at) "
                                    + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                            Statement.RETURN_GENERATED_KEYS);
                    ps.setString(1, owner.getUserID());
                    if (roomId != null) ps.setLong(2, roomId); else ps.setNull(2, Types.BIGINT);
                    if (equipmentId != null) ps.setLong(3, equipmentId); else ps.setNull(3, Types.BIGINT);
                    ps.setTimestamp(4, Timestamp.valueOf(start));
                    ps.setTimestamp(5, Timestamp.valueOf(end));
                    ps.setString(6, finalStatus);
                    ps.setTimestamp(7, Timestamp.valueOf(createdAt));
                    return ps;
                }, keyHolder);
                long reservationId = ((Number) keyHolder.getKeys().get("RESERVATION_ID")).longValue();
                reservationCount++;

                LocalDateTime initialStart = rescheduled ? LocalDateTime.parse(node.get("previous_start_time").asText()) : start;
                LocalDateTime initialEnd = rescheduled ? LocalDateTime.parse(node.get("previous_end_time").asText()) : end;
                insertEvent(reservationId, owner.getUserID(), "CREATED",
                        null, null, null, initialStart, initialEnd, "RESERVED", createdAt);
                eventCount++;

                if (rescheduled) {
                    insertEvent(reservationId, owner.getUserID(), "RESCHEDULED",
                            initialStart, initialEnd, "RESERVED", start, end, "RESERVED", createdAt.plusHours(3));
                    eventCount++;
                }

                if ("CHECKED_IN".equals(finalStatus)) {
                    insertEvent(reservationId, owner.getUserID(), "CHECKED_IN",
                            start, end, "RESERVED", start, end, "CHECKED_IN", start.plusMinutes(4));
                    eventCount++;
                } else if ("CHECKED_OUT".equals(finalStatus)) {
                    insertEvent(reservationId, owner.getUserID(), "CHECKED_IN",
                            start, end, "RESERVED", start, end, "CHECKED_IN", start.plusMinutes(3));
                    insertEvent(reservationId, owner.getUserID(), "CHECKED_OUT",
                            start, end, "CHECKED_IN", start, end, "CHECKED_OUT", end.minusMinutes(2));
                    eventCount += 2;
                } else if ("CANCELLED".equals(finalStatus)) {
                    String actorId = cancelledByAdmin ? admins.get(reservationCount % admins.size()).getUserID() : owner.getUserID();
                    insertEvent(reservationId, actorId, "CANCELLED",
                            start, end, "RESERVED", start, end, "CANCELLED", createdAt.plusHours(6));
                    eventCount++;
                }
            }

            int faultCount = 0;
            for (JsonNode node : root.get("fault_reports")) {
                String role = node.get("role").asText();
                int userIdx = node.get("user_index").asInt();
                Person reporter = "INSTRUCTOR".equals(role) ? instructors.get(userIdx) : students.get(userIdx);
                String targetType = node.get("target_type").asText();
                String targetName = node.get("target_name").asText();
                Long roomId = "ROOM".equals(targetType) ? roomByName.get(targetName).getRoomId() : null;
                Long equipmentId = "EQUIPMENT".equals(targetType) ? equipmentByName.get(targetName).getEquipmentId() : null;
                assertTrue((roomId != null) != (equipmentId != null), "Missing fault target: " + targetName);

                LocalDateTime reportedAt = LocalDateTime.parse(node.get("reported_at").asText());
                LocalDateTime updatedAt = LocalDateTime.parse(node.get("updated_at").asText());
                LocalDateTime resolvedAt = node.get("resolved_at").isNull()
                        ? null : LocalDateTime.parse(node.get("resolved_at").asText());

                jdbc.update(con -> {
                    PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO fault_reports (reported_by, room_id, equipment_id, details, status, "
                                    + "reported_at, updated_at, resolved_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)");
                    ps.setString(1, reporter.getUserID());
                    if (roomId != null) ps.setLong(2, roomId); else ps.setNull(2, Types.BIGINT);
                    if (equipmentId != null) ps.setLong(3, equipmentId); else ps.setNull(3, Types.BIGINT);
                    ps.setString(4, node.get("details").asText());
                    ps.setString(5, node.get("status").asText());
                    ps.setTimestamp(6, Timestamp.valueOf(reportedAt));
                    ps.setTimestamp(7, Timestamp.valueOf(updatedAt));
                    if (resolvedAt != null) ps.setTimestamp(8, Timestamp.valueOf(resolvedAt)); else ps.setNull(8, Types.TIMESTAMP);
                    return ps;
                });
                faultCount++;
            }

            assertEquals(64, rooms.count());
            assertEquals(root.get("equipment").size(), equipment.count());
            assertEquals(reservationCount, reservations.count());
            assertEquals(eventCount, events.count());
            assertEquals(faultCount, faults.count());
            System.out.printf("Populated staging DB: rooms=%d equipment=%d reservations=%d events=%d faults=%d%n",
                    rooms.count(), equipment.count(), reservations.count(), events.count(), faults.count());
        });
    }

    private void insertEvent(long reservationId, String actorId, String eventType,
                             LocalDateTime prevStart, LocalDateTime prevEnd, String prevStatus,
                             LocalDateTime newStart, LocalDateTime newEnd, String newStatus,
                             LocalDateTime occurredAt) {
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO reservation_events (reservation_id, actor_id, event_type, "
                            + "previous_start_time, previous_end_time, previous_status, "
                            + "new_start_time, new_end_time, new_status, occurred_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
            ps.setLong(1, reservationId);
            ps.setString(2, actorId);
            ps.setString(3, eventType);
            if (prevStart != null) ps.setTimestamp(4, Timestamp.valueOf(prevStart)); else ps.setNull(4, Types.TIMESTAMP);
            if (prevEnd != null) ps.setTimestamp(5, Timestamp.valueOf(prevEnd)); else ps.setNull(5, Types.TIMESTAMP);
            if (prevStatus != null) ps.setString(6, prevStatus); else ps.setNull(6, Types.VARCHAR);
            ps.setTimestamp(7, Timestamp.valueOf(newStart));
            ps.setTimestamp(8, Timestamp.valueOf(newEnd));
            ps.setString(9, newStatus);
            ps.setTimestamp(10, Timestamp.valueOf(occurredAt));
            return ps;
        });
    }
}
