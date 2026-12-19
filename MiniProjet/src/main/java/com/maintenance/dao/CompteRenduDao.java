package com.maintenance.dao;

import com.maintenance.model.CompteRendu;
import com.maintenance.util.DBConnection;   // Eya's class

import java.sql.*;
import java.util.Optional;

public class CompteRenduDao {

    /** Takes a Connection: must run in the same transaction as the status change. */
    public void insert(Connection c, CompteRendu cr) throws SQLException {
        String sql = "INSERT INTO compte_rendu (demande_id, cause, action, duree_reelle, date_fin) " +
                "VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, cr.getDemandeId());
            ps.setString(2, cr.getCause());
            ps.setString(3, cr.getAction());
            ps.setDouble(4, cr.getRealDuration());
            ps.setDate(5, Date.valueOf(cr.getEndDate()));
            ps.executeUpdate();
        }
    }

    public Optional<CompteRendu> findByDemandeId(int demandeId) throws SQLException {
        String sql = "SELECT demande_id, cause, action, duree_reelle, date_fin " +
                "FROM compte_rendu WHERE demande_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, demandeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                CompteRendu cr = new CompteRendu();
                cr.setDemandeId(rs.getInt("demande_id"));
                cr.setCause(rs.getString("cause"));
                cr.setAction(rs.getString("action"));
                cr.setRealDuration(rs.getDouble("duree_reelle"));
                cr.setEndDate(rs.getDate("date_fin").toLocalDate());
                return Optional.of(cr);
            }
        }
    }
}