package com.scar;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:scar_legacy_profile;DB_CLOSE_DELAY=-1",
                "spring.flyway.enabled=false",
                "spring.jpa.hibernate.ddl-auto=none"
        }
)
@ActiveProfiles("legacy-db-baseline")
class LegacyDbBaselineProfileTest {
    @Autowired
    private Environment environment;

    @Test
    void legacyBaselineProfileIncludesLocalDatabaseConfiguration() {
        assertTrue(Arrays.asList(environment.getActiveProfiles()).contains("local"));
        assertEquals("sa", environment.getProperty("spring.datasource.username"));
        assertEquals("true", environment.getProperty("spring.flyway.baseline-on-migrate"));
        assertEquals("1", environment.getProperty("spring.flyway.baseline-version"));
    }
}
