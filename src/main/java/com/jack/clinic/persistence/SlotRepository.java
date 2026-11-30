package com.jack.clinic.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.jack.clinic.domain.TimeSlot;

//AI USED
public class SlotRepository {

    private final Database database;

    public SlotRepository(Database database) {
        this.database = database;
    }

    public TimeSlot save(TimeSlot slot) {
        String sql = "INSERT INTO time_slot (doctor_id, slot_date, start_time, blocked) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection connection = database.connect()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, slot.doctorId());
                statement.setString(2, slot.date().toString());
                statement.setString(3, slot.startTime().toString());
                statement.setInt(4, slot.blocked() ? 1 : 0);
                statement.executeUpdate();
            }
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
                result.next();
                return slot.withId(result.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the slot", e);
        }
    }

    public void saveBlocked(TimeSlot slot) {
        String sql = "UPDATE time_slot SET blocked = ? WHERE id = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, slot.blocked() ? 1 : 0);
            statement.setLong(2, slot.id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the slot", e);
        }
    }

    public Optional<TimeSlot> findById(long id) {
        String sql = "SELECT id, doctor_id, slot_date, start_time, blocked FROM time_slot WHERE id = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? Optional.of(toSlot(row)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the slot", e);
        }
    }

    public List<TimeSlot> findByDoctorAndDate(long doctorId, LocalDate date) {
        String sql = "SELECT id, doctor_id, slot_date, start_time, blocked FROM time_slot "
                + "WHERE doctor_id = ? AND slot_date = ? ORDER BY start_time";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, doctorId);
            statement.setString(2, date.toString());

            List<TimeSlot> slots = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    slots.add(toSlot(rows));
                }
            }
            return slots;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load slots", e);
        }
    }

    private TimeSlot toSlot(ResultSet row) throws SQLException {
        return new TimeSlot(
                row.getLong("id"),
                row.getLong("doctor_id"),
                LocalDate.parse(row.getString("slot_date")),
                LocalTime.parse(row.getString("start_time")),
                row.getInt("blocked") == 1);
    }
}