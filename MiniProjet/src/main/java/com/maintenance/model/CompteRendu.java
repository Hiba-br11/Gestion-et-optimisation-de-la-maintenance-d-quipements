package com.maintenance.model;

import java.time.LocalDate;

public class CompteRendu {
    private int demandeId;
    private String cause;
    private String action;
    private double realDuration;
    private LocalDate endDate;

    public CompteRendu() { }

    public boolean isComplete() {
        return cause != null && !cause.isBlank()
                && action != null && !action.isBlank()
                && Double.isFinite(realDuration) && realDuration > 0
                && endDate != null;
    }

    public int getDemandeId()               { return demandeId; }
    public void setDemandeId(int id)        { this.demandeId = id; }
    public String getCause()                { return cause; }
    public void setCause(String cause)      { this.cause = cause; }
    public String getAction()               { return action; }
    public void setAction(String action)    { this.action = action; }
    public double getRealDuration()         { return realDuration; }
    public void setRealDuration(double d)   { this.realDuration = d; }
    public LocalDate getEndDate()           { return endDate; }
    public void setEndDate(LocalDate d)     { this.endDate = d; }
}