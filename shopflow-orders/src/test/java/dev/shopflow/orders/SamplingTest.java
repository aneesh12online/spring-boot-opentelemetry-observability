package dev.shopflow.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "management.tracing.sampling.probability=0.0")
@AutoConfigureMockMvc
@AutoConfigureTracing
@Import(TelemetryTestConfig.class)
class SamplingTest {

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

    @Test
    void probabilityZeroExportsNothingButStillPropagatesAnUnsampledContext() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"BK-1\",\"quantity\":1,\"unitPriceCents\":100,\"customerId\":\"c\"}"))
                .andExpect(status().isCreated());

        assertThat(spans.getFinishedSpanItems()).isEmpty();
        // The downstream service still receives a header, but the "sampled" bit (0x01) is off.
        assertThat(payments.traceparents).hasSize(1);
        String header = payments.traceparents.get(0);
        int flags = Integer.parseInt(header.substring(header.lastIndexOf('-') + 1), 16);
        assertThat(flags & 0x01).isZero();
    }
}
