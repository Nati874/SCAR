package com.scar.service;

import com.scar.model.Student;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserSessionTest {
    @Test
    void signInStoresCurrentUserAndSignOutClearsIt() {
        UserSession session = new UserSession();
        Student student = new Student(
                "Test", null, "Student", null, "student@example.edu", "STU-SESSION", 1, "Computing");

        assertFalse(session.isSignedIn());
        session.signIn(student);
        assertTrue(session.isSignedIn());
        assertEquals(student, session.currentUser().orElseThrow());

        session.signOut();
        assertFalse(session.isSignedIn());
        assertTrue(session.currentUser().isEmpty());
    }

    @Test
    void signInRequiresAUserWithAnId() {
        UserSession session = new UserSession();

        assertThrows(IllegalArgumentException.class, () -> session.signIn(null));
        assertThrows(IllegalArgumentException.class,
                () -> session.signIn(new Student(
                        "Test", null, "Student", null, "student@example.edu", " ", 1, "Computing")));
    }
}
