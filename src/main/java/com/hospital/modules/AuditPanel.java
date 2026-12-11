package com.hospital.modules;

import com.hospital.db.Db;
import com.hospital.ui.CrudPanel;

import java.sql.SQLException;
import java.util.List;

/** Read-only security / activity log (admin only). */
public class AuditPanel extends CrudPanel {

    public AuditPanel() {
        super("Audit Log", "Who did what, and when (latest 1000 events)",
                new String[]{"Time", "User", "Action", "Details"}, new String[]{}, false, false, false);
    }

    @Override protected List<Object[]> fetch() throws SQLException {
        return Db.query("SELECT created_at, username, action, details FROM audit_log ORDER BY id DESC LIMIT 1000");
    }
}
