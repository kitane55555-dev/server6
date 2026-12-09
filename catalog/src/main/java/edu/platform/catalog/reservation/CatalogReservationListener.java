package edu.platform.catalog.reservation;

import edu.platform.catalog.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class CatalogReservationListener {

    private final CatalogSeatReservationService reservationService;

    public CatalogReservationListener(
            CatalogSeatReservationService reservationService) {

        this.reservationService = reservationService;
    }

    @RabbitListener(queues = RabbitMQConfig.RESERVE_QUEUE)
    public void receiveReserve(String payload) {
        System.out.println(
                "CATALOG RESERVE RECEIVED: payload=" + payload
        );

        try {
            reservationService.reserve(payload).block();

            System.out.println(
                    "CATALOG RESERVE PROCESSED: payload=" + payload
            );

        } catch (Exception e) {
            System.err.println(
                    "CATALOG RESERVE ERROR: payload=" + payload
                            + ", error=" + e
            );

            throw e;
        }
    }

    @RabbitListener(queues = RabbitMQConfig.RELEASE_QUEUE)
    public void receiveRelease(String payload) {
        System.out.println(
                "CATALOG RELEASE RECEIVED: payload=" + payload
        );

        try {
            reservationService.release(payload).block();

            System.out.println(
                    "CATALOG RELEASE PROCESSED: payload=" + payload
            );

        } catch (Exception e) {
            System.err.println(
                    "CATALOG RELEASE ERROR: payload=" + payload
                            + ", error=" + e
            );

            throw e;
        }
    }
}