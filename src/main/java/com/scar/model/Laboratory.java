package com.scar.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("LABORATORY")
public class Laboratory extends Room {
    protected Laboratory() {
    }

    public Laboratory(String name, String block) {
        super(name, block);
    }
}
