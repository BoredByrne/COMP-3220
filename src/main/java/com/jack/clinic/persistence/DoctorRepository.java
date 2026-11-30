package com.jack.clinic.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.jack.clinic.domain.Doctor;

//AI USED

public class DoctorRepository {

    private final Database database;

    public DoctorRepository(Database database) {
        this.database = database;
    }

    public List<Doctor> findAll() {
        String sql = "SELECT d.id, d.first_name, d.last_name, s.name AS specialty "
                + "FROM doctor d JOIN specialty s ON s.id = d.specialty_id "
                + "ORDER BY d.last_name, d.first_name";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<Doctor> doctors = new ArrayList<>();
            while (rows.next()) {
                doctors.add(new Doctor(
                        rows.getLong("id"),
                        rows.getString("first_name"),
                        rows.getString("last_name"),
                        rows.getString("specialty")));
            }
            return doctors;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load doctors", e);
        }
    }
}