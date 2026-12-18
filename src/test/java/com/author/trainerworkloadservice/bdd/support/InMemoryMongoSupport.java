package com.author.trainerworkloadservice.bdd.support;

import com.author.trainerworkloadservice.infrastructure.persistence.document.TrainerWorkloadDocument;
import com.author.trainerworkloadservice.infrastructure.persistence.repository.SpringDataTrainerWorkloadMongoRepository;
import org.mockito.Mockito;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

public final class InMemoryMongoSupport {
    private InMemoryMongoSupport() {
    }

    public static Map<String, TrainerWorkloadDocument> bindInMemoryStore(
            SpringDataTrainerWorkloadMongoRepository mongoRepository) {
        Map<String, TrainerWorkloadDocument> store = new ConcurrentHashMap<>();
        Mockito.reset(mongoRepository);

        when(mongoRepository.findByTrainerUsername(anyString()))
                .thenAnswer(invocation -> Optional.ofNullable(store.get(invocation.getArgument(0))));

        when(mongoRepository.findByTrainerFirstNameAndTrainerLastName(anyString(), anyString()))
                .thenAnswer(invocation -> {
                    String firstName = invocation.getArgument(0);
                    String lastName = invocation.getArgument(1);
                    return store.values().stream()
                            .filter(doc -> firstName.equals(doc.getTrainerFirstName())
                                    && lastName.equals(doc.getTrainerLastName()))
                            .toList();
                });

        when(mongoRepository.save(any(TrainerWorkloadDocument.class)))
                .thenAnswer(invocation -> {
                    TrainerWorkloadDocument doc = invocation.getArgument(0);
                    if (doc.getId() == null) {
                        doc.setId(UUID.randomUUID().toString());
                    }
                    store.put(doc.getTrainerUsername(), doc);
                    return doc;
                });

        return store;
    }
}
