package com.scar.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminHistoryTest {
    @Test
    void csvQuotesNamesAndTreatsSpreadsheetFormulasAsText() {
        assertEquals("\"A, B\",\"West \"\"Lab\"\"\",\"'=1+1\",\"\"",
                AdminHistory.csv("A, B", "West \"Lab\"", "=1+1", null));
    }
}
