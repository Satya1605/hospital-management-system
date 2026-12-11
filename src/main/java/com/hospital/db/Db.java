package com.hospital.db;

import com.hospital.util.Security;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Database access helper. Every query uses PreparedStatements (no SQL injection)
 * and every connection is closed automatically.
 */
public final class Db {
    private Db() {}

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/hospital_pro?createDatabaseIfNotExist=true"
            + "&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
    private static final Properties PROPS = new Properties();

    static {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); } catch (ClassNotFoundException ignored) { }
        try (InputStream in = Db.class.getResourceAsStream("/config.properties")) {
            if (in != null) PROPS.load(in);
        } catch (IOException ignored) { }
        Path external = Path.of("config.properties");           // project-root file wins
        if (Files.exists(external)) {
            try (InputStream in = Files.newInputStream(external)) { PROPS.load(in); }
            catch (IOException ignored) { }
        }
    }

    private static String cfg(String key, String env, String def) {
        String e = System.getenv(env);                             // env vars win over files
        if (e != null && !e.isBlank()) return e;
        return PROPS.getProperty(key, def);
    }

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(
                cfg("db.url", "HMS_DB_URL", DEFAULT_URL),
                cfg("db.user", "HMS_DB_USER", "root"),
                cfg("db.password", "HMS_DB_PASSWORD", ""));
    }


    private static void bind(PreparedStatement ps, Object[] p) throws SQLException {
        for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
    }

    public static List<Object[]> query(String sql, Object... p) throws SQLException {
        try (Connection c = get(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                int n = rs.getMetaData().getColumnCount();
                List<Object[]> out = new ArrayList<>();
                while (rs.next()) {
                    Object[] row = new Object[n];
                    for (int i = 0; i < n; i++) row[i] = rs.getObject(i + 1);
                    out.add(row);
                }
                return out;
            }
        }
    }

    public static Object scalar(String sql, Object... p) throws SQLException {
        List<Object[]> r = query(sql, p);
        return r.isEmpty() ? null : r.get(0)[0];
    }

    public static long count(String sql, Object... p) throws SQLException {
        Object o = scalar(sql, p);
        return o == null ? 0 : ((Number) o).longValue();
    }

    public static int update(String sql, Object... p) throws SQLException {
        try (Connection c = get(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            return ps.executeUpdate();
        }
    }

    /** Runs an INSERT and returns the generated id. */
    public static long insert(String sql, Object... p) throws SQLException {
        try (Connection c = get(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, p);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { return k.next() ? k.getLong(1) : -1; }
        }
    }


    private static final String[] DDL = {
        "CREATE TABLE IF NOT EXISTS users ("
            + "id INT AUTO_INCREMENT PRIMARY KEY,"
            + "username VARCHAR(50) NOT NULL UNIQUE,"
            + "password_hash VARCHAR(255) NOT NULL,"
            + "full_name VARCHAR(100) NOT NULL,"
            + "role VARCHAR(20) NOT NULL DEFAULT 'STAFF',"
            + "failed_attempts INT NOT NULL DEFAULT 0,"
            + "locked_until TIMESTAMP NULL DEFAULT NULL,"
            + "must_change INT NOT NULL DEFAULT 0,"
            + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)",

        "CREATE TABLE IF NOT EXISTS patients ("
            + "id INT AUTO_INCREMENT PRIMARY KEY,"
            + "name VARCHAR(100) NOT NULL,"
            + "age INT NOT NULL,"
            + "gender VARCHAR(10) NOT NULL,"
            + "phone VARCHAR(20),"
            + "blood_group VARCHAR(5),"
            + "disease VARCHAR(150),"
            + "address VARCHAR(255),"
            + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "INDEX idx_patient_name (name))",

        "CREATE TABLE IF NOT EXISTS doctors ("
            + "id INT AUTO_INCREMENT PRIMARY KEY,"
            + "name VARCHAR(100) NOT NULL,"
            + "specialization VARCHAR(100) NOT NULL,"
            + "phone VARCHAR(20),"
            + "email VARCHAR(100),"
            + "fee DECIMAL(10,2) NOT NULL DEFAULT 0,"
            + "available_days VARCHAR(60),"
            + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "INDEX idx_doctor_name (name))",

        "CREATE TABLE IF NOT EXISTS appointments ("
            + "id INT AUTO_INCREMENT PRIMARY KEY,"
            + "patient_id INT NOT NULL,"
            + "doctor_id INT NOT NULL,"
            + "appt_date DATE NOT NULL,"
            + "appt_time TIME NOT NULL,"
            + "status VARCHAR(15) NOT NULL DEFAULT 'Scheduled',"
            + "notes VARCHAR(255),"
            + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "INDEX idx_appt_date (appt_date, doctor_id),"
            + "CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES patients(id),"
            + "CONSTRAINT fk_appt_doctor  FOREIGN KEY (doctor_id)  REFERENCES doctors(id))",

        "CREATE TABLE IF NOT EXISTS invoices ("
            + "id INT AUTO_INCREMENT PRIMARY KEY,"
            + "patient_id INT NOT NULL,"
            + "appointment_id INT NULL,"
            + "description VARCHAR(200) NOT NULL,"
            + "amount DECIMAL(10,2) NOT NULL,"
            + "status VARCHAR(10) NOT NULL DEFAULT 'Unpaid',"
            + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "paid_at TIMESTAMP NULL DEFAULT NULL,"
            + "CONSTRAINT fk_inv_patient FOREIGN KEY (patient_id) REFERENCES patients(id),"
            + "CONSTRAINT fk_inv_appt FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE SET NULL)",

        "CREATE TABLE IF NOT EXISTS audit_log ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY,"
            + "username VARCHAR(50),"
            + "action VARCHAR(40),"
            + "details VARCHAR(255),"
            + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)"
    };

    /** Creates the database/tables if needed and seeds the first admin account. */
    public static void init() throws SQLException {
        try (Connection c = get(); Statement st = c.createStatement()) {
            for (String sql : DDL) st.execute(sql);
        }
        if (count("SELECT COUNT(*) FROM users") == 0) {
            update("INSERT INTO users (username, password_hash, full_name, role, must_change) VALUES (?,?,?,?,1)",
                    "admin", Security.hash("admin123".toCharArray()), "System Administrator", "ADMIN");
        }
    }
}
