package dev.shopflow.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
@AutoConfigureMockMvc
@AutoConfigureTracing
@ExtendWith(OutputCaptureExtension.class)
class LogCorrelationTest {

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
    void everyConsoleLineOfARequestCarriesTheSameTraceId(CapturedOutput output) throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"BK-1\",\"quantity\":1,\"unitPriceCents\":100,\"customerId\":\"c\"}"))
                .andExpect(status().isCreated());

        // Console lines look like: ... [shopflow-orders] [nio-8080-exec-1] [<traceId>-<spanId>] ...
        Pattern pattern = Pattern.compile("\\[([0-9a-f]{32})-([0-9a-f]{16})\\].*(Creating order|Sending confirmation)");
        org.awaitility.Awaitility.await().untilAsserted(() ->
                assertThat(pattern.matcher(output.getOut()).results().count()).isEqualTo(2));
        Matcher m = pattern.matcher(output.getOut());
        String first = null;
        while (m.find()) {
            if (first == null) {
                first = m.group(1);
            }
            assertThat(m.group(1)).isEqualTo(first);
        }
    }
}
