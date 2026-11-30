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

import com.jack.clinic.domain.TimeSlot;

/** Saves and loads TimeSlot objects. The only class that knows the time_slot table. */
public class SlotRepository {

	private final Database database;

	public SlotRepository(Database database) {
		this.database = database;
	}


	// AI USED
	/** Inserts a new slot and returns a copy that carries the id the database gave it. */
	public TimeSlot save(TimeSlot slot) {
		String sql = "INSERT INTO time_slot (doctor_id, slot_date, start_time, blocked) "
				+ "VALUES (?, ?, ?, ?)";
		try (Connection connection = database.connect()) {
			try (PreparedStatement statement = connection.prepareStatement(sql)) {
				statement.setLong(1, slot.getDoctorId());
				statement.setString(2, slot.getDate().toString());       // e.g. 2026-12-07
				statement.setString(3, slot.getStartTime().toString());  // e.g. 08:30
				statement.setInt(4, slot.isBlocked() ? 1 : 0);
				statement.executeUpdate();
			}
			// Ask SQLite for the id it just created; this only works on the same connection
			try (Statement statement = connection.createStatement();
					ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
				result.next();
				long id = result.getLong(1);
				return new TimeSlot(id, slot.getDoctorId(), slot.getDate(),
						slot.getStartTime(), slot.isBlocked());
			}
		} catch (SQLException e) {
			throw new DataAccessException("Could not save the slot", e);
		}
	}

	/** All slots of one doctor on one day, earliest first. */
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