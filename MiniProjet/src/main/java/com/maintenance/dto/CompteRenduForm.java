package com.maintenance.dto;

import java.time.LocalDate;

/** Data sent by the technician to finish an intervention. */
public class CompteRenduForm {
    private String cause;
    private String action;
    private Double realDuration;       // hours
    private LocalDate endDate;         // optional: null = today

    public CompteRenduForm() { }

    public String getCause()                     { return cause; }
    public void setCause(String cause)           { this.cause = cause; }
    public String getAction()                    { return action; }
    public void setAction(String action)         { this.action = action; }
    public Double getRealDuration()              { return realDuration; }
    public void setRealDuration(Double d)        { this.realDuration = d; }
    public LocalDate getEndDate()                { return endDate; }
    public void setEndDate(LocalDate endDate)    { this.endDate = endDate; }
}