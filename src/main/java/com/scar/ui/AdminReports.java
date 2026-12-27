package com.scar.ui;

import com.scar.model.Admin;
import com.scar.model.FaultReportStatus;
import com.scar.service.FaultReportService;
import com.scar.service.FaultReportService.AdminReport;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;

import static com.scar.ui.AdminViews.*;

final class AdminReports {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    static VBox page(List<AdminReport> reports, Admin actor, FaultReportService faults, AdminDashboard dashboard) {
        var list = new AdminList<>(reports, "Search by report number, resource, reporter or details",
                        r -> r.summary().reportId() + " " + r.summary().resourceName() + " " + r.location()
                                + " " + r.reporter() + " " + r.summary().details(),
                        r -> label(r.summary().status()), r -> card(r, actor, faults, dashboard),
                        "All reports", "Pending", "In progress", "Resolved");
        var export = action("Export CSV", () -> {
            var matches = list.matches();
            AdminCsv.export(dashboard, "fault-reports.csv", "fault reports", out -> {
                out.write("report_id,resource,location,reporter,status,reported_at,resolved_at,details\n");
                for (var report : matches) {
                    var item = report.summary();
                    out.write(AdminCsv.csv(item.reportId(), item.resourceName(), report.location(), report.reporter(),
                            label(item.status()), item.reportedAt(), report.resolvedAt(), item.details()));
                    out.newLine();
                }
                return matches.size();
            });
        }, "secondary");
        return new VBox(16, banner("Fault reports", "Track room and equipment repairs.", "instructor-maintenance"),
                row(text("Export all matching reports across pages.", "muted"), space(), export), list);
    }

    private static String label(FaultReportStatus status) {
        return switch (status) {
            case OPEN -> "Pending";
            case IN_PROGRESS -> "In progress";
            case RESOLVED -> "Resolved";
        };
    }

    private static VBox card(AdminReport report, Admin actor, FaultReportService faults, AdminDashboard dashboard) {
        var item = report.summary();
        long id = item.reportId();
        var badge = text(label(item.status()), "status");
        if (item.status() == FaultReportStatus.OPEN) badge.getStyleClass().add("attention");
        if (item.status() == FaultReportStatus.RESOLVED) badge.getStyleClass().add("good");
        var card = panel(row(text("#" + id + "   " + item.resourceName(), "heading"), space(), badge),
                text(report.location() + "   |   " + report.reporter() + "   |   " + DATE.format(item.reportedAt()), "muted"),
                text(item.details()));
        if (report.resolvedAt() != null) {
            card.getChildren().add(text("Resolved on " + DATE.format(report.resolvedAt()), "muted"));
        } else {
            var actions = row(space());
            if (item.status() == FaultReportStatus.OPEN) {
                actions.getChildren().add(action("Start work", () -> dashboard.save(
                        () -> faults.startWork(actor, id), "Report #" + id + " is in progress."), "secondary"));
            }
            actions.getChildren().add(action("Mark resolved", () -> dashboard.save(
                    () -> faults.resolve(actor, id), "Report #" + id + " resolved.")));
            card.getChildren().add(actions);
        }
        return card;
    }
}
