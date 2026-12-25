package com.scar;

import com.scar.repository.FaultReportRepository;
import com.scar.service.AuthService;
import com.scar.service.FacilityService;
import com.scar.service.FaultReportService;
import com.scar.service.ReservationAnalyticsService;
import com.scar.service.ReservationAuditService;
import com.scar.service.ReservationService;
import com.scar.service.UserSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
class ScarApplicationTest {
    @Autowired
    private AuthService authService;

    @Autowired
    private FacilityService facilityService;

    @Autowired
    private FaultReportRepository faultReportRepository;

    @Autowired
    private FaultReportService faultReportService;

    @Autowired
    private UserSession userSession;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ReservationAuditService reservationAuditService;

    @Autowired
    private ReservationAnalyticsService reservationAnalyticsService;

    @Autowired
    private Environment environment;

    @Test
    void applicationStartsWithBackendServicesAndRepositories() {
        assertNotNull(authService);
        assertNotNull(facilityService);
        assertNotNull(faultReportRepository);
        assertNotNull(faultReportService);
        assertNotNull(userSession);
        assertNotNull(reservationService);
        assertNotNull(reservationAuditService);
        assertNotNull(reservationAnalyticsService);
        assertEquals("jdbc:h2:mem:scar_test;DB_CLOSE_DELAY=-1",
                environment.getProperty("spring.datasource.url"));
        assertEquals("never", environment.getProperty("spring.sql.init.mode"));
        assertEquals("false", environment.getProperty("spring.h2.console.enabled"));
        assertEquals("none", environment.getProperty("spring.main.web-application-type"));
    }
}
