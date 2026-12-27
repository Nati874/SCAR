package com.scar.service;

import com.scar.model.Action;
import com.scar.model.Admin;
import com.scar.model.AccountCredential;
import com.scar.model.Instructor;
import com.scar.model.Person;
import com.scar.model.Student;
import com.scar.repository.AccountCredentialRepository;
import com.scar.repository.PersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AuthService {
    private static final Map<Class<?>, Set<Action>> ROLE_PERMISSIONS = Map.of(
            Student.class, Set.of(
                    Action.VIEW_AVAILABLE_ROOMS, Action.RESERVE_RESOURCE, Action.VIEW_OWN_RESERVATIONS,
                    Action.SUBMIT_FAULT_REPORT, Action.VIEW_OWN_FAULT_REPORTS),
            Instructor.class, Set.of(
                    Action.VIEW_AVAILABLE_ROOMS, Action.RESERVE_RESOURCE, Action.VIEW_OWN_RESERVATIONS,
                    Action.SUBMIT_FAULT_REPORT, Action.VIEW_OWN_FAULT_REPORTS),
            Admin.class, Set.of(Action.values())
    );

    private final PersonRepository personRepository;
    private final AccountCredentialRepository credentialRepository;
    private final PasswordHasher passwordHasher = new PasswordHasher();

    public AuthService(PersonRepository personRepository,
                       AccountCredentialRepository credentialRepository) {
        this.personRepository = personRepository;
        this.credentialRepository = credentialRepository;
    }

    @Transactional(readOnly = true)
    public Person login(String email, String password) {
        if (password == null || password.length() > 1024) {
            consumeInvalidPassword(password == null ? new char[0] : password.toCharArray());
            throw new AuthenticationException();
        }

        char[] suppliedPassword = password.toCharArray();
        try {
            return authenticate(email, suppliedPassword);
        } finally {
            clearPassword(suppliedPassword);
        }
    }

    @Transactional
    public Student updateStudentProfile(Student actor, String firstName, String lastName,
                                        String email, char[] currentPassword) {
        try {
            if (actor == null || actor.getUserID() == null) {
                throw new SecurityException("Sign in as a student to edit your profile");
            }
            if (firstName == null || firstName.isBlank() || firstName.strip().length() > 100
                    || lastName == null || lastName.isBlank() || lastName.strip().length() > 100) {
                throw new IllegalArgumentException("Enter a first and last name of up to 100 characters each.");
            }
            String address = email == null ? "" : normalizeEmail(email);
            if (address.length() > 254 || !address.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                throw new IllegalArgumentException("Enter a valid email address.");
            }
            Person verified = authenticate(actor.getEmail(), currentPassword);
            if (!(verified instanceof Student student) || !actor.getUserID().equals(student.getUserID())) {
                throw new AuthenticationException();
            }
            if (!address.equalsIgnoreCase(student.getEmail()) && personRepository.existsByEmailIgnoreCase(address)) {
                throw new IllegalArgumentException("That email is already registered.");
            }
            student.setFirstName(firstName.strip());
            student.setLastName(lastName.strip());
            student.setEmail(address);
            return personRepository.save(student);
        } finally {
            clearPassword(currentPassword);
        }
    }

    @Transactional
    public void changePassword(String email, char[] currentPassword, char[] newPassword) {
        try {
            validatePassword(newPassword);
            Person person = verifyCredentials(email, currentPassword, true);
            if (Arrays.equals(currentPassword, newPassword)) {
                throw new IllegalArgumentException("Choose a password different from your current password.");
            }
            AccountCredential credential = credentialRepository.findById(person.getUserID())
                    .orElseThrow(() -> new IllegalStateException(
                            "Authenticated account credentials were not found"));
            credential.setMustChangePassword(false);
            credential.setPasswordHash(passwordHasher.hash(newPassword));
            credentialRepository.save(credential);
        } finally {
            clearPassword(currentPassword);
            clearPassword(newPassword);
        }
    }

    @Transactional
    public void adminResetPassword(String administratorEmail, char[] administratorPassword,
                                   String targetEmail, char[] newPassword) {
        try {
            validatePassword(newPassword);
            Person administrator = authenticate(administratorEmail, administratorPassword);
            if (!hasPermission(administrator, Action.RESET_USER_PASSWORD)) {
                throw new SecurityException("An administrator account is required to reset passwords");
            }
            if (targetEmail == null || !targetEmail.trim()
                    .matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                throw new IllegalArgumentException("A valid account email is required");
            }
            Person target = personRepository.findByEmailIgnoreCase(normalizeEmail(targetEmail))
                    .orElseThrow(() -> new IllegalArgumentException("The account was not found"));
            AccountCredential credential = credentialRepository.findById(target.getUserID())
                    .orElseThrow(() -> new IllegalStateException(
                            "Account credentials were not found"));
            credential.setMustChangePassword(true);
            credential.setPasswordHash(passwordHasher.hash(newPassword));
            credentialRepository.save(credential);
        } finally {
            clearPassword(administratorPassword);
            clearPassword(newPassword);
        }
    }

    public Set<Action> permissionsFor(Person user) {
        if (user == null || user.getUserID() == null || user.getUserID().isBlank()) {
            return Set.of();
        }
        Person persistedUser = personRepository.findById(user.getUserID()).orElse(null);
        if (persistedUser == null) {
            return Set.of();
        }
        for (Map.Entry<Class<?>, Set<Action>> role : ROLE_PERMISSIONS.entrySet()) {
            if (role.getKey().isInstance(persistedUser)) {
                return role.getValue();
            }
        }
        return Set.of();
    }

    private Person authenticate(String email, char[] suppliedPassword) {
        return verifyCredentials(email, suppliedPassword, false);
    }

    private Person verifyCredentials(String email, char[] suppliedPassword, boolean changingPassword) {
        if (email == null || suppliedPassword == null || suppliedPassword.length > 1024) {
            consumeInvalidPassword(suppliedPassword == null ? new char[0] : suppliedPassword);
            throw new AuthenticationException();
        }

        String normalizedEmail = normalizeEmail(email);
        Person person = personRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        AccountCredential credential = person == null
                ? null
                : credentialRepository.findById(person.getUserID()).orElse(null);
        String encodedPassword = credential == null ? null : credential.getPasswordHash();
        if (!passwordHasher.matches(suppliedPassword, encodedPassword) || credential == null) {
            throw new AuthenticationException();
        }
        if (!changingPassword && credential.isMustChangePassword()) {
            throw new PasswordChangeRequired();
        }
        return person;
    }

    private void validatePassword(char[] password) {
        if (password == null || password.length < 12 || password.length > 1024
                || java.nio.CharBuffer.wrap(password).chars().allMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException(
                    "Password must contain between 12 and 1024 characters");
        }
    }

    private void consumeInvalidPassword(char[] password) {
        try {
            passwordHasher.matches(password, null);
        } finally {
            clearPassword(password);
        }
    }

    private void clearPassword(char[] password) {
        if (password != null) {
            Arrays.fill(password, '\0');
        }
    }

    @Transactional
    public Person registerUser(Person person, String password) {
        return registerUser(person, password, null);
    }

    @Transactional
    public Person registerUser(Person person, String password, Person requestingUser) {
        return register(person, password, requestingUser, false);
    }

    @Transactional
    public void provision(Person actor, Person person, String temporaryPassword) {
        if (!hasPermission(actor, Action.REGISTER_USER)) {
            throw new SecurityException("Only administrators can provision accounts.");
        }
        if (!(person instanceof Student || person instanceof Instructor)) {
            throw new IllegalArgumentException("Choose Student or Instructor.");
        }
        register(person, temporaryPassword, actor, true);
    }

    private Person register(Person person, String password, Person requestingUser, boolean temporary) {
        validateRegistration(person, password);
        if (!(person instanceof Student) && !hasPermission(requestingUser, Action.REGISTER_USER)) {
            throw new SecurityException("Only an administrator can register instructors or administrators");
        }

        person.setEmail(normalizeEmail(person.getEmail()));
        if (personRepository.existsByEmailIgnoreCase(person.getEmail())) {
            throw new IllegalArgumentException("An account with that email already exists");
        }
        if (personRepository.existsById(person.getUserID())) {
            throw new IllegalArgumentException("An account with that user ID already exists");
        }

        Person savedPerson = personRepository.save(person);
        char[] rawPassword = password.toCharArray();
        String passwordHash;
        try {
            passwordHash = passwordHasher.hash(rawPassword);
        } finally {
            Arrays.fill(rawPassword, '\0');
        }
        var credential = new AccountCredential(savedPerson, passwordHash);
        credential.setMustChangePassword(temporary);
        credentialRepository.save(credential);
        return savedPerson;
    }

    public boolean hasPermission(Person user, String action) {
        if (action == null || action.isBlank()) {
            return false;
        }
        try {
            String normalizedAction = action.trim()
                    .replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                    .replace('-', '_')
                    .replace(' ', '_')
                    .toUpperCase(Locale.ROOT);
            return hasPermission(user, Action.valueOf(normalizedAction));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public boolean hasPermission(Person user, Action action) {
        return action != null && permissionsFor(user).contains(action);
    }

    private void validateRegistration(Person person, String password) {
        if (person == null) {
            throw new IllegalArgumentException("Person details are required");
        }
        if (person.getEmail() == null || normalizeEmail(person.getEmail()).isBlank()
                || !normalizeEmail(person.getEmail()).matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("A valid email address is required");
        }
        if (person.getUserID() == null || person.getUserID().isBlank()) {
            throw new IllegalArgumentException("A user ID is required");
        }
        if (person.getFirstName() == null || person.getFirstName().isBlank()
                || person.getLastName() == null || person.getLastName().isBlank()) {
            throw new IllegalArgumentException("First and last names are required");
        }
        if (password == null || password.isBlank() || password.length() < 12 || password.length() > 1024) {
            throw new IllegalArgumentException("Password must contain between 12 and 1024 characters");
        }
        if (!(person instanceof Student || person instanceof Instructor || person instanceof Admin)) {
            throw new IllegalArgumentException("Unsupported person role");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
