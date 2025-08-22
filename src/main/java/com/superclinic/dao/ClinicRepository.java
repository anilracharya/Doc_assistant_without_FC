package com.superclinic.dao;

import com.superclinic.model.Doctor;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ClinicRepository {
    private final Connection conn;

    public ClinicRepository() {
        try {
            this.conn = DriverManager.getConnection("jdbc:h2:mem:clinic;DB_CLOSE_DELAY=-1");
            initSchema();
            seed();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void initSchema() throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE doctors(
                  id INT AUTO_INCREMENT PRIMARY KEY,
                  name VARCHAR(100) NOT NULL,
                  department VARCHAR(100) NOT NULL
                );
            """);
            st.execute("""
                CREATE TABLE availability(
                  id INT AUTO_INCREMENT PRIMARY KEY,
                  doctor_id INT NOT NULL,
                  weekday INT NOT NULL,        -- 1=Mon ... 7=Sun
                  start_time TIME NOT NULL,
                  end_time   TIME NOT NULL,
                  FOREIGN KEY (doctor_id) REFERENCES doctors(id)
                );
            """);
            st.execute("""
                CREATE TABLE appointments(
                  id INT AUTO_INCREMENT PRIMARY KEY,
                  doctor_id INT NOT NULL,
                  patient_name VARCHAR(120) NOT NULL,
                  appt_start TIMESTAMP NOT NULL,
                  appt_end   TIMESTAMP NOT NULL,
                  status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED',
                  FOREIGN KEY (doctor_id) REFERENCES doctors(id)
                );
            """);
        }
    }

    private void seed() throws SQLException {
        // Doctors
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO doctors(name, department) VALUES (?,?)")) {
            ps.setString(1, "Dr X"); ps.setString(2, "Orthopedics"); ps.executeUpdate();
            ps.setString(1, "Dr Y"); ps.setString(2, "Orthopedics"); ps.executeUpdate();
            ps.setString(1, "Dr Rao"); ps.setString(2, "Cardiology"); ps.executeUpdate();
        }
        // Availability: Mon-Fri 10:00-13:00 and 14:30-17:30 for each doctor
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO availability(doctor_id, weekday, start_time, end_time) VALUES (?,?,?,?)")) {
            for (int docId=1; docId<=3; docId++) {
                for (int wd=1; wd<=5; wd++) {
                    ps.setInt(1, docId); ps.setInt(2, wd);
                    ps.setTime(3, Time.valueOf("10:00:00")); ps.setTime(4, Time.valueOf("13:00:00")); ps.addBatch();
                    ps.setInt(1, docId); ps.setInt(2, wd);
                    ps.setTime(3, Time.valueOf("14:30:00")); ps.setTime(4, Time.valueOf("17:30:00")); ps.addBatch();
                }
            }
            ps.executeBatch();
        }
    }

    public Doctor resolveDoctor(String doctorName, String dept) {
        try {
            if (doctorName != null) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT id,name,department FROM doctors WHERE LOWER(name)=LOWER(?)")) {
                    ps.setString(1, doctorName);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) return new Doctor(rs.getInt(1), rs.getString(2), rs.getString(3));
                    }
                }
            }
            if (dept != null) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT id,name,department FROM doctors WHERE LOWER(department)=LOWER(?) ORDER BY id LIMIT 1")) {
                    ps.setString(1, dept);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) return new Doctor(rs.getInt(1), rs.getString(2), rs.getString(3));
                    }
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public List<Slot> freeSlots(int doctorId, LocalDate date) {
        try {
            int weekday = date.getDayOfWeek().getValue(); // 1..7
            List<Slot> slots = new ArrayList<>();

            // Get availability windows
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT start_time, end_time FROM availability WHERE doctor_id=? AND weekday=?")) {
                ps.setInt(1, doctorId);
                ps.setInt(2, weekday);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        LocalTime s = rs.getTime(1).toLocalTime();
                        LocalTime e = rs.getTime(2).toLocalTime();
                        // 30-min slots
                        LocalTime t = s;
                        while (t.plusMinutes(30).compareTo(e) <= 0) {
                            LocalDateTime start = LocalDateTime.of(date, t);
                            LocalDateTime end = start.plusMinutes(30);
                            if (isFree(doctorId, start, end)) {
                                slots.add(new Slot(start, end));
                            }
                            t = t.plusMinutes(30);
                        }
                    }
                }
            }
            return slots;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private boolean isFree(int doctorId, LocalDateTime start, LocalDateTime end) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM appointments WHERE doctor_id=? AND status='CONFIRMED' AND NOT (appt_end<=? OR appt_start>=?)")) {
            ps.setInt(1, doctorId);
            ps.setTimestamp(2, Timestamp.valueOf(start));
            ps.setTimestamp(3, Timestamp.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) == 0;
            }
        }
    }

    public boolean book(int doctorId, String patient, LocalDateTime start) {
        try {
            LocalDateTime end = start.plusMinutes(30);
            if (!isFree(doctorId, start, end)) return false;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO appointments(doctor_id, patient_name, appt_start, appt_end, status) VALUES (?,?,?,?, 'CONFIRMED')")) {
                ps.setInt(1, doctorId);
                ps.setString(2, patient);
                ps.setTimestamp(3, Timestamp.valueOf(start));
                ps.setTimestamp(4, Timestamp.valueOf(end));
                ps.executeUpdate();
                return true;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean cancelLatest(Integer doctorId, String patient, LocalDate date) {
        try {
            StringBuilder sql = new StringBuilder("SELECT id FROM appointments WHERE status='CONFIRMED'");
            if (doctorId != null) sql.append(" AND doctor_id=").append(doctorId);
            if (patient != null) 
                sql.append(" AND LOWER(patient_name)=LOWER('")
                .append(patient.replace("'", "''"))
                .append("')");
            if (date != null) {
                sql.append(" AND CAST(appt_start AS DATE)='").append(date).append("'");
            }
            sql.append(" ORDER BY appt_start DESC LIMIT 1");
            int id = -1;
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql.toString())) {
                if (rs.next()) id = rs.getInt(1);
            }
            if (id < 0) return false;
            try (PreparedStatement ps = conn.prepareStatement("UPDATE appointments SET status='CANCELLED' WHERE id=?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                return true;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public String info(Integer doctorId, String patient, LocalDate date) {
        try {
            StringBuilder sql = new StringBuilder("SELECT doctor_id, patient_name, appt_start, appt_end, status FROM appointments WHERE 1=1");
            if (doctorId != null) sql.append(" AND doctor_id=").append(doctorId);
            if (patient != null) 
                    sql.append(" AND LOWER(patient_name)=LOWER('")
                    .append(patient.replace("'", "''"))
                    .append("')");

            if (date != null) sql.append(" AND CAST(appt_start AS DATE)='").append(date).append("'");
            sql.append(" ORDER BY appt_start DESC LIMIT 1");
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql.toString())) {
                if (rs.next()) {
                    int did = rs.getInt(1);
                    String p = rs.getString(2);
                    LocalDateTime s = rs.getTimestamp(3).toLocalDateTime();
                    LocalDateTime e = rs.getTimestamp(4).toLocalDateTime();
                    String status = rs.getString(5);
                    return "DoctorId=" + did + ", patient=" + p + ", " + s + " - " + e + ", status=" + status;
                }
                return null;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
