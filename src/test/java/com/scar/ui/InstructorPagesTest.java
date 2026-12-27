package com.scar.ui;

import com.scar.model.Equipment;
import com.scar.model.Instructor;
import com.scar.model.Laboratory;
import com.scar.model.ReservationStatus;
import com.scar.repository.EquipmentRepository;
import com.scar.repository.PersonRepository;
import com.scar.repository.RoomRepository;
import com.scar.service.AuthService;
import com.scar.service.FaultReportService;
import com.scar.service.InstructorCatalog;
import com.scar.service.ReservationService;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:instructor_ui;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class InstructorPagesTest {
    @Autowired PersonRepository people;
    @Autowired RoomRepository rooms;
    @Autowired EquipmentRepository equipment;
    @Autowired InstructorCatalog catalog;
    @Autowired ReservationService reservations;
    @Autowired FaultReportService faults;
    @Autowired AuthService auth;

    private Instructor instructor(String id) {
        return people.save(new Instructor("Test", null, "Instructor", null, id + "@example.edu", id));
    }

    @Test
    void assignedEquipmentFollowsItsLabAndIsReadableAfterLoading() {
        Instructor owner = instructor("owner");
        Instructor other = instructor("other");
        Laboratory lab = new Laboratory("Graphics lab", "West");
        lab.assignInstructor(owner);
        Equipment device = new Equipment("Monitor", "X", "Display", true, null);
        device.setRoom(rooms.save(lab));
        equipment.save(device);

        var assigned = catalog.load(owner).stream().filter(InstructorCatalog.Item::assigned).toList();
        assertEquals(2, assigned.size());
        assertTrue(assigned.stream().anyMatch(item -> item.location().equals("Graphics lab / West")));
        assertTrue(catalog.load(other).stream().noneMatch(InstructorCatalog.Item::assigned));
    }

    @Test
    @EnabledIfSystemProperty(named = "scar.fx", matches = "true")
    void instructorCanBookManageAndReportThroughJavaFx() throws Exception {
        Platform.startup(() -> {});
        Instructor actor = instructor("booking");
        rooms.save(new Laboratory("Systems lab", "East"));
        InstructorPages pages = new InstructorPages(actor, catalog, auth, faults, reservations);
        VBox form = fx(() -> pages.booking(() -> {}));
        fx(() -> {
            nodes(form, DatePicker.class).findFirst().orElseThrow().setValue(LocalDate.now().plusDays(1));
            return null;
        });
        click(form, "Check availability");
        click(form, "Reserve");
        assertEquals(1, reservations.getMyReservationSummaries(actor).size());
        VBox list = fx(pages::myReservations);
        click(list, "Reschedule");
        fx(() -> {
            nodes(list, DatePicker.class).findFirst().orElseThrow().setValue(LocalDate.now().plusDays(2));
            return null;
        });
        click(list, "Save new time");
        assertEquals(LocalDate.now().plusDays(2),
                reservations.getMyReservationSummaries(actor).get(0).startTime().toLocalDate());
        click(list, "Check in");
        click(list, "Check out");
        assertEquals(ReservationStatus.CHECKED_OUT, reservations.getMyReservationSummaries(actor).get(0).status());
        click(form, "Check availability");
        click(form, "Reserve");
        VBox second = fx(pages::myReservations);
        click(second, "Cancel booking");
        click(second, "Confirm cancellation");
        assertTrue(reservations.getMyReservationSummaries(actor).stream()
                .anyMatch(row -> row.status() == ReservationStatus.CANCELLED));

        VBox report = fx(() -> pages.reportFault(() -> {}));
        ready(report);
        click(report, "Submit report");
        assertTrue(faults.getMyReportSummaries(actor).isEmpty());
        fx(() -> {
            nodes(report, ComboBox.class).findFirst().orElseThrow().getSelectionModel().selectFirst();
            nodes(report, TextArea.class).findFirst().orElseThrow().setText("Projector is offline");
            return null;
        });
        click(report, "Submit report");
        VBox history = fx(pages::history);
        ready(history);
        assertTrue(fx(() -> nodes(history, Label.class)
                .anyMatch(label -> label.getText().equals("Projector is offline"))));
    }

    private static void click(VBox page, String name) throws Exception {
        ready(page);
        fx(() -> {
            Button button = nodes(page, Button.class).filter(b -> name.equals(b.getText()))
                    .findFirst().orElseThrow(() -> new AssertionError("Missing button " + name));
            assertFalse(button.isDisabled());
            button.fire();
            return null;
        });
        ready(page);
    }

    private static void ready(VBox page) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (fx(page::isDisabled)) {
            if (System.nanoTime() > deadline) {
                fail("Dashboard did not finish loading");
            }
            Thread.sleep(20);
        }
    }

    private static <T> Stream<T> nodes(Node node, Class<T> type) {
        if (node instanceof Pane pane) {
            return pane.getChildren().stream().flatMap(child -> nodes(child, type));
        }
        return type.isInstance(node) ? Stream.of(type.cast(node)) : Stream.empty();
    }

    private static <T> T fx(Callable<T> work) throws Exception {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }
}
