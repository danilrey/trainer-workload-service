package com.author.trainerworkloadservice.domain.model;

import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

public class TrainerWorkload {
    private static final int ZERO_DURATION = 0;

    private final String trainerUsername;
    private String trainerFirstName;
    private String trainerLastName;
    private boolean trainerStatus;
    private final NavigableMap<Integer, NavigableMap<Integer, Integer>> durationsByYearAndMonth = new TreeMap<>();

    public TrainerWorkload(String trainerUsername,
                           String trainerFirstName,
                           String trainerLastName,
                           boolean trainerStatus,
                           List<YearSummary> years) {
        this.trainerUsername = trainerUsername;
        this.trainerFirstName = trainerFirstName;
        this.trainerLastName = trainerLastName;
        this.trainerStatus = trainerStatus;

        if (years != null) {
            for (YearSummary yearSummary : years) {
                for (MonthSummary monthSummary : yearSummary.months()) {
                    if (monthSummary.trainingSummaryDuration() > ZERO_DURATION) {
                        durationsByYearAndMonth
                                .computeIfAbsent(yearSummary.year(), ignored -> new TreeMap<>())
                                .put(monthSummary.month(), monthSummary.trainingSummaryDuration());
                    }
                }
            }
        }
    }

    public static TrainerWorkload create(WorkloadAction action) {
        return new TrainerWorkload(
                action.trainerUsername(),
                action.trainerFirstName(),
                action.trainerLastName(),
                action.active(),
                List.of()
        );
    }

    public WorkloadAdjustmentResult applyAction(WorkloadAction action) {
        this.trainerFirstName = action.trainerFirstName();
        this.trainerLastName = action.trainerLastName();
        this.trainerStatus = action.active();

        int year = action.trainingDate().getYear();
        int month = action.trainingDate().getMonthValue();

        return switch (action.actionType()) {
            case ADD -> addDuration(year, month, action.trainingDuration());
            case DELETE -> subtractDuration(year, month, action.trainingDuration());
        };
    }

    public int getMonthlyDuration(int year, int month) {
        NavigableMap<Integer, Integer> months = durationsByYearAndMonth.get(year);

        if (months == null) {
            return ZERO_DURATION;
        }

        return months.getOrDefault(month, ZERO_DURATION);
    }

    public String getTrainerUsername() {
        return trainerUsername;
    }

    public String getTrainerFirstName() {
        return trainerFirstName;
    }

    public String getTrainerLastName() {
        return trainerLastName;
    }

    public boolean isTrainerStatus() {
        return trainerStatus;
    }

    public List<YearSummary> getYears() {
        return durationsByYearAndMonth.entrySet().stream()
                .map(TrainerWorkload::toYearSummary)
                .toList();
    }

    private WorkloadAdjustmentResult addDuration(int year, int month, int duration) {
        NavigableMap<Integer, Integer> months = durationsByYearAndMonth
                .computeIfAbsent(year, ignored -> new TreeMap<>());
        int updatedDuration = months.getOrDefault(month, ZERO_DURATION) + duration;
        months.put(month, updatedDuration);

        return new WorkloadAdjustmentResult(year, month, updatedDuration, false);
    }

    private WorkloadAdjustmentResult subtractDuration(int year, int month, int duration) {
        NavigableMap<Integer, Integer> months = durationsByYearAndMonth.get(year);

        if (months == null || !months.containsKey(month)) {
            return new WorkloadAdjustmentResult(year, month, ZERO_DURATION, true);
        }

        int currentDuration = months.get(month);
        boolean clamped = currentDuration < duration;
        int updatedDuration = Math.max(ZERO_DURATION, currentDuration - duration);

        if (updatedDuration == ZERO_DURATION) {
            months.remove(month);

            if (months.isEmpty()) {
                durationsByYearAndMonth.remove(year);
            }
        } else {
            months.put(month, updatedDuration);
        }

        return new WorkloadAdjustmentResult(year, month, updatedDuration, clamped);
    }

    private static YearSummary toYearSummary(Map.Entry<Integer, NavigableMap<Integer, Integer>> entry) {
        List<MonthSummary> monthSummaries = entry.getValue().entrySet().stream()
                .map(monthEntry -> new MonthSummary(monthEntry.getKey(), monthEntry.getValue()))
                .toList();

        return new YearSummary(entry.getKey(), monthSummaries);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TrainerWorkload that)) {
            return false;
        }

        return Objects.equals(trainerUsername, that.trainerUsername);
    }

    @Override
    public int hashCode() {
        return Objects.hash(trainerUsername);
    }
}
