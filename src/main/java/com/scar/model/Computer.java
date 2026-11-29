package com.scar.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;

@Entity
@DiscriminatorValue("COMPUTER")
public class Computer extends Equipment {
    protected Computer() {
    }

    public Computer(String name, String model, boolean functional, LocalDate importDate) {
        super(name, model, "COMPUTER", functional, importDate);
    }
}
