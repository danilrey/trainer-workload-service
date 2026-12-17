package com.author.trainerworkloadservice.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainerWorkloadTest {
    private static final String USERNAME = "John.Doe";
    private static final String FIRST_NAME = "John";
    private static final String UPDATED_FIRST_NAME = "Johnny";
    private static final String LAST_NAME = "Doe";
    private static final int YEAR_2025 = 2025;
    private static final int YEAR_2026 = 2026;
    private static final int MONTH_MAY = 5;
    private static final int MONTH_JUNE = 6;
    private static final int DAY_FIFTEEN = 15;
    private static final int DURATION_60 = 60;
    private static final int DURATION_45 = 45;
    private static final int DURATION_105 = 105;
    private static final int DURATION_30 = 30;
    private static final int DURATION_75 = 75;
    private static final int DURATION_200 = 200;
    private static final int ZERO_DURATION = 0;
    private static final int EXPECTED_TWO_YEARS = 2;
    private static final int FIRST_INDEX = 0;
    private static final int SECOND_INDEX = 1;

    @Test
    void addsAndAggregatesDurationsSortedByYearAndMonth() {
        WorkloadAction june2026 = new WorkloadAction(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                LocalDate.of(YEAR_2026, MONTH_JUNE, DAY_FIFTEEN), DURATION_60, ActionType.ADD
        );
        WorkloadAction june2026Second = new WorkloadAction(
                USERNAME, UPDATED_FIRST_NAME, LAST_NAME, false,
                LocalDate.of(YEAR_2026, MONTH_JUNE, DAY_FIFTEEN), DURATION_45, ActionType.ADD
        );
        WorkloadAction may2025 = new WorkloadAction(
                USERNAME, UPDATED_FIRST_NAME, LAST_NAME, true,
                LocalDate.of(YEAR_2025, MONTH_MAY, DAY_FIFTEEN), DURATION_30, ActionType.ADD
        );

        TrainerWorkload workload = TrainerWorkload.create(june2026);
        workload.applyAction(june2026);
        WorkloadAdjustmentResult secondResult = workload.applyAction(june2026Second);
        workload.applyAction(may2025);

        assertEquals(DURATION_105, secondResult.updatedDuration());
        assertFalse(secondResult.clampedToZero());
        assertEquals(UPDATED_FIRST_NAME, workload.getTrainerFirstName());
        assertTrue(workload.isTrainerStatus());
        assertEquals(DURATION_105, workload.getMonthlyDuration(YEAR_2026, MONTH_JUNE));
        assertEquals(DURATION_30, workload.getMonthlyDuration(YEAR_2025, MONTH_MAY));
        assertEquals(ZERO_DURATION, workload.getMonthlyDuration(YEAR_2026, MONTH_MAY));

        List<YearSummary> years = workload.getYears();
        assertEquals(EXPECTED_TWO_YEARS, years.size());
        assertEquals(YEAR_2025, years.get(FIRST_INDEX).year());
        assertEquals(YEAR_2026, years.get(SECOND_INDEX).year());
    }

    @Test
    void deletesPartiallyRemovesEmptyMonthAndClampsNegativeDuration() {
        WorkloadAction addAction = new WorkloadAction(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                LocalDate.of(YEAR_2026, MONTH_JUNE, DAY_FIFTEEN), DURATION_105, ActionType.ADD
        );
        WorkloadAction partialDelete = new WorkloadAction(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                LocalDate.of(YEAR_2026, MONTH_JUNE, DAY_FIFTEEN), DURATION_30, ActionType.DELETE
        );
        WorkloadAction overDelete = new WorkloadAction(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                LocalDate.of(YEAR_2026, MONTH_JUNE, DAY_FIFTEEN), DURATION_200, ActionType.DELETE
        );

        TrainerWorkload workload = TrainerWorkload.create(addAction);
        workload.applyAction(addAction);

        WorkloadAdjustmentResult partialResult = workload.applyAction(partialDelete);
        assertEquals(DURATION_75, partialResult.updatedDuration());
        assertFalse(partialResult.clampedToZero());

        WorkloadAdjustmentResult overResult = workload.applyAction(overDelete);
        assertEquals(ZERO_DURATION, overResult.updatedDuration());
        assertTrue(overResult.clampedToZero());
        assertTrue(workload.getYears().isEmpty());
    }
}
