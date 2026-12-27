package com.scar.service;

import com.scar.model.Admin;
import com.scar.model.Instructor;
import com.scar.model.Student;
import com.scar.repository.PersonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:accounts;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class AdminAccountsTest {
    @Autowired AdminAccounts accounts;
    @Autowired PersonRepository people;
    @Autowired AuthService auth;

    @Test
    void mixedImportIsAtomicAndTemporaryCredentialsCannotOpenASession(@TempDir Path dir) throws Exception {
        var owner = people.save(new Admin("Admin", null, "Owner", null, "root@example.test", "ROOT"));
        var admin = (Admin) auth.registerUser(new Admin("Alex", null, "Test", null, "admin@example.test", "A"),
                "admin credential", owner);
        var file = dir.resolve("accounts.csv");
        String header = "\uFEFF" + AdminAccounts.HEADER + "\r\n";
        String student = "Student,S,Ada,Test,s@example.test,2,\"Science, Data\",\"temp,student password\"\r\n";
        Files.writeString(file, header + student + "Instructor,I,John,Test,S@example.test,,,instructor secret");
        var error = assertThrows(IllegalArgumentException.class, () -> accounts.importCsv(admin, file));
        assertTrue(error.getMessage().contains("row 3"));
        assertFalse(people.existsById("S"));
        Files.writeString(file, header + student + "Instructor,I,John,Test,i@example.test,,,instructor secret");
        assertEquals(2, accounts.importCsv(admin, file));
        assertEquals(2, accounts.directory(admin).stream().filter(a -> a.state().equals("Temporary password")).count());
        var user = (Student) people.findById("S").orElseThrow();
        assertEquals("Science, Data", user.getMajor());
        assertThrows(SecurityException.class, () -> accounts.directory(user));
        assertThrows(SecurityException.class, () -> accounts.importCsv(user, file));
        assertThrows(AuthenticationException.class, () -> auth.login(user.getEmail(), "invalid password"));
        assertThrows(PasswordChangeRequired.class, () -> auth.login(user.getEmail(), "temp,student password"));
        assertThrows(PasswordChangeRequired.class, () -> auth.updateStudentProfile(user, "New", "Name",
                user.getEmail(), "temp,student password".toCharArray()));
        assertThrows(PasswordChangeRequired.class, () -> auth.login("i@example.test", "instructor secret"));
        assertThrows(IllegalArgumentException.class, () -> auth.changePassword("i@example.test",
                "instructor secret".toCharArray(), "instructor secret".toCharArray()));
        auth.changePassword("i@example.test", "instructor secret".toCharArray(), "replacement secret".toCharArray());
        assertThrows(AuthenticationException.class, () -> auth.login("i@example.test", "instructor secret"));
        assertInstanceOf(Instructor.class, auth.login("i@example.test", "replacement secret"));
        auth.adminResetPassword(admin.getEmail(), "admin credential".toCharArray(),
                "i@example.test", "new temporary password".toCharArray());
        assertThrows(PasswordChangeRequired.class, () -> auth.login("i@example.test", "new temporary password"));
    }
}
