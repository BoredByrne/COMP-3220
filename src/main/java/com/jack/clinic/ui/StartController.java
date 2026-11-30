package com.jack.clinic.ui;

import java.util.function.Consumer;

import com.jack.clinic.domain.Doctor;
import com.jack.clinic.domain.Patient;
import com.jack.clinic.domain.Session;
import com.jack.clinic.persistence.DoctorRepository;
import com.jack.clinic.persistence.PatientRepository;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;


//AI USED
public class StartController {

    @FXML private Button receptionistButton;
    @FXML private ComboBox<Doctor> doctorBox;
    @FXML private Button doctorButton;
    @FXML private ComboBox<Patient> patientBox;
    @FXML private Button patientButton;
    @FXML private Label statusLabel;

    private final DoctorRepository doctors;
    private final PatientRepository patients;
    private final Consumer<Session> onChosen;

    public StartController(DoctorRepository doctors, PatientRepository patients,
                           Consumer<Session> onChosen) {
        this.doctors = doctors;
        this.patients = patients;
        this.onChosen = onChosen;
    }

    @FXML
    private void initialize() {
        setBusy(true, "Loading...");
        BackgroundRunner.run(doctors::findAll, doctorList -> {
            doctorBox.getItems().setAll(doctorList);
            doctorBox.getSelectionModel().selectFirst();
            BackgroundRunner.run(patients::findAll, patientList -> {
                patientBox.getItems().setAll(patientList);
                patientBox.getSelectionModel().selectFirst();
                setBusy(false, "");
            }, this::showError);
        }, this::showError);
    }

    @FXML
    private void handleReceptionist() {
        onChosen.accept(Session.receptionist());
    }

    @FXML
    private void handleDoctor() {
        Doctor doctor = doctorBox.getValue();
        if (doctor == null) {
            statusLabel.setText("Choose a doctor first.");
            return;
        }
        onChosen.accept(Session.asDoctor(doctor));
    }

    @FXML
    private void handlePatient() {
        Patient patient = patientBox.getValue();
        if (patient == null) {
            statusLabel.setText("Choose a patient first.");
            return;
        }
        onChosen.accept(Session.asPatient(patient));
    }

    private void showError(Throwable error) {
        setBusy(false, "Something went wrong: " + error.getMessage());
        error.printStackTrace();
    }

    private void setBusy(boolean busy, String message) {
        receptionistButton.setDisable(busy);
        doctorButton.setDisable(busy);
        patientButton.setDisable(busy);
        statusLabel.setText(message);
    }
}