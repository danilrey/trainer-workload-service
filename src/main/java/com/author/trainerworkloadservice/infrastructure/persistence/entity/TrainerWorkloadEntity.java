package com.author.trainerworkloadservice.infrastructure.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "trainer_workloads")
public class TrainerWorkloadEntity {
    @Id
    @Column(name = "trainer_username", nullable = false, length = 255)
    private String trainerUsername;

    @Column(name = "trainer_first_name", nullable = false, length = 255)
    private String trainerFirstName;

    @Column(name = "trainer_last_name", nullable = false, length = 255)
    private String trainerLastName;

    @Column(name = "trainer_status", nullable = false)
    private boolean trainerStatus;

    @OneToMany(mappedBy = "trainer", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<MonthlyWorkloadEntity> monthlyWorkloads = new ArrayList<>();

    public TrainerWorkloadEntity() {
    }

    public TrainerWorkloadEntity(String trainerUsername,
                                 String trainerFirstName,
                                 String trainerLastName,
                                 boolean trainerStatus) {
        this.trainerUsername = trainerUsername;
        this.trainerFirstName = trainerFirstName;
        this.trainerLastName = trainerLastName;
        this.trainerStatus = trainerStatus;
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

    public boolean isTrainerStatus() {
        return trainerStatus;
    }

    public void setTrainerStatus(boolean trainerStatus) {
        this.trainerStatus = trainerStatus;
    }

    public List<MonthlyWorkloadEntity> getMonthlyWorkloads() {
        return monthlyWorkloads;
    }

    public void addMonthlyWorkload(MonthlyWorkloadEntity monthlyWorkload) {
        monthlyWorkload.setTrainer(this);
        monthlyWorkloads.add(monthlyWorkload);
    }
}
