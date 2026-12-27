package com.scar.service;

import com.scar.model.Action;
import com.scar.model.Admin;
import com.scar.model.Instructor;
import com.scar.model.Student;
import com.scar.repository.PersonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.Period;

import static org.junit.jupiter.api.Assertions.*;

// Run separately from the builder to verify persisted logins on the disposable staging database.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:file:./data/scar-sample-stage;IFEXISTS=TRUE")
@ActiveProfiles("test")
@EnabledIfSystemProperty(named = "scar.verifySample", matches = "true")
class SampleLoginIT {
    @Autowired PersonRepository people;
    @Autowired AuthService auth;
    @Autowired AdminAccounts accounts;

    @Test
    void verifyStagedAccountsWithoutChangingTheirPasswords() {
        int admins = 0, teachers = 0, students = 0;
        for (var person : people.findAll()) {
            String email = person.getEmail();
            assertTrue(email.endsWith("@scar.example"));
            assertNotNull(person.getBirth());
            assertTrue(Period.between(person.getBirth(), LocalDate.now()).getYears() >= 18);
            if (person instanceof Admin) {
                admins++;
                var verified = auth.login(email, person.getUserID());
                assertInstanceOf(Admin.class, verified);
                assertTrue(person.getUserID().equals(verified.getUserID()));
                assertTrue(auth.hasPermission(verified, Action.REGISTER_USER));
                assertTrue(auth.hasPermission(verified, Action.VIEW_RESERVATION_HISTORY));
                assertEquals(106, accounts.directory(verified).size());
            } else {
                if (person instanceof Instructor) teachers++;
                else {
                    assertInstanceOf(Student.class, person);
                    students++;
                }
                assertThrows(PasswordChangeRequired.class, () -> auth.login(email, person.getUserID()));
                assertFalse(auth.hasPermission(person, Action.REGISTER_USER));
                assertFalse(auth.hasPermission(person, Action.VIEW_RESERVATION_HISTORY));
            }
        }
        assertEquals(6, admins);
        assertEquals(20, teachers);
        assertEquals(80, students);
    }
}
