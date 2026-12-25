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
        if (email == null || password == null || password.length() > 1024) {
            char[] suppliedPassword = (password == null || password.length() > 1024
                    ? "" : password).toCharArray();
            try {
                passwordHasher.matches(suppliedPassword, null);
            } finally {
                Arrays.fill(suppliedPassword, '\0');
            }
            throw new AuthenticationException();
        }

        String normalizedEmail = normalizeEmail(email);
        Person person = personRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        AccountCredential credential = person == null
                ? null
                : credentialRepository.findById(person.getUserID()).orElse(null);
        String encodedPassword = credential == null ? null : credential.getPasswordHash();
        char[] suppliedPassword = password.toCharArray();
        boolean passwordMatches;
        try {
            passwordMatches = passwordHasher.matches(suppliedPassword, encodedPassword);
        } finally {
            Arrays.fill(suppliedPassword, '\0');
        }
        if (!passwordMatches) {
            throw new AuthenticationException();
        }
        return person;
    }

    @Transactional
    public Person registerUser(Person person, String password) {
        return registerUser(person, password, null);
    }

    @Transactional
    public Person registerUser(Person person, String password, Person requestingUser) {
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
        credentialRepository.save(new AccountCredential(savedPerson, passwordHash));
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
        if (user == null || action == null) {
            return false;
        }
        Person persistedUser = user.getUserID() == null
                ? null
                : personRepository.findById(user.getUserID()).orElse(null);
        if (persistedUser == null) {
            return false;
        }
        for (Map.Entry<Class<?>, Set<Action>> role : ROLE_PERMISSIONS.entrySet()) {
            if (role.getKey().isInstance(persistedUser)) {
                return role.getValue().contains(action);
            }
        }
        return false;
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
        if (password == null || password.length() < 12 || password.length() > 1024) {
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
