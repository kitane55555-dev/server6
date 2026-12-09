package edu.platform.enrollment.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class EnrollmentMetrics {

    private final MeterRegistry meterRegistry;

    public EnrollmentMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void success(String operation) {
        counter(operation, "success").increment();
    }

    public void error(String operation) {
        counter(operation, "error").increment();
    }

    private Counter counter(String operation, String result) {
        return Counter.builder("enrollment.requests")
                .description("Enrollment request count")
                .tag("operation", operation)
                .tag("result", result)
                .register(meterRegistry);
    }
}