package com.hospital.modules;

import com.hospital.db.Db;
import com.hospital.ui.CrudPanel;
import com.hospital.ui.FormDialog;
import com.hospital.ui.UI;
import com.hospital.util.Audit;
import com.hospital.util.Item;
import com.hospital.util.Fmt;
import com.hospital.util.Session;
import com.hospital.util.V;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PrinterException;
import java.sql.SQLException;
import java.util.List;

import static com.hospital.util.Fmt.num;
import static com.hospital.util.Fmt.str;

public class BillingPanel extends CrudPanel {

    public BillingPanel() {
        super("Billing", "Invoices, payments and receipts",
                new String[]{"ID", "PatientID", "Patient", "Description", "Amount (\u20B9)", "Status", "Created", "Paid On"},
                new String[]{"PatientID"}, true, true, Session.isAdmin());
        renderColumn("Status", new UI.StatusRenderer());

        JButton paid = UI.success("Mark Paid");
        paid.addActionListener(e -> markPaid());
        JButton receipt = UI.secondary("Receipt");
        receipt.addActionListener(e -> showReceipt());
        addAction(paid);
        addAction(receipt);
    }

    @Override protected List<Object[]> fetch() throws SQLException {
        return Db.query("SELECT i.id, i.patient_id, p.name, i.description, i.amount, i.status, i.created_at, i.paid_at "
                + "FROM invoices i JOIN patients p ON p.id=i.patient_id ORDER BY i.id DESC");
    }

    @Override public void refresh() {
        super.refresh();
        try {
            Object[] t = Db.query("SELECT COALESCE(SUM(amount),0), COALESCE(SUM(CASE WHEN status='Paid' THEN amount END),0) FROM invoices").get(0);
            java.math.BigDecimal total = (java.math.BigDecimal) t[0], paid = (java.math.BigDecimal) t[1];
            footer.setText("Billed " + Fmt.money(total) + "   |   Collected " + Fmt.money(paid)
                    + "   |   Pending " + Fmt.money(total.subtract(paid)));
        } catch (SQLException ignored) { }
    }

    @Override protected void onAdd() { form(null); }
    @Override protected void onEdit(Object[] r) { form(r); }

    @Override protected void onDelete(Object[] r) throws SQLException {
        Db.update("DELETE FROM invoices WHERE id=?", num(r[0]));
        Audit.log("INVOICE_DELETE", "Deleted invoice #" + r[0]);
    }

    private void markPaid() {
        Object[] r = selected();
        if (r == null) return;
        try {
            Db.update("UPDATE invoices SET status='Paid', paid_at=COALESCE(paid_at, NOW()) WHERE id=?", num(r[0]));
            Audit.log("INVOICE_PAID", "Invoice #" + r[0] + " marked paid");
            refresh();
        } catch (SQLException ex) {
            UI.error(this, ex.getMessage());
        }
    }

    private void showReceipt() {
        Object[] r = selected();
        if (r == null) return;
        String line = "=".repeat(44);
        String text = line + "\n" + center("MEDICARE HOSPITAL", 44) + "\n" + center("PAYMENT RECEIPT", 44) + "\n" + line + "\n"
                + String.format("%-13s: #%s%n", "Invoice No", r[0])
                + String.format("%-13s: %s%n", "Date", r[6])
                + String.format("%-13s: %s%n", "Patient", r[2])
                + String.format("%-13s: %s%n", "Description", r[3])
                + String.format("%-13s: INR %s%n", "Amount", r[4])
                + String.format("%-13s: %s%n", "Status", String.valueOf(r[5]).toUpperCase())
                + (str(r[7]).isEmpty() ? "" : String.format("%-13s: %s%n", "Paid on", r[7]))
                + line + "\n" + String.format("%-13s: %s%n", "Issued by", Session.fullName)
                + center("Thank you. Get well soon!", 44) + "\n";

        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JDialog dlg = new JDialog(owner(), "Receipt #" + r[0], Dialog.ModalityType.APPLICATION_MODAL);
        JButton print = UI.primary("Print");
        JButton close = UI.secondary("Close");
        print.addActionListener(e -> {
            try { area.print(); } catch (PrinterException ex) { UI.error(dlg, "Printing failed: " + ex.getMessage()); }
        });
        close.addActionListener(e -> dlg.dispose());
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        b.add(close);
        b.add(print);
        dlg.add(new JScrollPane(area), BorderLayout.CENTER);
        dlg.add(b, BorderLayout.SOUTH);
        dlg.pack();
        dlg.setLocationRelativeTo(owner());
        dlg.setVisible(true);
    }

    private static String center(String s, int w) {
        int pad = Math.max(0, (w - s.length()) / 2);
        return " ".repeat(pad) + s;
    }

    private void form(Object[] r) {
        List<Item> patients;
        try {
            patients = Item.load("SELECT id, CONCAT(name, '  (#', id, ')') FROM patients ORDER BY name");
        } catch (SQLException ex) {
            UI.error(this, ex.getMessage());
            return;
        }
        if (patients.isEmpty()) { UI.info(this, "Please register a patient first."); return; }
        boolean isNew = r == null;

        FormDialog d = new FormDialog(owner(), isNew ? "New Invoice" : "Edit Invoice");
        JComboBox<Item> pat = d.add("Patient *", new JComboBox<>(patients.toArray(new Item[0])));
        JTextField desc = d.add("Description *", new JTextField(isNew ? "" : str(r[3])));
        JTextField amount = d.add("Amount (\u20B9) *", new JTextField(isNew ? "" : str(r[4])));
        JComboBox<String> status = d.add("Status", new JComboBox<>(new String[]{"Unpaid", "Paid"}));
        if (!isNew) { Item.select(pat, num(r[1])); status.setSelectedItem(str(r[5])); }

        d.setSaver(() -> {
            Item p = (Item) pat.getSelectedItem();
            String ds = V.required(desc.getText(), "Description");
            var amt = V.money(amount.getText(), "Amount");
            String st = (String) status.getSelectedItem();
            if (isNew) {
                long id = Db.insert("INSERT INTO invoices (patient_id, description, amount, status, paid_at) "
                        + "VALUES (?,?,?,?, IF(?='Paid', NOW(), NULL))", p.id(), ds, amt, st, st);
                Audit.log("INVOICE_ADD", "Invoice #" + id + " " + Fmt.money(amt));
            } else {
                Db.update("UPDATE invoices SET patient_id=?, description=?, amount=?, status=?, "
                        + "paid_at=IF(?='Paid', COALESCE(paid_at, NOW()), NULL) WHERE id=?",
                        p.id(), ds, amt, st, st, num(r[0]));
                Audit.log("INVOICE_EDIT", "Invoice #" + r[0] + " updated");
            }
        });
        if (d.showDialog()) refresh();
    }
}
