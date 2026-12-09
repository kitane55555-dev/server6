package edu.platform.reviewconsumer.service;

import edu.platform.reviewconsumer.entity.ReviewEntity;
import edu.platform.reviewconsumer.repository.InboxRepository;
import edu.platform.reviewconsumer.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewInboxService {

    private static final String HANDLER_ID = "review-consumer";

    private final InboxRepository inboxRepository;
    private final ReviewRepository reviewRepository;

    public ReviewInboxService(
            InboxRepository inboxRepository,
            ReviewRepository reviewRepository
    ) {
        this.inboxRepository = inboxRepository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional
    public boolean process(
            String eventId,
            Long reviewId,
            Long courseId,
            Long userId,
            Integer rating,
            String body
    ) {
        int inserted = inboxRepository.insertIfAbsent(
                eventId,
                HANDLER_ID
        );

        if (inserted == 0) {
            System.out.println(
                    "INBOX DUPLICATE: eventId=" + eventId
                            + ", handlerId=" + HANDLER_ID
            );
            return false;
        }

        ReviewEntity review = new ReviewEntity(
                reviewId,
                courseId,
                userId,
                rating,
                body
        );

        reviewRepository.save(review);

        System.out.println(
                "INBOX + REVIEW TRANSACTION COMMITTED: eventId="
                        + eventId
                        + ", reviewId=" + reviewId
        );

        return true;
    }

    @Transactional
    public boolean processWithoutInbox(
            Long reviewId,
            Long courseId,
            Long userId,
            Integer rating,
            String body
    ) {
        ReviewEntity review = new ReviewEntity(
                reviewId,
                courseId,
                userId,
                rating,
                body
        );

        reviewRepository.save(review);

        System.out.println(
                "REVIEW SAVED WITHOUT INBOX: reviewId="
                        + reviewId
        );

        return true;
    }

    @Transactional
    public boolean processSecondHandler(
            String eventId
    ) {
        String handlerId = "review-consumer-handler2";

        int inserted = inboxRepository.insertIfAbsent(
                eventId,
                handlerId
        );

        if (inserted == 0) {
            System.out.println(
                    "INBOX DUPLICATE: eventId=" + eventId
                            + ", handlerId=" + handlerId
            );
            return false;
        }

        System.out.println(
                "SECOND HANDLER PROCESSED: eventId="
                        + eventId
                        + ", handlerId=" + handlerId
        );

        return true;
    }
}