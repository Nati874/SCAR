package com.scar.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FaultReportTest {
    private final Student reporter = new Student(
            "Test", null, "Reporter", LocalDate.of(2000, 1, 1),
            "fault@example.edu", "STU-FAULT", 2, "Computing");
    private final Laboratory room = new Laboratory("Test laboratory", "Block A");
    private final Equipment equipment =
            new Equipment("Workstation", "Model X", "COMPUTER", true, LocalDate.of(2025, 1, 1));

    @Test
    void requiresExactlyOneResourceAndNonblankDetails() {
        assertThrows(IllegalArgumentException.class,
                () -> new FaultReport(reporter, null, null, "No target"));
        assertThrows(IllegalArgumentException.class,
                () -> new FaultReport(reporter, room, equipment, "Two targets"));
        assertThrows(IllegalArgumentException.class,
                () -> new FaultReport(reporter, room, null, "   "));
    }

    @Test
    void enforcesOpenInProgressResolvedLifecycle() {
        FaultReport report = new FaultReport(reporter, room, null, "Broken light");
        assertEquals(FaultReportStatus.OPEN, report.getStatus());

        report.startWork();
        assertEquals(FaultReportStatus.IN_PROGRESS, report.getStatus());
        report.resolve();
        assertEquals(FaultReportStatus.RESOLVED, report.getStatus());
        assertThrows(IllegalStateException.class, report::startWork);
        assertThrows(IllegalStateException.class, report::resolve);
    }
}
