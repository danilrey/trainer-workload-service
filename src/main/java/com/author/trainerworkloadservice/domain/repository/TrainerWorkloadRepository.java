package com.author.trainerworkloadservice.domain.repository;

import com.author.trainerworkloadservice.domain.model.TrainerWorkload;

import java.util.List;
import java.util.Optional;

public interface TrainerWorkloadRepository {
    Optional<TrainerWorkload> findByTrainerUsername(String trainerUsername);

    List<TrainerWorkload> findByTrainerName(String firstName, String lastName);

    TrainerWorkload save(TrainerWorkload workload);
}
