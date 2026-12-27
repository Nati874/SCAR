package com.scar.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "account_credentials")
public class AccountCredential {
    @Id
    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private Person person;

    @Column(name = "password_hash", nullable = false, length = 256)
    private String passwordHash;

    protected AccountCredential() {
    }

    public AccountCredential(Person person, String passwordHash) {
        this.person = person;
        this.passwordHash = passwordHash;
    }

    public String getUserId() {
        return userId;
    }

    public Person getPerson() {
        return person;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank() || passwordHash.length() > 256) {
            throw new IllegalArgumentException("A valid password hash is required");
        }
        this.passwordHash = passwordHash;
    }
}
