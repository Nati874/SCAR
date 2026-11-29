package com.scar.model;

import java.time.LocalDateTime;

public record TimeSlot(LocalDateTime start, LocalDateTime end) {
    public TimeSlot {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("Time slot must have a start before its end");
        }
    }
}
