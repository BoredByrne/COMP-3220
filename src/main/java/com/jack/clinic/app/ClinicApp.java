package com.jack.clinic.app;

import java.nio.file.Path;

import com.jack.clinic.persistence.AppointmentRepository;
import com.jack.clinic.persistence.Database;
import com.jack.clinic.persistence.DoctorRepository;
import com.jack.clinic.persistence.PatientRepository;
import com.jack.clinic.persistence.SlotRepository;
import com.jack.clinic.service.AvailabilityService;
import com.jack.clinic.service.BookingService;
import com.jack.clinic.service.RegistrationService;
import com.jack.clinic.ui.ScheduleController;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

//AI USED
public class ClinicApp extends Application {

    private Database database;

    @Override
    public void init() {
        database = new Database(Path.of("data", "clinic.db"));
        database.createTables();
        database.insertSampleData();
    }

    @Override
    public void start(Stage stage) throws Exception {
        DoctorRepository doctorRepository = new DoctorRepository(database);
        PatientRepository patientRepository = new PatientRepository(database);
        SlotRepository slotRepository = new SlotRepository(database);
        AppointmentRepository appointmentRepository = new AppointmentRepository(database);
        AvailabilityService availabilityService = new AvailabilityService(slotRepository);
        BookingService bookingService = new BookingService(slotRepository, appointmentRepository);
        RegistrationService registrationService = new RegistrationService(patientRepository);

        FXMLLoader loader = new FXMLLoader(
                ClinicApp.class.getResource("/com/jack/clinic/ui/ScheduleView.fxml"));
        loader.setControllerFactory(type -> new ScheduleController(
                doctorRepository, patientRepository, availabilityService, bookingService,
                registrationService));
        Parent root = loader.load();

        stage.setTitle("Clinic Appointment Booking");
        stage.setScene(new Scene(root, 760, 590));
        stage.show();
    }
}