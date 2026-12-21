package dev.shopflow.orders;

import static org.assertj.core.api.Assertions.assertThat;

import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.api.common.AttributeKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@AutoConfigureTracing
@Import(TelemetryTestConfig.class)
class PricingServiceTest {

    @Autowired PricingService pricing;
    @Autowired InMemorySpanExporter spans;

    @BeforeEach
    void reset() {
        spans.reset();
    }

    @Test
    void manualSpanCarriesTagsAndEvents() {
        assertThat(pricing.priceWithDiscount("c-9", 10_000)).isEqualTo(9_000);

        SpanData span = spans.getFinishedSpanItems().stream()
                .filter(s -> s.getName().equals("pricing.discount")).findFirst().orElseThrow();
        assertThat(span.getAttributes().get(AttributeKey.stringKey("customer.id"))).isEqualTo("c-9");
        assertThat(span.getAttributes().get(AttributeKey.stringKey("discount.percent"))).isEqualTo("10");
        assertThat(span.getEvents()).extracting(e -> e.getName()).contains("discount-rules-loaded");
    }
}
