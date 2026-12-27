package com.scar.service;

import com.scar.repository.AccountCredentialRepository;
import com.scar.repository.PersonRepository;
import com.scar.model.AccountCredential;
import com.scar.model.Admin;
import com.scar.model.Instructor;
import com.scar.model.Student;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

// Opt-in fixture builder. Only write to a closed, empty staging copy, never the configured local database.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:file:./data/scar-sample-stage;IFEXISTS=TRUE")
@ActiveProfiles("test")
@EnabledIfSystemProperty(named = "scar.buildSample", matches = "true")
class SampleDatabaseIT {
    @Autowired PersonRepository people;
    @Autowired AccountCredentialRepository credentials;
    @Autowired TransactionTemplate transactions;
    @Autowired AuthService auth;
    @Autowired javax.sql.DataSource source;

    @Test
    void populateEmptyStagingCopy() throws Exception {
        try (var connection = source.getConnection()) {
            assertEquals("jdbc:h2:file:./data/scar-sample-stage", connection.getMetaData().getURL());
        }
        var lines = Files.readAllLines(Path.of("data/sample-people.txt"));
        assertEquals("role|id|full_name|email|birth_date|age|year|major", lines.get(0));
        var rows = lines.stream().skip(1).map(line -> line.split("\\|", -1)).toList();
        assertEquals(Map.of("STUDENT", 80L, "INSTRUCTOR", 20L, "ADMIN", 6L),
                rows.stream().collect(Collectors.groupingBy(row -> row[0], Collectors.counting())));
        for (int column : new int[]{1, 2, 3}) {
            assertEquals(106, rows.stream().map(row -> row[column]).distinct().count());
        }
        transactions.executeWithoutResult(status -> {
            assertEquals(0, people.count(), "Refusing to replace accounts in a populated database");
            Admin admin = null;
            for (var row : rows) {
                assertEquals(8, row.length);
                String id = row[1];
                assertTrue(id.matches("SIT-(ST|IN)-[0-9]{4}-[0-9]{5}"));
                String[] names = row[2].split(" ");
                assertTrue(names.length >= 2);
                String first = names[0], last = names[names.length - 1];
                String middle = names.length == 2 ? null : String.join(" ", Arrays.copyOfRange(names, 1, names.length - 1));
                String email = row[3];
                assertTrue(email.endsWith("@scar.example"));
                LocalDate birth = LocalDate.parse(row[4]);
                switch (row[0]) {
                    case "ADMIN" -> {
                        var account = new Admin(first, middle, last, birth, email, id);
                        if (admin == null) {
                            admin = people.save(account);
                            credentials.save(new AccountCredential(admin, new PasswordHasher().hash(id.toCharArray())));
                        } else {
                            auth.registerUser(account, id, admin);
                        }
                    }
                    case "STUDENT" -> auth.provision(admin, new Student(first, middle, last, birth, email, id,
                            Integer.parseInt(row[6]), row[7]), id);
                    case "INSTRUCTOR" -> auth.provision(admin, new Instructor(first, middle, last, birth, email, id), id);
                    default -> throw new IllegalArgumentException("Unexpected sample role");
                }
            }
            assertEquals(106, people.count());
            assertEquals(106, credentials.count());
            assertEquals(100, credentials.states().stream().filter(s -> s.getTemporary()).count());
        });
    }
}
