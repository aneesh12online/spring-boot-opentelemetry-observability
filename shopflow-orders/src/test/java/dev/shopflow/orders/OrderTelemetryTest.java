package dev.shopflow.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.sdk.logs.data.LogRecordData;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.data.SpanData;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTracing
@AutoConfigureMetrics
@Import(TelemetryTestConfig.class)
class OrderTelemetryTest {

    static final FakePayments payments = new FakePayments();

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("shopflow.payments.url", payments::url);
    }

    @AfterAll
    static void stop() {
        payments.close();
    }

    @Autowired MockMvc mvc;
    @Autowired InMemorySpanExporter spans;
    @Autowired InMemoryLogRecordExporter logs;
    @Autowired MeterRegistry meters;

    @BeforeEach
    void reset() {
        spans.reset();
        logs.reset();
        payments.traceparents.clear();
        payments.status = "APPROVED";
    }

    String order() {
        return "{\"sku\":\"BK-1\",\"quantity\":2,\"unitPriceCents\":2500,\"customerId\":\"c-1\"}";
    }

    @Test
    void oneRequestProducesServerAndClientSpansInOneTrace() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(order()))
                .andExpect(status().isCreated());

        await().untilAsserted(() -> {
            List<SpanData> finished = spans.getFinishedSpanItems();
            assertThat(finished).extracting(SpanData::getKind)
                    .contains(SpanKind.SERVER, SpanKind.CLIENT);
            assertThat(finished.stream().map(SpanData::getTraceId).distinct()).hasSize(1);
        });
    }

    @Test
    void theRegionFilterTagsEveryObservation() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(order()))
                .andExpect(status().isCreated());

        await().untilAsserted(() -> assertThat(spans.getFinishedSpanItems())
                .isNotEmpty()
                .allSatisfy(span -> assertThat(span.getAttributes()
                        .get(io.opentelemetry.api.common.AttributeKey.stringKey("region")))
                        .isEqualTo("eu-central")));
    }

    @Test
    void theTraceContextTravelsToThePaymentsService() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(order()))
                .andExpect(status().isCreated());

        assertThat(payments.traceparents).hasSize(1);
        // W3C format: version-traceid-spanid-flags (flags are 01 or 03 depending on the SDK)
        assertThat(payments.traceparents.get(0)).matches("00-[0-9a-f]{32}-[0-9a-f]{16}-[0-9a-f]{2}");
    }

    @Test
    void asyncLogLineKeepsTheRequestTraceId() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(order()))
                .andExpect(status().isCreated());

        await().untilAsserted(() -> {
            LogRecordData confirmation = logs.getFinishedLogRecordItems().stream()
                    .filter(r -> r.getBodyValue().asString().startsWith("Sending confirmation"))
                    .findFirst().orElseThrow();
            String traceId = spans.getFinishedSpanItems().stream()
                    .filter(s -> s.getKind() == SpanKind.SERVER).findFirst().orElseThrow().getTraceId();
            assertThat(confirmation.getSpanContext().getTraceId()).isEqualTo(traceId);
        });
    }

    double count(String outcome) {
        var counter = meters.find("shopflow.orders").tag("outcome", outcome).counter();
        return counter == null ? 0 : counter.count();
    }

    @Test
    void metricsCountOutcomesAndRecordValue() throws Exception {
        // Meters live as long as the Spring context, which tests share: compare deltas.
        double accepted = count("accepted");
        double rejected = count("rejected");
        double valueBefore = meters.get("shopflow.order.value").summary().totalAmount();

        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(order()))
                .andExpect(status().isCreated());
        payments.status = "DECLINED";
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(order()))
                .andExpect(status().isPaymentRequired());

        assertThat(count("accepted") - accepted).isEqualTo(1.0);
        assertThat(count("rejected") - rejected).isEqualTo(1.0);
        assertThat(meters.get("shopflow.order.value").summary().totalAmount() - valueBefore).isEqualTo(5000.0);
        assertThat(meters.get("shopflow.orders.in.flight").gauge().value()).isZero();
    }
}
