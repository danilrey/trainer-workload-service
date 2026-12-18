package com.author.trainerworkloadservice.application.service.impl;

import com.author.trainerworkloadservice.domain.exception.ResourceNotFoundException;
import com.author.trainerworkloadservice.domain.model.ActionType;
import com.author.trainerworkloadservice.domain.model.MonthSummary;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;
import com.author.trainerworkloadservice.domain.model.YearSummary;
import com.author.trainerworkloadservice.domain.repository.TrainerWorkloadRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadServiceImplTest {
    private static final String USERNAME = "John.Doe";
    private static final String UNKNOWN_USERNAME = "Missing.Trainer";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final int YEAR_2026 = 2026;
    private static final int MONTH_JUNE = 6;
    private static final int MONTH_JULY = 7;
    private static final int DAY_FIFTEEN = 15;
    private static final int DURATION_60 = 60;
    private static final int DURATION_90 = 90;
    private static final int DURATION_150 = 150;
    private static final int ZERO_DURATION = 0;

    @Mock
    private TrainerWorkloadRepository repository;

    private TrainerWorkloadServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainerWorkloadServiceImpl(repository);
    }

    @Test
    void createsAndSavesWorkloadOnFirstAddAction() {
        WorkloadAction action = new WorkloadAction(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                LocalDate.of(YEAR_2026, MONTH_JUNE, DAY_FIFTEEN), DURATION_60, ActionType.ADD
        );
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.empty());
        when(repository.save(any(TrainerWorkload.class))).thenAnswer(invocation -> invocation.getArgument(ZERO_DURATION));

        service.processWorkload(action);

        ArgumentCaptor<TrainerWorkload> captor = ArgumentCaptor.forClass(TrainerWorkload.class);
        verify(repository).save(captor.capture());
        assertEquals(DURATION_60, captor.getValue().getMonthlyDuration(YEAR_2026, MONTH_JUNE));
    }

    @Test
    void accumulatesDurationForExistingTrainer() {
        TrainerWorkload existing = new TrainerWorkload(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                List.of(new YearSummary(YEAR_2026, List.of(new MonthSummary(MONTH_JUNE, DURATION_60))))
        );
        WorkloadAction action = new WorkloadAction(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                LocalDate.of(YEAR_2026, MONTH_JUNE, DAY_FIFTEEN), DURATION_90, ActionType.ADD
        );
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(existing));
        when(repository.save(any(TrainerWorkload.class))).thenAnswer(invocation -> invocation.getArgument(ZERO_DURATION));

        service.processWorkload(action);

        assertEquals(DURATION_150, existing.getMonthlyDuration(YEAR_2026, MONTH_JUNE));
        verify(repository).save(existing);
    }

    @Test
    void skipsDeleteWhenTrainerNotStored() {
        WorkloadAction action = new WorkloadAction(
                UNKNOWN_USERNAME, FIRST_NAME, LAST_NAME, true,
                LocalDate.of(YEAR_2026, MONTH_JUNE, DAY_FIFTEEN), DURATION_60, ActionType.DELETE
        );
        when(repository.findByTrainerUsername(UNKNOWN_USERNAME)).thenReturn(Optional.empty());

        service.processWorkload(action);

        verify(repository, never()).save(any());
    }

    @Test
    void returnsFullAndMonthlyWorkloadAndThrowsWhenMissing() {
        TrainerWorkload stored = new TrainerWorkload(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                List.of(new YearSummary(YEAR_2026, List.of(new MonthSummary(MONTH_JUNE, DURATION_90))))
        );
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(stored));
        when(repository.findByTrainerUsername(UNKNOWN_USERNAME)).thenReturn(Optional.empty());

        assertEquals(stored, service.getTrainerWorkload(USERNAME));
        assertEquals(DURATION_90, service.getMonthlyWorkloadDuration(USERNAME, YEAR_2026, MONTH_JUNE));
        assertEquals(ZERO_DURATION, service.getMonthlyWorkloadDuration(USERNAME, YEAR_2026, MONTH_JULY));
        assertThrows(ResourceNotFoundException.class, () -> service.getTrainerWorkload(UNKNOWN_USERNAME));
        assertThrows(ResourceNotFoundException.class,
                () -> service.getMonthlyWorkloadDuration(UNKNOWN_USERNAME, YEAR_2026, MONTH_JUNE));
    }

    @Test
    void searchesWorkloadsByTrainerFirstAndLastName() {
        TrainerWorkload stored = new TrainerWorkload(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                List.of(new YearSummary(YEAR_2026, List.of(new MonthSummary(MONTH_JUNE, DURATION_90))))
        );
        when(repository.findByTrainerName(FIRST_NAME, LAST_NAME)).thenReturn(List.of(stored));

        List<TrainerWorkload> results = service.findByTrainerName(FIRST_NAME, LAST_NAME);

        assertEquals(List.of(stored), results);
        verify(repository).findByTrainerName(FIRST_NAME, LAST_NAME);
    }
}
