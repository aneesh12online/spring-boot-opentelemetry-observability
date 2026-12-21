package dev.shopflow.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.distribution.HistogramSnapshot;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics
class MetricsTest {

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
    @Autowired MeterRegistry meters;

    @Test
    void serverRequestTimerPublishesHistogramBuckets() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"BK-1\",\"quantity\":1,\"unitPriceCents\":100,\"customerId\":\"c\"}"))
                .andExpect(status().isCreated());

        HistogramSnapshot snapshot = meters.get("http.server.requests")
                .tag("uri", "/orders").timer().takeSnapshot();
        assertThat(snapshot.histogramCounts()).isNotEmpty();
        Files.writeString(Path.of("target/bounds.txt"), java.util.Arrays.stream(snapshot.histogramCounts())
                .map(b -> String.valueOf(b.bucket(java.util.concurrent.TimeUnit.SECONDS)))
                .collect(Collectors.joining(" ")));
        assertThat(snapshot.count()).isEqualTo(1);
    }

    @Test
    void listMeterNames() throws Exception {
        String names = meters.getMeters().stream().map(m -> m.getId().getName())
                .distinct().sorted().collect(Collectors.joining("\n"));
        Files.writeString(Path.of("target/meter-names.txt"), names);
        assertThat(names).contains("jvm.memory.used");
    }
}
