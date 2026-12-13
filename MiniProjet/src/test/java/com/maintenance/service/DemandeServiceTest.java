package com.maintenance.service;

import com.maintenance.model.CompteRendu;
import com.maintenance.model.Demande;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure business-rule tests that do not require a database or the shared
 * authentication classes. DAO-backed service tests can be added once the
 * common User/Role test fixture is integrated.
 */
class DemandeServiceTest {

    @Test
    void estimatedDurationAcceptsTheInclusiveOneToEightHourRange() {
        Demande minimum = new Demande();
        minimum.setEstimatedHours(1);
        Demande maximum = new Demande();
        maximum.setEstimatedHours(8);

        assertTrue(minimum.hasValidDuration());
        assertTrue(maximum.hasValidDuration());
    }

    @Test
    void estimatedDurationRejectsValuesOutsideTheRangeAndNonFiniteValues() {
        for (double value : new double[]{0, -1, 8.01, 10, Double.NaN,
                Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            Demande demande = new Demande();
            demande.setEstimatedHours(value);
            assertFalse(demande.hasValidDuration(), "value=" + value);
        }
    }

    @Test
    void waitingDaysAndDeadlineUseCalendarDays() {
        Demande demande = new Demande();
        demande.setReportDate(LocalDate.of(2026, 11, 2));
        demande.setPriority(com.maintenance.model.Priority.NORMALE);

        assertEquals(7, demande.waitingDays(LocalDate.of(2026, 11, 9)));
        assertEquals(LocalDate.of(2026, 11, 9), demande.deadline());
    }

    @Test
    void completeReportRequiresTextPositiveFiniteDurationAndEndDate() {
        CompteRendu report = new CompteRendu();
        report.setCause("Alimentation défectueuse");
        report.setAction("Remplacement");
        report.setRealDuration(2);
        report.setEndDate(LocalDate.of(2026, 11, 9));

        assertTrue(report.isComplete());

        report.setRealDuration(Double.NaN);
        assertFalse(report.isComplete());

        report.setRealDuration(2);
        report.setAction("   ");
        assertFalse(report.isComplete());
    }
}
