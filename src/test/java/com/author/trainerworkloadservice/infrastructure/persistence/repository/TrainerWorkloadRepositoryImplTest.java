package com.author.trainerworkloadservice.infrastructure.persistence.repository;

import com.author.trainerworkloadservice.domain.model.MonthSummary;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.YearSummary;
import com.author.trainerworkloadservice.infrastructure.persistence.entity.MonthlyWorkloadEntity;
import com.author.trainerworkloadservice.infrastructure.persistence.entity.TrainerWorkloadEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadRepositoryImplTest {
    private static final String USERNAME = "John.Doe";
    private static final String FIRST_NAME = "John";
    private static final String UPDATED_FIRST_NAME = "Johnny";
    private static final String LAST_NAME = "Doe";
    private static final int YEAR_2025 = 2025;
    private static final int YEAR_2026 = 2026;
    private static final int MONTH_MAY = 5;
    private static final int MONTH_JUNE = 6;
    private static final int MONTH_JULY = 7;
    private static final int DURATION_30 = 30;
    private static final int DURATION_60 = 60;
    private static final int DURATION_90 = 90;
    private static final int EXPECTED_TWO_ITEMS = 2;
    private static final int FIRST_INDEX = 0;

    @Mock
    private SpringDataTrainerWorkloadRepository jpaRepository;

    private TrainerWorkloadRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        repository = new TrainerWorkloadRepositoryImpl(jpaRepository);
    }

    @Test
    void findsAndMapsSortedTrainerWorkload() {
        TrainerWorkloadEntity entity = new TrainerWorkloadEntity(USERNAME, FIRST_NAME, LAST_NAME, true);
        entity.addMonthlyWorkload(new MonthlyWorkloadEntity(YEAR_2026, MONTH_JUNE, DURATION_60));
        entity.addMonthlyWorkload(new MonthlyWorkloadEntity(YEAR_2025, MONTH_MAY, DURATION_30));
        when(jpaRepository.findById(USERNAME)).thenReturn(Optional.of(entity));

        Optional<TrainerWorkload> result = repository.findByTrainerUsername(USERNAME);

        assertTrue(result.isPresent());
        assertEquals(EXPECTED_TWO_ITEMS, result.get().getYears().size());
        assertEquals(YEAR_2025, result.get().getYears().get(FIRST_INDEX).year());
        assertEquals(DURATION_60, result.get().getMonthlyDuration(YEAR_2026, MONTH_JUNE));
    }

    @Test
    void reconcilesExistingEntityInPlaceWhenSaving() {
        TrainerWorkloadEntity existing = new TrainerWorkloadEntity(USERNAME, FIRST_NAME, LAST_NAME, true);
        MonthlyWorkloadEntity juneEntity = new MonthlyWorkloadEntity(YEAR_2026, MONTH_JUNE, DURATION_60);
        MonthlyWorkloadEntity mayEntity = new MonthlyWorkloadEntity(YEAR_2026, MONTH_MAY, DURATION_30);
        existing.addMonthlyWorkload(juneEntity);
        existing.addMonthlyWorkload(mayEntity);

        TrainerWorkload updatedDomain = new TrainerWorkload(
                USERNAME, UPDATED_FIRST_NAME, LAST_NAME, false,
                List.of(new YearSummary(
                        YEAR_2026,
                        List.of(
                                new MonthSummary(MONTH_JUNE, DURATION_90),
                                new MonthSummary(MONTH_JULY, DURATION_30)
                        )
                ))
        );

        when(jpaRepository.findById(USERNAME)).thenReturn(Optional.of(existing));
        when(jpaRepository.save(any(TrainerWorkloadEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(FIRST_INDEX));

        TrainerWorkload saved = repository.save(updatedDomain);

        ArgumentCaptor<TrainerWorkloadEntity> captor = ArgumentCaptor.forClass(TrainerWorkloadEntity.class);
        verify(jpaRepository).save(captor.capture());

        TrainerWorkloadEntity savedEntity = captor.getValue();
        assertSame(existing, savedEntity);
        assertEquals(UPDATED_FIRST_NAME, savedEntity.getTrainerFirstName());
        assertFalse(savedEntity.isTrainerStatus());
        assertEquals(EXPECTED_TWO_ITEMS, savedEntity.getMonthlyWorkloads().size());
        assertEquals(DURATION_90, juneEntity.getTrainingSummaryDuration());
        assertEquals(DURATION_90, saved.getMonthlyDuration(YEAR_2026, MONTH_JUNE));
        assertEquals(DURATION_30, saved.getMonthlyDuration(YEAR_2026, MONTH_JULY));
    }
}
