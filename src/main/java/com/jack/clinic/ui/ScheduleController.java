package com.jack.clinic.ui;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import com.jack.clinic.domain.Doctor;
import com.jack.clinic.domain.DomainException;
import com.jack.clinic.domain.Patient;
import com.jack.clinic.domain.PatientAppointment;
import com.jack.clinic.domain.ScheduleEntry;
import com.jack.clinic.persistence.DoctorRepository;
import com.jack.clinic.persistence.PatientRepository;
import com.jack.clinic.service.AvailabilityService;
import com.jack.clinic.service.BookingService;
import com.jack.clinic.service.RegistrationService;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

public class ScheduleController {

    @FXML private ComboBox<Doctor> doctorBox;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<Patient> patientBox;
    @FXML private Button showButton;
    @FXML private Button createButton;
    @FXML private Button bookButton;
    @FXML private Button cancelButton;
    @FXML private ListView<ScheduleEntry> slotList;

    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private DatePicker birthDatePicker;
    @FXML private Button registerButton;
    @FXML private ComboBox<Patient> historyPatientBox;
    @FXML private Button showAppointmentsButton;
    @FXML private Button cancelAppointmentButton;
    @FXML private ListView<PatientAppointment> appointmentList;

    @FXML private Label statusLabel;

    private final DoctorRepository doctors;
    private final PatientRepository patients;
    private final AvailabilityService availability;
    private final BookingService booking;
    private final RegistrationService registration;

    public ScheduleController(DoctorRepository doctors, PatientRepository patients,
                              AvailabilityService availability, BookingService booking,
                              RegistrationService registration) {
        this.doctors = doctors;
        this.patients = patients;
        this.availability = availability;
        this.booking = booking;
        this.registration = registration;
    }

    @FXML
    private void initialize() {
        datePicker.setValue(LocalDate.now());
        historyPatientBox.setItems(patientBox.getItems());
        setBusy(true, "Loading doctors and patients...");
        BackgroundRunner.run(doctors::findAll, doctorList -> {
            doctorBox.getItems().setAll(doctorList);
            doctorBox.getSelectionModel().selectFirst();
            BackgroundRunner.run(patients::findAll, patientList -> {
                patientBox.getItems().setAll(patientList);
                patientBox.getSelectionModel().selectFirst();
                historyPatientBox.getSelectionModel().selectFirst();
                setBusy(false, "Choose a doctor and a date.");
            }, this::showError);
        }, this::showError);
    }

    @FXML
    private void handleShowSlots() {
        loadSchedule(null);
    }

    @FXML
    private void handleCreateSlots() {
        Doctor doctor = doctorBox.getValue();
        LocalDate date = datePicker.getValue();
        if (doctor == null || date == null) {
            statusLabel.setText("Choose a doctor and a date first.");
            return;
        }
        setBusy(true, "Creating slots...");
        BackgroundRunner.run(() -> availability.createDaySlots(doctor.id(), date),
                created -> loadSchedule(created + " new slot(s) created."), this::showError);
    }

    @FXML
    private void handleBook() {
        ScheduleEntry entry = slotList.getSelectionModel().getSelectedItem();
        Patient patient = patientBox.getValue();
        if (entry == null || patient == null) {
            statusLabel.setText("Select a slot in the list and a patient first.");
            return;
        }
        setBusy(true, "Booking...");
        BackgroundRunner.run(() -> booking.book(patient.id(), entry.slot().id()),
                appointment -> loadSchedule("Booked " + patient.fullName() + " at "
                        + entry.slot().startTime() + "."),
                this::showError);
    }

    @FXML
    private void handleCancel() {
        ScheduleEntry entry = slotList.getSelectionModel().getSelectedItem();
        if (entry == null || !entry.isBooked()) {
            statusLabel.setText("Select a booked slot in the list first.");
            return;
        }
        setBusy(true, "Cancelling...");
        BackgroundRunner.run(() -> booking.cancel(entry.appointmentId()),
                cancelled -> loadSchedule("Cancelled " + entry.patientName() + "'s appointment at "
                        + entry.slot().startTime() + "."),
                this::showError);
    }

    @FXML
    private void handleRegisterPatient() {
        String firstName = firstNameField.getText();
        String lastName = lastNameField.getText();
        LocalDate dateOfBirth = birthDatePicker.getValue();
        setBusy(true, "Registering patient...");
        BackgroundRunner.run(() -> registration.registerPatient(firstName, lastName, dateOfBirth),
                patient -> {
                    patientBox.getItems().add(patient);
                    patientBox.getItems().sort(Comparator.comparing(Patient::lastName)
                            .thenComparing(Patient::firstName));
                    patientBox.getSelectionModel().select(patient);
                    historyPatientBox.getSelectionModel().select(patient);
                    firstNameField.clear();
                    lastNameField.clear();
                    birthDatePicker.setValue(null);
                    setBusy(false, patient.fullName() + " registered.");
                }, this::showError);
    }

    @FXML
    private void handleShowAppointments() {
        loadAppointments(null);
    }

    @FXML
    private void handleCancelAppointment() {
        PatientAppointment selected = appointmentList.getSelectionModel().getSelectedItem();
        if (selected == null || !selected.isCancellable()) {
            statusLabel.setText("Select an upcoming appointment first.");
            return;
        }
        setBusy(true, "Cancelling...");
        BackgroundRunner.run(() -> booking.cancel(selected.appointmentId()),
                cancelled -> loadAppointments("Cancelled the appointment on "
                        + selected.start().toLocalDate() + " at " + selected.start().toLocalTime() + "."),
                this::showError);
    }

    private void loadSchedule(String messageWhenDone) {
        Doctor doctor = doctorBox.getValue();
        LocalDate date = datePicker.getValue();
        if (doctor == null || date == null) {
            statusLabel.setText("Choose a doctor and a date first.");
            return;
        }
        setBusy(true, "Loading slots...");
        BackgroundRunner.run(() -> booking.daySchedule(doctor.id(), date), entries -> {
            slotList.getItems().setAll(entries);
            setBusy(false, messageWhenDone != null ? messageWhenDone : scheduleSummary(entries));
        }, this::showError);
    }

    private void loadAppointments(String messageWhenDone) {
        Patient patient = historyPatientBox.getValue();
        if (patient == null) {
            statusLabel.setText("Choose a patient first.");
            return;
        }
        setBusy(true, "Loading appointments...");
        BackgroundRunner.run(() -> booking.patientAppointments(patient.id()), list -> {
            appointmentList.getItems().setAll(list);
            setBusy(false, messageWhenDone != null ? messageWhenDone : appointmentSummary(patient, list));
        }, this::showError);
    }

    private String scheduleSummary(List<ScheduleEntry> entries) {
        if (entries.isEmpty()) {
            return "No slots on this day yet.";
        }
        long booked = entries.stream().filter(ScheduleEntry::isBooked).count();
        return entries.size() + " slot(s), " + booked + " booked.";
    }

    private String appointmentSummary(Patient patient, List<PatientAppointment> list) {
        if (list.isEmpty()) {
            return patient.fullName() + " has no appointments.";
        }
        long upcoming = list.stream().filter(PatientAppointment::isCancellable).count();
        return patient.fullName() + ": " + list.size() + " appointment(s), " + upcoming + " upcoming.";
    }

    private void showError(Throwable error) {
        if (error instanceof DomainException) {
            setBusy(false, error.getMessage());
        } else {
            setBusy(false, "Something went wrong: " + error.getMessage());
            error.printStackTrace();
        }
    }

    private void setBusy(boolean busy, String message) {
        showButton.setDisable(busy);
        createButton.setDisable(busy);
        bookButton.setDisable(busy);
        cancelButton.setDisable(busy);
        registerButton.setDisable(busy);
        showAppointmentsButton.setDisable(busy);
        cancelAppointmentButton.setDisable(busy);
        statusLabel.setText(message);
    }
}