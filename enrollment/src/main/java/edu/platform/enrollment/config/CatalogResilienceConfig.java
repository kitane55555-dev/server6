
package edu.platform.enrollment.config;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.time.Instant;

@Configuration
public class CatalogResilienceConfig {

    @Bean
    public CircuitBreaker catalogCircuitBreaker() {

        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(50)
                .slidingWindowSize(5)
                .minimumNumberOfCalls(5)
                .waitDurationInOpenState(Duration.ofSeconds(5))
                .permittedNumberOfCallsInHalfOpenState(2)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .build();

        CircuitBreaker circuitBreaker =
                CircuitBreaker.of("catalog", config);

        // Записываем реальные переходы состояний Circuit Breaker.
        circuitBreaker.getEventPublisher()
                .onStateTransition(event ->
                        System.out.println(
                                "CATALOG CIRCUIT BREAKER: "
                                        + event.getStateTransition()
                                        + " at=" + Instant.now()
                        )
                );

        return circuitBreaker;
    }

    @Bean
    public Bulkhead catalogBulkhead() {

        BulkheadConfig config = BulkheadConfig.custom()
                .maxConcurrentCalls(5)
                .maxWaitDuration(Duration.ZERO)
                .build();

        Bulkhead bulkhead = Bulkhead.of("catalog", config);

        // Записываем отказы при превышении лимита одновременных вызовов.
        bulkhead.getEventPublisher()
                .onCallRejected(event ->
                        System.out.println(
                                "CATALOG BULKHEAD: CALL REJECTED"
                                        + " at=" + Instant.now()
                        )
                );

        return bulkhead;
    }
}
