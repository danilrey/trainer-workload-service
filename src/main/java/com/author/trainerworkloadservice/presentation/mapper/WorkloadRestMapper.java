package com.author.trainerworkloadservice.presentation.mapper;

import com.author.trainerworkloadservice.domain.model.MonthSummary;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;
import com.author.trainerworkloadservice.domain.model.YearSummary;
import com.author.trainerworkloadservice.presentation.dto.WorkloadRequests;
import com.author.trainerworkloadservice.presentation.dto.WorkloadResponses;

import java.util.List;

public final class WorkloadRestMapper {
    private WorkloadRestMapper() {
    }

    public static WorkloadAction toWorkloadAction(WorkloadRequests.WorkloadUpdate request) {
        return new WorkloadAction(
                request.trainerUsername(),
                request.trainerFirstName(),
                request.trainerLastName(),
                request.isActive(),
                request.trainingDate(),
                request.trainingDuration(),
                request.actionType()
        );
    }

    public static WorkloadResponses.TrainerWorkloadSummary toTrainerWorkloadSummary(TrainerWorkload workload) {
        List<WorkloadResponses.YearSummary> years = workload.getYears().stream()
                .map(WorkloadRestMapper::toYearSummary)
                .toList();

        return new WorkloadResponses.TrainerWorkloadSummary(
                workload.getTrainerUsername(),
                workload.getTrainerFirstName(),
                workload.getTrainerLastName(),
                workload.isTrainerStatus(),
                years
        );
    }

    public static WorkloadResponses.MonthlyWorkloadSummary toMonthlyWorkloadSummary(String trainerUsername,
                                                                                    int year,
                                                                                    int month,
                                                                                    int duration) {
        return new WorkloadResponses.MonthlyWorkloadSummary(trainerUsername, year, month, duration);
    }

    private static WorkloadResponses.YearSummary toYearSummary(YearSummary yearSummary) {
        List<WorkloadResponses.MonthSummary> months = yearSummary.months().stream()
                .map(WorkloadRestMapper::toMonthSummary)
                .toList();

        return new WorkloadResponses.YearSummary(yearSummary.year(), months);
    }

    private static WorkloadResponses.MonthSummary toMonthSummary(MonthSummary monthSummary) {
        return new WorkloadResponses.MonthSummary(monthSummary.month(), monthSummary.trainingSummaryDuration());
    }
}
