package com.hospital.ui;

import com.hospital.db.Db;
import com.hospital.util.Audit;
import com.hospital.util.Security;
import com.hospital.util.Session;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

/** Lets a signed-in user change their own password. */
public final class ChangePasswordDialog {
    private ChangePasswordDialog() {}

    /** @return true if the password was changed */
    public static boolean show(Window owner, boolean forced) {
        FormDialog d = new FormDialog(owner, forced ? "Set a New Password" : "Change Password");
        JPasswordField cur = d.add("Current password", new JPasswordField());
        JPasswordField n1 = d.add("New password", new JPasswordField());
        JPasswordField n2 = d.add("Confirm new", new JPasswordField());
        cur.putClientProperty("JTextField.showRevealButton", true);
        n1.putClientProperty("JTextField.showRevealButton", true);

        d.setSaver(() -> {
            char[] c = cur.getPassword(), a = n1.getPassword(), b = n2.getPassword();
            try {
                Object hash = Db.scalar("SELECT password_hash FROM users WHERE id=?", Session.userId);
                if (hash == null || !Security.verify(c, (String) hash))
                    throw new IllegalArgumentException("Current password is incorrect.");
                if (!Arrays.equals(a, b)) throw new IllegalArgumentException("New passwords do not match.");
                if (Arrays.equals(a, c)) throw new IllegalArgumentException("New password must differ from the current one.");
                Security.checkPolicy(a);
                Db.update("UPDATE users SET password_hash=?, must_change=0 WHERE id=?", Security.hash(a), Session.userId);
                Session.mustChange = false;
                Audit.log("PASSWORD_CHANGE", "User changed own password");
            } finally {
                Arrays.fill(c, '\0');
                Arrays.fill(a, '\0');
                Arrays.fill(b, '\0');
            }
        });
        return d.showDialog();
    }
}
