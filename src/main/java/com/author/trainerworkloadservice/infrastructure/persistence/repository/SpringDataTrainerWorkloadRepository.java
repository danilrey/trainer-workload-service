package com.author.trainerworkloadservice.infrastructure.persistence.repository;

import com.author.trainerworkloadservice.infrastructure.persistence.entity.TrainerWorkloadEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataTrainerWorkloadRepository extends JpaRepository<TrainerWorkloadEntity, String> {
}
