package edu.platform.catalog.reservation;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface CatalogSeatReservationRepository
        extends ReactiveCrudRepository<CatalogSeatReservation, Long> {

    Mono<CatalogSeatReservation> findByCommandId(UUID commandId);

    Mono<CatalogSeatReservation> findBySagaId(UUID sagaId);

    Mono<CatalogSeatReservation> findByReservationId(UUID reservationId);
}
