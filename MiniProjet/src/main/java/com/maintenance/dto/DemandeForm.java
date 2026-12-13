package com.maintenance.dto;

import com.maintenance.model.Category;
import com.maintenance.model.Priority;

import java.time.LocalDate;

/** Data sent by the front-end to create or edit a request. */
public class DemandeForm {
    private Integer equipementId;      // wrapper types: null = field missing
    private Category category;
    private Priority priority;
    private Double estimatedHours;
    private LocalDate reportDate;      // optional: null = today

    public DemandeForm() { }           // required by JSON libraries

    public Integer getEquipementId()                 { return equipementId; }
    public void setEquipementId(Integer equipementId){ this.equipementId = equipementId; }
    public Category getCategory()                    { return category; }
    public void setCategory(Category category)       { this.category = category; }
    public Priority getPriority()                    { return priority; }
    public void setPriority(Priority priority)       { this.priority = priority; }
    public Double getEstimatedHours()                { return estimatedHours; }
    public void setEstimatedHours(Double hours)      { this.estimatedHours = hours; }
    public LocalDate getReportDate()                 { return reportDate; }
    public void setReportDate(LocalDate reportDate)  { this.reportDate = reportDate; }
}