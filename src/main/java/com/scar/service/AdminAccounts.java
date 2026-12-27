package com.scar.service;

import com.scar.model.Action;
import com.scar.model.Instructor;
import com.scar.model.Person;
import com.scar.model.Student;
import com.scar.repository.AccountCredentialRepository;
import com.scar.repository.PersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

@Service
public class AdminAccounts {
    public static final String HEADER = "role,user_id,first_name,last_name,email,year,major,temporary_password";
    private final AuthService auth;
    private final PersonRepository people;
    private final AccountCredentialRepository credentials;

    public AdminAccounts(AuthService auth, PersonRepository people, AccountCredentialRepository credentials) {
        this.auth = auth;
        this.people = people;
        this.credentials = credentials;
    }

    public record Account(String id, String name, String email, String role, String details, String state) {}

    @Transactional(readOnly = true)
    public List<Account> directory(Person actor) {
        requireAdmin(actor);
        var states = new HashMap<String, String>();
        credentials.states().forEach(c -> states.put(c.getUserId(), c.getTemporary() ? "Temporary password" : "Active"));
        return people.findAll().stream().map(person -> new Account(person.getUserID(),
                person.getFirstName() + " " + person.getLastName(), person.getEmail(),
                person instanceof Student ? "Student" : person instanceof Instructor ? "Instructor" : "Administrator",
                person instanceof Student s ? s.getMajor() + " / Year " + s.getYear() : "",
                states.getOrDefault(person.getUserID(), "No credentials"))).toList();
    }

    private void requireAdmin(Person actor) {
        if (!auth.hasPermission(actor, Action.REGISTER_USER)) {
            throw new SecurityException("Only administrators can manage accounts.");
        }
    }

    @Transactional
    public void create(Person actor, String role, String id, String first, String last,
                       String email, String year, String major, String password) {
        requireAdmin(actor);
        if (id.strip().length() > 64 || first.strip().length() > 100 || last.strip().length() > 100
                || email.strip().length() > 254) {
            throw new IllegalArgumentException("Use up to 64 characters for ID, 100 per name and 254 for email.");
        }
        Person user;
        switch (role.strip().toLowerCase(Locale.ROOT)) {
            case "student" -> {
                int level;
                try {
                    level = Integer.parseInt(year.strip());
                } catch (NumberFormatException invalid) {
                    throw new IllegalArgumentException("Enter a positive whole number for academic year.");
                }
                if (level < 1 || major.isBlank() || major.strip().length() > 120) {
                    throw new IllegalArgumentException("Enter a positive academic year and a major of up to 120 characters.");
                }
                user = new Student(first.strip(), null, last.strip(), null, email.strip(), id.strip(), level, major.strip());
            }
            case "instructor" -> user = new Instructor(first.strip(), null, last.strip(), null, email.strip(), id.strip());
            default -> throw new IllegalArgumentException("Choose Student or Instructor.");
        }
        auth.provision(actor, user, password);
    }

    @Transactional
    public int importCsv(Person actor, Path file) {
        requireAdmin(actor);
        int count = 0;
        try (var input = Files.newBufferedReader(file)) {
            String header = input.readLine();
            if (header == null || !HEADER.equalsIgnoreCase(header.replace("\uFEFF", "").strip())) {
                throw new IllegalArgumentException("Use the CSV template header: " + HEADER);
            }
            int number = 1;
            for (String line; (line = input.readLine()) != null;) {
                number++;
                if (line.isBlank()) continue;
                try {
                    var row = fields(line);
                    if (row.size() != 8) throw new IllegalArgumentException("Expected eight columns.");
                    create(actor, row.get(0), row.get(1), row.get(2), row.get(3), row.get(4),
                            row.get(5), row.get(6), row.get(7));
                    count++;
                } catch (IllegalArgumentException error) {
                    throw new IllegalArgumentException("CSV row " + number + ": " + error.getMessage()
                            + " No accounts were imported.");
                }
            }
        } catch (IOException error) {
            throw new IllegalArgumentException("Could not read the UTF-8 CSV. No accounts were imported.");
        }
        if (count == 0) throw new IllegalArgumentException("The file contains no accounts.");
        return count;
    }

    // One account per line. Preserve password whitespace and handle quoted commas and doubled quotes.
    private static List<String> fields(String line) {
        var fields = new ArrayList<String>();
        int i = 0;
        while (true) {
            var value = new StringBuilder();
            if (i < line.length() && line.charAt(i) == '"') {
                i++;
                while (true) {
                    if (i == line.length()) throw new IllegalArgumentException("Unclosed quoted field.");
                    char current = line.charAt(i++);
                    if (current == '"') {
                        if (i == line.length() || line.charAt(i) != '"') break;
                        i++;
                    }
                    value.append(current);
                }
            } else {
                while (i < line.length() && line.charAt(i) != ',') {
                    if (line.charAt(i) == '"') throw new IllegalArgumentException("Unexpected quote.");
                    value.append(line.charAt(i++));
                }
            }
            fields.add(value.toString());
            if (i == line.length()) return fields;
            if (line.charAt(i++) != ',') throw new IllegalArgumentException("Expected a comma after a quote.");
        }
    }
}
