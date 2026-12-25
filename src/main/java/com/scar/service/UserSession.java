package com.scar.service;

import com.scar.model.Person;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserSession {
    private Person currentUser;

    public synchronized void signIn(Person person) {
        if (person == null || person.getUserID() == null || person.getUserID().isBlank()) {
            throw new IllegalArgumentException("A persisted user is required");
        }
        currentUser = person;
    }

    public synchronized Optional<Person> currentUser() {
        return Optional.ofNullable(currentUser);
    }

    public synchronized boolean isSignedIn() {
        return currentUser != null;
    }

    public synchronized void signOut() {
        currentUser = null;
    }
}
