package com.scar.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "instructors")
@PrimaryKeyJoinColumn(name = "user_id", referencedColumnName = "user_id")
@DiscriminatorValue("INSTRUCTOR")
public class Instructor extends Person {
    protected Instructor() {
    }

    public Instructor(String firstName, String middleName, String lastName,
                      java.time.LocalDate birth, String email, String userID) {
        super(firstName, middleName, lastName, birth, email, userID);
    }
}
