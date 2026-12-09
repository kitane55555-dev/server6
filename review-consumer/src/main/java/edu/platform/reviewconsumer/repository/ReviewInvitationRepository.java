package edu.platform.reviewconsumer.repository;

import edu.platform.reviewconsumer.entity.ReviewInvitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewInvitationRepository
        extends JpaRepository<ReviewInvitation, Long> {

    Optional<ReviewInvitation> findByEnrollmentId(
            Long enrollmentId
    );
}