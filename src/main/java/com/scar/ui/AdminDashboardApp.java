package com.scar.ui;

import com.scar.ScarApplication;
import com.scar.model.Admin;
import com.scar.service.AdminCatalog;
import com.scar.service.AdminAccounts;
import com.scar.service.ReservationAuditService;
import com.scar.service.AuthService;
import com.scar.service.FacilityService;
import com.scar.service.FaultReportService;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

public final class AdminDashboardApp {
    private AdminDashboardApp() {}

    public static void main(String[] args) {
        Application.launch(Dashboard.class, args);
    }

    public static class Dashboard extends Application {
        private ConfigurableApplicationContext context;
        private Admin admin;

        @Override
        public void init() throws Exception {
            // Never forward preview arguments to Spring or use the local file database.
            String url = "jdbc:h2:mem:admin_preview_" + UUID.randomUUID();
            context = new SpringApplicationBuilder(ScarApplication.class)
                    .web(WebApplicationType.NONE).headless(false)
                    .run("--spring.profiles.active=preview", "--spring.datasource.url=" + url,
                            "--spring.datasource.hikari.jdbc-url=" + url,
                            "--spring.flyway.url=" + url + ";DB_CLOSE_DELAY=-1",
                            "--spring.datasource.username=sa", "--spring.datasource.password=",
                            "--spring.flyway.user=sa", "--spring.flyway.password=");
            try (var connection = context.getBean(DataSource.class).getConnection()) {
                if (!url.equals(connection.getMetaData().getURL())) {
                    throw new IllegalStateException("Preview requires its own in-memory database");
                }
                admin = AdminPreviewData.populate(context, option("name", "Sara Ahmed"));
            } catch (Exception error) {
                context.close();
                throw error;
            }
        }

        @Override
        public void start(Stage stage) {
            var bounds = Screen.getPrimary().getVisualBounds();
            double width = Math.min(1220, bounds.getWidth() * 0.9);
            double height = Math.min(840, bounds.getHeight() * 0.9);
            var dashboard = new AdminDashboard(admin, context.getBean(AdminCatalog.class),
                    context.getBean(FacilityService.class), context.getBean(FaultReportService.class),
                    context.getBean(AdminAccounts.class), context.getBean(AuthService.class),
                    context.getBean(ReservationAuditService.class),
                    null, Platform::exit, option("section", "Overview"),
                    getParameters().getRaw().contains("--collapsed"));
            var scene = new Scene(dashboard, width, height);
            stage.setTitle("SCAR | Admin Dashboard Preview");
            stage.setMinWidth(Math.min(980, width));
            stage.setMinHeight(Math.min(680, height));
            stage.setScene(scene);
            stage.centerOnScreen();
            stage.show();

            String screenshot = option("screenshot", null);
            if (screenshot != null) {
                // Allow the chart animation to finish after the page fades in.
                var pause = new PauseTransition(Duration.millis(250));
                pause.setOnFinished(event -> {
                    try {
                        DashboardScreenshot.save(scene, Path.of(screenshot));
                    } catch (IOException error) {
                        throw new IllegalStateException("Could not save dashboard screenshot", error);
                    } finally {
                        Platform.exit();
                    }
                });
                dashboard.onPageShown(pause::playFromStart);
            }
        }

        private String option(String key, String fallback) {
            var args = getParameters().getRaw();
            int index = args.indexOf("--" + key);
            if (index < 0) return getParameters().getNamed().getOrDefault(key, fallback);
            if (index + 1 == args.size() || args.get(index + 1).startsWith("--")) {
                throw new IllegalArgumentException("--" + key + " requires a value");
            }
            return args.get(index + 1);
        }

        @Override
        public void stop() {
            context.close();
        }
    }
}
