package com.author.trainerworkloadservice.presentation.dto;

import com.author.trainerworkloadservice.domain.model.ActionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class WorkloadRequests {
    public static final int MAX_FIELD_LENGTH = 255;

    private WorkloadRequests() {
    }

    @Schema(description = "Request payload for updating a trainer's monthly workload")
    public record WorkloadUpdate(
            @Schema(description = "Trainer username", example = "John.Doe")
            @NotBlank @Size(max = MAX_FIELD_LENGTH) String trainerUsername,
            @Schema(description = "Trainer first name", example = "John")
            @NotBlank @Size(max = MAX_FIELD_LENGTH) String trainerFirstName,
            @Schema(description = "Trainer last name", example = "Doe")
            @NotBlank @Size(max = MAX_FIELD_LENGTH) String trainerLastName,
            @Schema(description = "Whether the trainer is active", example = "true")
            @NotNull Boolean isActive,
            @Schema(description = "Training session date", example = "2026-06-15")
            @NotNull LocalDate trainingDate,
            @Schema(description = "Training session duration", example = "60")
            @NotNull @Positive Integer trainingDuration,
            @Schema(description = "Workload action type (ADD or DELETE)", example = "ADD")
            @NotNull ActionType actionType) {
    }
}
