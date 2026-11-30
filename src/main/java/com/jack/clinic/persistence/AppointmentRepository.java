package com.jack.clinic.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.jack.clinic.domain.Appointment;
import com.jack.clinic.domain.AppointmentStatus;
import com.jack.clinic.domain.DoctorAppointment;
import com.jack.clinic.domain.PatientAppointment;


//AI USED
public class AppointmentRepository {

    public record ActiveBooking(long appointmentId, long patientId, String patientName) {
    }

    private final Database database;

    public AppointmentRepository(Database database) {
        this.database = database;
    }

    public Appointment save(Appointment appointment) {
        String sql = "INSERT INTO appointment (slot_id, patient_id, status, booked_at) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.connect()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, appointment.slotId());
                statement.setLong(2, appointment.patientId());
                statement.setString(3, appointment.status().name());
                statement.setString(4, appointment.bookedAt().toString());
                statement.executeUpdate();
            }
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
                result.next();
                return appointment.withId(result.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the appointment", e);
        }
    }

    public void saveCancellation(Appointment appointment) {
        String sql = "UPDATE appointment SET status = ?, cancelled_at = ? WHERE id = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, appointment.status().name());
            statement.setString(2, appointment.cancelledAt().toString());
            statement.setLong(3, appointment.id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not cancel the appointment", e);
        }
    }

    public Optional<Appointment> findById(long id) {
        String sql = "SELECT id, slot_id, patient_id, status, booked_at, cancelled_at "
                + "FROM appointment WHERE id = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                String cancelledAt = row.getString("cancelled_at");
                return Optional.of(new Appointment(
                        row.getLong("id"),
                        row.getLong("slot_id"),
                        row.getLong("patient_id"),
                        AppointmentStatus.valueOf(row.getString("status")),
                        LocalDateTime.parse(row.getString("booked_at")),
                        cancelledAt == null ? null : LocalDateTime.parse(cancelledAt)));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the appointment", e);
        }
    }

    public boolean isSlotBooked(long slotId) {
        String sql = "SELECT 1 FROM appointment WHERE slot_id = ? AND status = 'BOOKED'";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, slotId);
            try (ResultSet row = statement.executeQuery()) {
                return row.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check the slot", e);
        }
    }

    public boolean patientHasBookingAt(long patientId, LocalDate date, LocalTime startTime) {
        String sql = "SELECT 1 FROM appointment a JOIN time_slot t ON t.id = a.slot_id "
                + "WHERE a.patient_id = ? AND a.status = 'BOOKED' "
                + "AND t.slot_date = ? AND t.start_time = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, patientId);
            statement.setString(2, date.toString());
            statement.setString(3, startTime.toString());
            try (ResultSet row = statement.executeQuery()) {
                return row.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check the patient's appointments", e);
        }
    }

    public Map<Long, ActiveBooking> findBookingsForDay(long doctorId, LocalDate date) {
        String sql = "SELECT a.id, a.slot_id, a.patient_id, p.first_name, p.last_name "
                + "FROM appointment a "
                + "JOIN time_slot t ON t.id = a.slot_id "
                + "JOIN patient p ON p.id = a.patient_id "
                + "WHERE t.doctor_id = ? AND t.slot_date = ? AND a.status = 'BOOKED'";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, doctorId);
            statement.setString(2, date.toString());
            Map<Long, ActiveBooking> bookings = new HashMap<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    bookings.put(rows.getLong("slot_id"), new ActiveBooking(
                            rows.getLong("id"),
                            rows.getLong("patient_id"),
                            rows.getString("first_name") + " " + rows.getString("last_name")));
                }
            }
            return bookings;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the day's bookings", e);
        }
    }

    public List<PatientAppointment> findForPatient(long patientId, LocalDateTime now) {
        String sql = "SELECT a.id, a.status, t.slot_date, t.start_time, "
                + "d.first_name, d.last_name, s.name AS specialty "
                + "FROM appointment a "
                + "JOIN time_slot t ON t.id = a.slot_id "
                + "JOIN doctor d ON d.id = t.doctor_id "
                + "JOIN specialty s ON s.id = d.specialty_id "
                + "WHERE a.patient_id = ? "
                + "ORDER BY t.slot_date, t.start_time, a.id";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, patientId);
            List<PatientAppointment> result = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    LocalDateTime start = LocalDateTime.of(
                            LocalDate.parse(rows.getString("slot_date")),
                            LocalTime.parse(rows.getString("start_time")));
                    String doctorName = "Dr. " + rows.getString("first_name") + " "
                            + rows.getString("last_name") + " (" + rows.getString("specialty") + ")";
                    result.add(new PatientAppointment(
                            rows.getLong("id"),
                            start,
                            doctorName,
                            AppointmentStatus.valueOf(rows.getString("status")),
                            start.isAfter(now)));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the patient's appointments", e);
        }
    }

    public List<DoctorAppointment> findForDoctorBetween(long doctorId, LocalDate from, LocalDate to,
                                                        LocalDateTime now) {
        String sql = "SELECT a.id, t.slot_date, t.start_time, p.first_name, p.last_name "
                + "FROM appointment a "
                + "JOIN time_slot t ON t.id = a.slot_id "
                + "JOIN patient p ON p.id = a.patient_id "
                + "WHERE t.doctor_id = ? AND t.slot_date BETWEEN ? AND ? AND a.status = 'BOOKED' "
                + "ORDER BY t.slot_date, t.start_time";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, doctorId);
            statement.setString(2, from.toString());
            statement.setString(3, to.toString());
            List<DoctorAppointment> result = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    LocalDateTime start = LocalDateTime.of(
                            LocalDate.parse(rows.getString("slot_date")),
                            LocalTime.parse(rows.getString("start_time")));
                    result.add(new DoctorAppointment(
                            rows.getLong("id"),
                            start,
                            rows.getString("first_name") + " " + rows.getString("last_name"),
                            start.isAfter(now)));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the doctor's appointments", e);
        }
    }
}