package com.scar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.WebApplicationType;

@SpringBootApplication
public class ScarApplication {
    public ScarApplication() {
    }

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(ScarApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.run(args);
    }
}
