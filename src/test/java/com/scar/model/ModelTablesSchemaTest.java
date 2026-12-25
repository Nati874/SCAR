package com.scar.model;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:scar_model_mappings;DB_CLOSE_DELAY=-1",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.sql.init.mode=never"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ModelTablesSchemaTest {
    @Autowired
    private EntityManager entityManager;

    @Autowired
    private DataSource dataSource;

    @Test
    void documentedSqlRemainsTheSevenTablePreFlywayFixture() throws Exception {
        Set<String> tables = new HashSet<>();

        try (var connection = DriverManager.getConnection("jdbc:h2:mem:scar_documented_schema");
             var reader = Files.newBufferedReader(Path.of("docs", "schema", "model_tables.sql"))) {
            org.h2.tools.RunScript.execute(connection, reader);
            try (var result = connection.getMetaData().getTables(
                    null, "PUBLIC", "%", new String[]{"TABLE"})) {
                while (result.next()) {
                    tables.add(result.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
                }
            }
        }

        assertEquals(Set.of(
                "people", "students", "instructors", "admins", "rooms",
                "account_credentials", "equipment"
        ), tables);
    }

    @Test
    void flywayCreatesCompleteSchemaWithExpectedForeignKeys() throws Exception {
        Set<String> tables = new HashSet<>();
        Set<String> applicationTables = Set.of(
                "people", "students", "instructors", "admins", "rooms",
                "account_credentials", "equipment", "reservations", "fault_reports",
                "reservation_events"
        );

        try (var connection = dataSource.getConnection();
             var result = connection.getMetaData().getTables(
                     connection.getCatalog(), "PUBLIC", "%", new String[]{"TABLE"})) {
            while (result.next()) {
                tables.add(result.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
            }
        }
        assertEquals(Set.of(
                "people", "students", "instructors", "admins", "rooms",
                "account_credentials", "equipment", "reservations", "fault_reports",
                "reservation_events",
                "flyway_schema_history"
        ), tables);

        Map<String, String> faultReportForeignKeys = new HashMap<>();
        Map<String, String> reservationEventForeignKeys = new HashMap<>();
        Map<String, String> roomForeignKeys = new HashMap<>();
        int foreignKeyCount = 0;
        try (var connection = dataSource.getConnection()) {
            for (String table : applicationTables) {
                try (var keys = connection.getMetaData().getImportedKeys(
                        connection.getCatalog(), "PUBLIC", table.toUpperCase(Locale.ROOT))) {
                    while (keys.next()) {
                        foreignKeyCount++;
                        if ("fault_reports".equals(table)) {
                            faultReportForeignKeys.put(
                                    keys.getString("FKCOLUMN_NAME").toUpperCase(Locale.ROOT),
                                    keys.getString("PKTABLE_NAME").toUpperCase(Locale.ROOT));
                        } else if ("reservation_events".equals(table)) {
                            reservationEventForeignKeys.put(
                                    keys.getString("FKCOLUMN_NAME").toUpperCase(Locale.ROOT),
                                    keys.getString("PKTABLE_NAME").toUpperCase(Locale.ROOT));
                        } else if ("rooms".equals(table)) {
                            roomForeignKeys.put(
                                    keys.getString("FKCOLUMN_NAME").toUpperCase(Locale.ROOT),
                                    keys.getString("PKTABLE_NAME").toUpperCase(Locale.ROOT));
                        }
                    }
                }
            }
        }

        assertEquals(14, foreignKeyCount);
        assertEquals("INSTRUCTORS", roomForeignKeys.get("ASSIGNED_INSTRUCTOR_ID"));
        assertEquals(Map.of(
                "RESERVATION_ID", "RESERVATIONS",
                "ACTOR_ID", "PEOPLE"
        ), reservationEventForeignKeys);
        assertEquals(Map.of(
                "REPORTED_BY", "PEOPLE",
                "ROOM_ID", "ROOMS",
                "EQUIPMENT_ID", "EQUIPMENT"
        ), faultReportForeignKeys);
    }

    @Test
    void migratedSchemaPersistsEveryMappedEntityAndRelationship() {
        Student student = new Student(
                "Amina", "K", "Bekele", null,
                "amina@example.edu", "STU-100", 2, "Computer Science");
        Instructor instructor = new Instructor(
                "Liya", null, "Tadesse", null, "liya@example.edu", "INS-100");
        Admin admin = new Admin(
                "Dawit", null, "Kebede", null, "dawit@example.edu", "ADM-100");
        entityManager.persist(student);
        entityManager.persist(instructor);
        entityManager.persist(admin);

        LectureRoom lectureRoom = new LectureRoom("Lecture Room 204", "Block A");
        Laboratory laboratory = new Laboratory("Computing Lab 1", "Block B");
        laboratory.assignInstructor(instructor);
        entityManager.persist(lectureRoom);
        entityManager.persist(laboratory);

        AccountCredential credential = new AccountCredential(student, "test-password-hash");
        entityManager.persist(credential);
        Computer computer = new Computer("Desktop 1", "OptiPlex", true, null);
        computer.setRoom(laboratory);
        entityManager.persist(computer);

        TimeSlot slot = new TimeSlot(
                LocalDateTime.of(2026, 12, 23, 9, 0),
                LocalDateTime.of(2026, 12, 23, 10, 0));
        Reservation reservation = new Reservation(student, lectureRoom, null, slot);
        ReservationEvent reservationEvent = new ReservationEvent(
                reservation, admin, ReservationEventType.CREATED, null, null, null);
        FaultReport roomReport = new FaultReport(admin, laboratory, null, "Broken room light");
        FaultReport equipmentReport = new FaultReport(
                instructor, null, computer, "Workstation does not start");
        entityManager.persist(reservation);
        entityManager.persist(reservationEvent);
        entityManager.persist(roomReport);
        entityManager.persist(equipmentReport);
        entityManager.flush();

        Long reservationId = reservation.getReservationId();
        Long reservationEventId = reservationEvent.getEventId();
        Long roomReportId = roomReport.getReportId();
        Long equipmentReportId = equipmentReport.getReportId();
        Long computerId = computer.getEquipmentId();
        Long laboratoryId = laboratory.getRoomId();
        entityManager.clear();

        assertEquals("Computer Science",
                assertInstanceOf(Student.class, entityManager.find(Person.class, "STU-100")).getMajor());
        assertEquals("liya@example.edu", entityManager.find(Instructor.class, "INS-100").getEmail());
        assertEquals("dawit@example.edu", entityManager.find(Admin.class, "ADM-100").getEmail());
        assertEquals("STU-100", entityManager.find(AccountCredential.class, "STU-100")
                .getPerson().getUserID());
        assertEquals("Computing Lab 1", entityManager.find(Computer.class, computerId)
                .getRoom().getName());
        assertEquals("INS-100", entityManager.find(Laboratory.class, laboratoryId)
                .getAssignedInstructor().getUserID());

        Reservation persistedReservation = entityManager.find(Reservation.class, reservationId);
        assertEquals("STU-100", persistedReservation.getBookedBy().getUserID());
        assertEquals("Lecture Room 204", persistedReservation.getRoom().getName());
        assertNotNull(persistedReservation.getCreatedAt());
        ReservationEvent persistedEvent = entityManager.find(ReservationEvent.class, reservationEventId);
        assertEquals("ADM-100", persistedEvent.getActor().getUserID());
        assertEquals(ReservationEventType.CREATED, persistedEvent.getEventType());
        assertEquals(ReservationStatus.RESERVED, persistedEvent.getNewStatus());

        FaultReport persistedRoomReport = entityManager.find(FaultReport.class, roomReportId);
        assertEquals("ADM-100", persistedRoomReport.getReportedBy().getUserID());
        assertEquals("Computing Lab 1", persistedRoomReport.getRoom().getName());
        assertEquals(FaultReportStatus.OPEN, persistedRoomReport.getStatus());

        FaultReport persistedEquipmentReport = entityManager.find(FaultReport.class, equipmentReportId);
        assertEquals("INS-100", persistedEquipmentReport.getReportedBy().getUserID());
        assertEquals("Desktop 1", persistedEquipmentReport.getEquipment().getName());
        assertNull(persistedEquipmentReport.getResolvedAt());
    }
}
