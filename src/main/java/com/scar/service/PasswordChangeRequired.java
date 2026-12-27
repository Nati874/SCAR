package com.scar.service;

/** Correct temporary credentials do not establish a session. */
public final class PasswordChangeRequired extends SecurityException {
    public PasswordChangeRequired() {
        super("Choose a new password before signing in.");
    }
}
