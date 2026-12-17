package com.author.trainerworkloadservice.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public final class WorkloadResponses {
    private WorkloadResponses() {
    }

    @Schema(description = "Monthly training summary for a trainer")
    public record MonthSummary(
            @Schema(description = "Calendar month (1-12)", example = "6") int month,
            @Schema(description = "Total training duration for the month", example = "120") int trainingSummaryDuration) {
    }

    @Schema(description = "Yearly training summary grouped by month")
    public record YearSummary(
            @Schema(description = "Calendar year", example = "2026") int year,
            @Schema(description = "Monthly workload summaries for the year") List<MonthSummary> months) {
    }

    @Schema(description = "Trainer's complete monthly training workload summary")
    public record TrainerWorkloadSummary(
            @Schema(description = "Trainer username", example = "John.Doe") String trainerUsername,
            @Schema(description = "Trainer first name", example = "John") String trainerFirstName,
            @Schema(description = "Trainer last name", example = "Doe") String trainerLastName,
            @Schema(description = "Trainer active status", example = "true") boolean trainerStatus,
            @Schema(description = "Yearly workload summaries") List<YearSummary> years) {
    }

    @Schema(description = "Trainer's training summary duration for a specific year and month")
    public record MonthlyWorkloadSummary(
            @Schema(description = "Trainer username", example = "John.Doe") String trainerUsername,
            @Schema(description = "Calendar year", example = "2026") int year,
            @Schema(description = "Calendar month (1-12)", example = "6") int month,
            @Schema(description = "Total training duration for the month", example = "120") int trainingSummaryDuration) {
    }
}
