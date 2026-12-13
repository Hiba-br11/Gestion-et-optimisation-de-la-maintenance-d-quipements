package com.maintenance.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Demande {
    public static final double MIN_DURATION = 1;
    public static final double MAX_DURATION = 8;

    private int id;
    private int equipementId;
    private Category category;
    private Priority priority;
    private double estimatedHours;
    private LocalDate reportDate;
    private Status status = Status.OUVERTE;
    private int requesterId;
    private Integer technicianId;
    private LocalDate plannedDate;
    private CompteRendu compteRendu;

    public Demande() { }


    public boolean hasValidDuration() {
        return Double.isFinite(estimatedHours)
                && estimatedHours >= MIN_DURATION
                && estimatedHours <= MAX_DURATION;
    }

    public int waitingDays(LocalDate day) {
        return (int) ChronoUnit.DAYS.between(reportDate, day);
    }

    public int score(LocalDate plannedDay) {
        return priority.score(waitingDays(plannedDay));
    }

    public LocalDate deadline() {
        return reportDate.plusDays(priority.getMaxDays());
    }

    public Long resolutionDays() {
        if (compteRendu == null || compteRendu.getEndDate() == null) return null;
        return (int) ChronoUnit.DAYS.between(reportDate, compteRendu.getEndDate());
    }

    public boolean isOnTime() {
        Long days = resolutionDays();
        return days != null && days <= priority.getMaxDays();
    }

    // ---------- getters / setters ----------

    public int getId()                          { return id; }
    public void setId(int id)                   { this.id = id; }
    public int getEquipementId()                { return equipementId; }
    public void setEquipementId(int id)         { this.equipementId = id; }
    public Category getCategory()               { return category; }
    public void setCategory(Category c)         { this.category = c; }
    public Priority getPriority()               { return priority; }
    public void setPriority(Priority p)         { this.priority = p; }
    public double getEstimatedHours()           { return estimatedHours; }
    public void setEstimatedHours(double h)     { this.estimatedHours = h; }
    public LocalDate getReportDate()            { return reportDate; }
    public void setReportDate(LocalDate d)      { this.reportDate = d; }
    public Status getStatus()                   { return status; }
    public void setStatus(Status s)             { this.status = s; }
    public int getRequesterId()                 { return requesterId; }
    public void setRequesterId(int id)          { this.requesterId = id; }
    public Integer getTechnicianId()            { return technicianId; }
    public void setTechnicianId(Integer id)     { this.technicianId = id; }
    public LocalDate getPlannedDate()           { return plannedDate; }
    public void setPlannedDate(LocalDate d)     { this.plannedDate = d; }
    public CompteRendu getCompteRendu()         { return compteRendu; }
    public void setCompteRendu(CompteRendu cr)  { this.compteRendu = cr; }
}