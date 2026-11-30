package com.jack.clinic.ui;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.jack.clinic.domain.Doctor;
import com.jack.clinic.domain.DomainException;
import com.jack.clinic.domain.TimeSlot;
import com.jack.clinic.persistence.DoctorRepository;
import com.jack.clinic.persistence.SlotRepository;
import com.jack.clinic.service.AvailabilityService;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

// AI USED
public class ScheduleController {

    @FXML private ComboBox<Doctor> doctorBox;
    @FXML private DatePicker datePicker;
    @FXML private Button showButton;
    @FXML private Button createButton;
    @FXML private ListView<String> slotList;
    @FXML private Label statusLabel;

    private final DoctorRepository doctors;
    private final SlotRepository slots;
    private final AvailabilityService availability;

    public ScheduleController(DoctorRepository doctors, SlotRepository slots,
                              AvailabilityService availability) {
        this.doctors = doctors;
        this.slots = slots;
        this.availability = availability;
    }

    @FXML
    private void initialize() {
        datePicker.setValue(LocalDate.now());
        setBusy(true, "Loading doctors...");
        BackgroundRunner.run(doctors::findAll, list -> {
            doctorBox.getItems().setAll(list);
            if (!list.isEmpty()) {
                doctorBox.getSelectionModel().selectFirst();
            }
            setBusy(false, "Choose a doctor and a date.");
        }, this::showError);
    }

    @FXML
    private void handleShowSlots() {
        Doctor doctor = doctorBox.getValue();
        LocalDate date = datePicker.getValue();
        if (doctor == null || date == null) {
            statusLabel.setText("Choose a doctor and a date first.");
            return;
        }
        setBusy(true, "Loading slots...");
        BackgroundRunner.run(() -> slots.findByDoctorAndDate(doctor.id(), date),
                this::showSlots, this::showError);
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
                created -> {
                    setBusy(false, created + " new slot(s) created.");
                    handleShowSlots();
                }, this::showError);
    }

    private void showSlots(List<TimeSlot> found) {
        List<String> lines = new ArrayList<>();
        for (TimeSlot slot : found) {
            lines.add(slot.describe());
        }
        slotList.getItems().setAll(lines);
        setBusy(false, found.isEmpty() ? "No slots on this day yet." : found.size() + " slot(s).");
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
        statusLabel.setText(message);
    }
}