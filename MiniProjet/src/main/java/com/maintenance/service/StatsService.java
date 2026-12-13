package com.maintenance.service;

import com.maintenance.dao.DemandeDao;
import com.maintenance.dao.StatsDao;
import com.maintenance.dto.DashboardStats;
import com.maintenance.exception.BusinessRuleException;
import com.maintenance.exception.RuleViolation;
import com.maintenance.model.*;          // Demande, Status, + Eya's User and Role

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class StatsService {

    private static final int TOP_EQUIPMENTS = 5;

    private final StatsDao statsDao;
    private final DemandeDao demandeDao;

    public StatsService() {
        this(new StatsDao(), new DemandeDao());
    }

    /** Constructor for tests: lets you pass mocked DAOs. */
    public StatsService(StatsDao statsDao, DemandeDao demandeDao) {
        this.statsDao = statsDao;
        this.demandeDao = demandeDao;
    }

    public DashboardStats compute(User user) throws SQLException {
        if (user.getRole() != Role.RESPONSABLE) {
            throw new BusinessRuleException(RuleViolation.ACCES_REFUSE,
                    "Les tableaux de bord sont réservés au responsable.");
        }

        DashboardStats s = new DashboardStats();

        // ---- counts (SQL GROUP BY, every enum value present, 0 if none) ----
        Map<Status, Long> byStatus = statsDao.countByStatus();
        s.setByStatus(byStatus);
        s.setByCategory(statsDao.countByCategory());
        s.setByPriority(statsDao.countByPriority());

        s.setTotal(byStatus.values().stream().mapToLong(Long::longValue).sum());
        s.setPending(byStatus.getOrDefault(Status.OUVERTE, 0L));
        s.setFinished(byStatus.getOrDefault(Status.TERMINEE, 0L));

        // ---- time-based stats (Java, from finished requests + their report) ----
        List<Demande> finished = demandeDao.findFinished();
        s.setAverageResolutionDays(averageResolutionDays(finished));
        s.setOnTimeRate(onTimeRate(finished));

        // ---- load and failures ----
        s.setHoursByTechnician(statsDao.hoursByTechnician());
        s.setTopFailingEquipments(statsDao.topFailingEquipments(TOP_EQUIPMENTS));

        return s;
    }

    // ------------------------------------------------------------ helpers

    /** Mean of (end date - report date) in calendar days; null if nothing finished. */
    static Double averageResolutionDays(List<Demande> finished) {
        double avg = finished.stream()
                .map(Demande::resolutionDays)
                .filter(days -> days != null)
                .mapToLong(Long::longValue)
                .average()
                .orElse(Double.NaN);
        return Double.isNaN(avg) ? null : round1(avg);
    }

    /** % of finished requests resolved within their priority deadline; null if nothing finished. */
    static Double onTimeRate(List<Demande> finished) {
        if (finished.isEmpty()) return null;                       // no division by zero
        long onTime = finished.stream().filter(Demande::isOnTime).count();
        return round1(100.0 * onTime / finished.size());
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}