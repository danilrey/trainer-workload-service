package com.author.trainerworkloadservice.infrastructure.persistence.mapper;

import com.author.trainerworkloadservice.domain.model.MonthSummary;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.YearSummary;
import com.author.trainerworkloadservice.infrastructure.persistence.document.TrainerWorkloadDocument;

import java.util.List;

public final class PersistenceMapper {
    private static final int ZERO_DURATION = 0;

    private PersistenceMapper() {
    }

    public static TrainerWorkload toDomain(TrainerWorkloadDocument document) {
        List<YearSummary> years = document.getYears() == null
                ? List.of()
                : document.getYears().stream()
                        .map(PersistenceMapper::toDomainYear)
                        .toList();

        return new TrainerWorkload(
                document.getTrainerUsername(),
                document.getTrainerFirstName(),
                document.getTrainerLastName(),
                Boolean.TRUE.equals(document.getTrainerStatus()),
                years
        );
    }

    public static TrainerWorkloadDocument toDocument(TrainerWorkload workload, String existingId) {
        List<TrainerWorkloadDocument.YearSummary> years = workload.getYears().stream()
                .map(PersistenceMapper::toDocumentYear)
                .toList();

        return new TrainerWorkloadDocument(
                existingId,
                workload.getTrainerUsername(),
                workload.getTrainerFirstName(),
                workload.getTrainerLastName(),
                workload.isTrainerStatus(),
                years
        );
    }

    private static YearSummary toDomainYear(TrainerWorkloadDocument.YearSummary yearDocument) {
        List<MonthSummary> months = yearDocument.months().stream()
                .map(monthDocument -> new MonthSummary(
                        monthDocument.month(),
                        monthDocument.trainingSummaryDuration() == null
                                ? ZERO_DURATION
                                : monthDocument.trainingSummaryDuration()
                ))
                .toList();

        return new YearSummary(yearDocument.year(), months);
    }

    private static TrainerWorkloadDocument.YearSummary toDocumentYear(YearSummary yearSummary) {
        List<TrainerWorkloadDocument.MonthSummary> months = yearSummary.months().stream()
                .map(monthSummary -> new TrainerWorkloadDocument.MonthSummary(
                        monthSummary.month(),
                        monthSummary.trainingSummaryDuration()
                ))
                .toList();

        return new TrainerWorkloadDocument.YearSummary(yearSummary.year(), months);
    }
}
