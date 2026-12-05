package com.example.decisionevaluator.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

/** Read-only: extends {@link Repository} so no save or delete methods exist. */
public interface ResolutionRepository extends Repository<Resolution, Long> {

    List<Resolution> findAllByOrderByDateAscIdAsc();

    List<Resolution> findAllByIdIn(Iterable<Long> ids);

    Optional<Resolution> findById(Long id);
}
