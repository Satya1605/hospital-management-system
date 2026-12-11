package com.hospital.modules;

import com.hospital.db.Db;
import com.hospital.ui.CrudPanel;
import com.hospital.ui.FormDialog;
import com.hospital.ui.UI;
import com.hospital.util.Audit;
import com.hospital.util.Security;
import com.hospital.util.Session;
import com.hospital.util.V;

import javax.swing.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Arrays;

import static com.hospital.util.Fmt.num;
import static com.hospital.util.Fmt.str;

/** Admin-only user management. */
public class UsersPanel extends CrudPanel {

    public UsersPanel() {
        super("User Accounts", "Create staff logins, reset passwords, unlock accounts",
                new String[]{"ID", "Username", "Full Name", "Role", "Locked", "Created"},
                new String[]{}, true, true, true);
        renderColumn("Locked", new UI.StatusRenderer());
        JButton unlock = UI.secondary("Unlock Account");
        unlock.addActionListener(e -> unlock());
        addAction(unlock);
    }

    @Override protected List<Object[]> fetch() throws SQLException {
        return Db.query("SELECT id, username, full_name, role, "
                + "IF(locked_until IS NOT NULL AND locked_until > NOW(), 'Yes', 'No'), created_at FROM users ORDER BY id");
    }

    @Override protected void onAdd() { form(null); }
    @Override protected void onEdit(Object[] r) { form(r); }

    @Override protected void onDelete(Object[] r) throws SQLException {
        if (num(r[0]) == Session.userId) throw new SQLException("You cannot delete your own account.");
        if ("ADMIN".equals(r[3]) && Db.count("SELECT COUNT(*) FROM users WHERE role='ADMIN'") <= 1)
            throw new SQLException("You cannot delete the last administrator.");
        Db.update("DELETE FROM users WHERE id=?", num(r[0]));
        Audit.log("USER_DELETE", "Deleted user " + r[1]);
    }

    private void unlock() {
        Object[] r = selected();
        if (r == null) return;
        try {
            Db.update("UPDATE users SET failed_attempts=0, locked_until=NULL WHERE id=?", num(r[0]));
            Audit.log("USER_UNLOCK", "Unlocked " + r[1]);
            refresh();
        } catch (SQLException ex) {
            UI.error(this, ex.getMessage());
        }
    }

    private void form(Object[] r) {
        boolean isNew = r == null;
        FormDialog d = new FormDialog(owner(), isNew ? "Create User" : "Edit User");
        JTextField user = d.add("Username *", new JTextField(isNew ? "" : str(r[1])));
        user.setEnabled(isNew);
        JTextField name = d.add("Full name *", new JTextField(isNew ? "" : str(r[2])));
        JComboBox<String> role = d.add("Role", new JComboBox<>(new String[]{"STAFF", "ADMIN"}));
        JPasswordField pw = d.add(isNew ? "Password *" : "New password", new JPasswordField());
        JPasswordField pw2 = d.add("Confirm password", new JPasswordField());
        if (!isNew) role.setSelectedItem(str(r[3]));

        d.setSaver(() -> {
            String n = V.required(name.getText(), "Full name");
            String rl = (String) role.getSelectedItem();
            char[] a = pw.getPassword(), b = pw2.getPassword();
            try {
                boolean setPw = isNew || a.length > 0;
                if (setPw) {
                    if (!Arrays.equals(a, b)) throw new IllegalArgumentException("Passwords do not match.");
                    Security.checkPolicy(a);
                }
                if (isNew) {
                    String u = user.getText().trim();
                    if (!u.matches("[A-Za-z0-9_.]{3,30}"))
                        throw new IllegalArgumentException("Username: 3-30 letters, digits, '_' or '.'");
                    if (Db.count("SELECT COUNT(*) FROM users WHERE username=?", u) > 0)
                        throw new IllegalArgumentException("That username is already taken.");
                    Db.insert("INSERT INTO users (username, password_hash, full_name, role, must_change) VALUES (?,?,?,?,1)",
                            u, Security.hash(a), n, rl);
                    Audit.log("USER_ADD", "Created user " + u + " (" + rl + ")");
                } else {
                    if ("ADMIN".equals(r[3]) && !"ADMIN".equals(rl)
                            && Db.count("SELECT COUNT(*) FROM users WHERE role='ADMIN'") <= 1)
                        throw new IllegalArgumentException("There must be at least one administrator.");
                    Db.update("UPDATE users SET full_name=?, role=? WHERE id=?", n, rl, num(r[0]));
                    if (setPw) {
                        Db.update("UPDATE users SET password_hash=?, must_change=1, failed_attempts=0, locked_until=NULL WHERE id=?",
                                Security.hash(a), num(r[0]));
                        Audit.log("USER_PASSWORD_RESET", "Password reset for " + r[1]);
                    }
                    Audit.log("USER_EDIT", "Updated user " + r[1]);
                }
            } finally {
                Arrays.fill(a, '\0');
                Arrays.fill(b, '\0');
            }
        });
        if (d.showDialog()) refresh();
    }
}
