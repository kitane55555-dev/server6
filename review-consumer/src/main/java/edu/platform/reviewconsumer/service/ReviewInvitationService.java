package edu.platform.reviewconsumer.service;

import edu.platform.reviewconsumer.entity.ReviewInvitation;
import edu.platform.reviewconsumer.repository.InboxRepository;
import edu.platform.reviewconsumer.repository.ReviewInvitationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewInvitationService {

    private static final String HANDLER_ID =
            "review-invitation";

    private final InboxRepository inboxRepository;
    private final ReviewInvitationRepository invitationRepository;

    public ReviewInvitationService(
            InboxRepository inboxRepository,
            ReviewInvitationRepository invitationRepository
    ) {
        this.inboxRepository = inboxRepository;
        this.invitationRepository = invitationRepository;
    }

    @Transactional
    public boolean process(
            String eventId,
            Long enrollmentId,
            Long courseId,
            Long userId
    ) {

        int inserted = inboxRepository.insertIfAbsent(
                eventId,
                HANDLER_ID
        );

        if (inserted == 0) {
            System.out.println(
                    "INVITATION INBOX DUPLICATE: eventId="
                            + eventId
                            + ", handlerId="
                            + HANDLER_ID
            );
            return false;
        }

        if (invitationRepository
                .findByEnrollmentId(enrollmentId)
                .isPresent()) {

            System.out.println(
                    "REVIEW INVITATION ALREADY EXISTS: enrollmentId="
                            + enrollmentId
            );

            return false;
        }

        ReviewInvitation invitation =
                new ReviewInvitation(
                        eventId,
                        enrollmentId,
                        courseId,
                        userId
                );

        invitationRepository.save(invitation);

        System.out.println(
                "REVIEW INVITATION CREATED: eventId="
                        + eventId
                        + ", enrollmentId=" + enrollmentId
                        + ", courseId=" + courseId
                        + ", userId=" + userId
        );

        return true;
    }
}