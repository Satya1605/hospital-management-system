package com.hospital.util;

import com.hospital.db.Db;

import javax.swing.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** An id + label pair for combo boxes. */
public record Item(int id, String label) {
    @Override public String toString() { return label; }

    /** SQL must return (id, label). */
    public static List<Item> load(String sql, Object... p) throws SQLException {
        List<Item> out = new ArrayList<>();
        for (Object[] r : Db.query(sql, p)) out.add(new Item(((Number) r[0]).intValue(), String.valueOf(r[1])));
        return out;
    }

    public static void select(JComboBox<Item> box, int id) {
        for (int i = 0; i < box.getItemCount(); i++)
            if (box.getItemAt(i).id() == id) { box.setSelectedIndex(i); return; }
    }
}
