package edu.platform.reviewconsumer.repository;

import edu.platform.reviewconsumer.entity.EnrollmentEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EnrollmentEventRepository
        extends JpaRepository<EnrollmentEventEntity, Long> {

    Optional<EnrollmentEventEntity> findByEventId(String eventId);
}