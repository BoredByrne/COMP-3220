package com.jack.clinic.app;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;

import com.jack.clinic.domain.Session;
import com.jack.clinic.persistence.AppointmentRepository;
import com.jack.clinic.persistence.Database;
import com.jack.clinic.persistence.DoctorRepository;
import com.jack.clinic.persistence.PatientRepository;
import com.jack.clinic.persistence.SlotRepository;
import com.jack.clinic.service.AvailabilityService;
import com.jack.clinic.service.BookingService;
import com.jack.clinic.service.RegistrationService;
import com.jack.clinic.service.ScheduleService;
import com.jack.clinic.ui.ScheduleController;
import com.jack.clinic.ui.StartController;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Callback;

//AI USED
public class ClinicApp extends Application {

    private Database database;
    private Stage stage;

    private DoctorRepository doctorRepository;
    private PatientRepository patientRepository;
    private AvailabilityService availabilityService;
    private BookingService bookingService;
    private RegistrationService registrationService;
    private ScheduleService scheduleService;

    @Override
    public void init() {
        database = new Database(Path.of("data", "clinic.db"));
        database.createTables();
        database.insertSampleData();
    }

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;

        doctorRepository = new DoctorRepository(database);
        patientRepository = new PatientRepository(database);
        SlotRepository slotRepository = new SlotRepository(database);
        AppointmentRepository appointmentRepository = new AppointmentRepository(database);
        availabilityService = new AvailabilityService(slotRepository, appointmentRepository);
        bookingService = new BookingService(slotRepository, appointmentRepository);
        registrationService = new RegistrationService(patientRepository);
        scheduleService = new ScheduleService(slotRepository, appointmentRepository, patientRepository);

        showStartScreen();
        stage.show();
    }

    private void showStartScreen() {
        Parent root = load("/com/jack/clinic/ui/StartView.fxml",
                type -> new StartController(doctorRepository, patientRepository, this::showMainScreen));
        stage.setTitle("Clinic Appointment Booking");
        stage.setScene(new Scene(root, 760, 590));
    }

    private void showMainScreen(Session session) {
        Parent root = load("/com/jack/clinic/ui/ScheduleView.fxml",
                type -> new ScheduleController(doctorRepository, patientRepository, availabilityService,
                        bookingService, registrationService, scheduleService,
                        session, this::showStartScreen));
        stage.setTitle("Clinic Appointment Booking - " + session.describe());
        stage.setScene(new Scene(root, 760, 590));
    }

    private Parent load(String fxml, Callback<Class<?>, Object> controllerFactory) {
        FXMLLoader loader = new FXMLLoader(ClinicApp.class.getResource(fxml));
        loader.setControllerFactory(controllerFactory);
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load " + fxml, e);
        }
    }
}