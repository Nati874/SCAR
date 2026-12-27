package com.scar.service;

import com.scar.model.Student;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class StudentProfileTest {
    @Autowired private AuthService auth;

    private Student register(String id) {
        Student student = new Student("First", null, "Last", null, id + "@example.edu", id, 2, "IT");
        return (Student) auth.registerUser(student, "test profile password");
    }

    @Test
    void changesSurviveSignInAndKeepStudentIdentity() {
        Student actor = register("profile-update");
        char[] password = "test profile password".toCharArray();
        auth.updateStudentProfile(actor, "  New ", " Name ", " CHANGED@example.edu ", password);
        assertArrayEquals(new char[password.length], password);
        assertThrows(AuthenticationException.class, () -> auth.login(actor.getEmail(), "test profile password"));
        Student reloaded = (Student) auth.login("changed@example.edu", "test profile password");
        assertEquals("New", reloaded.getFirstName());
        assertEquals("Name", reloaded.getLastName());
        assertEquals(actor.getUserID(), reloaded.getUserID());
        assertEquals(actor.getMajor(), reloaded.getMajor());
    }

    @Test
    void rejectsInvalidInputDuplicateEmailAndWrongPassword() {
        Student actor = register("profile-validation");
        Student other = register("profile-existing");
        char[] invalid = "incorrect password".toCharArray();
        assertThrows(AuthenticationException.class, () ->
                auth.updateStudentProfile(actor, "New", "Name", actor.getEmail(), invalid));
        assertArrayEquals(new char[invalid.length], invalid);
        assertThrows(IllegalArgumentException.class, () -> auth.updateStudentProfile(
                actor, "New", "Name", other.getEmail(), "test profile password".toCharArray()));
        assertThrows(IllegalArgumentException.class, () -> auth.updateStudentProfile(
                actor, "", "Name", "invalid", "test profile password".toCharArray()));
        assertEquals("First", auth.login(actor.getEmail(), "test profile password").getFirstName());
    }
}
