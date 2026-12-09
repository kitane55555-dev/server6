package edu.platform.catalog.variant.repository;

import edu.platform.catalog.variant.ReviewData;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface ReviewDataRepository
        extends ReactiveCrudRepository<ReviewData, Long> {

    Flux<ReviewData> findByCourseId(Long courseId);
}