package com.maintenance.service;

import com.maintenance.model.CompteRendu;
import com.maintenance.model.Demande;
import com.maintenance.model.Priority;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StatsServiceTest {

    @Test
    void averageResolutionDaysUsesCalendarDaysAndRoundsToOneDecimal() {
        Demande first = finished(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 9));
        Demande second = finished(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 4));

        assertEquals(4.5, StatsService.averageResolutionDays(List.of(first, second)));
    }

    @Test
    void averageResolutionDaysIsNullWhenThereAreNoReports() {
        assertNull(StatsService.averageResolutionDays(List.of()));
    }

    @Test
    void onTimeRateUsesEachRequestPriorityDeadline() {
        Demande onTime = finished(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3));
        onTime.setPriority(Priority.CRITIQUE);
        Demande late = finished(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 5));
        late.setPriority(Priority.CRITIQUE);

        assertEquals(50.0, StatsService.onTimeRate(List.of(onTime, late)));
    }

    @Test
    void onTimeRateIsNullForAnEmptyList() {
        assertNull(StatsService.onTimeRate(List.of()));
    }

    private static Demande finished(LocalDate reportDate, LocalDate endDate) {
        Demande d = new Demande();
        d.setReportDate(reportDate);
        d.setPriority(Priority.NORMALE);
        CompteRendu report = new CompteRendu();
        report.setEndDate(endDate);
        d.setCompteRendu(report);
        return d;
    }
}
