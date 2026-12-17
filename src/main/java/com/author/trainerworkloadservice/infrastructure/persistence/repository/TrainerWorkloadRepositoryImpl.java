package com.author.trainerworkloadservice.infrastructure.persistence.repository;

import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.repository.TrainerWorkloadRepository;
import com.author.trainerworkloadservice.infrastructure.persistence.entity.TrainerWorkloadEntity;
import com.author.trainerworkloadservice.infrastructure.persistence.mapper.PersistenceMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class TrainerWorkloadRepositoryImpl implements TrainerWorkloadRepository {
    private final SpringDataTrainerWorkloadRepository jpaRepository;

    public TrainerWorkloadRepositoryImpl(SpringDataTrainerWorkloadRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<TrainerWorkload> findByTrainerUsername(String trainerUsername) {
        return jpaRepository.findById(trainerUsername).map(PersistenceMapper::toDomain);
    }

    @Override
    public TrainerWorkload save(TrainerWorkload workload) {
        TrainerWorkloadEntity existing = jpaRepository.findById(workload.getTrainerUsername()).orElse(null);
        TrainerWorkloadEntity toSave = PersistenceMapper.toEntity(workload, existing);
        TrainerWorkloadEntity saved = jpaRepository.save(toSave);

        return PersistenceMapper.toDomain(saved);
    }
}
