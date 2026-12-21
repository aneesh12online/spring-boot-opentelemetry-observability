package dev.shopflow.orders;

import io.micrometer.tracing.BaggageInScope;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.springframework.stereotype.Service;

/** Shows the Tracer API: manual spans, events, tags and baggage. */
@Service
public class PricingService {

    private final Tracer tracer;

    public PricingService(Tracer tracer) {
        this.tracer = tracer;
    }

    public long priceWithDiscount(String customerId, long listPriceCents) {
        Span span = tracer.nextSpan().name("pricing.discount").start();
        try (Tracer.SpanInScope ws = tracer.withSpan(span);
             BaggageInScope tier = tracer.createBaggageInScope("customer.tier", "gold")) {
            span.tag("customer.id", customerId);
            span.event("discount-rules-loaded");
            long discounted = listPriceCents * 90 / 100;
            span.tag("discount.percent", "10");
            return discounted;
        } catch (RuntimeException e) {
            span.error(e);
            throw e;
        } finally {
            span.end();
        }
    }
}
