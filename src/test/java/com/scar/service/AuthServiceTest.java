package com.scar.service;

import com.scar.model.AccountCredential;
import com.scar.model.Action;
import com.scar.model.Admin;
import com.scar.model.Person;
import com.scar.model.Student;
import com.scar.repository.AccountCredentialRepository;
import com.scar.repository.PersonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    private PersonRepository personRepository;
    private AccountCredentialRepository credentialRepository;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        personRepository = mock(PersonRepository.class);
        credentialRepository = mock(AccountCredentialRepository.class);
        authService = new AuthService(personRepository, credentialRepository);
    }

    @Test
    void registrationStoresNormalizedEmailAndOnlyPasswordHash() {
        Student student = student("  Student@Example.edu  ", "STU-1");
        when(personRepository.existsByEmailIgnoreCase("student@example.edu")).thenReturn(false);
        when(personRepository.existsById("STU-1")).thenReturn(false);
        when(personRepository.save(student)).thenReturn(student);
        when(credentialRepository.save(any(AccountCredential.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Person registered = authService.registerUser(student, "correct horse battery");

        assertEquals("student@example.edu", registered.getEmail());
        var savedCredential = org.mockito.ArgumentCaptor.forClass(AccountCredential.class);
        verify(credentialRepository).save(savedCredential.capture());
        assertTrue(savedCredential.getValue().getPasswordHash().startsWith("pbkdf2-sha256$"));
        assertFalse(savedCredential.getValue().getPasswordHash().contains("correct horse battery"));
    }

    @Test
    void loginReturnsUserOnlyForMatchingPassword() {
        Student student = student("student@example.edu", "STU-2");
        PasswordHasher hasher = new PasswordHasher();
        AccountCredential credential = new AccountCredential(
                student, hasher.hash("correct horse battery".toCharArray()));
        when(personRepository.findByEmailIgnoreCase("student@example.edu"))
                .thenReturn(Optional.of(student));
        when(credentialRepository.findById("STU-2")).thenReturn(Optional.of(credential));

        assertEquals(student, authService.login(" STUDENT@example.edu ", "correct horse battery"));
        assertThrows(AuthenticationException.class,
                () -> authService.login("student@example.edu", "incorrect password"));
        assertThrows(AuthenticationException.class,
                () -> authService.login("missing@example.edu", "incorrect password"));
    }

    @Test
    void passwordChangeRequiresCurrentPasswordAndStoresOnlyNewHash() {
        Student student = student("student@example.edu", "STU-PW");
        PasswordHasher hasher = new PasswordHasher();
        AccountCredential credential = new AccountCredential(
                student, hasher.hash("current password".toCharArray()));
        when(personRepository.findByEmailIgnoreCase("student@example.edu"))
                .thenReturn(Optional.of(student));
        when(credentialRepository.findById("STU-PW")).thenReturn(Optional.of(credential));
        when(personRepository.findById("STU-PW")).thenReturn(Optional.of(student));
        when(credentialRepository.save(any(AccountCredential.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        char[] currentPassword = "current password".toCharArray();
        char[] newPassword = "a new secure password".toCharArray();
        authService.changePassword("student@example.edu", currentPassword, newPassword);

        assertTrue(hasher.matches("a new secure password".toCharArray(),
                credential.getPasswordHash()));
        assertFalse(hasher.matches("current password".toCharArray(),
                credential.getPasswordHash()));
        assertTrue(allCleared(currentPassword));
        assertTrue(allCleared(newPassword));

        assertThrows(AuthenticationException.class, () -> authService.changePassword(
                "student@example.edu",
                "incorrect current password".toCharArray(),
                "another secure password".toCharArray()));
    }

    @Test
    void administratorCanResetPasswordButStudentsCannot() {
        Admin administrator = new Admin(
                "Sample", null, "Admin", null, "admin@example.edu", "ADM-PW");
        Student target = student("student@example.edu", "STU-TARGET");
        PasswordHasher hasher = new PasswordHasher();
        AccountCredential administratorCredential = new AccountCredential(
                administrator, hasher.hash("administrator password".toCharArray()));
        AccountCredential targetCredential = new AccountCredential(
                target, hasher.hash("old target password".toCharArray()));
        when(personRepository.findByEmailIgnoreCase("admin@example.edu"))
                .thenReturn(Optional.of(administrator));
        when(personRepository.findById("ADM-PW")).thenReturn(Optional.of(administrator));
        when(personRepository.findByEmailIgnoreCase("student@example.edu"))
                .thenReturn(Optional.of(target));
        when(credentialRepository.findById("ADM-PW"))
                .thenReturn(Optional.of(administratorCredential));
        when(credentialRepository.findById("STU-TARGET")).thenReturn(Optional.of(targetCredential));
        when(credentialRepository.save(any(AccountCredential.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        authService.adminResetPassword(
                "admin@example.edu",
                "administrator password".toCharArray(),
                "student@example.edu",
                "temporary secure password".toCharArray());

        assertTrue(hasher.matches("temporary secure password".toCharArray(),
                targetCredential.getPasswordHash()));

        Student student = student("student@example.edu", "STU-REQUESTER");
        AccountCredential studentCredential = new AccountCredential(
                student, hasher.hash("student password".toCharArray()));
        when(personRepository.findByEmailIgnoreCase("student@example.edu"))
                .thenReturn(Optional.of(student));
        when(personRepository.findById("STU-REQUESTER")).thenReturn(Optional.of(student));
        when(credentialRepository.findById("STU-REQUESTER"))
                .thenReturn(Optional.of(studentCredential));

        assertThrows(SecurityException.class, () -> authService.adminResetPassword(
                "student@example.edu",
                "student password".toCharArray(),
                "student@example.edu",
                "unauthorized reset password".toCharArray()));
        assertTrue(hasher.matches("temporary secure password".toCharArray(),
                targetCredential.getPasswordHash()));
    }

    @Test
    void administratorOnlyPermissionsAreDerivedFromPersistedRole() {
        Admin claimedAdmin = new Admin(
                "Sample", null, "Admin", null, "admin@example.edu", "ADM-1");
        Student persistedStudent = student("admin@example.edu", "ADM-1");
        when(personRepository.findById("ADM-1")).thenReturn(Optional.of(persistedStudent));

        assertFalse(authService.hasPermission(claimedAdmin, Action.ADD_ROOM));
        assertFalse(authService.hasPermission(persistedStudent, Action.ADD_ROOM));
        assertTrue(authService.hasPermission(persistedStudent, Action.RESERVE_RESOURCE));
        assertTrue(authService.hasPermission(persistedStudent, Action.VIEW_OWN_RESERVATIONS));
        assertTrue(authService.hasPermission(persistedStudent, Action.SUBMIT_FAULT_REPORT));
        assertTrue(authService.hasPermission(persistedStudent, Action.VIEW_OWN_FAULT_REPORTS));
        assertFalse(authService.hasPermission(persistedStudent, Action.MANAGE_FAULT_REPORTS));
        assertFalse(authService.hasPermission(persistedStudent, Action.VIEW_RESERVATION_HISTORY));
        assertFalse(authService.hasPermission(persistedStudent, "madeUpAction"));
    }

    private boolean allCleared(char[] value) {
        for (char character : value) {
            if (character != '\0') {
                return false;
            }
        }
        return true;
    }

    @Test
    void registrationRejectsWeakPasswordsAndSelfRegistrationForPrivilegedRoles() {
        assertThrows(IllegalArgumentException.class,
                () -> authService.registerUser(student("student@example.edu", "STU-3"), "short"));
        assertThrows(SecurityException.class,
                () -> authService.registerUser(
                        new Admin("Sample", null, "Admin", null, "admin@example.edu", "ADM-3"),
                        "correct horse battery"));
    }

    private Student student(String email, String userId) {
        return new Student("Sample", null, "Student", LocalDate.of(2004, 1, 1),
                email, userId, 2, "Computer Science");
    }
}
