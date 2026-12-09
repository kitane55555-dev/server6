package edu.platform.reviewconsumer.service;

import edu.platform.reviewconsumer.entity.ReviewInvitation;
import edu.platform.reviewconsumer.repository.InboxRepository;
import edu.platform.reviewconsumer.repository.ReviewInvitationRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReviewInvitationServiceTest {

    @Test
    void sameEventCreatesOnlyOneInvitation() {
        InboxRepository inboxRepository = mock(InboxRepository.class);
        ReviewInvitationRepository invitationRepository =
                mock(ReviewInvitationRepository.class);

        ReviewInvitationService service =
                new ReviewInvitationService(
                        inboxRepository,
                        invitationRepository
                );

        String eventId = "event-001";
        Long enrollmentId = 149L;
        Long courseId = 16L;
        Long userId = 2L;

        when(inboxRepository.insertIfAbsent(eventId, "review-invitation"))
                .thenReturn(1)
                .thenReturn(0);

        when(invitationRepository.findByEnrollmentId(enrollmentId))
                .thenReturn(Optional.empty());

        boolean firstResult = service.process(
                eventId,
                enrollmentId,
                courseId,
                userId
        );

        boolean secondResult = service.process(
                eventId,
                enrollmentId,
                courseId,
                userId
        );

        assertFalse(firstResult);
        assertFalse(secondResult);

        verify(invitationRepository, times(1))
                .save(any(ReviewInvitation.class));
    }
}