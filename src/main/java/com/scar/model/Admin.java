package com.scar.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "admins")
@PrimaryKeyJoinColumn(name = "user_id", referencedColumnName = "user_id")
@DiscriminatorValue("ADMIN")
public class Admin extends Person {
    protected Admin() {
    }

    public Admin(String firstName, String middleName, String lastName,
                 java.time.LocalDate birth, String email, String userID) {
        super(firstName, middleName, lastName, birth, email, userID);
    }
}
