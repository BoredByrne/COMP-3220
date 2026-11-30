package com.jack.clinic.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.jack.clinic.domain.Patient;

//AI USED

public class PatientRepository {

    private final Database database;

    public PatientRepository(Database database) {
        this.database = database;
    }

    public List<Patient> findAll() {
        String sql = "SELECT id, first_name, last_name, date_of_birth FROM patient "
                + "ORDER BY last_name, first_name";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<Patient> patients = new ArrayList<>();
            while (rows.next()) {
                patients.add(new Patient(
                        rows.getLong("id"),
                        rows.getString("first_name"),
                        rows.getString("last_name"),
                        LocalDate.parse(rows.getString("date_of_birth"))));
            }
            return patients;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load patients", e);
        }
    }
}