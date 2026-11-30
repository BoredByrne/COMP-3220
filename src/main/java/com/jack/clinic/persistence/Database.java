package com.jack.clinic.persistence;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

//AI USED

public class Database {

    private static final String[] SCHEMA = {
        """
        CREATE TABLE IF NOT EXISTS specialty (
          id   INTEGER PRIMARY KEY,
          name TEXT NOT NULL UNIQUE
        )""",
        """
        CREATE TABLE IF NOT EXISTS user_account (
          id            INTEGER PRIMARY KEY,
          username      TEXT NOT NULL UNIQUE,
          password_hash TEXT NOT NULL,
          salt          TEXT NOT NULL,
          role          TEXT NOT NULL CHECK (role IN ('PATIENT', 'DOCTOR', 'RECEPTIONIST'))
        )""",
        """
        CREATE TABLE IF NOT EXISTS patient (
          id            INTEGER PRIMARY KEY,
          account_id    INTEGER UNIQUE REFERENCES user_account(id),
          first_name    TEXT NOT NULL,
          last_name     TEXT NOT NULL,
          date_of_birth TEXT NOT NULL,
          phone         TEXT,
          email         TEXT
        )""",
        """
        CREATE TABLE IF NOT EXISTS doctor (
          id           INTEGER PRIMARY KEY,
          account_id   INTEGER NOT NULL UNIQUE REFERENCES user_account(id),
          first_name   TEXT NOT NULL,
          last_name    TEXT NOT NULL,
          specialty_id INTEGER NOT NULL REFERENCES specialty(id)
        )""",
        """
        CREATE TABLE IF NOT EXISTS time_slot (
          id         INTEGER PRIMARY KEY,
          doctor_id  INTEGER NOT NULL REFERENCES doctor(id),
          slot_date  TEXT NOT NULL,
          start_time TEXT NOT NULL,
          blocked    INTEGER NOT NULL DEFAULT 0 CHECK (blocked IN (0, 1)),
          UNIQUE (doctor_id, slot_date, start_time)
        )""",
        """
        CREATE TABLE IF NOT EXISTS appointment (
          id           INTEGER PRIMARY KEY,
          slot_id      INTEGER NOT NULL REFERENCES time_slot(id),
          patient_id   INTEGER NOT NULL REFERENCES patient(id),
          status       TEXT NOT NULL CHECK (status IN ('BOOKED', 'CANCELLED')),
          booked_at    TEXT NOT NULL,
          cancelled_at TEXT,
          cancelled_by INTEGER REFERENCES user_account(id),
          CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL))
        )""",
        """
        CREATE UNIQUE INDEX IF NOT EXISTS ux_one_active_booking_per_slot
          ON appointment (slot_id) WHERE status = 'BOOKED'""",
        """
        CREATE INDEX IF NOT EXISTS ix_appointment_patient ON appointment (patient_id)"""
    };

    private static final String[] SAMPLE_DATA = {
        """
        INSERT OR IGNORE INTO specialty (id, name) VALUES
          (1, 'General Practice'), (2, 'Cardiology'), (3, 'Dermatology')""",
        """
        INSERT OR IGNORE INTO user_account (id, username, password_hash, salt, role) VALUES
          (1, 'asmith', 'not-set', 'not-set', 'DOCTOR'),
          (2, 'bchen', 'not-set', 'not-set', 'DOCTOR'),
          (3, 'cmartin', 'not-set', 'not-set', 'DOCTOR'),
          (4, 'reception', 'not-set', 'not-set', 'RECEPTIONIST')""",
        """
        INSERT OR IGNORE INTO doctor (id, account_id, first_name, last_name, specialty_id) VALUES
          (1, 1, 'Ana', 'Smith', 1),
          (2, 2, 'Ben', 'Chen', 2),
          (3, 3, 'Clara', 'Martin', 3)""",
        """
        INSERT OR IGNORE INTO patient (id, first_name, last_name, date_of_birth) VALUES
          (1, 'Liam', 'Brown', '1990-04-12'),
          (2, 'Emma', 'Wilson', '1985-09-30'),
          (3, 'Noah', 'Taylor', '2001-01-05')"""
    };

    private final String url;

    public Database(Path file) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create the folder for " + file, e);
        }
        this.url = "jdbc:sqlite:" + file;
    }

    public Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
        return connection;
    }

    public void createTables() {
        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            for (String sql : SCHEMA) {
                statement.execute(sql);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not create the database tables", e);
        }
    }

    public void insertSampleData() {
        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            for (String sql : SAMPLE_DATA) {
                statement.execute(sql);
            }
            connection.commit();
        } catch (SQLException e) {
            throw new DataAccessException("Could not insert the sample data", e);
        }
    }
}