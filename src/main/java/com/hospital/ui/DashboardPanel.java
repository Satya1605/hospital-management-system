package com.hospital.ui;

import com.hospital.db.Db;
import com.hospital.util.Fmt;
import com.hospital.util.Session;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DashboardPanel extends JPanel implements Refreshable {
    private final StatCard patients = new StatCard("\uD83D\uDC64", "Total Patients", new Color(0x0E9F8E), new Color(0x14C4AE));
    private final StatCard doctors = new StatCard("\uD83E\uDE7A", "Doctors", new Color(0x3B82F6), new Color(0x60A5FA));
    private final StatCard today = new StatCard("\uD83D\uDCC5", "Today's Appointments", new Color(0x8B5CF6), new Color(0xA78BFA));
    private final StatCard pending = new StatCard("\uD83D\uDCB3", "Pending Payments", new Color(0xE08A00), new Color(0xF5B041));
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Date", "Time", "Patient", "Doctor", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final BarChart chart = new BarChart();
    private final JLabel welcome = UI.heading("", 24f);

    public DashboardPanel() {
        super(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(8, 24, 24, 24));

        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        head.add(welcome);
        head.add(new UI.MutedLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"))));

        JPanel cards = new JPanel(new GridLayout(1, 4, 16, 0));
        cards.setOpaque(false);
        cards.add(patients);
        cards.add(doctors);
        cards.add(today);
        cards.add(pending);

        JPanel top = new JPanel(new BorderLayout(0, 18));
        top.setOpaque(false);
        top.add(head, BorderLayout.NORTH);
        top.add(cards, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // upcoming appointments
        JTable table = new JTable(model);
        UI.styleTable(table);
        table.getColumn("Status").setCellRenderer(new UI.StatusRenderer());
        UI.Card left = new UI.Card(new BorderLayout(0, 10));
        left.add(UI.heading("Upcoming Appointments", 16f), BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(null);
        left.add(sp, BorderLayout.CENTER);

        UI.Card right = new UI.Card(new BorderLayout(0, 10));
        right.add(UI.heading("Appointments - Next 7 Days", 16f), BorderLayout.NORTH);
        right.add(chart, BorderLayout.CENTER);

        JPanel mid = new JPanel(new GridBagLayout());
        mid.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        g.gridx = 0; g.weightx = 0.58; g.insets = new Insets(0, 0, 0, 9);
        mid.add(left, g);
        g.gridx = 1; g.weightx = 0.42; g.insets = new Insets(0, 9, 0, 0);
        mid.add(right, g);
        add(mid, BorderLayout.CENTER);
    }

    @Override public void refresh() {
        welcome.setText("Welcome back, " + (Session.fullName == null ? "" : Session.fullName) + " \uD83D\uDC4B");
        try {
            patients.setValue(String.valueOf(Db.count("SELECT COUNT(*) FROM patients")));
            doctors.setValue(String.valueOf(Db.count("SELECT COUNT(*) FROM doctors")));
            today.setValue(String.valueOf(Db.count("SELECT COUNT(*) FROM appointments WHERE appt_date=CURDATE() AND status<>'Cancelled'")));
            pending.setValue(Fmt.money(Db.scalar("SELECT COALESCE(SUM(amount),0) FROM invoices WHERE status='Unpaid'")));

            model.setRowCount(0);
            for (Object[] r : Db.query("SELECT a.appt_date, a.appt_time, p.name, d.name, a.status FROM appointments a "
                    + "JOIN patients p ON p.id=a.patient_id JOIN doctors d ON d.id=a.doctor_id "
                    + "WHERE a.status='Scheduled' AND a.appt_date>=CURDATE() ORDER BY a.appt_date, a.appt_time LIMIT 8")) {
                model.addRow(new Object[]{r[0], Fmt.cell(r[1]), r[2], r[3], r[4]});
            }

            Map<LocalDate, Integer> perDay = new HashMap<>();
            List<Object[]> rows = Db.query("SELECT appt_date, COUNT(*) FROM appointments "
                    + "WHERE appt_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 6 DAY) AND status<>'Cancelled' GROUP BY appt_date");
            for (Object[] r : rows) perDay.put(LocalDate.parse(String.valueOf(r[0])), ((Number) r[1]).intValue());
            String[] labels = new String[7];
            int[] vals = new int[7];
            for (int i = 0; i < 7; i++) {
                LocalDate d = LocalDate.now().plusDays(i);
                labels[i] = d.format(DateTimeFormatter.ofPattern("EEE d"));
                vals[i] = perDay.getOrDefault(d, 0);
            }
            chart.setData(labels, vals);
        } catch (SQLException ex) {
            UI.error(this, "Could not load dashboard: " + ex.getMessage());
        }
    }
}
