package com.author.trainerworkloadservice.presentation.controller;

import com.author.trainerworkloadservice.application.service.TrainerWorkloadService;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.presentation.dto.WorkloadResponses;
import com.author.trainerworkloadservice.presentation.mapper.WorkloadRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.author.trainerworkloadservice.domain.validation.WorkloadValidator.MAX_MONTH;
import static com.author.trainerworkloadservice.domain.validation.WorkloadValidator.MAX_YEAR;
import static com.author.trainerworkloadservice.domain.validation.WorkloadValidator.MIN_MONTH;
import static com.author.trainerworkloadservice.domain.validation.WorkloadValidator.MIN_YEAR;

@RestController
@RequestMapping("/api/workloads")
@Tag(name = "Trainer Workloads", description = "Endpoints for querying trainer monthly training workload")
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class TrainerWorkloadController {
    private static final int MAX_FIELD_LENGTH = 255;

    private final TrainerWorkloadService workloadService;

    public TrainerWorkloadController(TrainerWorkloadService workloadService) {
        this.workloadService = workloadService;
    }

    @GetMapping
    @Operation(
            summary = "Search trainer workload summaries by first name and last name",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Matching trainer workload summaries retrieved"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing Bearer token")
    })
    public List<WorkloadResponses.TrainerWorkloadSummary> searchByTrainerName(
            @Parameter(description = "Trainer first name", required = true)
            @RequestParam("firstName") @NotBlank @Size(max = MAX_FIELD_LENGTH) String firstName,
            @Parameter(description = "Trainer last name", required = true)
            @RequestParam("lastName") @NotBlank @Size(max = MAX_FIELD_LENGTH) String lastName) {
        return workloadService.findByTrainerName(firstName, lastName).stream()
                .map(WorkloadRestMapper::toTrainerWorkloadSummary)
                .toList();
    }

    @GetMapping("/{trainerUsername}")
    @Operation(
            summary = "Get a trainer's complete monthly workload summary grouped by year and month",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainer workload summary retrieved"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing Bearer token"),
            @ApiResponse(responseCode = "404", description = "Trainer workload not found")
    })
    public WorkloadResponses.TrainerWorkloadSummary getTrainerWorkload(
            @Parameter(description = "Trainer username", required = true)
            @PathVariable("trainerUsername") @NotBlank @Size(max = MAX_FIELD_LENGTH) String trainerUsername) {
        TrainerWorkload workload = workloadService.getTrainerWorkload(trainerUsername);

        return WorkloadRestMapper.toTrainerWorkloadSummary(workload);
    }

    @GetMapping("/{trainerUsername}/years/{year}/months/{month}")
    @Operation(
            summary = "Get a trainer's training summary duration for a specific year and month",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Monthly workload duration retrieved"),
            @ApiResponse(responseCode = "400", description = "Invalid path parameters"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing Bearer token"),
            @ApiResponse(responseCode = "404", description = "Trainer workload not found")
    })
    public WorkloadResponses.MonthlyWorkloadSummary getMonthlyWorkload(
            @Parameter(description = "Trainer username", required = true)
            @PathVariable("trainerUsername") @NotBlank @Size(max = MAX_FIELD_LENGTH) String trainerUsername,
            @Parameter(description = "Calendar year", required = true)
            @PathVariable("year") @Min(MIN_YEAR) @Max(MAX_YEAR) int year,
            @Parameter(description = "Calendar month (1-12)", required = true)
            @PathVariable("month") @Min(MIN_MONTH) @Max(MAX_MONTH) int month) {
        int duration = workloadService.getMonthlyWorkloadDuration(trainerUsername, year, month);

        return WorkloadRestMapper.toMonthlyWorkloadSummary(trainerUsername, year, month, duration);
    }
}
