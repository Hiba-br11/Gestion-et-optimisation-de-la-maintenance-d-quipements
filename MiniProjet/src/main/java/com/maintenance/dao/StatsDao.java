package com.maintenance.dao;

import com.maintenance.model.*;
import com.maintenance.util.DBConnection;   // Eya's class

import java.sql.*;
import java.util.*;

public class StatsDao {

    public Map<Status, Long> countByStatus() throws SQLException {
        return countBy("statut", Status.class);
    }

    public Map<Category, Long> countByCategory() throws SQLException {
        return countBy("categorie", Category.class);
    }

    public Map<Priority, Long> countByPriority() throws SQLException {
        return countBy("priorite", Priority.class);
    }

    /**
     * Equipment with the most requests, most failing first.
     * Cancelled requests are excluded (assumption, see notes).
     * Needs Hiba's table: equipement(id, designation).
     */
    public Map<String, Long> topFailingEquipments(int limit) throws SQLException {
        String sql = "SELECT e.designation, COUNT(*) AS nb " +
                "FROM demande d JOIN equipement e ON e.id = d.equipement_id " +
                "WHERE d.statut <> 'ANNULEE' " +
                "GROUP BY e.id, e.designation " +
                "ORDER BY nb DESC, e.designation " +
                "LIMIT ?";
        Map<String, Long> result = new LinkedHashMap<>();   // keeps the ranking order
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.put(rs.getString("designation"), rs.getLong("nb"));
            }
        }
        return result;
    }

    /** Hours currently committed per technician (ASSIGNEE + EN_COURS). Key = technician id. */
    public Map<Integer, Double> hoursByTechnician() throws SQLException {
        String sql = "SELECT technicien_id, SUM(duree_estimee) AS heures FROM demande " +
                "WHERE technicien_id IS NOT NULL AND statut IN ('ASSIGNEE','EN_COURS') " +
                "GROUP BY technicien_id";
        Map<Integer, Double> result = new LinkedHashMap<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.put(rs.getInt("technicien_id"), rs.getDouble("heures"));
        }
        return result;
    }

    // --------------------------------------------------------------- helper

    /** Column name comes only from the literals above, never from user input. */
    private <E extends Enum<E>> Map<E, Long> countBy(String column, Class<E> type) throws SQLException {
        Map<E, Long> result = new EnumMap<>(type);
        for (E value : type.getEnumConstants()) result.put(value, 0L);   // show 0, not a missing key

        String sql = "SELECT " + column + ", COUNT(*) FROM demande GROUP BY " + column;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.put(Enum.valueOf(type, rs.getString(1)), rs.getLong(2));
        }
        return result;
    }
}