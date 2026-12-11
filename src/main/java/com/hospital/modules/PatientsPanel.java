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

public class PatientsPanel extends CrudPanel {

    public PatientsPanel() {
        super("Patients", "Register and manage patient records",
                new String[]{"ID", "Name", "Age", "Gender", "Phone", "Blood Group", "Condition", "Address", "Registered"},
                new String[]{}, true, true, Session.isAdmin());
    }

    @Override protected List<Object[]> fetch() throws SQLException {
        return Db.query("SELECT id, name, age, gender, phone, blood_group, disease, address, created_at FROM patients ORDER BY id DESC");
    }

    @Override protected void onAdd() { form(null); }
    @Override protected void onEdit(Object[] r) { form(r); }

    @Override protected void onDelete(Object[] r) throws SQLException {
        Db.update("DELETE FROM patients WHERE id=?", num(r[0]));
        Audit.log("PATIENT_DELETE", "Deleted patient #" + r[0] + " " + r[1]);
    }

    private void form(Object[] r) {
        boolean isNew = r == null;
        FormDialog d = new FormDialog(owner(), isNew ? "Register Patient" : "Edit Patient");
        JTextField name = d.add("Full name *", new JTextField(isNew ? "" : str(r[1])));
        JSpinner age = d.add("Age *", new JSpinner(new SpinnerNumberModel(isNew ? 30 : num(r[2]), 0, 120, 1)));
        JComboBox<String> gender = d.add("Gender *", new JComboBox<>(new String[]{"Male", "Female", "Other"}));
        JTextField phone = d.add("Phone", new JTextField(isNew ? "" : str(r[4])));
        JComboBox<String> blood = d.add("Blood group", new JComboBox<>(new String[]{"", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"}));
        JTextField disease = d.add("Condition / disease", new JTextField(isNew ? "" : str(r[6])));
        JTextField address = d.add("Address", new JTextField(isNew ? "" : str(r[7])));
        if (!isNew) { gender.setSelectedItem(str(r[3])); blood.setSelectedItem(str(r[5])); }

        d.setSaver(() -> {
            String n = V.required(name.getText(), "Name");
            String ph = V.phone(phone.getText());
            String dis = V.max(disease.getText(), 150, "Condition");
            String addr = V.max(address.getText(), 255, "Address");
            int a = (Integer) age.getValue();
            if (isNew) {
                long id = Db.insert("INSERT INTO patients (name, age, gender, phone, blood_group, disease, address) VALUES (?,?,?,?,?,?,?)",
                        n, a, gender.getSelectedItem(), ph, blood.getSelectedItem(), dis, addr);
                Audit.log("PATIENT_ADD", "Registered patient #" + id + " " + n);
            } else {
                Db.update("UPDATE patients SET name=?, age=?, gender=?, phone=?, blood_group=?, disease=?, address=? WHERE id=?",
                        n, a, gender.getSelectedItem(), ph, blood.getSelectedItem(), dis, addr, num(r[0]));
                Audit.log("PATIENT_EDIT", "Updated patient #" + r[0] + " " + n);
            }
        });
        if (d.showDialog()) refresh();
    }
}
