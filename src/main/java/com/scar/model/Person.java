package com.scar.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

@Entity
@Table(name = "people", uniqueConstraints = {
        @UniqueConstraint(name = "uk_people_email", columnNames = "email")
})
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "person_type", length = 20)
public abstract class Person {
    @Column(name = "first_name", nullable = false, length = 100)
    protected String firstName;

    @Column(name = "middle_name", length = 100)
    protected String middleName;

    @Column(name = "last_name", nullable = false, length = 100)
    protected String lastName;

    @Column(name = "birth_date")
    protected LocalDate birth;

    @Column(name = "email", nullable = false, length = 254)
    protected String email;

    @Id
    @Column(name = "user_id", nullable = false, length = 64)
    protected String userID;

    protected Person() {
    }

    public Person(String firstName, String middleName, String lastName, LocalDate birth, String email, String userID){
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.birth = birth;
        this.email = email;
        this.userID = userID;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public LocalDate getBirth() {
        return birth;
    }

    public String getUserID() {
        return userID;
    }

    public void setBirth(LocalDate birth) {
        this.birth = birth;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public void setMiddleName(String middleName) {
        this.middleName = middleName;
    }

    public void setUserID(String userID) {
        this.userID = userID;
    }

}
