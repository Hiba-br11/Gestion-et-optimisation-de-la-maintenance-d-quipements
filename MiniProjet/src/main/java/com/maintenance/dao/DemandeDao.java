package com.maintenance.dao;

import com.maintenance.model.*;
import com.maintenance.util.DBConnection;   // Eya's class

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class DemandeDao {

    private static final String COLUMNS =
            "d.id, d.equipement_id, d.categorie, d.priorite, d.duree_estimee, " +
                    "d.date_signalement, d.statut, d.demandeur_id, d.technicien_id, d.date_planifiee";

    private static final String SELECT = "SELECT " + COLUMNS + " FROM demande d ";

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    // ---------------------------------------------------------------- create

    /** Inserts a new request (status/technician/plannedDate come from the object) and sets its id. */
    public int insert(Demande d) throws SQLException {
        String sql = "INSERT INTO demande (equipement_id, categorie, priorite, duree_estimee, " +
                "date_signalement, statut, demandeur_id) VALUES (?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, d.getEquipementId());
            ps.setString(2, d.getCategory().name());
            ps.setString(3, d.getPriority().name());
            ps.setDouble(4, d.getEstimatedHours());
            ps.setDate(5, Date.valueOf(d.getReportDate()));
            ps.setString(6, d.getStatus().name());
            ps.setInt(7, d.getRequesterId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    d.setId(keys.getInt(1));
                    return d.getId();
                }
            }
            throw new SQLException("Insert succeeded but no id was generated");
        }
    }

    // ------------------------------------------------------------------ read

    public Optional<Demande> findById(int id) throws SQLException {
        List<Demande> list = query(SELECT + "WHERE d.id = ?", ps -> ps.setInt(1, id));
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    /** Manager view: everything. */
    public List<Demande> findAll() throws SQLException {
        return query(SELECT + "ORDER BY d.date_signalement DESC, d.id DESC", ps -> { });
    }

    /** Requester view: only his own requests. */
    public List<Demande> findByRequester(int requesterId) throws SQLException {
        return query(SELECT + "WHERE d.demandeur_id = ? ORDER BY d.date_signalement DESC, d.id DESC",
                ps -> ps.setInt(1, requesterId));
    }

    /** Technician view: only requests assigned to him. */
    public List<Demande> findByTechnician(int technicianId) throws SQLException {
        return query(SELECT + "WHERE d.technicien_id = ? ORDER BY d.date_planifiee, d.id",
                ps -> ps.setInt(1, technicianId));
    }

    public List<Demande> findByStatus(Status status) throws SQLException {
        return query(SELECT + "WHERE d.statut = ? ORDER BY d.date_signalement, d.id",
                ps -> ps.setString(1, status.name()));
    }

    /**
     * For Meriem's algorithm: OPEN requests reported on or before the given day,
     * oldest report first (then by id, so the order is deterministic).
     */
    public List<Demande> findOpenUntil(LocalDate day) throws SQLException {
        return query(SELECT + "WHERE d.statut = 'OUVERTE' AND d.date_signalement <= ? " +
                        "ORDER BY d.date_signalement, d.id",
                ps -> ps.setDate(1, Date.valueOf(day)));
    }

    /** Finished requests WITH their report loaded (needed for resolution time / compliance stats). */
    public List<Demande> findFinished() throws SQLException {
        String sql = "SELECT " + COLUMNS + ", cr.cause, cr.action, cr.duree_reelle, cr.date_fin " +
                "FROM demande d JOIN compte_rendu cr ON cr.demande_id = d.id " +
                "WHERE d.statut = 'TERMINEE'";
        List<Demande> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Demande d = mapRow(rs);
                CompteRendu cr = new CompteRendu();
                cr.setDemandeId(d.getId());
                cr.setCause(rs.getString("cause"));
                cr.setAction(rs.getString("action"));
                cr.setRealDuration(rs.getDouble("duree_reelle"));
                cr.setEndDate(rs.getDate("date_fin").toLocalDate());
                d.setCompteRendu(cr);
                result.add(d);
            }
        }
        return result;
    }

    // ---------------------------------------------------------------- update

    /** Edits the descriptive fields (equipment, category, priority, duration, report date). */
    public boolean updateDetails(Demande d) throws SQLException {
        String sql = "UPDATE demande SET equipement_id = ?, categorie = ?, priorite = ?, " +
                "duree_estimee = ?, date_signalement = ? WHERE id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, d.getEquipementId());
            ps.setString(2, d.getCategory().name());
            ps.setString(3, d.getPriority().name());
            ps.setDouble(4, d.getEstimatedHours());
            ps.setDate(5, Date.valueOf(d.getReportDate()));
            ps.setInt(6, d.getId());
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Changes the status ONLY IF the request is still in the expected current status.
     * Returns false if nothing changed (someone else changed it first).
     * Takes a Connection so it can be part of a transaction (see finish in the service).
     */
    public boolean updateStatus(Connection c, int id, Status from, Status to) throws SQLException {
        String sql = "UPDATE demande SET statut = ? WHERE id = ? AND statut = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, to.name());
            ps.setInt(2, id);
            ps.setString(3, from.name());
            return ps.executeUpdate() == 1;
        }
    }

    /** Same, with its own connection, for simple cases (start, cancel). */
    public boolean updateStatus(int id, Status from, Status to) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            return updateStatus(c, id, from, to);
        }
    }

    /** OUVERTE -> ASSIGNEE, setting technician and planned day in one atomic statement. */
    public boolean assign(int id, int technicianId, LocalDate plannedDay) throws SQLException {
        String sql = "UPDATE demande SET technicien_id = ?, date_planifiee = ?, statut = 'ASSIGNEE' " +
                "WHERE id = ? AND statut = 'OUVERTE'";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, technicianId);
            ps.setDate(2, Date.valueOf(plannedDay));
            ps.setInt(3, id);
            return ps.executeUpdate() == 1;
        }
    }

    // --------------------------------------------------------------- helpers

    private List<Demande> query(String sql, Binder binder) throws SQLException {
        List<Demande> result = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapRow(rs));
            }
        }
        return result;
    }

    private static Demande mapRow(ResultSet rs) throws SQLException {
        Demande d = new Demande();
        d.setId(rs.getInt("id"));
        d.setEquipementId(rs.getInt("equipement_id"));
        d.setCategory(Category.valueOf(rs.getString("categorie")));
        d.setPriority(Priority.valueOf(rs.getString("priorite")));
        d.setEstimatedHours(rs.getDouble("duree_estimee"));
        d.setReportDate(rs.getDate("date_signalement").toLocalDate());
        d.setStatus(Status.valueOf(rs.getString("statut")));
        d.setRequesterId(rs.getInt("demandeur_id"));

        int techId = rs.getInt("technicien_id");
        d.setTechnicianId(rs.wasNull() ? null : techId);     // 0 would be a fake id

        Date planned = rs.getDate("date_planifiee");
        d.setPlannedDate(planned == null ? null : planned.toLocalDate());
        return d;
    }
}