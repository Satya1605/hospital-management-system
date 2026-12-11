package com.hospital.modules;

import com.hospital.db.Db;
import com.hospital.ui.CrudPanel;
import com.hospital.ui.FormDialog;
import com.hospital.util.Audit;
import com.hospital.util.Session;
import com.hospital.util.V;

import javax.swing.*;
import java.sql.SQLException;
import java.util.List;

import static com.hospital.util.Fmt.num;
import static com.hospital.util.Fmt.str;

public class DoctorsPanel extends CrudPanel {

    public DoctorsPanel() {
        super("Doctors", "Manage doctors, specializations and consultation fees",
                new String[]{"ID", "Name", "Specialization", "Phone", "Email", "Fee (\u20B9)", "Available Days"},
                new String[]{}, Session.isAdmin(), Session.isAdmin(), Session.isAdmin());
    }

    @Override protected List<Object[]> fetch() throws SQLException {
        return Db.query("SELECT id, name, specialization, phone, email, fee, available_days FROM doctors ORDER BY name");
    }

    @Override protected void onAdd() { form(null); }
    @Override protected void onEdit(Object[] r) { form(r); }

    @Override protected void onDelete(Object[] r) throws SQLException {
        Db.update("DELETE FROM doctors WHERE id=?", num(r[0]));
        Audit.log("DOCTOR_DELETE", "Deleted doctor #" + r[0] + " " + r[1]);
    }

    private void form(Object[] r) {
        boolean isNew = r == null;
        FormDialog d = new FormDialog(owner(), isNew ? "Add Doctor" : "Edit Doctor");
        JTextField name = d.add("Full name *", new JTextField(isNew ? "" : str(r[1])));
        JTextField spec = d.add("Specialization *", new JTextField(isNew ? "" : str(r[2])));
        JTextField phone = d.add("Phone", new JTextField(isNew ? "" : str(r[3])));
        JTextField email = d.add("Email", new JTextField(isNew ? "" : str(r[4])));
        JTextField fee = d.add("Consultation fee (\u20B9) *", new JTextField(isNew ? "500.00" : str(r[5])));
        JTextField days = d.add("Available days", new JTextField(isNew ? "Mon-Sat" : str(r[6])));

        d.setSaver(() -> {
            String n = V.required(name.getText(), "Name");
            String s = V.required(spec.getText(), "Specialization");
            String ph = V.phone(phone.getText());
            String em = V.email(email.getText());
            var f = V.money(fee.getText(), "Fee");
            String av = V.max(days.getText(), 60, "Available days");
            if (isNew) {
                long id = Db.insert("INSERT INTO doctors (name, specialization, phone, email, fee, available_days) VALUES (?,?,?,?,?,?)",
                        n, s, ph, em, f, av);
                Audit.log("DOCTOR_ADD", "Added doctor #" + id + " " + n);
            } else {
                Db.update("UPDATE doctors SET name=?, specialization=?, phone=?, email=?, fee=?, available_days=? WHERE id=?",
                        n, s, ph, em, f, av, num(r[0]));
                Audit.log("DOCTOR_EDIT", "Updated doctor #" + r[0] + " " + n);
            }
        });
        if (d.showDialog()) refresh();
    }
}
