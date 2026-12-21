package dev.shopflow.orders;

import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

@Component
public class OrderMetrics {

    private final MeterRegistry registry;
    private final DistributionSummary value;
    private final AtomicInteger inFlight = new AtomicInteger();

    public OrderMetrics(MeterRegistry registry) {
        this.registry = registry;
        this.value = DistributionSummary.builder("shopflow.order.value")
                .baseUnit("cents")
                .description("Value of accepted orders")
                .serviceLevelObjectives(1_000, 5_000, 10_000, 50_000)
                .register(registry);
        Gauge.builder("shopflow.orders.in.flight", inFlight, AtomicInteger::get)
                .description("Orders currently being processed")
                .register(registry);
    }

    public void started() {
        inFlight.incrementAndGet();
    }

    public void finished(String outcome, long valueCents) {
        inFlight.decrementAndGet();
        // "outcome" has three possible values, so the cardinality is bounded.
        registry.counter("shopflow.orders", "outcome", outcome).increment();
        if ("accepted".equals(outcome)) {
            value.record(valueCents);
        }
    }
}
