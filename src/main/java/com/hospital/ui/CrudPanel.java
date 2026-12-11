package com.hospital.ui;

import com.hospital.util.Fmt;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.BufferedWriter;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Base screen: title, search box, sortable table, Add / Edit / Delete buttons,
 * CSV export. Subclasses supply the data and the forms.
 */
public abstract class CrudPanel extends JPanel implements Refreshable {

    protected final DefaultTableModel model;
    protected final JTable table;
    protected final JTextField search = new JTextField();
    protected final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    protected final JLabel footer = new JLabel(" ");
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JLabel count = new UI.MutedLabel("");
    private final String title;

    protected CrudPanel(String title, String subtitle, String[] columns, String[] hidden,
                        boolean canAdd, boolean canEdit, boolean canDelete) {
        super(new BorderLayout(0, 14));
        this.title = title;
        setBorder(new EmptyBorder(8, 24, 20, 24));

        model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UI.styleTable(table);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        for (String h : hidden) table.removeColumn(table.getColumn(h));

        // ---- header: title + search
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel t = new JPanel(new GridLayout(2, 1));
        t.setOpaque(false);
        t.add(UI.heading(title, 22f));
        t.add(new UI.MutedLabel(subtitle));
        head.add(t, BorderLayout.WEST);
        search.putClientProperty("JTextField.placeholderText", "Search anything...");
        search.putClientProperty("JTextField.showClearButton", true);
        search.setPreferredSize(new Dimension(280, 38));
        JPanel sp = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        sp.setOpaque(false);
        sp.add(search);
        head.add(sp, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);

        // ---- table card
        UI.Card card = new UI.Card(new BorderLayout());
        card.setBorder(new EmptyBorder(6, 6, 6, 6));
        JScrollPane sc = new JScrollPane(table);
        sc.setBorder(null);
        card.add(sc, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        // ---- buttons
        actions.setOpaque(false);
        if (canAdd) { JButton b = UI.primary("+  Add New"); b.addActionListener(e -> onAdd()); actions.add(b); }
        if (canEdit) { JButton b = UI.info("Edit"); b.addActionListener(e -> edit()); actions.add(b); }
        if (canDelete) { JButton b = UI.danger("Delete"); b.addActionListener(e -> delete()); actions.add(b); }

        JButton export = UI.secondary("Export CSV");
        export.addActionListener(e -> exportCsv());
        JButton reload = UI.secondary("Refresh");
        reload.addActionListener(e -> refresh());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(footer);
        right.add(count);
        right.add(export);
        right.add(reload);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(actions, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        add(bar, BorderLayout.SOUTH);

        // ---- behaviour
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter(); }
            public void removeUpdate(DocumentEvent e) { filter(); }
            public void changedUpdate(DocumentEvent e) { filter(); }
        });
        if (canEdit) {
            table.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) edit(); }
            });
        }
    }


    protected abstract List<Object[]> fetch() throws SQLException;
    protected void onAdd() { }
    protected void onEdit(Object[] row) { }
    protected void onDelete(Object[] row) throws SQLException { }


    protected Window owner() { return SwingUtilities.getWindowAncestor(this); }

    protected void addAction(JButton b) { actions.add(b); }

    protected void renderColumn(String name, TableCellRenderer r) { table.getColumn(name).setCellRenderer(r); }

    /** @return the selected row (all model columns incl. hidden ones) or null after telling the user. */
    protected Object[] selected() {
        int v = table.getSelectedRow();
        if (v < 0) { UI.info(this, "Please select a row first."); return null; }
        int m = table.convertRowIndexToModel(v);
        Object[] r = new Object[model.getColumnCount()];
        for (int i = 0; i < r.length; i++) r[i] = model.getValueAt(m, i);
        return r;
    }

    private void edit() { Object[] r = selected(); if (r != null) onEdit(r); }

    private void delete() {
        Object[] r = selected();
        if (r == null || !UI.confirm(this, "Delete this record permanently?")) return;
        try {
            onDelete(r);
            refresh();
        } catch (SQLIntegrityConstraintViolationException ex) {
            UI.error(this, "This record is linked to other records (appointments / invoices) and cannot be deleted.");
        } catch (SQLException ex) {
            UI.error(this, "Delete failed: " + ex.getMessage());
        }
    }

    @Override public void refresh() {
        try {
            List<Object[]> rows = fetch();
            model.setRowCount(0);
            for (Object[] r : rows) {
                Object[] c = new Object[r.length];
                for (int i = 0; i < r.length; i++) c[i] = Fmt.cell(r[i]);
                model.addRow(c);
            }
            updateCount();
        } catch (SQLException ex) {
            UI.error(this, "Could not load data:\n" + ex.getMessage());
        }
    }

    private void filter() {
        String q = search.getText().trim();
        sorter.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(q)));
        updateCount();
    }

    private void updateCount() { count.setText(table.getRowCount() + " record(s)"); }


    private static String csv(String s) {
        if (s.matches("^[=@].*") || s.matches("^[+-][^0-9].*")) s = "'" + s;   // block spreadsheet formula injection
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private void exportCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(title.toLowerCase().replace(' ', '_') + ".csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (BufferedWriter w = Files.newBufferedWriter(fc.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            StringBuilder sb = new StringBuilder();
            for (int c = 0; c < table.getColumnCount(); c++) sb.append(c > 0 ? "," : "").append(csv(table.getColumnName(c)));
            w.write(sb + "\r\n");
            for (int r = 0; r < table.getRowCount(); r++) {
                sb.setLength(0);
                for (int c = 0; c < table.getColumnCount(); c++)
                    sb.append(c > 0 ? "," : "").append(csv(Fmt.str(table.getValueAt(r, c))));
                w.write(sb + "\r\n");
            }
            UI.info(this, "Exported " + table.getRowCount() + " rows to\n" + fc.getSelectedFile().getAbsolutePath());
        } catch (Exception ex) {
            UI.error(this, "Export failed: " + ex.getMessage());
        }
    }
}
