package com.scar.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("LECTURE_ROOM")
public class LectureRoom extends Room {
    protected LectureRoom() {
    }

    public LectureRoom(String name, String block) {
        super(name, block);
    }
}
