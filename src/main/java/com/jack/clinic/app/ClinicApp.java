package com.jack.clinic.app;

import java.nio.file.Path;

import com.jack.clinic.persistence.Database;
import com.jack.clinic.persistence.DoctorRepository;
import com.jack.clinic.persistence.SlotRepository;
import com.jack.clinic.service.AvailabilityService;
import com.jack.clinic.ui.ScheduleController;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;


//USED AI
public class ClinicApp extends Application {

    private Database database;

    @Override
    public void init() {
        database = new Database(Path.of("data", "clinic.db"));
        database.createTables();
        database.insertSampleDataIfEmpty();
    }

    @Override
    public void start(Stage stage) throws Exception {
        DoctorRepository doctorRepository = new DoctorRepository(database);
        SlotRepository slotRepository = new SlotRepository(database);
        AvailabilityService availabilityService = new AvailabilityService(slotRepository);

        FXMLLoader loader = new FXMLLoader(
                ClinicApp.class.getResource("/com/jack/clinic/ui/ScheduleView.fxml"));
        loader.setControllerFactory(type ->
                new ScheduleController(doctorRepository, slotRepository, availabilityService));
        Parent root = loader.load();

        stage.setTitle("Clinic Appointment Booking");
        stage.setScene(new Scene(root, 720, 480));
        stage.show();
    }
}