package com.author.trainerworkloadservice.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "monthly_workloads",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_monthly_workload_trainer_year_month",
                columnNames = {"trainer_username", "workload_year", "workload_month"}
        )
)
public class MonthlyWorkloadEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trainer_username", nullable = false)
    private TrainerWorkloadEntity trainer;

    @Column(name = "workload_year", nullable = false)
    private int workloadYear;

    @Column(name = "workload_month", nullable = false)
    private int workloadMonth;

    @Column(name = "training_summary_duration", nullable = false)
    private int trainingSummaryDuration;

    public MonthlyWorkloadEntity() {
    }

    public MonthlyWorkloadEntity(int workloadYear, int workloadMonth, int trainingSummaryDuration) {
        this.workloadYear = workloadYear;
        this.workloadMonth = workloadMonth;
        this.trainingSummaryDuration = trainingSummaryDuration;
    }

    public Long getId() {
        return id;
    }

    public TrainerWorkloadEntity getTrainer() {
        return trainer;
    }

    public void setTrainer(TrainerWorkloadEntity trainer) {
        this.trainer = trainer;
    }

    public int getWorkloadYear() {
        return workloadYear;
    }

    public int getWorkloadMonth() {
        return workloadMonth;
    }

    public int getTrainingSummaryDuration() {
        return trainingSummaryDuration;
    }

    public void setTrainingSummaryDuration(int trainingSummaryDuration) {
        this.trainingSummaryDuration = trainingSummaryDuration;
    }
}
