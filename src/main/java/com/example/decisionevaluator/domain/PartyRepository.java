package com.example.decisionevaluator.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

/** Read-only: extends {@link Repository} so no save or delete methods exist. */
public interface PartyRepository extends Repository<Party, Long> {

    List<Party> findAllByOrderByIdAsc();

    Optional<Party> findById(Long id);
}
