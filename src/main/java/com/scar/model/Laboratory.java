package com.scar.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
@DiscriminatorValue("LABORATORY")
public class Laboratory extends Room {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_instructor_id")
    private Instructor assignedInstructor;

    protected Laboratory() {
    }

    public Laboratory(String name, String block) {
        super(name, block);
    }

    public Instructor getAssignedInstructor() {
        return assignedInstructor;
    }

    public void assignInstructor(Instructor instructor) {
        this.assignedInstructor = instructor;
    }

    public void clearInstructor() {
        assignedInstructor = null;
    }
}
