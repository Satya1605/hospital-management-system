package com.hospital.util;

import com.hospital.db.Db;

import java.sql.SQLException;

/** Writes security-relevant events to the audit_log table. Never throws. */
public final class Audit {
    private Audit() {}

    public static void log(String action, String details) {
        logAs(Session.username == null ? "-" : Session.username, action, details);
    }

    public static void logAs(String user, String action, String details) {
        try {
            if (details != null && details.length() > 250) details = details.substring(0, 250);
            if (user != null && user.length() > 50) user = user.substring(0, 50);
            Db.update("INSERT INTO audit_log (username, action, details) VALUES (?,?,?)", user, action, details);
        } catch (SQLException ignored) { }
    }
}
