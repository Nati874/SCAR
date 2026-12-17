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

        assertEquals(2, result.migrationsExecuted);
        assertEquals(Set.of(
                "people", "students", "instructors", "admins", "rooms",
                "account_credentials", "equipment", "flyway_schema_history"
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

        assertEquals(1, result.migrationsExecuted);
        try (var connection = DriverManager.getConnection(url, "sa", "");
             var statement = connection.createStatement();
             var resultSet = statement.executeQuery("""
                     SELECT p.email, s.major, c.password_hash
                     FROM people p
                     JOIN students s ON s.user_id = p.user_id
                     JOIN account_credentials c ON c.user_id = p.user_id
                     WHERE p.user_id = 'STU-LEGACY'
                     """)) {
            assertTrue(resultSet.next());
            assertEquals("legacy@example.edu", resultSet.getString("email"));
            assertEquals("Computer Science", resultSet.getString("major"));
            assertEquals("existing-hash", resultSet.getString("password_hash"));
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
