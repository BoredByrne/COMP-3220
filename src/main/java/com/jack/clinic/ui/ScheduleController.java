package com.jack.clinic.ui;

import java.time.LocalDate;
import java.time.Period;
import java.util.Comparator;
import java.util.List;

import com.jack.clinic.domain.Doctor;
import com.jack.clinic.domain.DoctorAppointment;
import com.jack.clinic.domain.DomainException;
import com.jack.clinic.domain.Patient;
import com.jack.clinic.domain.PatientAppointment;
import com.jack.clinic.domain.Role;
import com.jack.clinic.domain.ScheduleEntry;
import com.jack.clinic.domain.Session;
import com.jack.clinic.persistence.DoctorRepository;
import com.jack.clinic.persistence.PatientRepository;
import com.jack.clinic.service.AvailabilityService;
import com.jack.clinic.service.BookingService;
import com.jack.clinic.service.RegistrationService;
import com.jack.clinic.service.ScheduleService;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;


//AI USED
public class ScheduleController {

	@FXML private TabPane tabPane;
	@FXML private Tab scheduleTab;
	@FXML private Tab patientsTab;
	@FXML private Tab doctorTab;
	@FXML private HBox registrationRow;

	@FXML private ComboBox<Doctor> doctorBox;
	@FXML private DatePicker datePicker;
	@FXML private ComboBox<Patient> patientBox;
	@FXML private Button showButton;
	@FXML private Button createButton;
	@FXML private Button blockButton;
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

	@FXML private ComboBox<Doctor> weekDoctorBox;
	@FXML private DatePicker weekPicker;
	@FXML private Button showWeekButton;
	@FXML private ListView<DoctorAppointment> weekList;
	@FXML private Button detailsButton;
	@FXML private Label detailsLabel;

	@FXML private Label statusLabel;

	private final DoctorRepository doctors;
	private final PatientRepository patients;
	private final AvailabilityService availability;
	private final BookingService booking;
	private final RegistrationService registration;
	private final ScheduleService schedule;
	private final Session session;
	private final Runnable onSwitchUser;

	public ScheduleController(DoctorRepository doctors, PatientRepository patients,
			AvailabilityService availability, BookingService booking,
			RegistrationService registration, ScheduleService schedule,
			Session session, Runnable onSwitchUser) {
		this.doctors = doctors;
		this.patients = patients;
		this.availability = availability;
		this.booking = booking;
		this.registration = registration;
		this.schedule = schedule;
		this.session = session;
		this.onSwitchUser = onSwitchUser;
	}

	@FXML
	private void initialize() {
		datePicker.setValue(LocalDate.now());
		historyPatientBox.setItems(patientBox.getItems());
		weekDoctorBox.setItems(doctorBox.getItems());
		weekPicker.setValue(LocalDate.now());
		applyRole();
		setBusy(true, "Loading doctors and patients...");
		BackgroundRunner.run(doctors::findAll, doctorList -> {
			if (session.role() == Role.DOCTOR) {
				doctorBox.getItems().setAll(List.of(session.doctor()));
			} else {
				doctorBox.getItems().setAll(doctorList);
			}
			doctorBox.getSelectionModel().selectFirst();
			weekDoctorBox.getSelectionModel().selectFirst();
			BackgroundRunner.run(patients::findAll, patientList -> {
				if (session.role() == Role.PATIENT) {
					patientBox.getItems().setAll(List.of(session.patient()));
				} else {
					patientBox.getItems().setAll(patientList);
				}
				patientBox.getSelectionModel().selectFirst();
				historyPatientBox.getSelectionModel().selectFirst();
				setBusy(false, session.role() == Role.DOCTOR
						? "Choose a week and click Show week."
								: "Choose a doctor and a date.");
			}, this::showError);
		}, this::showError);
	}

	private void applyRole() {
		switch (session.role()) {
		case DOCTOR -> {
			tabPane.getTabs().removeAll(scheduleTab, patientsTab);
			weekDoctorBox.setDisable(true);
		}
		case PATIENT -> {
			tabPane.getTabs().remove(doctorTab);
			hide(createButton);
			hide(blockButton);
			hide(registrationRow);
			patientBox.setDisable(true);
			historyPatientBox.setDisable(true);
		}
		case RECEPTIONIST -> {
		}
		}
	}

	private static void hide(Node node) {
		node.setVisible(false);
		node.setManaged(false);
	}

	@FXML
	private void handleSwitchUser() {
		onSwitchUser.run();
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
	private void handleToggleBlock() {
		ScheduleEntry entry = slotList.getSelectionModel().getSelectedItem();
		if (entry == null) {
			statusLabel.setText("Select a slot in the list first.");
			return;
		}
		setBusy(true, "Updating slot...");
		BackgroundRunner.run(() -> availability.toggleBlocked(entry.slot().id()),
				slot -> loadSchedule((slot.blocked() ? "Blocked " : "Unblocked ")
						+ slot.startTime() + " - " + slot.endTime() + "."),
				this::showError);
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
		if (session.role() == Role.PATIENT && !entry.isBookedBy(session.patient().id())) {
			statusLabel.setText("You can only cancel your own appointments.");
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

	@FXML
	private void handleShowWeek() {
		Doctor doctor = weekDoctorBox.getValue();
		LocalDate anyDay = weekPicker.getValue();
		if (doctor == null || anyDay == null) {
			statusLabel.setText("Choose a doctor and a date first.");
			return;
		}
		detailsLabel.setText("");
		setBusy(true, "Loading the week...");
		BackgroundRunner.run(() -> schedule.weekSchedule(doctor.id(), anyDay), list -> {
			weekList.getItems().setAll(list);
			setBusy(false, list.size() + " booked appointment(s) for " + doctor + " that week.");
		}, this::showError);
	}

	@FXML
	private void handlePatientDetails() {
		DoctorAppointment selected = weekList.getSelectionModel().getSelectedItem();
		Doctor doctor = weekDoctorBox.getValue();
		if (selected == null || doctor == null) {
			statusLabel.setText("Select an appointment in the list first.");
			return;
		}
		setBusy(true, "Loading patient details...");
		BackgroundRunner.run(() -> schedule.patientDetails(doctor.id(), selected.appointmentId()),
				patient -> {
					int age = Period.between(patient.dateOfBirth(), LocalDate.now()).getYears();
					detailsLabel.setText(patient.fullName() + ", born " + patient.dateOfBirth()
					+ ", age " + age);
					setBusy(false, "Showing the patient for " + selected.start().toLocalDate()
							+ " at " + selected.start().toLocalTime() + ".");
				}, error -> {
					detailsLabel.setText("");
					showError(error);
				});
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
			if (session.role() == Role.PATIENT) {
				long ownId = session.patient().id();
				entries = entries.stream().map(entry -> entry.withPatientHiddenUnless(ownId)).toList();
			}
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
		blockButton.setDisable(busy);
		bookButton.setDisable(busy);
		cancelButton.setDisable(busy);
		registerButton.setDisable(busy);
		showAppointmentsButton.setDisable(busy);
		cancelAppointmentButton.setDisable(busy);
		showWeekButton.setDisable(busy);
		detailsButton.setDisable(busy);
		statusLabel.setText(message);
	}
}