package com.scar.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "students")
@PrimaryKeyJoinColumn(name = "user_id", referencedColumnName = "user_id")
@DiscriminatorValue("STUDENT")
public class Student extends Person{
    @Column(name = "major", nullable = false, length = 120)
    private String major;

    @Column(name = "academic_year", nullable = false)
    private int year;

    protected Student() {
    }

    public Student(String firstName, String middleName, String lastName, LocalDate birth, String email, String userID, int year, String major){
        super(firstName, middleName, lastName, birth, email, userID);
        this.year = year;
        this.major = major;
    }

    public int getYear() {
        return year;
    }

    public String getMajor() {
        return major;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public void setMajor(String major) {
        this.major = major;
    }
}
