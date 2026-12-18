package com.author.trainerworkloadservice.infrastructure.persistence.mapper;

import com.author.trainerworkloadservice.domain.model.MonthSummary;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.YearSummary;
import com.author.trainerworkloadservice.infrastructure.persistence.entity.MonthlyWorkloadEntity;
import com.author.trainerworkloadservice.infrastructure.persistence.entity.TrainerWorkloadEntity;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public final class PersistenceMapper {
    private PersistenceMapper() {
    }

    public static TrainerWorkload toDomain(TrainerWorkloadEntity entity) {
        NavigableMap<Integer, NavigableMap<Integer, Integer>> grouped = new TreeMap<>();

        for (MonthlyWorkloadEntity monthly : entity.getMonthlyWorkloads()) {
            grouped.computeIfAbsent(monthly.getWorkloadYear(), ignored -> new TreeMap<>())
                    .put(monthly.getWorkloadMonth(), monthly.getTrainingSummaryDuration());
        }

        List<YearSummary> years = grouped.entrySet().stream()
                .map(entry -> new YearSummary(
                        entry.getKey(),
                        entry.getValue().entrySet().stream()
                                .map(monthEntry -> new MonthSummary(monthEntry.getKey(), monthEntry.getValue()))
                                .toList()
                ))
                .toList();

        return new TrainerWorkload(
                entity.getTrainerUsername(),
                entity.getTrainerFirstName(),
                entity.getTrainerLastName(),
                entity.isTrainerStatus(),
                years
        );
    }

    public static TrainerWorkloadEntity toEntity(TrainerWorkload workload, TrainerWorkloadEntity existing) {
        TrainerWorkloadEntity entity = existing != null
                ? existing
                : new TrainerWorkloadEntity(
                        workload.getTrainerUsername(),
                        workload.getTrainerFirstName(),
                        workload.getTrainerLastName(),
                        workload.isTrainerStatus()
                );

        entity.setTrainerFirstName(workload.getTrainerFirstName());
        entity.setTrainerLastName(workload.getTrainerLastName());
        entity.setTrainerStatus(workload.isTrainerStatus());

        reconcileMonthlyWorkloads(entity, workload.getYears());

        return entity;
    }

    private static void reconcileMonthlyWorkloads(TrainerWorkloadEntity entity, List<YearSummary> years) {
        Map<YearMonthKey, Integer> desired = new LinkedHashMap<>();

        for (YearSummary yearSummary : years) {
            for (MonthSummary monthSummary : yearSummary.months()) {
                desired.put(
                        new YearMonthKey(yearSummary.year(), monthSummary.month()),
                        monthSummary.trainingSummaryDuration()
                );
            }
        }

        Iterator<MonthlyWorkloadEntity> iterator = entity.getMonthlyWorkloads().iterator();
        while (iterator.hasNext()) {
            MonthlyWorkloadEntity current = iterator.next();
            YearMonthKey key = new YearMonthKey(current.getWorkloadYear(), current.getWorkloadMonth());
            Integer updatedDuration = desired.remove(key);

            if (updatedDuration == null) {
                current.setTrainer(null);
                iterator.remove();
            } else {
                current.setTrainingSummaryDuration(updatedDuration);
            }
        }

        for (Map.Entry<YearMonthKey, Integer> entry : desired.entrySet()) {
            YearMonthKey key = entry.getKey();
            entity.addMonthlyWorkload(new MonthlyWorkloadEntity(key.year(), key.month(), entry.getValue()));
        }
    }

    private record YearMonthKey(int year, int month) {
    }
}
