package edu.platform.catalog.variant.repository;

import edu.platform.catalog.variant.CourseVariant;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

import reactor.core.publisher.Mono;

public interface CourseVariantRepository
        extends ReactiveCrudRepository<CourseVariant, Long> {

    Mono<CourseVariant> findByCourseId(Long courseId);
}