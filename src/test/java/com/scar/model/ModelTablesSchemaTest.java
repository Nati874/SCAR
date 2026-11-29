package com.scar.model;

import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelTablesSchemaTest {
    @Test
    void documentedSchemaCreatesOnlyPeopleAndRoomTables() throws Exception {
        Set<String> tables = new HashSet<>();

        try (var connection = DriverManager.getConnection("jdbc:h2:mem:scar_documented_schema");
             var reader = Files.newBufferedReader(Path.of("docs", "schema", "model_tables.sql"))) {
            org.h2.tools.RunScript.execute(connection, reader);
            try (var result = connection.getMetaData().getTables(null, "PUBLIC", "%", new String[]{"TABLE"})) {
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
    void entityMappingsPersistPeopleAndRoomSubtypes() {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.connection.driver_class", "org.h2.Driver")
                .applySetting("hibernate.connection.url", "jdbc:h2:mem:scar_model_mappings;DB_CLOSE_DELAY=-1")
                .applySetting("hibernate.dialect", "org.hibernate.dialect.H2Dialect")
                .applySetting("hibernate.hbm2ddl.auto", "create-drop")
                .applySetting("hibernate.show_sql", "false")
                .build();

        try (SessionFactory sessionFactory = new MetadataSources(registry)
                .addAnnotatedClass(Person.class)
                .addAnnotatedClass(Student.class)
                .addAnnotatedClass(Instructor.class)
                .addAnnotatedClass(Admin.class)
                .addAnnotatedClass(Room.class)
                .addAnnotatedClass(LectureRoom.class)
                .addAnnotatedClass(Laboratory.class)
                .addAnnotatedClass(AccountCredential.class)
                .addAnnotatedClass(Equipment.class)
                .addAnnotatedClass(Computer.class)
                .buildMetadata()
                .buildSessionFactory()) {
            sessionFactory.inTransaction(session -> {
                session.persist(new Student(
                        "Amina", "K", "Bekele", LocalDate.of(2004, 5, 12),
                        "amina@example.edu", "STU-100", 2, "Computer Science"));
                session.persist(new Instructor(
                        "Liya", null, "Tadesse", null,
                        "liya@example.edu", "INS-100"));
                session.persist(new Admin(
                        "Dawit", null, "Kebede", null,
                        "dawit@example.edu", "ADM-100"));
                LectureRoom lectureRoom = new LectureRoom("Lecture Room 204", "Block A");
                Laboratory laboratory = new Laboratory("Computing Lab 1", "Block B");
                session.persist(lectureRoom);
                session.persist(laboratory);
                session.persist(new AccountCredential(
                        session.getReference(Person.class, "STU-100"),
                        "pbkdf2-sha256$310000$c2FsdC1mb3ItdGVzdC0x$AA=="));
                session.persist(new Computer("Desktop 1", "OptiPlex", true, LocalDate.now()));
                Computer computer = session.createQuery(
                                "from Computer where name = :name", Computer.class)
                        .setParameter("name", "Desktop 1")
                        .getSingleResult();
                computer.setRoom(laboratory);
            });

            sessionFactory.inTransaction(session -> {
                Student student = assertInstanceOf(
                        Student.class, session.find(Person.class, "STU-100"));
                assertEquals("Computer Science", student.getMajor());
                assertEquals(2, student.getYear());
                assertEquals("liya@example.edu", session.find(Instructor.class, "INS-100").getEmail());
                assertEquals("dawit@example.edu", session.find(Admin.class, "ADM-100").getEmail());

                Set<Class<?>> roomTypes = new HashSet<>();
                for (Room room : session.createQuery("from Room", Room.class).getResultList()) {
                    roomTypes.add(room.getClass());
                }
                assertTrue(roomTypes.contains(LectureRoom.class));
                assertTrue(roomTypes.contains(Laboratory.class));
                Computer computer = session.createQuery(
                                "from Computer where name = :name", Computer.class)
                        .setParameter("name", "Desktop 1")
                        .getSingleResult();
                assertEquals("Computing Lab 1", computer.getRoom().getName());
            });
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
