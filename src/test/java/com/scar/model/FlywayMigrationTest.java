package com.scar.model;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlywayMigrationTest {
    private static final String SCHEMA_SQL = "docs/schema/model_tables.sql";
    private static final String MIGRATION_LOCATION = "classpath:db/migration";

    @Test
    void freshDatabaseAppliesCoreMigrations() throws Exception {
        String url = "jdbc:h2:mem:scar_flyway_fresh;DB_CLOSE_DELAY=-1";
        MigrateResult result = flyway(url).migrate();

        assertEquals(8, result.migrationsExecuted);
        assertEquals(Set.of(
                "people", "students", "instructors", "admins", "rooms",
                "account_credentials", "equipment", "reservations", "fault_reports",
                "reservation_events",
                "flyway_schema_history"
        ), tableNames(url));
    }

    @Test
    void legacyDatabaseCanBeBaselinedWithoutLosingExistingRows() throws Exception {
        String url = "jdbc:h2:mem:scar_flyway_legacy;DB_CLOSE_DELAY=-1";
        try (var connection = DriverManager.getConnection(url, "sa", "");
             var reader = Files.newBufferedReader(Path.of(SCHEMA_SQL));
             var statement = connection.createStatement()) {
            org.h2.tools.RunScript.execute(connection, reader);
            statement.executeUpdate("""
                    INSERT INTO people (user_id, person_type, first_name, last_name, email)
                    VALUES ('STU-LEGACY', 'STUDENT', 'Legacy', 'Student', 'legacy@example.edu')
                    """);
            statement.executeUpdate("""
                    INSERT INTO students (user_id, major, academic_year)
                    VALUES ('STU-LEGACY', 'Computer Science', 2)
                    """);
            statement.executeUpdate("""
                    INSERT INTO account_credentials (user_id, password_hash)
                    VALUES ('STU-LEGACY', 'existing-hash')
                    """);
        }

        MigrateResult result = Flyway.configure()
                .dataSource(url, "sa", "")
                .locations(MIGRATION_LOCATION)
                .baselineOnMigrate(true)
                .baselineVersion("1")
                .load()
                .migrate();

        assertEquals(7, result.migrationsExecuted);
        try (var connection = DriverManager.getConnection(url, "sa", "");
             var statement = connection.createStatement();
             var resultSet = statement.executeQuery("""
                     SELECT p.email, s.major, c.password_hash, c.must_change_password
                     FROM people p
                     JOIN students s ON s.user_id = p.user_id
                     JOIN account_credentials c ON c.user_id = p.user_id
                     WHERE p.user_id = 'STU-LEGACY'
                     """)) {
            assertTrue(resultSet.next());
            assertEquals("legacy@example.edu", resultSet.getString("email"));
            assertEquals("Computer Science", resultSet.getString("major"));
            assertEquals("existing-hash", resultSet.getString("password_hash"));
            assertEquals(false, resultSet.getBoolean("must_change_password"));
        }
    }

    @Test
    void coreConstraintsRejectUnknownDiscriminatorsAndStatuses() throws Exception {
        String url = "jdbc:h2:mem:scar_flyway_constraints;DB_CLOSE_DELAY=-1";
        flyway(url).migrate();

        try (var connection = DriverManager.getConnection(url, "sa", "");
             var statement = connection.createStatement()) {
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO people (user_id, person_type, first_name, last_name, email)
                    VALUES ('UNKNOWN-1', 'UNKNOWN', 'Invalid', 'Role', 'invalid-role@example.edu')
                    """));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO rooms (room_type, room_name, block, status, capacity)
                    VALUES ('LECTURE_ROOM', 'Invalid capacity', 'Block X', 'AVAILABLE', 0)
                    """));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO rooms (room_type, room_name, block, status)
                    VALUES ('LECTURE_ROOM', 'Invalid status room', 'Block X', 'UNKNOWN')
                    """));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO equipment (
                        equipment_type, name, type, is_functional, status
                    ) VALUES ('COMPUTER', 'Invalid status computer', 'COMPUTER', TRUE, 'UNKNOWN')
                    """));
        }
    }

    @Test
    void reservationConstraintsRejectInvalidTargetsReferencesIntervalsAndStatuses() throws Exception {
        String url = "jdbc:h2:mem:scar_flyway_reservation_constraints;DB_CLOSE_DELAY=-1";
        flyway(url).migrate();

        try (var connection = DriverManager.getConnection(url, "sa", "");
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO people (user_id, person_type, first_name, last_name, email)
                    VALUES ('STU-RESERVATION', 'STUDENT', 'Test', 'Student', 'reservation@example.edu')
                    """);
            statement.executeUpdate("""
                    INSERT INTO rooms (room_type, room_name, block, status)
                    VALUES ('LABORATORY', 'Test lab', 'Block A', 'AVAILABLE')
                    """);
            statement.executeUpdate("""
                    INSERT INTO equipment (equipment_type, name, type, is_functional, status)
                    VALUES ('COMPUTER', 'Test workstation', 'COMPUTER', TRUE, 'AVAILABLE')
                    """);
            long roomId;
            try (var resultSet = statement.executeQuery("SELECT room_id FROM rooms")) {
                assertTrue(resultSet.next());
                roomId = resultSet.getLong(1);
            }
            long equipmentId;
            try (var resultSet = statement.executeQuery("SELECT equipment_id FROM equipment")) {
                assertTrue(resultSet.next());
                equipmentId = resultSet.getLong(1);
            }

            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO reservations (user_id, start_time, end_time)
                    VALUES ('STU-RESERVATION', TIMESTAMP '2026-01-01 10:00:00',
                            TIMESTAMP '2026-01-01 11:00:00')
                    """));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO reservations (user_id, room_id, start_time, end_time)
                    VALUES ('STU-RESERVATION', %d, TIMESTAMP '2026-01-01 11:00:00',
                            TIMESTAMP '2026-01-01 10:00:00')
                    """.formatted(roomId)));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO reservations (user_id, room_id, equipment_id, start_time, end_time)
                    VALUES ('STU-RESERVATION', %d, %d, TIMESTAMP '2026-01-01 10:00:00',
                            TIMESTAMP '2026-01-01 11:00:00')
                    """.formatted(roomId, equipmentId)));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO reservations (user_id, room_id, start_time, end_time)
                    VALUES ('UNKNOWN-PERSON', %d, TIMESTAMP '2026-01-01 10:00:00',
                            TIMESTAMP '2026-01-01 11:00:00')
                    """.formatted(roomId)));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO reservations (user_id, room_id, start_time, end_time, status)
                    VALUES ('STU-RESERVATION', %d, TIMESTAMP '2026-01-01 10:00:00',
                            TIMESTAMP '2026-01-01 11:00:00', 'UNKNOWN')
                    """.formatted(roomId)));
        }
    }

    @Test
    void faultReportConstraintsRejectInvalidTargetsReferencesDetailsAndLifecycle() throws Exception {
        String url = "jdbc:h2:mem:scar_flyway_fault_report_constraints;DB_CLOSE_DELAY=-1";
        flyway(url).migrate();

        try (var connection = DriverManager.getConnection(url, "sa", "");
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO people (user_id, person_type, first_name, last_name, email)
                    VALUES ('STU-FAULT-REPORT', 'STUDENT', 'Test', 'Reporter', 'fault@example.edu')
                    """);
            statement.executeUpdate("""
                    INSERT INTO rooms (room_type, room_name, block, status)
                    VALUES ('LABORATORY', 'Fault lab', 'Block A', 'AVAILABLE')
                    """);
            statement.executeUpdate("""
                    INSERT INTO equipment (equipment_type, name, type, is_functional, status)
                    VALUES ('COMPUTER', 'Fault workstation', 'COMPUTER', TRUE, 'AVAILABLE')
                    """);
            long roomId;
            try (var resultSet = statement.executeQuery("SELECT room_id FROM rooms")) {
                assertTrue(resultSet.next());
                roomId = resultSet.getLong(1);
            }
            long equipmentId;
            try (var resultSet = statement.executeQuery("SELECT equipment_id FROM equipment")) {
                assertTrue(resultSet.next());
                equipmentId = resultSet.getLong(1);
            }

            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO fault_reports (reported_by, details)
                    VALUES ('STU-FAULT-REPORT', 'No resource')
                    """));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO fault_reports (reported_by, room_id, equipment_id, details)
                    VALUES ('STU-FAULT-REPORT', %d, %d, 'Two resources')
                    """.formatted(roomId, equipmentId)));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO fault_reports (reported_by, room_id, details)
                    VALUES ('MISSING-PERSON', %d, 'Unknown reporter')
                    """.formatted(roomId)));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO fault_reports (reported_by, room_id, details)
                    VALUES ('STU-FAULT-REPORT', %d, '   ')
                    """.formatted(roomId)));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO fault_reports (reported_by, equipment_id, details, status)
                    VALUES ('STU-FAULT-REPORT', %d, 'Bad state', 'UNKNOWN')
                    """.formatted(equipmentId)));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO fault_reports (
                        reported_by, room_id, details, status, resolved_at
                    ) VALUES ('STU-FAULT-REPORT', %d, 'Incomplete resolution', 'RESOLVED', NULL)
                    """.formatted(roomId)));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO fault_reports (
                        reported_by, room_id, details, status, resolved_at
                    ) VALUES ('STU-FAULT-REPORT', %d, 'Premature resolution', 'OPEN',
                              TIMESTAMP '2026-01-01 10:00:00')
                    """.formatted(roomId)));
        }
    }

    @Test
    void onlyLaboratoriesCanReferenceAnAssignedInstructor() throws Exception {
        String url = "jdbc:h2:mem:scar_flyway_lab_instructor;DB_CLOSE_DELAY=-1";
        flyway(url).migrate();

        try (var connection = DriverManager.getConnection(url, "sa", "");
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO people (user_id, person_type, first_name, last_name, email)
                    VALUES ('INS-LAB', 'INSTRUCTOR', 'Test', 'Instructor', 'lab-instructor@example.edu')
                    """);
            statement.executeUpdate("""
                    INSERT INTO instructors (user_id) VALUES ('INS-LAB')
                    """);
            statement.executeUpdate("""
                    INSERT INTO rooms (room_type, room_name, block, status, assigned_instructor_id)
                    VALUES ('LABORATORY', 'Assigned Lab', 'Block A', 'AVAILABLE', 'INS-LAB')
                    """);

            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO rooms (room_type, room_name, block, status, assigned_instructor_id)
                    VALUES ('LECTURE_ROOM', 'Invalid Assignment', 'Block A', 'AVAILABLE', 'INS-LAB')
                    """));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO rooms (room_type, room_name, block, status, assigned_instructor_id)
                    VALUES ('LABORATORY', 'Invalid Instructor', 'Block A', 'AVAILABLE', 'MISSING')
                    """));
        }
    }

    @Test
    void reservationEventsRequireValidActorsReferencesAndTypes() throws Exception {
        String url = "jdbc:h2:mem:scar_flyway_reservation_events;DB_CLOSE_DELAY=-1";
        flyway(url).migrate();

        try (var connection = DriverManager.getConnection(url, "sa", "");
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO people (user_id, person_type, first_name, last_name, email)
                    VALUES ('STU-EVENT', 'STUDENT', 'Test', 'Actor', 'event@example.edu')
                    """);
            statement.executeUpdate("""
                    INSERT INTO rooms (room_type, room_name, block, status)
                    VALUES ('LABORATORY', 'Event lab', 'Block A', 'AVAILABLE')
                    """);
            statement.executeUpdate("""
                    INSERT INTO reservations (user_id, room_id, start_time, end_time)
                    SELECT 'STU-EVENT', room_id, TIMESTAMP '2026-01-01 10:00:00',
                           TIMESTAMP '2026-01-01 11:00:00'
                    FROM rooms WHERE room_name = 'Event lab'
                    """);
            long reservationId;
            try (var resultSet = statement.executeQuery(
                    "SELECT reservation_id FROM reservations")) {
                assertTrue(resultSet.next());
                reservationId = resultSet.getLong(1);
            }

            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO reservation_events (
                        reservation_id, actor_id, event_type, new_start_time, new_end_time, new_status
                    ) VALUES (%d, 'STU-EVENT', 'UNKNOWN', TIMESTAMP '2026-01-01 10:00:00',
                              TIMESTAMP '2026-01-01 11:00:00', 'RESERVED')
                    """.formatted(reservationId)));
            assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    INSERT INTO reservation_events (
                        reservation_id, actor_id, event_type, new_start_time, new_end_time, new_status
                    ) VALUES (%d, 'MISSING-ACTOR', 'CREATED', TIMESTAMP '2026-01-01 10:00:00',
                              TIMESTAMP '2026-01-01 11:00:00', 'RESERVED')
                    """.formatted(reservationId)));
        }
    }

    private Flyway flyway(String url) {
        return Flyway.configure()
                .dataSource(url, "sa", "")
                .locations(MIGRATION_LOCATION)
                .load();
    }

    private Set<String> tableNames(String url) throws Exception {
        Set<String> tables = new HashSet<>();
        try (var connection = DriverManager.getConnection(url, "sa", "");
             var result = connection.getMetaData().getTables(
                     null, "PUBLIC", "%", new String[]{"TABLE"})) {
            while (result.next()) {
                tables.add(result.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
            }
        }
        return tables;
    }
}
