package com.hospital.modules;

import com.hospital.db.Db;
import com.hospital.ui.CrudPanel;
import com.hospital.ui.FormDialog;
import com.hospital.ui.UI;
import com.hospital.util.Audit;
import com.hospital.util.Fmt;
import com.hospital.util.Item;
import com.hospital.util.V;

import javax.swing.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static com.hospital.util.Fmt.num;
import static com.hospital.util.Fmt.str;

public class AppointmentsPanel extends CrudPanel {

    // model column order (ID, PatientID, DoctorID are 0,1,2; PatientID & DoctorID are hidden)
    public AppointmentsPanel() {
        super("Appointments", "Schedule visits, avoid double-booking, track status",
                new String[]{"ID", "PatientID", "DoctorID", "Patient", "Doctor", "Specialization", "Date", "Time", "Status", "Notes"},
                new String[]{"PatientID", "DoctorID"}, true, true, true);
        renderColumn("Status", new UI.StatusRenderer());

        JButton done = UI.success("Mark Completed");
        done.addActionListener(e -> setStatus("Completed"));
        JButton cancel = UI.secondary("Cancel Visit");
        cancel.addActionListener(e -> setStatus("Cancelled"));
        JButton invoice = UI.secondary("Create Invoice");
        invoice.addActionListener(e -> createInvoice());
        addAction(done);
        addAction(cancel);
        addAction(invoice);
    }

    @Override protected List<Object[]> fetch() throws SQLException {
        return Db.query("SELECT a.id, a.patient_id, a.doctor_id, p.name, d.name, d.specialization, "
                + "a.appt_date, a.appt_time, a.status, a.notes "
                + "FROM appointments a JOIN patients p ON p.id=a.patient_id JOIN doctors d ON d.id=a.doctor_id "
                + "ORDER BY a.appt_date DESC, a.appt_time DESC");
    }

    @Override protected void onAdd() { form(null); }
    @Override protected void onEdit(Object[] r) { form(r); }

    @Override protected void onDelete(Object[] r) throws SQLException {
        Db.update("DELETE FROM appointments WHERE id=?", num(r[0]));
        Audit.log("APPT_DELETE", "Deleted appointment #" + r[0]);
    }


    private void setStatus(String status) {
        Object[] r = selected();
        if (r == null) return;
        try {
            Db.update("UPDATE appointments SET status=? WHERE id=?", status, num(r[0]));
            Audit.log("APPT_STATUS", "Appointment #" + r[0] + " -> " + status);
            refresh();
        } catch (SQLException ex) {
            UI.error(this, ex.getMessage());
        }
    }

    private void createInvoice() {
        Object[] r = selected();
        if (r == null) return;
        try {
            if (Db.count("SELECT COUNT(*) FROM invoices WHERE appointment_id=?", num(r[0])) > 0) {
                UI.info(this, "An invoice already exists for this appointment.");
                return;
            }
            BigDecimal fee = (BigDecimal) Db.scalar("SELECT fee FROM doctors WHERE id=?", num(r[2]));
            long id = Db.insert("INSERT INTO invoices (patient_id, appointment_id, description, amount) VALUES (?,?,?,?)",
                    num(r[1]), num(r[0]), "Consultation - " + r[4] + " (" + r[6] + ")", fee);
            Audit.log("INVOICE_ADD", "Invoice #" + id + " for appointment #" + r[0]);
            UI.info(this, "Invoice #" + id + " created for " + Fmt.money(fee) + ".\nOpen the Billing page to collect payment.");
        } catch (SQLException ex) {
            UI.error(this, ex.getMessage());
        }
    }


    private void form(Object[] r) {
        List<Item> patients, doctors;
        try {
            patients = Item.load("SELECT id, CONCAT(name, '  (#', id, ')') FROM patients ORDER BY name");
            doctors = Item.load("SELECT id, CONCAT(name, '  -  ', specialization) FROM doctors ORDER BY name");
        } catch (SQLException ex) {
            UI.error(this, ex.getMessage());
            return;
        }
        if (patients.isEmpty() || doctors.isEmpty()) {
            UI.info(this, "Please register at least one patient and add one doctor first.");
            return;
        }
        boolean isNew = r == null;
        int apptId = isNew ? 0 : num(r[0]);

        FormDialog d = new FormDialog(owner(), isNew ? "Schedule Appointment" : "Edit Appointment");
        JComboBox<Item> patBox = d.add("Patient *", new JComboBox<>(patients.toArray(new Item[0])));
        JComboBox<Item> docBox = d.add("Doctor *", new JComboBox<>(doctors.toArray(new Item[0])));
        JSpinner date = d.add("Date *", UI.dateSpinner(isNew ? LocalDate.now() : LocalDate.parse(str(r[6]))));
        JComboBox<String> time = d.add("Time *", UI.timeSlots(isNew ? LocalTime.of(10, 0) : LocalTime.parse(str(r[7]))));
        JComboBox<String> status = d.add("Status", new JComboBox<>(new String[]{"Scheduled", "Completed", "Cancelled"}));
        JTextField notes = d.add("Notes", new JTextField(isNew ? "" : str(r[9])));
        if (!isNew) {
            Item.select(patBox, num(r[1]));
            Item.select(docBox, num(r[2]));
            status.setSelectedItem(str(r[8]));
        }

        d.setSaver(() -> {
            Item p = (Item) patBox.getSelectedItem();
            Item dc = (Item) docBox.getSelectedItem();
            LocalDate day = UI.getDate(date);
            LocalTime at = LocalTime.parse((String) time.getSelectedItem());
            String st = (String) status.getSelectedItem();
            String note = V.max(notes.getText(), 255, "Notes");

            if (isNew && day.isBefore(LocalDate.now()))
                throw new IllegalArgumentException("Appointment date cannot be in the past.");
            if (isNew && day.equals(LocalDate.now()) && at.isBefore(LocalTime.now()))
                throw new IllegalArgumentException("That time has already passed today.");

            java.sql.Date sqlDay = java.sql.Date.valueOf(day);
            java.sql.Time sqlTime = java.sql.Time.valueOf(at);
            if (!"Cancelled".equals(st)) {
                if (Db.count("SELECT COUNT(*) FROM appointments WHERE doctor_id=? AND appt_date=? AND appt_time=? "
                        + "AND status<>'Cancelled' AND id<>?", dc.id(), sqlDay, sqlTime, apptId) > 0)
                    throw new IllegalArgumentException("This doctor is already booked at that date and time.");
                if (Db.count("SELECT COUNT(*) FROM appointments WHERE patient_id=? AND appt_date=? AND appt_time=? "
                        + "AND status<>'Cancelled' AND id<>?", p.id(), sqlDay, sqlTime, apptId) > 0)
                    throw new IllegalArgumentException("This patient already has an appointment at that time.");
            }
            if (isNew) {
                long id = Db.insert("INSERT INTO appointments (patient_id, doctor_id, appt_date, appt_time, status, notes) VALUES (?,?,?,?,?,?)",
                        p.id(), dc.id(), sqlDay, sqlTime, st, note);
                Audit.log("APPT_ADD", "Appointment #" + id + " on " + day + " " + at);
            } else {
                Db.update("UPDATE appointments SET patient_id=?, doctor_id=?, appt_date=?, appt_time=?, status=?, notes=? WHERE id=?",
                        p.id(), dc.id(), sqlDay, sqlTime, st, note, apptId);
                Audit.log("APPT_EDIT", "Appointment #" + apptId + " updated");
            }
        });
        if (d.showDialog()) refresh();
    }
}
