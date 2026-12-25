package com.scar;

import com.scar.repository.FaultReportRepository;
import com.scar.service.AuthService;
import com.scar.service.FacilityService;
import com.scar.service.ReservationAnalyticsService;
import com.scar.service.ReservationAuditService;
import com.scar.service.ReservationService;
import com.scar.service.UserSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:scar_application_test",
                "spring.datasource.driverClassName=org.h2.Driver",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.jpa.show-sql=false",
                "spring.sql.init.mode=never"
        }
)
class ScarApplicationTest {
    @Autowired
    private AuthService authService;

    @Autowired
    private FacilityService facilityService;

    @Autowired
    private FaultReportRepository faultReportRepository;

    @Autowired
    private UserSession userSession;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ReservationAuditService reservationAuditService;

    @Autowired
    private ReservationAnalyticsService reservationAnalyticsService;

    @Test
    void applicationStartsWithBackendServicesAndRepositories() {
        assertNotNull(authService);
        assertNotNull(facilityService);
        assertNotNull(faultReportRepository);
        assertNotNull(userSession);
        assertNotNull(reservationService);
        assertNotNull(reservationAuditService);
        assertNotNull(reservationAnalyticsService);
    }
}
