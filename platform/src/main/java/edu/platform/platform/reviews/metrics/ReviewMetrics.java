package edu.platform.platform.reviews.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class ReviewMetrics {

    private final MeterRegistry meterRegistry;

    public ReviewMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void success(String operation) {
        counter(operation, "success").increment();
    }

    public void error(String operation) {
        counter(operation, "error").increment();
    }

    private Counter counter(String operation, String result) {
        return Counter.builder("reviews.requests")
                .description("Review request count")
                .tag("operation", operation)
                .tag("result", result)
                .register(meterRegistry);
    }
}