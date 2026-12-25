package com.scar;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:scar_local_profile;DB_CLOSE_DELAY=-1"
)
@ActiveProfiles("local")
class LocalProfileTest {
    @Autowired
    private Environment environment;

    @Test
    void localProfileUsesSafeLocalDefaults() {
        assertEquals("sa", environment.getProperty("spring.datasource.username"));
        assertEquals("never", environment.getProperty("spring.sql.init.mode"));
        assertEquals("false", environment.getProperty("spring.jpa.show-sql"));
        assertEquals("false", environment.getProperty("spring.h2.console.enabled"));
        assertEquals("none", environment.getProperty("spring.main.web-application-type"));
    }
}
