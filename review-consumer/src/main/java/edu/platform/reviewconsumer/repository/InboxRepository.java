package edu.platform.reviewconsumer.repository;

import edu.platform.reviewconsumer.entity.InboxEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InboxRepository
        extends JpaRepository<InboxEntity, Long> {

    @Modifying
    @Query(
            value = """
                    INSERT INTO inbox (
                        event_id,
                        handler_id,
                        processed_at
                    )
                    VALUES (
                        :eventId,
                        :handlerId,
                        CURRENT_TIMESTAMP
                    )
                    ON CONFLICT (event_id, handler_id)
                    DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("eventId") String eventId,
            @Param("handlerId") String handlerId
    );
}