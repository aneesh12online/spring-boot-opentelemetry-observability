package dev.shopflow.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@org.springframework.test.context.ActiveProfiles("json")
@AutoConfigureMockMvc
@AutoConfigureTracing
@ExtendWith(OutputCaptureExtension.class)
class StructuredLoggingTest {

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

    @Test
    void ecsFormatWritesJsonWithTraceFields(CapturedOutput output) throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"sku\":\"BK-1\",\"quantity\":1,\"unitPriceCents\":100,\"customerId\":\"c\"}"));

        String line = output.getOut().lines().filter(l -> l.contains("Creating order")).findFirst().orElseThrow();
        assertThat(line).startsWith("{").contains("\"traceId\"").contains("\"spanId\"");
    }
}
