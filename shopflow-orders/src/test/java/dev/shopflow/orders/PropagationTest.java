package dev.shopflow.orders;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.context.ContextExecutorService;
import io.micrometer.context.ContextSnapshotFactory;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.tracing.Tracer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestClient;

@SpringBootTest
@AutoConfigureTracing
@Import(TelemetryTestConfig.class)
class PropagationTest {

    @Autowired Tracer tracer;
    @Autowired ObservationRegistry registry;
    @Autowired RestClient.Builder injectedBuilder;

    @Test
    void aHandMadeThreadPoolLosesTheTraceUntilItIsWrapped() throws Exception {
        ExecutorService plain = Executors.newSingleThreadExecutor();
        ExecutorService wrapped = ContextExecutorService.wrap(
                Executors.newSingleThreadExecutor(), ContextSnapshotFactory.builder().build()::captureAll);
        try {
            Observation observation = Observation.start("demo.parent", registry);
            try (Observation.Scope scope = observation.openScope()) {
                String parentTrace = tracer.currentSpan().context().traceId();

                String onPlainThread = plain.submit(
                        () -> tracer.currentSpan() == null ? "none" : tracer.currentSpan().context().traceId())
                        .get(5, TimeUnit.SECONDS);
                String onWrappedThread = wrapped.submit(
                        () -> tracer.currentSpan() == null ? "none" : tracer.currentSpan().context().traceId())
                        .get(5, TimeUnit.SECONDS);

                assertThat(onPlainThread).isEqualTo("none");
                assertThat(onWrappedThread).isEqualTo(parentTrace);
            } finally {
                observation.stop();
            }
        } finally {
            plain.shutdownNow();
            wrapped.shutdownNow();
        }
    }

    @Test
    void aClientBuiltWithoutTheInjectedBuilderSendsNoTraceparent() throws Exception {
        try (FakePayments fake = new FakePayments()) {
            Observation observation = Observation.start("demo.client", registry);
            try (Observation.Scope scope = observation.openScope()) {
                RestClient bare = RestClient.create(fake.url());
                bare.post().uri("/payments").body("{}").header("Content-Type", "application/json")
                        .retrieve().toBodilessEntity();
                RestClient injected = injectedBuilder.baseUrl(fake.url()).build();
                injected.post().uri("/payments").body("{}").header("Content-Type", "application/json")
                        .retrieve().toBodilessEntity();
            } finally {
                observation.stop();
            }
            assertThat(fake.traceparents).hasSize(2);
            assertThat(fake.traceparents.get(0)).isEmpty();
            assertThat(fake.traceparents.get(1)).startsWith("00-");
        }
    }
}
