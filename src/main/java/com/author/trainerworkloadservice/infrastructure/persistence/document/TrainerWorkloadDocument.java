package com.author.trainerworkloadservice.infrastructure.persistence.document;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.ArrayList;
import java.util.List;

import static com.author.trainerworkloadservice.domain.validation.WorkloadValidator.MAX_MONTH;
import static com.author.trainerworkloadservice.domain.validation.WorkloadValidator.MAX_YEAR;
import static com.author.trainerworkloadservice.domain.validation.WorkloadValidator.MIN_MONTH;
import static com.author.trainerworkloadservice.domain.validation.WorkloadValidator.MIN_YEAR;

@Document(collection = "trainer_workloads")
@CompoundIndex(name = "idx_trainer_first_last_name", def = "{'trainerFirstName': 1, 'trainerLastName': 1}")
public class TrainerWorkloadDocument {
    @Id
    private String id;

    @Indexed(unique = true)
    @NotBlank
    @Field("trainerUsername")
    private String trainerUsername;

    @NotBlank
    @Field("trainerFirstName")
    private String trainerFirstName;

    @NotBlank
    @Field("trainerLastName")
    private String trainerLastName;

    @NotNull
    @Field("trainerStatus")
    private Boolean trainerStatus;

    @NotNull
    @Field("years")
    private List<@NotNull @Valid YearSummary> years = new ArrayList<>();

    public TrainerWorkloadDocument() {
    }

    public TrainerWorkloadDocument(String id,
                                   String trainerUsername,
                                   String trainerFirstName,
                                   String trainerLastName,
                                   Boolean trainerStatus,
                                   List<YearSummary> years) {
        this.id = id;
        this.trainerUsername = trainerUsername;
        this.trainerFirstName = trainerFirstName;
        this.trainerLastName = trainerLastName;
        this.trainerStatus = trainerStatus;
        this.years = years == null ? new ArrayList<>() : new ArrayList<>(years);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTrainerUsername() {
        return trainerUsername;
    }

    public void setTrainerUsername(String trainerUsername) {
        this.trainerUsername = trainerUsername;
    }

    public String getTrainerFirstName() {
        return trainerFirstName;
    }

    public void setTrainerFirstName(String trainerFirstName) {
        this.trainerFirstName = trainerFirstName;
    }

    public String getTrainerLastName() {
        return trainerLastName;
    }

    public void setTrainerLastName(String trainerLastName) {
        this.trainerLastName = trainerLastName;
    }

    public Boolean getTrainerStatus() {
        return trainerStatus;
    }

    public void setTrainerStatus(Boolean trainerStatus) {
        this.trainerStatus = trainerStatus;
    }

    public List<YearSummary> getYears() {
        return years;
    }

    public void setYears(List<YearSummary> years) {
        this.years = years == null ? new ArrayList<>() : new ArrayList<>(years);
    }

    public record YearSummary(
            @Min(MIN_YEAR) @Max(MAX_YEAR) @Field("year") int year,
            @NotNull @Field("months") List<@NotNull @Valid MonthSummary> months) {
        public YearSummary {
            months = months == null ? List.of() : List.copyOf(months);
        }
    }

    public record MonthSummary(
            @Min(MIN_MONTH) @Max(MAX_MONTH) @Field("month") int month,
            @NotNull @PositiveOrZero @Field("trainingSummaryDuration") Integer trainingSummaryDuration) {
    }
}
