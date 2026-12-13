package com.maintenance.dto;

import com.maintenance.model.Category;
import com.maintenance.model.Priority;
import com.maintenance.model.Status;

import java.util.Map;

/** Everything the manager's dashboards need, in one object. */
public class DashboardStats {
    private long total;
    private long pending;                          // requests still OUVERTE
    private long finished;                         // requests TERMINEE

    private Map<Status, Long> byStatus;
    private Map<Category, Long> byCategory;
    private Map<Priority, Long> byPriority;

    private Double averageResolutionDays;          // null if nothing finished yet
    private Double onTimeRate;                     // 0..100, null if nothing finished yet

    private Map<Integer, Double> hoursByTechnician;    // technician id -> hours
    private Map<String, Long> topFailingEquipments;    // designation -> count, ranked

    public DashboardStats() { }

    public long getTotal()                       { return total; }
    public void setTotal(long total)             { this.total = total; }
    public long getPending()                     { return pending; }
    public void setPending(long pending)         { this.pending = pending; }
    public long getFinished()                    { return finished; }
    public void setFinished(long finished)       { this.finished = finished; }

    public Map<Status, Long> getByStatus()                 { return byStatus; }
    public void setByStatus(Map<Status, Long> m)           { this.byStatus = m; }
    public Map<Category, Long> getByCategory()             { return byCategory; }
    public void setByCategory(Map<Category, Long> m)       { this.byCategory = m; }
    public Map<Priority, Long> getByPriority()             { return byPriority; }
    public void setByPriority(Map<Priority, Long> m)       { this.byPriority = m; }

    public Double getAverageResolutionDays()               { return averageResolutionDays; }
    public void setAverageResolutionDays(Double d)         { this.averageResolutionDays = d; }
    public Double getOnTimeRate()                          { return onTimeRate; }
    public void setOnTimeRate(Double r)                    { this.onTimeRate = r; }

    public Map<Integer, Double> getHoursByTechnician()             { return hoursByTechnician; }
    public void setHoursByTechnician(Map<Integer, Double> m)       { this.hoursByTechnician = m; }
    public Map<String, Long> getTopFailingEquipments()             { return topFailingEquipments; }
    public void setTopFailingEquipments(Map<String, Long> m)       { this.topFailingEquipments = m; }
}