package com.scar.service;

public record ReservationAnalytics(
        long totalBookings,
        long reserved,
        long checkedIn,
        long checkedOut,
        long cancelled,
        long roomBookings,
        long equipmentBookings) {
}
