package com.hospital.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;

/** Generic modal form: add labelled fields, set a saver, call showDialog(). */
public class FormDialog extends JDialog {

    public interface Saver { void save() throws Exception; }

    private final JPanel form = new JPanel(new GridBagLayout());
    private final JLabel error = new JLabel(" ");
    private int row = 0;
    private boolean saved = false;
    private Saver saver;

    public FormDialog(Window owner, String title) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBorder(new EmptyBorder(22, 26, 18, 26));

        root.add(UI.heading(title, 19f), BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);

        error.setForeground(UI.DANGER);
        JButton cancel = UI.secondary("Cancel");
        JButton save = UI.primary("Save");
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> doSave());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.add(cancel);
        buttons.add(save);
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(error, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(save);
        getRootPane().registerKeyboardAction((ActionEvent e) -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    public void setSaver(Saver s) { this.saver = s; }

    public <T extends JComponent> T add(String label, T comp) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = row++;
        g.gridx = 0;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(6, 0, 6, 16);
        form.add(new JLabel(label), g);
        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(6, 0, 6, 0);
        comp.setPreferredSize(new Dimension(300, 36));
        form.add(comp, g);
        return comp;
    }

    private void doSave() {
        try {
            if (saver != null) saver.save();
            saved = true;
            dispose();
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        } catch (java.sql.SQLIntegrityConstraintViolationException ex) {
            showError("Conflict with existing data: " + ex.getMessage());
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void showError(String msg) {
        error.setText("<html><body style='width:320px'>" + msg.replace("<", "&lt;") + "</body></html>");
        pack();
    }

    /** @return true if the data was saved. */
    public boolean showDialog() {
        pack();
        setMinimumSize(new Dimension(440, getHeight()));
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return saved;
    }
}
