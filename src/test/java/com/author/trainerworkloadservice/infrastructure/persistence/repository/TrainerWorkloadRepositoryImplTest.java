package com.author.trainerworkloadservice.infrastructure.persistence.repository;

import com.author.trainerworkloadservice.domain.model.MonthSummary;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.YearSummary;
import com.author.trainerworkloadservice.infrastructure.persistence.document.TrainerWorkloadDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.index.CompoundIndex;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadRepositoryImplTest {
    private static final String EXISTING_DOCUMENT_ID = "6670a1f0b1234567890abcde";
    private static final String USERNAME = "John.Doe";
    private static final String FIRST_NAME = "John";
    private static final String UPDATED_FIRST_NAME = "Johnny";
    private static final String LAST_NAME = "Doe";
    private static final String COMPOUND_INDEX_NAME = "idx_trainer_first_last_name";
    private static final int YEAR_2025 = 2025;
    private static final int YEAR_2026 = 2026;
    private static final int MONTH_MAY = 5;
    private static final int MONTH_JUNE = 6;
    private static final int MONTH_JULY = 7;
    private static final int DURATION_30 = 30;
    private static final int DURATION_60 = 60;
    private static final int DURATION_90 = 90;
    private static final int EXPECTED_ONE_ITEM = 1;
    private static final int EXPECTED_TWO_ITEMS = 2;
    private static final int FIRST_INDEX = 0;

    @Mock
    private SpringDataTrainerWorkloadMongoRepository mongoRepository;

    private TrainerWorkloadRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        repository = new TrainerWorkloadRepositoryImpl(mongoRepository);
    }

    @Test
    void findsByUsernameAndMapsSortedTrainerWorkload() {
        TrainerWorkloadDocument document = new TrainerWorkloadDocument(
                EXISTING_DOCUMENT_ID,
                USERNAME,
                FIRST_NAME,
                LAST_NAME,
                Boolean.TRUE,
                List.of(
                        new TrainerWorkloadDocument.YearSummary(
                                YEAR_2026,
                                List.of(new TrainerWorkloadDocument.MonthSummary(MONTH_JUNE, DURATION_60))
                        ),
                        new TrainerWorkloadDocument.YearSummary(
                                YEAR_2025,
                                List.of(new TrainerWorkloadDocument.MonthSummary(MONTH_MAY, DURATION_30))
                        )
                )
        );
        when(mongoRepository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(document));

        Optional<TrainerWorkload> result = repository.findByTrainerUsername(USERNAME);

        assertTrue(result.isPresent());
        assertEquals(EXPECTED_TWO_ITEMS, result.get().getYears().size());
        assertEquals(YEAR_2025, result.get().getYears().get(FIRST_INDEX).year());
        assertEquals(DURATION_60, result.get().getMonthlyDuration(YEAR_2026, MONTH_JUNE));
    }

    @Test
    void findsByTrainerFirstNameAndLastName() {
        TrainerWorkloadDocument document = new TrainerWorkloadDocument(
                EXISTING_DOCUMENT_ID,
                USERNAME,
                FIRST_NAME,
                LAST_NAME,
                Boolean.TRUE,
                List.of(new TrainerWorkloadDocument.YearSummary(
                        YEAR_2026,
                        List.of(new TrainerWorkloadDocument.MonthSummary(MONTH_JUNE, DURATION_90))
                ))
        );
        when(mongoRepository.findByTrainerFirstNameAndTrainerLastName(FIRST_NAME, LAST_NAME))
                .thenReturn(List.of(document));

        List<TrainerWorkload> results = repository.findByTrainerName(FIRST_NAME, LAST_NAME);

        assertEquals(EXPECTED_ONE_ITEM, results.size());
        assertEquals(USERNAME, results.get(FIRST_INDEX).getTrainerUsername());
        assertEquals(DURATION_90, results.get(FIRST_INDEX).getMonthlyDuration(YEAR_2026, MONTH_JUNE));
    }

    @Test
    void createsNewDocumentWhenUsernameNotFoundOnSave() {
        TrainerWorkload newDomain = new TrainerWorkload(
                USERNAME, FIRST_NAME, LAST_NAME, true,
                List.of(new YearSummary(YEAR_2026, List.of(new MonthSummary(MONTH_JUNE, DURATION_60))))
        );
        when(mongoRepository.findByTrainerUsername(USERNAME)).thenReturn(Optional.empty());
        when(mongoRepository.save(any(TrainerWorkloadDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(FIRST_INDEX));

        TrainerWorkload saved = repository.save(newDomain);

        ArgumentCaptor<TrainerWorkloadDocument> captor = ArgumentCaptor.forClass(TrainerWorkloadDocument.class);
        verify(mongoRepository).save(captor.capture());

        TrainerWorkloadDocument savedDoc = captor.getValue();
        assertNull(savedDoc.getId());
        assertEquals(USERNAME, savedDoc.getTrainerUsername());
        assertEquals(Boolean.TRUE, savedDoc.getTrainerStatus());
        assertEquals(DURATION_60, saved.getMonthlyDuration(YEAR_2026, MONTH_JUNE));
    }

    @Test
    void preservesExistingMongoDocumentIdWhenUpdatingByUsername() {
        TrainerWorkloadDocument existing = new TrainerWorkloadDocument(
                EXISTING_DOCUMENT_ID,
                USERNAME,
                FIRST_NAME,
                LAST_NAME,
                Boolean.TRUE,
                List.of(new TrainerWorkloadDocument.YearSummary(
                        YEAR_2026,
                        List.of(new TrainerWorkloadDocument.MonthSummary(MONTH_JUNE, DURATION_60))
                ))
        );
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

        when(mongoRepository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(existing));
        when(mongoRepository.save(any(TrainerWorkloadDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(FIRST_INDEX));

        TrainerWorkload saved = repository.save(updatedDomain);

        ArgumentCaptor<TrainerWorkloadDocument> captor = ArgumentCaptor.forClass(TrainerWorkloadDocument.class);
        verify(mongoRepository).save(captor.capture());

        TrainerWorkloadDocument savedDoc = captor.getValue();
        assertEquals(EXISTING_DOCUMENT_ID, savedDoc.getId());
        assertEquals(UPDATED_FIRST_NAME, savedDoc.getTrainerFirstName());
        assertFalse(savedDoc.getTrainerStatus());
        assertEquals(EXPECTED_ONE_ITEM, savedDoc.getYears().size());
        assertEquals(EXPECTED_TWO_ITEMS, savedDoc.getYears().get(FIRST_INDEX).months().size());
        assertEquals(DURATION_90, saved.getMonthlyDuration(YEAR_2026, MONTH_JUNE));
        assertEquals(DURATION_30, saved.getMonthlyDuration(YEAR_2026, MONTH_JULY));
    }

    @Test
    void declaresCompoundIndexForTrainerFirstAndLastName() {
        CompoundIndex compoundIndex = TrainerWorkloadDocument.class.getAnnotation(CompoundIndex.class);

        assertNotNull(compoundIndex);
        assertEquals(COMPOUND_INDEX_NAME, compoundIndex.name());
    }
}
