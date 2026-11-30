package com.jack.clinic.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.jack.clinic.domain.Patient;

//AI USED
public class PatientRepository {

    private final Database database;

    public PatientRepository(Database database) {
        this.database = database;
    }

    public Patient save(Patient patient) {
        String sql = "INSERT INTO patient (first_name, last_name, date_of_birth) VALUES (?, ?, ?)";
        try (Connection connection = database.connect()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, patient.firstName());
                statement.setString(2, patient.lastName());
                statement.setString(3, patient.dateOfBirth().toString());
                statement.executeUpdate();
            }
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
                result.next();
                return patient.withId(result.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the patient", e);
        }
    }

    public boolean existsWithNameAndBirthDate(String firstName, String lastName, LocalDate dateOfBirth) {
        String sql = "SELECT 1 FROM patient WHERE lower(first_name) = lower(?) "
                + "AND lower(last_name) = lower(?) AND date_of_birth = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, firstName);
            statement.setString(2, lastName);
            statement.setString(3, dateOfBirth.toString());
            try (ResultSet row = statement.executeQuery()) {
                return row.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check for an existing patient", e);
        }
    }

    public Optional<Patient> findById(long id) {
        String sql = "SELECT id, first_name, last_name, date_of_birth FROM patient WHERE id = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Patient(
                        row.getLong("id"),
                        row.getString("first_name"),
                        row.getString("last_name"),
                        LocalDate.parse(row.getString("date_of_birth"))));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the patient", e);
        }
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